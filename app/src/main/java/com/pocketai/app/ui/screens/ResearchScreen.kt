package com.pocketai.app.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.pocketai.app.ai.AiRole
import com.pocketai.app.assistant.ResearchWorker
import com.pocketai.app.data.db.ResearchProject
import com.pocketai.app.data.db.ResearchStatus
import com.pocketai.app.data.db.statusEnum
import com.pocketai.app.ui.LocalContainer
import com.pocketai.app.ui.NavBarSpace
import com.pocketai.app.ui.components.CircleButton
import com.pocketai.app.ui.components.StepRow
import com.pocketai.app.ui.components.StepState
import com.pocketai.app.ui.components.stripes
import com.pocketai.app.ui.theme.PType
import com.pocketai.app.ui.theme.Pocket
import com.pocketai.app.ui.theme.PocketIcons
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun ResearchScreen(nav: NavHostController) {
    val c = LocalContainer.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val projects by c.db.research().observeAll().collectAsState(initial = emptyList())
    var showNew by remember { mutableStateOf(false) }
    val active = projects.filter { it.statusEnum in setOf(ResearchStatus.PLANNING, ResearchStatus.RESEARCHING, ResearchStatus.WRITING) }
    val done = projects - active.toSet()

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = NavBarSpace + 16.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Research", style = PType.display, modifier = Modifier.weight(1f))
                Row(
                    Modifier.height(48.dp).clip(RoundedCornerShape(24.dp)).background(Pocket.Ink)
                        .clickable(role = Role.Button) { showNew = true }.padding(start = 14.dp, end = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(PocketIcons.Plus, null, tint = Pocket.Lime, modifier = Modifier.size(18.dp))
                    Text("New", style = PType.bodyStrong, color = Color.White, modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
        items(active, key = { it.id }) { p ->
            ActiveCard(p, onCancel = {
                scope.launch { c.db.research().upsert(p.copy(status = ResearchStatus.CANCELLED.name)); ResearchWorker.cancel(ctx, p.id) }
            })
        }
        item { Text("Reports", style = PType.section, modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp)) }
        if (done.isEmpty()) item {
            Text("Ask a big question and Pocket AI will plan, research and write a sourced report.", style = PType.body, color = Pocket.Muted, modifier = Modifier.padding(horizontal = 20.dp))
        }
        items(done, key = { it.id }) { p ->
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Pocket.Surface)
                    .border(1.dp, Pocket.Line, RoundedCornerShape(22.dp)).clickable { nav.navigate("report/${p.id}") }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(
                        when (p.statusEnum) { ResearchStatus.COMPLETED -> Pocket.Lime; ResearchStatus.FAILED -> Color(0xFFFBE9EA); else -> Pocket.Chip }
                    ),
                    contentAlignment = Alignment.Center,
                ) { Icon(PocketIcons.Doc, null, tint = Pocket.Ink, modifier = Modifier.size(20.dp)) }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(p.question, style = PType.bodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOf(
                            p.statusEnum.name.lowercase().replaceFirstChar { it.uppercase() },
                            if (p.webAccess) "web" else "no web",
                            DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(p.createdAt)),
                        ).joinToString(" · "),
                        style = PType.caption, color = Pocket.Muted,
                    )
                }
                Icon(PocketIcons.ArrowOut, null, tint = Pocket.Ink, modifier = Modifier.size(18.dp))
            }
        }
    }

    if (showNew) NewResearchDialog(onDismiss = { showNew = false }) { q, useVault ->
        scope.launch {
            val p = ResearchProject(question = q, useVault = useVault)
            c.db.research().upsert(p)
            ResearchWorker.start(ctx, p.id)
            showNew = false
        }
    }
}

