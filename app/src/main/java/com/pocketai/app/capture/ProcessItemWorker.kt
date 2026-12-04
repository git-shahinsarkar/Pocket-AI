package com.pocketai.app.capture

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.pocketai.app.PocketApp
import com.pocketai.app.ai.AiException
import com.pocketai.app.data.OrganizeMode
import com.pocketai.app.data.db.ItemKind
import com.pocketai.app.data.db.ItemStatus
import com.pocketai.app.data.db.kindEnum
import java.io.File

/**
 * Runs after every save: reads what is publicly available, then lets AI title/summarize/tag/file it.
 * Each stage writes its real status so the UI never shows progress that did not happen.
 */
class ProcessItemWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val c = (applicationContext as PocketApp).container
        val repo = c.vault
        val id = inputData.getString("id") ?: return Result.failure()
        var item = repo.get(id) ?: return Result.success()
        repo.markStatus(id, ItemStatus.PROCESSING, "Reading content")
        item = repo.get(id) ?: return Result.success()

        // 1) Read content
        var limitation: String? = null
        if (item.url != null && item.contentText == null) {
            val ex = LinkExtractor.extract(item.url!!)
            limitation = ex.limitation
            item = item.copy(
                title = if (item.userEdited || item.title != item.url) item.title else (ex.title ?: item.title),
                description = ex.description ?: item.description,
                thumbnailUrl = ex.image ?: item.thumbnailUrl,
                sourceDomain = item.sourceDomain ?: ex.siteName,
                contentText = ex.text,
                kind = if (item.kindEnum == ItemKind.LINK && ex.text != null && ex.text.length > 1500) ItemKind.ARTICLE.name else item.kind,
            )
            if (item.kindEnum == ItemKind.VIDEO) limitation = limitation ?: "Transcript isn't available yet. Summary uses the video's title and description."
        } else if (item.localPath != null && item.contentText == null) {
            val text = FileText.read(applicationContext, File(item.localPath!!), item.mimeType)
            item = item.copy(contentText = text)
            if (text == null) limitation = when (item.kindEnum) {
                ItemKind.IMAGE -> "Image saved. Text-in-image reading is coming in a later version."
                ItemKind.AUDIO, ItemKind.VIDEO -> "File saved. Transcripts are coming in a later version."
                else -> "File saved. Its text couldn't be read."
            }
        }
        repo.update(item.copy(statusNote = "Organizing with AI"))

        // 2) Organize with AI (respects Manual mode and the person's own edits)
        val settings = c.organizeSettings
        val hasSomething = !item.contentText.isNullOrBlank() || !item.description.isNullOrBlank() || item.title.isNotBlank()
        if (hasSomething) {
            try {
                val folders = repo.allFolders().map { it.name }
                val o = c.organizer.organize(item, folders)
                val folderId = if (settings.mode != OrganizeMode.MANUAL && !item.userEdited && o.folder != null)
                    repo.ensureFolder(o.folder).id else item.folderId
                item = item.copy(
                    title = if (item.userEdited) item.title else (o.title ?: item.title),
                    summary = o.summary,
                    keyPoints = o.keyPoints.joinToString("\n").ifBlank { null },
                    tags = if (item.userEdited && item.tags.isNotBlank()) item.tags else o.tags.joinToString(","),
                    folderId = folderId,
                    language = o.language,
                )
            } catch (e: AiException) {
                repo.update(item.copy(status = ItemStatus.FAILED.name, statusNote = e.message))
                return Result.success()
            } catch (e: Exception) {
                repo.update(item.copy(status = ItemStatus.SAVED.name, statusNote = "Will retry: ${e.message ?: "network problem"}"))
                return if (runAttemptCount < 3) Result.retry() else Result.success()
            }
        }
        val final = if (limitation != null) ItemStatus.LIMITED else ItemStatus.READY
        repo.update(item.copy(status = final.name, statusNote = limitation))
        return Result.success()
    }
}
