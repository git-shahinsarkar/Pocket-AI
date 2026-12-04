package com.pocketai.app.capture

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketai.app.PocketApp
import com.pocketai.app.data.db.ItemStatus
import com.pocketai.app.data.db.SavedItem
import com.pocketai.app.data.db.statusEnum
import com.pocketai.app.ui.components.Card
import com.pocketai.app.ui.components.StepRow
import com.pocketai.app.ui.components.StepState
import com.pocketai.app.ui.theme.PType
import com.pocketai.app.ui.theme.Pocket
import com.pocketai.app.ui.theme.PocketIcons
import com.pocketai.app.ui.theme.PocketTheme
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

/**
 * The Share-sheet entry point. Saves instantly, then shows real processing progress.
 * The person can close it at any time; processing continues in the background.
 */
class ShareReceiverActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = (application as PocketApp).container.vault
        val source = referrer?.host ?: callingPackage
        val sourceLabel = source?.let { prettySource(it) }

        setContent {
            PocketTheme {
                var savedIds by remember { mutableStateOf<List<String>>(emptyList()) }
                var error by remember { mutableStateOf<String?>(null) }
                val scope = rememberCoroutineScope()

                LaunchedEffect(Unit) {
                    try { savedIds = save(intent, sourceLabel).map { it.id } }
                    catch (e: Exception) { error = e.message ?: "Couldn't save this." }
                }
                val first = savedIds.firstOrNull()
                val itemFlow = remember(first) { if (first != null) repo.observeItem(first) else flowOf(null) }
                val item by itemFlow.collectAsState(initial = null)

                Box(Modifier.fillMaxSize().clickable(onClick = { finish() }), contentAlignment = Alignment.BottomCenter) {
                    Column(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp))
                            .background(Pocket.Paper)
                            .pointerInput(Unit) { detectTapGestures { } }
                            .navigationBarsPadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(Modifier.align(Alignment.CenterHorizontally).size(40.dp, 5.dp).clip(CircleShape).background(Color(0xFFD2D2CC)))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(44.dp).clip(CircleShape).background(if (error == null) Pocket.Lime else Pocket.Danger), contentAlignment = Alignment.Center) {
                                Icon(if (error == null) PocketIcons.Check else PocketIcons.Close, null, tint = if (error == null) Pocket.Ink else Color.White, modifier = Modifier.size(20.dp))
                            }
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(if (error != null) "Couldn't save" else if (savedIds.size > 1) "Saved ${savedIds.size} items" else "Saved to Pocket", style = PType.title)
                                Text(error ?: (sourceLabel?.let { "Shared from $it" } ?: "Saved to your Vault"), style = PType.caption, color = Pocket.Muted)
                            }
                            if (first != null) {
                                Text("Undo", style = PType.label, modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(Pocket.Surface)
                                    .clickable { scope.launch { savedIds.forEach { id -> repo.get(id)?.let { repo.delete(it) } }; finish() } }
                                    .padding(horizontal = 14.dp, vertical = 10.dp))
                            }
                        }
                        item?.let { ItemPreview(it) }
                        item?.let { Progress(it) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(28.dp)).background(Pocket.Ink).clickable { finish() },
                                contentAlignment = Alignment.Center,
                            ) { Text("Done", style = PType.bodyStrong, color = Color.White) }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
        }
    }

    private suspend fun save(intent: Intent, source: String?): List<SavedItem> {
        val repo = (application as PocketApp).container.vault
        val out = mutableListOf<SavedItem>()
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val stream = intent.streamUri()
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
                if (stream != null) out += repo.saveFile(stream, intent.type, source)
                else if (!text.isNullOrBlank()) out += repo.saveText(text, source, subject)
            }
            Intent.ACTION_SEND_MULTIPLE -> intent.streamUris().forEach { out += repo.saveFile(it, intent.type, source) }
        }
        if (out.isEmpty()) throw IllegalStateException("This app didn't share anything Pocket AI can save.")
        return out
    }

    @Suppress("DEPRECATION")
    private fun Intent.streamUri(): Uri? =
        if (Build.VERSION.SDK_INT >= 33) getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java) else getParcelableExtra(Intent.EXTRA_STREAM)

    @Suppress("DEPRECATION")
    private fun Intent.streamUris(): List<Uri> =
        (if (Build.VERSION.SDK_INT >= 33) getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java) else getParcelableArrayListExtra(Intent.EXTRA_STREAM)) ?: emptyList()

    private fun prettySource(pkg: String): String = when {
        pkg.contains("youtube") -> "YouTube"
        pkg.contains("facebook") || pkg.contains("katana") -> "Facebook"
        pkg.contains("instagram") -> "Instagram"
        pkg.contains("twitter") || pkg.endsWith(".x") -> "X"
        pkg.contains("chrome") -> "Chrome"
        pkg.contains("whatsapp") -> "WhatsApp"
        else -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
    }
}

@androidx.compose.runtime.Composable
private fun ItemPreview(item: SavedItem) {
    Card {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(Pocket.Ink), contentAlignment = Alignment.Center) {
                Icon(PocketIcons.Vault, null, tint = Pocket.Lime, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.padding(start = 12.dp)) {
                Text(item.title, style = PType.bodyStrong, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(item.sourceDomain ?: item.mimeType ?: "", style = PType.caption, color = Pocket.Muted, maxLines = 1)
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun Progress(item: SavedItem) {
    val s = item.statusEnum
    val readDone = s != ItemStatus.SAVED && !(s == ItemStatus.PROCESSING && item.statusNote == "Reading content")
    val organizing = s == ItemStatus.PROCESSING && item.statusNote == "Organizing with AI"
    Card {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text("AI IS ORGANIZING · YOU CAN CLOSE THIS", style = PType.overline, color = Pocket.Muted)
            StepRow("Read content", if (readDone) StepState.Done else if (s == ItemStatus.PROCESSING) StepState.Working else StepState.Queued)
            StepRow(
                "Title, summary, tags & folder",
                when (s) {
                    ItemStatus.READY, ItemStatus.LIMITED -> StepState.Done
                    ItemStatus.FAILED -> StepState.Failed
                    else -> if (organizing) StepState.Working else StepState.Queued
                },
            )
            if ((s == ItemStatus.LIMITED || s == ItemStatus.FAILED) && item.statusNote != null) {
                Text(item.statusNote, style = PType.caption, color = Pocket.Muted, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}
