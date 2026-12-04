package com.pocketai.app.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.pocketai.app.ai.AiRole
import com.pocketai.app.ui.LocalContainer
import com.pocketai.app.ui.NavBarSpace
import com.pocketai.app.ui.components.CircleButton
import com.pocketai.app.ui.components.InputBar
import com.pocketai.app.ui.components.stripes
import com.pocketai.app.ui.goTab
import com.pocketai.app.ui.components.Tab
import com.pocketai.app.ui.theme.PType
import com.pocketai.app.ui.theme.Pocket
import com.pocketai.app.ui.theme.PocketIcons
import kotlinx.coroutines.launch
import java.time.LocalTime

@Composable
fun HomeScreen(nav: NavHostController) {
    val c = LocalContainer.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    val version by c.aiSettings.version.collectAsState()
    val chatProvider = remember(version) { c.aiSettings.resolve(AiRole.CHAT) }

    fun ask(q: String) {
        if (q.isBlank()) return
        scope.launch {
            val convo = c.chat.newConversation()
            text = ""
            nav.navigate("chat/${convo.id}?q=${Uri.encode(q)}")
        }
    }

    Column(Modifier.fillMaxSize().imePadding().padding(bottom = NavBarSpace)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(PocketIcons.Menu, "Chat history") { nav.navigate("history") }
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.height(48.dp).clip(RoundedCornerShape(24.dp)).background(Pocket.Surface)
                    .border(1.dp, Pocket.Line, RoundedCornerShape(24.dp))
                    .clickable(role = Role.Button, onClickLabel = "Choose AI") { nav.goTab(Tab.Connections) }
                    .padding(start = 18.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Pocket AI", style = PType.bodyStrong)
                Spacer(Modifier.size(10.dp))
                Row(
                    Modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).background(if (chatProvider == null) Pocket.Lime else Pocket.Ink)
                        .padding(start = 12.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        chatProvider?.title?.substringAfter("· ")?.substringBefore(" ")?.take(12) ?: "Connect AI",
                        style = PType.caption, color = if (chatProvider == null) Pocket.Ink else Color.White,
                    )
                    Icon(PocketIcons.ChevronDown, null, tint = if (chatProvider == null) Pocket.Ink else Color.White, modifier = Modifier.size(14.dp))
                }
            }
            Spacer(Modifier.weight(1f))
            CircleButton(PocketIcons.Research, "Start research") { nav.goTab(Tab.Research) }
        }

        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.Bottom) {
            val hour = LocalTime.now().hour
            Text(
                when (hour) { in 5..11 -> "Good morning"; in 12..16 -> "Good afternoon"; else -> "Good evening" },
                style = PType.label, color = Pocket.Muted, modifier = Modifier.padding(horizontal = 4.dp),
            )
            Text("Save anything.", style = PType.display.copy(fontSize = PType.display.fontSize * 1.07f), modifier = Modifier.padding(start = 4.dp, top = 6.dp))
            Text("Ask anything.", style = PType.display.copy(fontSize = PType.display.fontSize * 1.07f), color = Pocket.Faint, modifier = Modifier.padding(start = 4.dp, bottom = 20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ShortcutCard("Summarize this\nweek’s saves", PocketIcons.Sparkle, Pocket.Lime, Pocket.Ink, Modifier.weight(1f), striped = true) {
                    ask("Summarize everything I saved this week. Group it by topic.")
                }
                ShortcutCard("Start deep\nresearch", PocketIcons.Research, Pocket.Lavender, Pocket.LavenderInk, Modifier.weight(1f), striped = true) {
                    nav.goTab(Tab.Research)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ShortcutCard("Plan my day", PocketIcons.Clock, Pocket.Surface, Pocket.Ink, Modifier.weight(1f), outlined = true) { nav.goTab(Tab.Schedule) }
                ShortcutCard("Find in my Vault", PocketIcons.Vault, Pocket.Ink, Color.White, Modifier.weight(1f), iconTint = Pocket.Lime) { nav.goTab(Tab.Vault) }
            }
        }

        InputBar(
            value = text, onValueChange = { text = it },
            placeholder = "Ask, save a link, or plan…",
            onPlus = { showAdd = true },
            onSend = {
                val q = text.trim()
                val url = com.pocketai.app.capture.LinkExtractor.firstUrl(q)
                if (url != null && q == url) {
                    scope.launch { c.vault.saveText(q, "Pocket AI"); text = "" }
                    nav.goTab(Tab.Vault)
                } else ask(q)
            },
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
        )
    }
    if (showAdd) AddSheet(onDismiss = { showAdd = false }, onSaved = { nav.goTab(Tab.Vault) })
}

@Composable
private fun ShortcutCard(
    title: String, icon: ImageVector, bg: Color, ink: Color, modifier: Modifier,
    striped: Boolean = false, outlined: Boolean = false, iconTint: Color = Pocket.Ink, onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier.height(112.dp).clip(shape).background(bg)
            .let { if (striped) it.stripes() else it }
            .let { if (outlined) it.border(1.dp, Pocket.Line, shape) else it }
            .clickable(role = Role.Button, onClick = onClick).padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(if (bg == Pocket.Ink) Pocket.InkRaised else if (outlined) Pocket.Soft else Color.White), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        Text(title, style = PType.bodyStrong, color = ink)
    }
}

