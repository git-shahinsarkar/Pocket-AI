package com.pocketai.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pocketai.app.ui.theme.PType
import com.pocketai.app.ui.theme.Pocket
import com.pocketai.app.ui.theme.PocketIcons

/** Round outlined icon button — the 48dp circle used across the design. */
@Composable
fun CircleButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    filled: Color? = null,
    tint: Color = Pocket.Ink,
    onClick: () -> Unit,
) {
    val base = modifier
        .size(size)
        .clip(CircleShape)
        .let { if (filled != null) it.background(filled) else it.background(Pocket.Surface).border(1.dp, Pocket.Line, CircleShape) }
        .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
        .semantics { contentDescription = label }
    Box(base, contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

/** Pill chip; selected = solid ink. */
@Composable
fun Pill(text: String, selected: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .let { if (selected) it.background(Pocket.Ink) else it.background(Pocket.Surface).border(1.dp, Pocket.Line, RoundedCornerShape(20.dp)) }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = PType.label, color = if (selected) Color.White else Pocket.Ink, maxLines = 1)
    }
}

/** Diagonal hairline stripes from the reference designs. */
fun Modifier.stripes(color: Color = Color.White.copy(alpha = 0.18f), gap: Float = 34f): Modifier = drawBehind {
    val h = size.height
    var x = -h
    while (x < size.width) {
        drawLine(color, Offset(x, h), Offset(x + h, 0f), strokeWidth = 4f)
        x += gap
    }
}

@Composable
fun Card(modifier: Modifier = Modifier, color: Color = Pocket.Surface, radius: Dp = 22.dp, outlined: Boolean = true, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(radius)
    Box(
        modifier
            .clip(shape)
            .background(color)
            .let { if (outlined) it.border(1.dp, Pocket.Line, shape) else it }
    ) { content() }
}

@Composable
fun SectionHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = PType.section, color = Pocket.Ink)
        if (action != null) {
            Text(
                action, style = PType.caption, color = Pocket.Muted,
                modifier = if (onAction != null) Modifier.clickable(onClick = onAction).padding(8.dp) else Modifier,
            )
        }
    }
}

/** Floating black capsule navigation. */
enum class Tab(val label: String, val icon: ImageVector, val route: String) {
    Home("Chat", PocketIcons.Chat, "home"),
    Vault("Vault", PocketIcons.Vault, "vault"),
    Research("Research", PocketIcons.Research, "research"),
    Schedule("Schedule", PocketIcons.Schedule, "schedule"),
    Connections("Connections", PocketIcons.Connections, "connections"),
}

@Composable
fun PocketNavBar(current: Tab?, modifier: Modifier = Modifier, onSelect: (Tab) -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .height(64.dp)
            .shadow(18.dp, RoundedCornerShape(32.dp), clip = false)
            .clip(RoundedCornerShape(32.dp))
            .background(Pocket.Ink)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tab.entries.forEach { tab ->
            val on = tab == current
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (on) Pocket.Lime else Color.Transparent)
                    .clickable(role = Role.Tab, onClickLabel = tab.label) { onSelect(tab) }
                    .semantics { contentDescription = tab.label },
                contentAlignment = Alignment.Center,
            ) {
                Icon(tab.icon, null, tint = if (on) Pocket.Ink else Pocket.Faint, modifier = Modifier.size(22.dp))
            }
        }
    }
}

/** Small round status marker used for honest progress states. */
enum class StepState { Done, Working, Queued, Failed }

@Composable
fun StepRow(text: String, state: StepState, ink: Color = Pocket.Ink, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(22.dp).clip(CircleShape).let {
                when (state) {
                    StepState.Done -> it.background(ink)
                    StepState.Failed -> it.background(Pocket.Danger)
                    else -> it.border(2.dp, ink.copy(alpha = if (state == StepState.Working) 1f else 0.35f), CircleShape)
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            if (state == StepState.Done) Icon(PocketIcons.Check, null, tint = Pocket.Lime, modifier = Modifier.size(12.dp))
        }
        Text(
            text, style = if (state == StepState.Working) PType.bodyStrong else PType.label,
            color = ink.copy(alpha = if (state == StepState.Queued) 0.7f else 1f),
            modifier = Modifier.weight(1f).padding(start = 10.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Text(
            when (state) { StepState.Done -> "Done"; StepState.Working -> "Working"; StepState.Queued -> "Queued"; StepState.Failed -> "Failed" },
            style = PType.caption, color = ink.copy(alpha = 0.8f),
        )
    }
}

@Composable
fun RowScope.Spacer1() = androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