@Composable
private fun ActiveCard(p: ResearchProject, onCancel: () -> Unit) {
    val plan = p.plan.lines().filter { it.isNotBlank() }
    Column(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp).fillMaxWidth().clip(RoundedCornerShape(30.dp))
            .background(Pocket.Lavender).stripes(Color.White.copy(alpha = 0.14f)).padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when (p.statusEnum) { ResearchStatus.PLANNING -> "Planning"; ResearchStatus.WRITING -> "Writing report"; else -> if (p.webAccess) "Searching the web" else "Researching" },
                style = PType.caption, color = Pocket.LavenderInk,
                modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White).padding(horizontal = 10.dp, vertical = 6.dp),
            )
            Text(p.model ?: "", style = PType.caption, color = Pocket.LavenderInk, modifier = Modifier.weight(1f).padding(start = 8.dp), maxLines = 1)
            CircleButton(PocketIcons.Close, "Cancel research", size = 40.dp, filled = Color.White.copy(alpha = 0.5f), tint = Pocket.LavenderInk, onClick = onCancel)
        }
        Text(p.question, style = PType.title, color = Pocket.LavenderInk, modifier = Modifier.padding(top = 14.dp, bottom = 12.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = 0.55f)).padding(horizontal = 14.dp, vertical = 4.dp)) {
            StepRow(
                if (plan.isEmpty()) "Plan the research" else "Plan: ${plan.size} questions",
                if (plan.isEmpty()) StepState.Working else StepState.Done, ink = Pocket.LavenderInk,
            )
            plan.forEachIndexed { i, q ->
                StepRow(q, when {
                    i < p.stepIndex -> StepState.Done
                    i == p.stepIndex && p.statusEnum == ResearchStatus.RESEARCHING -> StepState.Working
                    else -> StepState.Queued
                }, ink = Pocket.LavenderInk)
            }
            StepRow("Write report", if (p.statusEnum == ResearchStatus.WRITING) StepState.Working else StepState.Queued, ink = Pocket.LavenderInk)
        }
        if (!p.webAccess && p.model != null) Text(
            "This AI can't browse the web. Add a Claude key for live web research.",
            style = PType.caption, color = Pocket.LavenderInk, modifier = Modifier.padding(top = 10.dp),
        )
    }
}

@Composable
private fun NewResearchDialog(onDismiss: () -> Unit, onStart: (String, Boolean) -> Unit) {
    val c = LocalContainer.current
    var q by remember { mutableStateOf("") }
    var useVault by remember { mutableStateOf(true) }
    val provider = remember { c.aiSettings.resolve(AiRole.RESEARCH) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Pocket.Paper,
        title = { Text("New research", style = PType.section) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Field(q, { q = it }, "What should I research?", minHeight = 120)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Use my saved Vault items", style = PType.label, modifier = Modifier.weight(1f))
                    Switch(useVault, { useVault = it }, colors = SwitchDefaults.colors(checkedTrackColor = Pocket.Ink, checkedThumbColor = Pocket.Lime))
                }
                Text(
                    when {
                        provider == null -> "No AI connected yet — add one in Connections first."
                        provider.webSearch -> "Uses ${provider.title} with live web search."
                        else -> "Uses ${provider.title}. It can't browse the web, so the report will say so."
                    },
                    style = PType.caption, color = Pocket.Muted,
                )
            }
        },
        confirmButton = { TextButton({ if (q.isNotBlank() && provider != null) onStart(q.trim(), useVault) }) { Text("Let Pocket AI handle it") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun ReportScreen(nav: NavHostController, id: String) {
    val c = LocalContainer.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val p by remember(id) { c.db.research().observe(id) }.collectAsState(initial = null)
    val r = p ?: return
    val sources = r.sources.lines().filter { it.contains('\t') }.distinct()
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(PocketIcons.Back, "Back") { nav.popBackStack() }
            Spacer(Modifier.weight(1f))
            if (r.report != null) {
                CircleButton(PocketIcons.Vault, "Save report to Vault") {
                    scope.launch { c.vault.saveNote("Report: ${r.question.take(60)}", r.report) }
                }
                Spacer(Modifier.size(8.dp))
                CircleButton(PocketIcons.Share, "Share report") {
                    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, r.report), null))
                }
            }
            Spacer(Modifier.size(8.dp))
            CircleButton(PocketIcons.Trash, "Delete") { scope.launch { c.db.research().delete(r.id); nav.popBackStack() } }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text(r.question, style = PType.title)
            Text(
                listOfNotNull(r.model, if (r.webAccess) "with web search" else "without web access").joinToString(" · "),
                style = PType.caption, color = Pocket.Muted, modifier = Modifier.padding(top = 6.dp, bottom = 16.dp),
            )
            when {
                r.report != null -> SelectionContainer { MarkdownText(r.report) }
                r.error != null -> Text(r.error, style = PType.body, color = Pocket.Danger)
                else -> Text("Not finished.", style = PType.body, color = Pocket.Muted)
            }
            if (sources.isNotEmpty()) {
                Text("Web sources", style = PType.section, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
                sources.forEachIndexed { i, l ->
                    val title = l.substringBefore('\t'); val url = l.substringAfter('\t')
                    Text(
                        "[${i + 1}] $title", style = PType.label, color = Pocket.LavenderDeep,
                        modifier = Modifier.padding(vertical = 4.dp).clickable { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } },
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