/** "+" sheet: every way to save something. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSheet(onDismiss: () -> Unit, onSaved: () -> Unit) {
    val c = LocalContainer.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf("grid") }
    var input by remember { mutableStateOf("") }
    var noteTitle by remember { mutableStateOf("") }

    fun saved() { Toast.makeText(ctx, "Saved — AI is organizing it", Toast.LENGTH_SHORT).show(); onDismiss(); onSaved() }

    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) scope.launch { uris.forEach { c.vault.saveFile(it, null, "Pocket AI") }; saved() }
    }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        if (uris.isNotEmpty()) scope.launch { uris.forEach { c.vault.saveFile(it, null, "Pocket AI") }; saved() }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Pocket.Paper) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 28.dp)) {
            Text("Save to Pocket", style = PType.title, modifier = Modifier.padding(start = 4.dp, bottom = 14.dp))
            when (mode) {
                "grid" -> {
                    val opts = listOf(
                        Triple("Link", PocketIcons.Link) { mode = "link" },
                        Triple("Photo", PocketIcons.Image) {
                            pickPhoto.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                        Triple("File / PDF", PocketIcons.Doc) { pickFile.launch(arrayOf("*/*")) },
                        Triple("Note", PocketIcons.Note) { mode = "note" },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        opts.forEach { (label, icon, action) ->
                            Column(
                                Modifier.weight(1f).height(92.dp).clip(RoundedCornerShape(20.dp)).background(Pocket.Soft)
                                    .clickable(role = Role.Button, onClick = action),
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                            ) {
                                Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                                    Icon(icon, null, tint = Pocket.Ink, modifier = Modifier.size(18.dp))
                                }
                                Text(label, style = PType.caption, modifier = Modifier.padding(top = 8.dp))
                            }
                        }
                    }
                    Text(
                        "Tip: in any app — Facebook, YouTube, Chrome, X — tap Share and choose Pocket AI.",
                        style = PType.caption, color = Pocket.Muted, modifier = Modifier.padding(top = 16.dp, start = 4.dp),
                    )
                }
                "link" -> {
                    Field(input, { input = it }, "Paste a link")
                    PrimaryButton("Save link", enabled = input.isNotBlank()) { scope.launch { c.vault.saveText(input.trim(), "Pocket AI"); saved() } }
                }
                "note" -> {
                    Field(noteTitle, { noteTitle = it }, "Title (optional)")
                    Spacer(Modifier.height(8.dp))
                    Field(input, { input = it }, "Write your note…", minHeight = 140)
                    PrimaryButton("Save note", enabled = input.isNotBlank()) { scope.launch { c.vault.saveNote(noteTitle, input); saved() } }
                }
            }
        }
    }
}

@Composable
fun Field(value: String, onChange: (String) -> Unit, placeholder: String, minHeight: Int = 52, singleLine: Boolean = false) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier.fillMaxWidth().height(androidx.compose.ui.unit.Dp(minHeight.toFloat())).clip(shape).background(Pocket.Surface)
            .border(1.dp, Pocket.Line, shape).padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        if (value.isEmpty()) Text(placeholder, style = PType.body, color = Pocket.Faint)
        BasicTextField(value, onChange, textStyle = PType.body.copy(color = Pocket.Ink), cursorBrush = SolidColor(Pocket.Ink),
            singleLine = singleLine, modifier = Modifier.fillMaxSize())
    }
}

@Composable
fun PrimaryButton(label: String, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = Pocket.Ink, onClick: () -> Unit) {
    Box(
        modifier.padding(top = 14.dp).fillMaxWidth().height(56.dp).clip(RoundedCornerShape(28.dp))
            .background(if (enabled) color else Pocket.Chip)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = PType.bodyStrong, color = if (color == Pocket.Ink && enabled) Color.White else Pocket.Ink) }
}

@Composable
fun HistoryScreen(nav: NavHostController) {
    val c = LocalContainer.current
    val convos by c.chat.observeConversations().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(PocketIcons.Back, "Back") { nav.popBackStack() }
            Text("Chats", style = PType.title, modifier = Modifier.padding(start = 12.dp).weight(1f))
            CircleButton(PocketIcons.Plus, "New chat", filled = Pocket.Ink, tint = Color.White) {
                scope.launch { val n = c.chat.newConversation(); nav.navigate("chat/${n.id}") }
            }
        }
        if (convos.isEmpty()) Text("No chats yet.", style = PType.body, color = Pocket.Muted, modifier = Modifier.padding(20.dp))
        LazyColumn(Modifier.padding(horizontal = 16.dp)) {
            items(convos, key = { it.id }) { cv ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(20.dp)).background(Pocket.Surface)
                        .clickable { nav.navigate("chat/${cv.id}") }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(cv.title, style = PType.bodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Icon(PocketIcons.Trash, "Delete chat", tint = Pocket.Muted, modifier = Modifier.size(20.dp).clickable { scope.launch { c.chat.deleteConversation(cv.id) } })
                }
            }
        }
    }
}
