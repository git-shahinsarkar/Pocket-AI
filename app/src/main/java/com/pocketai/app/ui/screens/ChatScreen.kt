package com.pocketai.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.pocketai.app.data.db.Message
import com.pocketai.app.data.db.ResearchProject
import com.pocketai.app.data.db.SavedItem
import com.pocketai.app.assistant.ResearchWorker
import com.pocketai.app.ui.LocalContainer
import com.pocketai.app.ui.components.CircleButton
import com.pocketai.app.ui.components.InputBar
import com.pocketai.app.ui.components.Tab
import com.pocketai.app.ui.goTab
import com.pocketai.app.ui.theme.PType
import com.pocketai.app.ui.theme.Pocket
import com.pocketai.app.ui.theme.PocketIcons
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val remindWords = Regex("(?i)remind|reminder|মনে করিয়ে|রিমাইন্ড|টাস্ক|task|schedule|শিডিউল")

@Composable
fun ChatScreen(nav: NavHostController, conversationId: String, initialQuestion: String?) {
    val c = LocalContainer.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val messages by c.chat.observeMessages(conversationId).collectAsState(initial = emptyList())
    var text by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var sentInitial by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()

    fun send(q: String) {
        if (q.isBlank() || busy) return
        busy = true
        scope.launch {
            try {
                if (remindWords.containsMatchIn(q)) {
                    // Natural-language task: create it, then confirm in the chat.
                    c.chat.send(conversationId, q)
                    runCatching { c.taskParser.parse(q) }.onSuccess { t ->
                        c.tasks.save(t)
                        val whenText = t.startAt?.let { DateTimeFormatter.ofPattern("EEE d MMM, h:mm a").format(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())) } ?: "no date"
                        Toast.makeText(ctx, "Task added: ${t.title} · $whenText", Toast.LENGTH_LONG).show()
                    }
                } else c.chat.send(conversationId, q)
            } finally { busy = false }
        }
    }

    LaunchedEffect(initialQuestion) {
        if (!initialQuestion.isNullOrBlank() && !sentInitial) { sentInitial = true; send(initialQuestion) }
    }
    LaunchedEffect(messages.size, busy) { if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1 + if (busy) 1 else 0) }

    Column(Modifier.fillMaxSize().imePadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(PocketIcons.Back, "Back") { nav.popBackStack() }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(messages.firstOrNull { it.role == "user" }?.content?.take(40) ?: "New chat", style = PType.section, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(messages.lastOrNull { it.model != null }?.model ?: "Uses your Vault when it helps", style = PType.caption, color = Pocket.Muted, maxLines = 1)
            }
            CircleButton(PocketIcons.Menu, "All chats") { nav.navigate("history") }
        }
        LazyColumn(Modifier.weight(1f), state = listState, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            items(messages, key = { it.id }) { m -> MessageBubble(m, nav, onResearch = { q ->
                scope.launch {
                    val p = ResearchProject(question = q)
                    c.db.research().upsert(p); ResearchWorker.start(ctx, p.id); nav.goTab(Tab.Research)
                }
            }, onSaveNote = { body ->
                scope.launch { c.vault.saveNote("", body); Toast.makeText(ctx, "Saved to Vault", Toast.LENGTH_SHORT).show() }
            }) }
            if (busy) item { Text("Thinking…", style = PType.label, color = Pocket.Muted) }
        }
        InputBar(
            value = text, onValueChange = { text = it }, placeholder = "Ask a follow-up…",
            onPlus = { nav.goTab(Tab.Vault) },
            onSend = { val q = text.trim(); text = ""; send(q) },
            busy = busy,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
private fun MessageBubble(m: Message, nav: NavHostController, onResearch: (String) -> Unit, onSaveNote: (String) -> Unit) {
    val c = LocalContainer.current
    when (m.role) {
        "user" -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Text(
                m.content, style = PType.body, color = Color.White,
                modifier = Modifier.widthIn(max = 300.dp)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 24.dp, bottomEnd = 6.dp))
                    .background(Pocket.Ink).padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
        "error" -> Text(
            m.content, style = PType.label, color = Pocket.Danger,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFFFBE9EA)).padding(14.dp),
        )
        else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val ids = m.sourceIds.split(',').filter { it.isNotBlank() }
            if (ids.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(Pocket.Lime), contentAlignment = Alignment.Center) {
                    Icon(PocketIcons.Sparkle, null, tint = Pocket.Ink, modifier = Modifier.size(14.dp))
                }
                Text("Used ${ids.size} item${if (ids.size > 1) "s" else ""} from your Vault", style = PType.caption, color = Pocket.Muted, modifier = Modifier.padding(start = 8.dp))
            }
            SelectionContainer { MarkdownText(m.content) }
            if (ids.isNotEmpty()) {
                val sources by produceState(initialValue = emptyList<SavedItem>(), ids) { value = ids.mapNotNull { c.vault.get(it) } }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sources, key = { it.id }) { s ->
                        Column(
                            Modifier.widthIn(max = 180.dp).clip(RoundedCornerShape(18.dp)).background(Pocket.Surface)
                                .border(1.dp, Pocket.Line, RoundedCornerShape(18.dp)).clickable { nav.navigate("item/${s.id}") }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text("${ids.indexOf(s.id) + 1} · ${s.kind.lowercase().replaceFirstChar { it.uppercase() }}", style = PType.caption, color = Pocket.LavenderDeep)
                            Text(s.title, style = PType.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionChip("Save as note", PocketIcons.Vault) { onSaveNote(m.content) }
                ActionChip("Deep research this", PocketIcons.Research, Pocket.Lavender) { onResearch(m.content.take(300)) }
            }
        }
    }
}

@Composable
fun ActionChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, bg: Color = Pocket.Surface, onClick: () -> Unit) {
    Row(
        Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(bg)
            .let { if (bg == Pocket.Surface) it.border(1.dp, Pocket.Line, RoundedCornerShape(20.dp)) else it }
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (bg == Pocket.Lavender) Pocket.LavenderInk else Pocket.Ink, modifier = Modifier.size(16.dp))
        Text(label, style = PType.label, color = if (bg == Pocket.Lavender) Pocket.LavenderInk else Pocket.Ink, modifier = Modifier.padding(start = 6.dp))
    }
}
