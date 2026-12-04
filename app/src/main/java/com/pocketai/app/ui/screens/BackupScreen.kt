package com.pocketai.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.pocketai.app.ui.LocalContainer
import com.pocketai.app.ui.components.CircleButton
import com.pocketai.app.ui.components.stripes
import com.pocketai.app.ui.theme.PType
import com.pocketai.app.ui.theme.Pocket
import com.pocketai.app.ui.theme.PocketIcons

/**
 * Google Drive backup arrives in the next build (it needs a Google Cloud OAuth client
 * registered to the app's signing key). This screen states that plainly and shows what
 * will be backed up, instead of pretending a backup exists.
 */
@Composable
fun BackupScreen(nav: NavHostController) {
    val c = LocalContainer.current
    val count by c.db.items().observeCount().collectAsState(initial = 0)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(PocketIcons.Back, "Back") { nav.popBackStack() }
            Text("Backup & Restore", style = PType.title, modifier = Modifier.padding(start = 12.dp))
        }
        Column(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Pocket.Lime).stripes().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("NOT CONNECTED", style = PType.overline)
            Text("No backup yet", style = PType.title)
            Text("Everything is stored on this phone for now ($count saved items). Google Drive backup is the next build.", style = PType.body)
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("What will be backed up", style = PType.section)
            listOf(
                "Saved links, articles, notes, highlights",
                "Your files — PDFs, images, documents",
                "Folders, tags and AI summaries",
                "Chats, tasks and research reports",
                "Settings (never your API keys)",
            ).forEach { Text("•  $it", style = PType.body) }
            Text(
                "Backups will go to Pocket AI's private app folder in your Drive, with an option to also copy files to a visible “Pocket AI” folder. Daily/weekly schedules, Wi-Fi-only, incremental uploads and restore on a new phone are part of that build.",
                style = PType.caption, color = Pocket.Muted, modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}
