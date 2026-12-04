package com.pocketai.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.pocketai.app.ai.AiRole
import com.pocketai.app.ai.ProviderId
import com.pocketai.app.ai.Tier
import com.pocketai.app.data.OrganizeMode
import com.pocketai.app.ui.LocalContainer
import com.pocketai.app.ui.NavBarSpace
import com.pocketai.app.ui.theme.PType
import com.pocketai.app.ui.theme.Pocket
import com.pocketai.app.ui.theme.PocketIcons
import kotlinx.coroutines.launch

@Composable
fun ConnectionsScreen(nav: NavHostController) {
    val c = LocalContainer.current
    val version by c.aiSettings.version.collectAsState()
    var open by remember { mutableStateOf<ProviderId?>(null) }
    var pickRole by remember { mutableStateOf<AiRole?>(null) }
    var organizeOpen by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = NavBarSpace + 16.dp)) {
        item {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)) {
                Text("Connections", style = PType.display)
                Text("Your AI and storage. Keys stay encrypted on this phone.", style = PType.caption, color = Pocket.Muted, modifier = Modifier.padding(top = 4.dp))
            }
        }
        item {
            Row(
                Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp).fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Pocket.Ink)
                    .clickable { nav.navigate("backup") }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(Pocket.InkRaised), contentAlignment = Alignment.Center) {
                    Icon(PocketIcons.Cloud, null, tint = Pocket.Lime, modifier = Modifier.size(22.dp))
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text("Google Drive backup", style = PType.bodyStrong, color = Color.White)
                    Text("Not connected yet", style = PType.caption, color = Color(0xFFB5B5AF))
                }
                Box(Modifier.size(40.dp).clip(CircleShape).background(Pocket.Lime), contentAlignment = Alignment.Center) {
                    Icon(PocketIcons.Forward, null, tint = Pocket.Ink, modifier = Modifier.size(18.dp))
                }
            }
        }
        Tier.entries.forEach { tier ->
            item(key = "tier-$tier-$version") {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp)) {
                    Row(Modifier.padding(start = 4.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${tier.ordinal + 1}", style = PType.caption, color = Pocket.Ink,
                            modifier = Modifier.clip(CircleShape).background(when (tier) { Tier.FREE -> Pocket.Lime; Tier.SUBSCRIPTION -> Pocket.Lavender; Tier.API_KEY -> Pocket.Chip }).padding(horizontal = 9.dp, vertical = 4.dp))
                        Column(Modifier.padding(start = 10.dp)) {
                            Text(tier.title, style = PType.section)
                            Text(tier.blurb, style = PType.caption, color = Pocket.Muted)
                        }
                    }
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Pocket.Surface).border(1.dp, Pocket.Line, RoundedCornerShape(26.dp)).padding(horizontal = 14.dp, vertical = 4.dp)) {
                        val list = ProviderId.entries.filter { it.tier == tier }
                        list.forEachIndexed { i, p ->
                            ProviderRow(p, c.aiSettings.isConnected(p), last = i == list.lastIndex) { open = p }
                        }
                    }
                }
            }
        }
        item(key = "roles-$version") {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp)) {
                Text("Which AI does what", style = PType.section, modifier = Modifier.padding(start = 4.dp, bottom = 10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiRole.entries.forEachIndexed { i, role ->
                        val chosen = c.aiSettings.roleProvider(role)
                        val effective = c.aiSettings.resolve(role)
                        val (bg, ink) = when (i) { 0 -> Pocket.Lime to Pocket.Ink; 1 -> Pocket.Surface to Pocket.Ink; else -> Pocket.Lavender to Pocket.LavenderInk }
                        Column(
                            Modifier.weight(1f).height(84.dp).clip(RoundedCornerShape(22.dp)).background(bg)
                                .let { if (bg == Pocket.Surface) it.border(1.dp, Pocket.Line, RoundedCornerShape(22.dp)) else it }
                                .clickable(role = Role.Button) { pickRole = role }.padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(role.title, style = PType.caption, color = ink)
                            Text(
                                (effective?.title?.substringAfter("· ") ?: "None") + if (chosen == null && effective != null) " · auto" else "",
                                style = PType.bodyStrong, color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        item {
            Row(
                Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Pocket.Surface)
                    .border(1.dp, Pocket.Line, RoundedCornerShape(22.dp)).clickable { organizeOpen = true }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("How AI organizes your saves", style = PType.bodyStrong)
                    Text("${c.organizeSettings.mode.name.lowercase().replaceFirstChar { it.uppercase() }} · your own rules", style = PType.caption, color = Pocket.Muted)
                }
                Icon(PocketIcons.Forward, null, tint = Pocket.Ink, modifier = Modifier.size(18.dp))
            }
        }
    }

    open?.let { p -> ProviderSheet(p) { open = null } }
    pickRole?.let { role -> RolePicker(role) { pickRole = null } }
    if (organizeOpen) OrganizeDialog { organizeOpen = false }
}

@Composable
private fun ProviderRow(p: ProviderId, connected: Boolean, last: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(64.dp).clickable(enabled = p.available, onClick = onClick)
            .let { if (!last) it else it },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val (bg, ink) = when (p.tier) {
            Tier.FREE -> Pocket.Lime to Pocket.Ink
            Tier.SUBSCRIPTION -> Pocket.Lavender to Pocket.LavenderInk
            Tier.API_KEY -> if (p == ProviderId.ANTHROPIC) Pocket.Ink to Pocket.Lime else Pocket.Chip to Pocket.Ink
        }
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(bg), contentAlignment = Alignment.Center) {
            Text(p.mono, style = PType.bodyStrong, color = ink)
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(p.title, style = PType.bodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                when {
                    !p.available -> "Needs approval from the AI company — coming later"
                    connected -> "Connected" + if (p.webSearch) " · can search the web" else ""
                    p.signIn -> "One-tap sign in"
                    else -> "Add key"
                },
                style = PType.caption, color = Pocket.Muted, maxLines = 1,
            )
        }
        Text(
            if (connected) "Connected" else if (p.available) (if (p.signIn) "Sign in" else "Add") else "Soon",
            style = PType.caption,
            color = if (connected) Pocket.LimeDeep else if (p.available) Color.White else Pocket.Muted,
            modifier = Modifier.clip(RoundedCornerShape(18.dp))
                .background(if (connected) Pocket.LimeSoft else if (p.available) Pocket.Ink else Pocket.Soft)
                .padding(horizontal = 12.dp, vertical = 9.dp),
        )
    }
    if (!last) Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFEFEFEA)))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProviderSheet(p: ProviderId, onDismiss: () -> Unit) {
    val c = LocalContainer.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val s = c.aiSettings
    var key by remember { mutableStateOf("") }
    var model by remember { mutableStateOf(s.model(p)) }
    var base by remember { mutableStateOf(s.customBaseUrl()) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val connected = s.isConnected(p)
    var freeModels by remember { mutableStateOf(s.freeModels()) }

    fun test() {
        busy = true; status = "Testing…"
        scope.launch {
            status = c.ai.test(p).fold({ m -> "Works · $m" }, { e -> e.message ?: "Failed" })
            busy = false
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Pocket.Paper) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 28.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(p.title, style = PType.title)
            Text(
                when (p) {
                    ProviderId.OPENROUTER_FREE -> "Sign in to OpenRouter (free account) and approve Pocket AI. You get open models at no cost, with a daily request limit set by OpenRouter."
                    ProviderId.GEMINI_FREE -> "Create a free key in Google AI Studio (no card needed) and paste it here. Free-tier limits are low, and Google may use free-tier content to improve its products."
                    ProviderId.ANTHROPIC -> "Claude works only with an API key — Claude subscriptions can't be used inside other apps. Claude can also search the web for research."
                    ProviderId.CUSTOM -> "Any service that speaks the OpenAI chat API (Groq, Together, a local server…)."
                    else -> "Paste your API key. You pay the provider directly for what you use."
                },
                style = PType.body, color = Pocket.Muted,
            )
            if (p == ProviderId.OPENROUTER_FREE) {
                PrimaryButton(if (connected) "Sign in again" else "Sign in with OpenRouter", color = Pocket.Lime) {
                    CustomTabsIntent.Builder().build().launchUrl(ctx, c.openRouter.beginSignIn())
                    onDismiss()
                }
                if (connected) {
                    Text("Free models in use (tried in order):", style = PType.label, modifier = Modifier.padding(top = 8.dp))
                    Text(freeModels.joinToString("\n").ifBlank { "None selected" }, style = PType.caption, color = Pocket.Muted)
                    Text("Refresh free model list", style = PType.label, color = Pocket.LavenderDeep, modifier = Modifier.clickable {
                        scope.launch {
                            status = runCatching { c.openRouter.connectWithKey(s.key(p)!!); freeModels = s.freeModels(); "Updated" }.getOrElse { it.message }
                        }
                    }.padding(vertical = 6.dp))
                }
                Text("Or paste an OpenRouter key", style = PType.caption, color = Pocket.Muted, modifier = Modifier.padding(top = 6.dp))
            }
            if (p == ProviderId.CUSTOM) Field(base, { base = it }, "Base URL, e.g. https://api.groq.com/openai/v1", singleLine = true)
            Field(key, { key = it }, if (connected) "Key saved — paste a new one to replace" else "Paste key", singleLine = true)
            if (p != ProviderId.OPENROUTER_FREE) Field(model, { model = it }, "Model name", singleLine = true)
            p.keyHelpUrl?.let { url ->
                Text("Get a key ↗", style = PType.label, color = Pocket.LavenderDeep,
                    modifier = Modifier.clickable { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }.padding(vertical = 4.dp))
            }
            status?.let { Text(it, style = PType.caption, color = if (it.startsWith("Works") || it == "Updated") Pocket.LimeDeep else Pocket.Muted) }
            PrimaryButton(if (busy) "Please wait…" else "Save & test", enabled = !busy) {
                scope.launch {
                    if (p == ProviderId.CUSTOM) s.setCustomBaseUrl(base)
                    if (p != ProviderId.OPENROUTER_FREE) s.setModel(p, model)
                    if (key.isNotBlank()) {
                        if (p == ProviderId.OPENROUTER_FREE) { c.openRouter.connectWithKey(key.trim()); freeModels = s.freeModels() }
                        else s.saveKey(p, key.trim())
                        key = ""
                    }
                    if (s.isConnected(p)) { test() } else { status = "Add a key first." }
                }
            }
            if (connected) Text("Disconnect", style = PType.label, color = Pocket.Danger,
                modifier = Modifier.clickable { s.disconnect(p); onDismiss() }.padding(vertical = 8.dp))
        }
    }
}

