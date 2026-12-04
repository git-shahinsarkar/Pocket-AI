package com.pocketai.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.pocketai.app.data.db.FolderCount
import com.pocketai.app.data.db.ItemKind
import com.pocketai.app.data.db.ItemStatus
import com.pocketai.app.data.db.SavedItem
import com.pocketai.app.data.db.kindEnum
import com.pocketai.app.data.db.statusEnum
import com.pocketai.app.ui.LocalContainer
import com.pocketai.app.ui.NavBarSpace
import com.pocketai.app.ui.components.CircleButton
import com.pocketai.app.ui.components.Pill
import com.pocketai.app.ui.components.SectionHeader
import com.pocketai.app.ui.components.stripes
import com.pocketai.app.ui.theme.PType
import com.pocketai.app.ui.theme.Pocket
import com.pocketai.app.ui.theme.PocketIcons
import java.io.File

private enum class Filter(val label: String, val kinds: List<ItemKind>?) {
    All("All", null),
    Links("Links", listOf(ItemKind.LINK, ItemKind.ARTICLE, ItemKind.POST)),
    Videos("Videos", listOf(ItemKind.VIDEO)),
    Docs("PDFs & docs", listOf(ItemKind.PDF, ItemKind.DOCUMENT)),
    Images("Images", listOf(ItemKind.IMAGE)),
    Notes("Notes", listOf(ItemKind.NOTE, ItemKind.AUDIO)),
}

@Composable
fun VaultScreen(nav: androidx.navigation.NavHostController) {
    val c = LocalContainer.current
    var filter by remember { mutableStateOf(Filter.All) }
    var folder by remember { mutableStateOf<FolderCount?>(null) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    val listFlow = remember(filter, folder) { c.vault.observe(filter.kinds, folder?.id) }
    val items by listFlow.collectAsState(initial = emptyList())
    val folders by c.vault.observeFolderCounts().collectAsState(initial = emptyList())
    var results by remember { mutableStateOf<List<SavedItem>?>(null) }
    LaunchedEffect(query) { results = if (query.length >= 2) c.vault.search(query, 50) else null }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = NavBarSpace + 16.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Vault", style = PType.display, modifier = Modifier.weight(1f))
                CircleButton(PocketIcons.Search, "Search Vault") { searching = !searching; if (!searching) query = "" }
                Spacer(Modifier.width(8.dp))
                CircleButton(PocketIcons.Plus, "Save something", filled = Pocket.Ink, tint = Color.White) { showAdd = true }
            }
        }
        if (searching) item {
            Box(
                Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp).fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp))
                    .background(Pocket.Surface).border(1.dp, Pocket.Line, RoundedCornerShape(26.dp)).padding(horizontal = 18.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) Text("Search titles, summaries, text…", style = PType.body, color = Pocket.Faint)
                BasicTextField(query, { query = it }, singleLine = true, textStyle = PType.body.copy(color = Pocket.Ink), cursorBrush = SolidColor(Pocket.Ink), modifier = Modifier.fillMaxWidth())
            }
        }
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 16.dp)) {
                items(Filter.entries) { f -> Pill(f.label, selected = f == filter && folder == null) { filter = f; folder = null } }
            }
        }
        if (folders.isNotEmpty() && results == null) item {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp)) {
                SectionHeader("Collections", if (folder != null) "Show all" else "AI sorted", onAction = if (folder != null) ({ folder = null }) else null)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(folders, key = { it.id }) { f -> CollectionTile(f, selected = folder?.id == f.id) { folder = if (folder?.id == f.id) null else f } }
                }
            }
        }
        item {
            Text(
                when { results != null -> "Results"; folder != null -> folder!!.name; else -> "Recently saved" },
                style = PType.section, modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp),
            )
        }
        val shown = results ?: items
        if (shown.isEmpty()) item {
            Text(
                if (results != null) "Nothing matches “$query”." else "Nothing here yet. Share a link from any app and choose Pocket AI, or tap +.",
                style = PType.body, color = Pocket.Muted, modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
        items(shown, key = { it.id }) { item -> ItemRow(item) { nav.navigate("item/${item.id}") } }
    }
    if (showAdd) AddSheet(onDismiss = { showAdd = false }, onSaved = {})
}

@Composable
private fun CollectionTile(f: FolderCount, selected: Boolean, onClick: () -> Unit) {
    val (bg, ink) = when (f.color) {
        "lime" -> Pocket.Lime to Pocket.Ink
        "lavender" -> Pocket.Lavender to Pocket.LavenderInk
        "ink" -> Pocket.Ink to Color.White
        else -> Pocket.Chip to Pocket.Ink
    }
    Column(
        Modifier.width(118.dp).height(104.dp).clip(RoundedCornerShape(24.dp)).background(bg)
            .let { if (f.color == "lime" || f.color == "lavender") it.stripes() else it }
            .let { if (selected) it.border(3.dp, Pocket.Ink, RoundedCornerShape(24.dp)) else it }
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("${f.count}", style = PType.title, color = if (f.color == "ink") Pocket.Lime else ink)
        Text(f.name, style = PType.bodyStrong, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

fun kindIcon(k: ItemKind) = when (k) {
    ItemKind.VIDEO -> PocketIcons.Video
    ItemKind.PDF, ItemKind.DOCUMENT -> PocketIcons.Doc
    ItemKind.IMAGE -> PocketIcons.Image
    ItemKind.NOTE -> PocketIcons.Note
    ItemKind.AUDIO -> PocketIcons.Audio
    else -> PocketIcons.Link
}

@Composable
fun ItemRow(item: SavedItem, onClick: () -> Unit) {
    val tint = when (item.kindEnum) {
        ItemKind.VIDEO -> Pocket.Lime
        ItemKind.PDF, ItemKind.DOCUMENT -> Pocket.Lavender
        else -> Pocket.Chip
    }
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Pocket.Surface)
            .border(1.dp, Pocket.Line, RoundedCornerShape(22.dp)).clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(tint), contentAlignment = Alignment.Center) {
            val img = item.thumbnailUrl ?: item.localPath?.takeIf { item.kindEnum == ItemKind.IMAGE }?.let { File(it) }
            if (img != null) AsyncImage(img, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else Icon(kindIcon(item.kindEnum), null, tint = Pocket.Ink, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                listOfNotNull(item.sourceApp ?: item.sourceDomain, item.kind.lowercase()).joinToString(" · ").uppercase(),
                style = PType.caption, color = Pocket.Muted, maxLines = 1,
            )
            Text(item.title, style = PType.bodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(vertical = 2.dp))
            Text(statusLine(item), style = PType.caption, color = Pocket.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

fun statusLine(item: SavedItem): String = when (item.statusEnum) {
    ItemStatus.SAVED -> item.statusNote ?: "Saved · waiting to organize"
    ItemStatus.PROCESSING -> "${item.statusNote ?: "Organizing"}…"
    ItemStatus.READY -> item.summary?.take(90) ?: "Ready"
    ItemStatus.LIMITED -> item.statusNote ?: "Link saved"
    ItemStatus.FAILED -> "AI couldn't organize: ${item.statusNote ?: "error"}"
}
