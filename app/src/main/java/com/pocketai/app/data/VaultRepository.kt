package com.pocketai.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.pocketai.app.capture.LinkExtractor
import com.pocketai.app.capture.ProcessItemWorker
import com.pocketai.app.data.db.AppDatabase
import com.pocketai.app.data.db.Folder
import com.pocketai.app.data.db.ItemKind
import com.pocketai.app.data.db.ItemStatus
import com.pocketai.app.data.db.SavedItem
import com.pocketai.app.data.db.newId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

enum class OrganizeMode { AUTOMATIC, HYBRID, MANUAL }

/** How saved content gets organized. HYBRID = AI suggests, user's own edits are never overwritten. */
class OrganizeSettings(context: Context) {
    private val prefs = context.getSharedPreferences("organize", Context.MODE_PRIVATE)
    var mode: OrganizeMode
        get() = runCatching { OrganizeMode.valueOf(prefs.getString("mode", "HYBRID")!!) }.getOrDefault(OrganizeMode.HYBRID)
        set(v) { prefs.edit().putString("mode", v.name).apply() }
    /** The person's own instructions, e.g. "Put anything about DropX in the DropX folder. Summaries in Bangla." */
    var rules: String
        get() = prefs.getString("rules", "") ?: ""
        set(v) { prefs.edit().putString("rules", v).apply() }
}

class VaultRepository(private val context: Context, private val db: AppDatabase) {
    private val items = db.items()
    private val folders = db.folders()

    fun observe(kinds: List<ItemKind>?, folderId: String?): Flow<List<SavedItem>> =
        items.observeList(if (kinds == null) null else "x", kinds?.map { it.name } ?: emptyList(), folderId)

    fun observeRecent(limit: Int = 20) = items.observeRecent(limit)
    fun observeItem(id: String) = items.observe(id)
    fun observeFolderCounts() = items.observeFolderCounts()
    fun observeFolders() = folders.observeAll()
    suspend fun get(id: String) = items.get(id)
    suspend fun search(q: String, limit: Int = 30) = items.search(q, limit)
    suspend fun since(t: Long) = items.since(t)

    /** Save a shared link or text right away; AI processing happens in the background. */
    suspend fun saveText(text: String, sourceApp: String?, subject: String? = null): SavedItem {
        val url = LinkExtractor.firstUrl(text)
        val item = if (url != null) {
            SavedItem(
                kind = if (LinkExtractor.isVideo(url)) ItemKind.VIDEO.name else ItemKind.LINK.name,
                url = url,
                title = subject?.takeIf { it.isNotBlank() } ?: url,
                sourceApp = sourceApp,
                sourceDomain = LinkExtractor.domainOf(url),
                note = text.replace(url, "").trim().ifBlank { null },
            )
        } else {
            SavedItem(kind = ItemKind.NOTE.name, title = subject ?: text.lineSequence().first().take(80), contentText = text, sourceApp = sourceApp)
        }
        items.upsert(item)
        enqueue(item.id)
        return item
    }

    suspend fun saveNote(title: String, body: String): SavedItem {
        val item = SavedItem(kind = ItemKind.NOTE.name, title = title.ifBlank { body.take(60) }, contentText = body, userEdited = title.isNotBlank())
        items.upsert(item); enqueue(item.id); return item
    }

    /** Copies a shared/picked file into private storage (so it survives the other app deleting it). */
    suspend fun saveFile(uri: Uri, mimeHint: String?, sourceApp: String?): SavedItem = withContext(Dispatchers.IO) {
        val cr = context.contentResolver
        val mime = cr.getType(uri) ?: mimeHint
        var name: String? = null
        var size: Long? = null
        runCatching {
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    name = c.getString(0)
                    size = if (c.isNull(1)) null else c.getLong(1)
                }
            }
        }
        val id = newId()
        val ext = name?.substringAfterLast('.', "")?.takeIf { it.isNotBlank() }
            ?: MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "bin"
        val dir = File(context.filesDir, "vault").apply { mkdirs() }
        val out = File(dir, "$id.$ext")
        val digest = MessageDigest.getInstance("SHA-256")
        cr.openInputStream(uri)?.use { input ->
            out.outputStream().use { o ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buf); if (n < 0) break
                    digest.update(buf, 0, n); o.write(buf, 0, n)
                }
            }
        } ?: throw IllegalStateException("Could not read the shared file.")
        val kind = when {
            mime?.startsWith("image/") == true -> ItemKind.IMAGE
            mime?.startsWith("video/") == true -> ItemKind.VIDEO
            mime?.startsWith("audio/") == true -> ItemKind.AUDIO
            mime == "application/pdf" || ext.equals("pdf", true) -> ItemKind.PDF
            else -> ItemKind.DOCUMENT
        }
        val item = SavedItem(
            id = id, kind = kind.name, title = name?.substringBeforeLast('.') ?: "Untitled ${kind.name.lowercase()}",
            sourceApp = sourceApp, localPath = out.absolutePath, mimeType = mime, fileSize = size ?: out.length(),
            checksum = digest.digest().joinToString("") { "%02x".format(it) },
        )
        items.upsert(item)
        enqueue(item.id)
        item
    }

    fun enqueue(itemId: String) {
        val req = OneTimeWorkRequestBuilder<ProcessItemWorker>().setInputData(workDataOf("id" to itemId)).build()
        WorkManager.getInstance(context).enqueueUniqueWork("process-$itemId", ExistingWorkPolicy.REPLACE, req)
    }

    suspend fun update(item: SavedItem) = items.upsert(item.copy(updatedAt = System.currentTimeMillis(), version = item.version + 1))

    /** A manual edit: marks the item so AI never overwrites the person's choices. */
    suspend fun edit(item: SavedItem) = update(item.copy(userEdited = true))

    suspend fun delete(item: SavedItem) {
        item.localPath?.let { runCatching { File(it).delete() } }
        items.delete(item.id)
    }

    suspend fun ensureFolder(name: String): Folder {
        val clean = name.trim().take(40)
        folders.byName(clean)?.let { return it }
        val colors = listOf("lime", "lavender", "ink", "soft")
        val f = Folder(name = clean, color = colors[(folders.all().size) % colors.size])
        folders.insert(f)
        return folders.byName(clean) ?: f
    }

    suspend fun folderName(id: String?): String? = id?.let { folders.get(it)?.name }
    suspend fun allFolders() = folders.all()

    suspend fun markStatus(id: String, status: ItemStatus, note: String? = null) {
        val it = items.get(id) ?: return
        items.upsert(it.copy(status = status.name, statusNote = note, updatedAt = System.currentTimeMillis()))
    }
}