@Composable
private fun RolePicker(role: AiRole, onDone: () -> Unit) {
    val c = LocalContainer.current
    val options = listOf<ProviderId?>(null) + c.aiSettings.connected()
    AlertDialog(
        onDismissRequest = onDone, containerColor = Pocket.Paper,
        title = { Text("${role.title} uses…", style = PType.section) },
        text = {
            Column {
                options.forEach { p ->
                    Text(
                        p?.title ?: "Automatic (recommended)",
                        style = PType.bodyStrong,
                        color = if (c.aiSettings.roleProvider(role) == p) Pocket.LavenderDeep else Pocket.Ink,
                        modifier = Modifier.fillMaxWidth().clickable { c.aiSettings.setRoleProvider(role, p); onDone() }.padding(vertical = 12.dp),
                    )
                }
                if (options.size == 1) Text("Connect an AI above first.", style = PType.caption, color = Pocket.Muted)
            }
        },
        confirmButton = { TextButton(onDone) { Text("Close") } },
    )
}

@Composable
private fun OrganizeDialog(onDone: () -> Unit) {
    val c = LocalContainer.current
    val o = c.organizeSettings
    var mode by remember { mutableStateOf(o.mode) }
    var rules by remember { mutableStateOf(o.rules) }
    AlertDialog(
        onDismissRequest = onDone, containerColor = Pocket.Paper,
        title = { Text("Organizing", style = PType.section) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OrganizeMode.entries.forEach { m ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (m == mode) Pocket.Lime else Pocket.Surface)
                            .clickable(role = Role.RadioButton) { mode = m }.padding(12.dp),
                    ) {
                        Column {
                            Text(m.name.lowercase().replaceFirstChar { it.uppercase() }, style = PType.bodyStrong)
                            Text(
                                when (m) {
                                    OrganizeMode.AUTOMATIC -> "AI titles, tags and files everything."
                                    OrganizeMode.HYBRID -> "AI organizes, but never overwrites your own edits."
                                    OrganizeMode.MANUAL -> "AI only summarizes. You choose folders."
                                }, style = PType.caption, color = Pocket.Muted,
                            )
                        }
                    }
                }
                Text("Your rules for the AI", style = PType.label)
                Field(rules, { rules = it }, "e.g. Put anything about DropX in a DropX folder. Write summaries in Bangla.", minHeight = 120)
            }
        },
        confirmButton = { TextButton({ o.mode = mode; o.rules = rules; onDone() }) { Text("Save") } },
        dismissButton = { TextButton(onDone) { Text("Cancel") } },
    )
}
