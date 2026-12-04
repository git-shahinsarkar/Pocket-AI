package com.pocketai.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.pocketai.app.data.db.ItemKind
import com.pocketai.app.data.db.SavedItem
import com.pocketai.app.data.db.kindEnum
import com.pocketai.app.data.db.tagList
import com.pocketai.app.ui.LocalContainer
import com.pocketai.app.ui.components.CircleButton
import com.pocketai.app.ui.components.stripes
import com.pocketai.app.ui.theme.PType
import com.pocketai.app.ui.theme.Pocket
import com.pocketai.app.ui.theme.PocketIcons
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemScreen(nav: NavHostController, id: String) {
    val c = LocalContainer.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val item by remember(id) { c.vault.observeItem(id) }.collectAsState(initial = null)
    val it = item ?: run { Box(Modifier.fillMaxSize()); return }
    val folderName by produceState<String?>(null, it.folderId) { value = c.vault.folderName(it.folderId) }
    var editing by remember { mutableStateOf<String?>(null) } // "title" | "tags" | "folder" | "note"
    var confirmDelete by remember { mutableStateOf(false) }

    fun openOriginal() {
        val intent = when {
            it.url != null -> Intent(Intent.ACTION_VIEW, Uri.parse(it.url))
            it.localPath != null -> Intent(Intent.ACTION_VIEW).setDataAndType(
                FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", File(it.localPath)), it.mimeType ?: "*/*",
            ).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            else -> null
        }
        intent?.let { i -> runCatching { ctx.startActivity(i) } }
    }

    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(PocketIcons.Back, "Back") { nav.popBackStack() }
            Spacer(Modifier.weight(1f))
            CircleButton(PocketIcons.Star, if (it.favorite) "Remove favorite" else "Favorite", filled = if (it.favorite) Pocket.Lime else null) {
                scope.launch { c.vault.update(it.copy(favorite = !it.favorite)) }
            }
            Spacer(Modifier.width(8.dp))
            CircleButton(PocketIcons.Share, "Share") {
                val body = listOfNotNull(it.title, it.url, it.summary).joinToString("\n\n")
                ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, body), null))
            }
            Spacer(Modifier.width(8.dp))
            CircleButton(PocketIcons.Trash, "Delete") { confirmDelete = true }
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.padding(horizontal = 4.dp)) {
                Text(listOfNotNull(it.sourceDomain ?: it.sourceApp, it.kind.lowercase().replaceFirstChar { ch -> ch.uppercase() }).joinToString(" · "), style = PType.caption, color = Pocket.Muted)
                Text(it.title, style = PType.title, modifier = Modifier.padding(top = 6.dp).clickable { editing = "title" })
            }
            val image = it.thumbnailUrl ?: it.localPath?.takeIf { _ -> it.kindEnum == ItemKind.IMAGE }?.let { p -> File(p) }
            Box(
                Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(26.dp)).background(Pocket.Ink).clickable { openOriginal() },
                contentAlignment = Alignment.Center,
            ) {
                if (image != null) AsyncImage(image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(Modifier.size(60.dp).clip(CircleShape).background(Pocket.Lime), contentAlignment = Alignment.Center) {
                    Icon(if (it.kindEnum == ItemKind.VIDEO) PocketIcons.Video else PocketIcons.ArrowOut, "Open original", tint = Pocket.Ink, modifier = Modifier.size(22.dp))
                }
            }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Pocket.Lime).stripes().padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("AI SUMMARY", style = PType.overline, modifier = Modifier.weight(1f))
                    Text(
                        "Regenerate", style = PType.caption,
                        modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.7f))
                            .clickable(role = Role.Button) { scope.launch { c.vault.update(it.copy(status = "SAVED", statusNote = null)); c.vault.enqueue(it.id) } }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(it.summary ?: statusLine(it), style = PType.body)
                it.keyPoints?.lines()?.filter { l -> l.isNotBlank() }?.forEach { p ->
                    Row(Modifier.padding(top = 6.dp)) { Text("•  ", style = PType.body); Text(p, style = PType.body) }
                }
            }
            if (it.statusNote != null && it.summary != null) Text(it.statusNote, style = PType.caption, color = Pocket.Muted, modifier = Modifier.padding(horizontal = 4.dp))

            MetaRow("Folder") {
                Chip(folderName ?: "Choose folder", dot = true) { editing = "folder" }
            }
            MetaRow("Tags") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    it.tagList.forEach { t -> Chip("#$t") { editing = "tags" } }
                    Chip("+ Edit") { editing = "tags" }
                }
            }
            MetaRow("Note") { Chip(it.note?.take(40) ?: "+ Add note") { editing = "note" } }
            it.contentText?.takeIf { t -> t.isNotBlank() && it.kindEnum != ItemKind.NOTE }?.let { text ->
                Text("Saved text", style = PType.section, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
                Text(text.take(6000), style = PType.body, color = Pocket.Ink.copy(alpha = 0.85f), modifier = Modifier.padding(horizontal = 4.dp))
            }
            if (it.kindEnum == ItemKind.NOTE) Text(it.contentText.orEmpty(), style = PType.body, modifier = Modifier.padding(horizontal = 4.dp))
            Spacer(Modifier.height(8.dp))
        }

        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).height(60.dp).clip(RoundedCornerShape(30.dp)).background(Pocket.Ink)
                    .clickable(role = Role.Button) {
                        scope.launch {
                            val convo = c.chat.newConversation()
                            nav.navigate("chat/${convo.id}?q=${Uri.encode("Tell me about my saved item \"${it.title}\": what matters most and what should I do with it?")}")
                        }
                    },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(PocketIcons.Sparkle, null, tint = Pocket.Lime, modifier = Modifier.size(18.dp))
                Text("Ask about this", style = PType.bodyStrong, color = Color.White, modifier = Modifier.padding(start = 8.dp))
            }
            Spacer(Modifier.width(8.dp))
            CircleButton(PocketIcons.ArrowOut, "Open original", size = 60.dp) { openOriginal() }
        }
    }

    editing?.let { field -> EditDialog(field, it, onDone = { editing = null }) }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete this item?") },
        text = { Text("It will be removed from your Vault and this phone.") },
        confirmButton = { TextButton({ scope.launch { c.vault.delete(it); nav.popBackStack() } }) { Text("Delete", color = Pocket.Danger) } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } },
    )
}

@Composable
private fun MetaRow(label: String, content: @Composable () -> Unit) {
    Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = PType.caption, color = Pocket.Muted, modifier = Modifier.width(64.dp))
        content()
    }
}

@Composable
private fun Chip(text: String, dot: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(Pocket.Surface).border(1.dp, Pocket.Line, RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot) Box(Modifier.padding(end = 6.dp).size(10.dp).clip(CircleShape).background(Color(0xFFA9BE4A)))
        Text(text, style = PType.label)
    }
}

@Composable
private fun EditDialog(field: String, item: SavedItem, onDone: () -> Unit) {
    val c = LocalContainer.current
    val scope = rememberCoroutineScope()
    var input by remember {
        mutableStateOf(when (field) { "title" -> item.title; "tags" -> item.tags.replace(",", ", "); "note" -> item.note.orEmpty(); else -> "" })
    }
    val folders by produceState(emptyList<String>()) { value = c.vault.allFolders().map { f -> f.name } }
    AlertDialog(
        onDismissRequest = onDone,
        containerColor = Pocket.Paper,
        title = { Text(when (field) { "title" -> "Title"; "tags" -> "Tags (comma separated)"; "folder" -> "Move to folder"; else -> "Note" }, style = PType.section) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (field == "folder" && folders.isNotEmpty()) {
                    folders.forEach { f -> Text(f, style = PType.bodyStrong, modifier = Modifier.fillMaxWidth().clickable { input = f }.padding(vertical = 8.dp), color = if (input == f) Pocket.LavenderDeep else Pocket.Ink) }
                }
                Field(input, { v -> input = v }, if (field == "folder") "Or type a new folder name" else "", minHeight = if (field == "note") 120 else 52)
            }
        },
        confirmButton = {
            TextButton({
                scope.launch {
                    when (field) {
                        "title" -> c.vault.edit(item.copy(title = input.trim().ifBlank { item.title }))
                        "tags" -> c.vault.edit(item.copy(tags = input.split(',').map { t -> t.trim().removePrefix("#") }.filter { t -> t.isNotEmpty() }.joinToString(",")))
                        "note" -> c.vault.update(item.copy(note = input.trim().ifBlank { null }))
                        "folder" -> if (input.isNotBlank()) c.vault.edit(item.copy(folderId = c.vault.ensureFolder(input).id))
                    }
                    onDone()
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onDone) { Text("Cancel") } },
    )
}
