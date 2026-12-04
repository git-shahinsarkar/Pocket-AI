package com.pocketai.app.ui.screens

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.pocketai.app.data.db.TaskCategory
import com.pocketai.app.data.db.TaskItem
import com.pocketai.app.data.db.categoryEnum
import com.pocketai.app.ui.LocalContainer
import com.pocketai.app.ui.NavBarSpace
import com.pocketai.app.ui.components.CircleButton
import com.pocketai.app.ui.components.stripes
import com.pocketai.app.ui.theme.PType
import com.pocketai.app.ui.theme.Pocket
import com.pocketai.app.ui.theme.PocketIcons
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val zone: ZoneId get() = ZoneId.systemDefault()
private fun LocalDate.startMillis() = atStartOfDay(zone).toInstant().toEpochMilli()
private fun Long.toLocal() = Instant.ofEpochMilli(this).atZone(zone)
private val hourFmt = DateTimeFormatter.ofPattern("hh a")
private val timeFmt = DateTimeFormatter.ofPattern("h:mm a")

private data class Look(val bg: Color, val ink: Color, val ring: Color, val pill: Color, val striped: Boolean)
private fun look(c: TaskCategory) = when (c) {
    TaskCategory.WORK -> Look(Pocket.Lime, Pocket.Ink, Color.White.copy(alpha = 0.8f), Color.White.copy(alpha = 0.3f), true)
    TaskCategory.READING -> Look(Pocket.Lavender, Pocket.LavenderInk, Color.White.copy(alpha = 0.8f), Color.White.copy(alpha = 0.25f), true)
    TaskCategory.RESEARCH -> Look(Pocket.Ink, Color.White, Color.White.copy(alpha = 0.4f), Pocket.InkRaised, false)
    TaskCategory.PERSONAL -> Look(Pocket.Chip, Pocket.Ink, Color.White, Color(0xFFF7F7F4), false)
}

@Composable
fun ScheduleScreen(nav: NavHostController) {
    val c = LocalContainer.current
    var monthView by remember { mutableStateOf(false) }
    var day by remember { mutableStateOf(LocalDate.now()) }
    var editing by remember { mutableStateOf<TaskItem?>(null) }

    Column(Modifier.fillMaxSize().background(Pocket.Surface)) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Schedule", style = PType.display.copy(fontSize = PType.title.fontSize * 1.27f), modifier = Modifier.weight(1f))
            Row(Modifier.height(52.dp).clip(RoundedCornerShape(26.dp)).background(Pocket.Soft).padding(4.dp)) {
                listOf("Day" to false, "Month" to true).forEach { (label, isMonth) ->
                    val on = monthView == isMonth
                    Box(
                        Modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(if (on) Color.White else Color.Transparent)
                            .clickable(role = Role.Tab) { monthView = isMonth }.padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(label, style = PType.label, color = if (on) Pocket.Ink else Pocket.Muted) }
                }
            }
            Spacer(Modifier.width(8.dp))
            CircleButton(PocketIcons.Plus, "New task", size = 52.dp, filled = Pocket.Ink, tint = Pocket.Lime) {
                editing = TaskItem(title = "", startAt = day.atTime(LocalTime.now().plusHours(1).withMinute(0)).atZone(zone).toInstant().toEpochMilli())
            }
        }
        if (monthView) MonthView(day, onPick = { day = it }, onOpenDay = { day = it; monthView = false }, onEdit = { editing = it })
        else DayView(day, onPick = { day = it }, onEdit = { editing = it })
    }
    editing?.let { t -> TaskEditor(t, onDone = { editing = null }) }
}

@Composable
private fun WeekStrip(day: LocalDate, onPick: (LocalDate) -> Unit) {
    val start = day.minusDays((day.dayOfWeek.value % 7).toLong())
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 16.dp), horizontalArrangement = Arrangement.SpaceAround) {
        (0 until 7).forEach { i ->
            val d = start.plusDays(i.toLong())
            val on = d == day
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()), style = PType.label, color = Pocket.Muted)
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier.size(46.dp)
                        .let { if (on) it.border(5.dp, Pocket.LimeSoft, CircleShape) else it }
                        .clip(CircleShape).background(if (on) Pocket.Lime else Pocket.Soft)
                        .clickable(role = Role.Button) { onPick(d) }
                        .semantics { contentDescription = d.toString() },
                    contentAlignment = Alignment.Center,
                ) { Text("${d.dayOfMonth}", style = PType.bodyStrong) }
            }
        }
    }
}

@Composable
private fun DayView(day: LocalDate, onPick: (LocalDate) -> Unit, onEdit: (TaskItem) -> Unit) {
    val c = LocalContainer.current
    val scope = rememberCoroutineScope()
    val flow = remember(day) { c.tasks.observeDay(day.startMillis()) }
    val tasks by flow.collectAsState(initial = emptyList())
    val todos by c.tasks.observeUnscheduled().collectAsState(initial = emptyList())
    val scroll = rememberScrollState()
    val hourH = 76
    val firstHour = (tasks.minOfOrNull { it.startAt!!.toLocal().hour } ?: 8).coerceAtMost(8)
    LaunchedEffect(day) { scroll.scrollTo(0) }

    WeekStrip(day, onPick)
    Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(1.dp).background(Color(0xFFECECE7)))
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(bottom = NavBarSpace + 12.dp)) {
        if (todos.isNotEmpty()) {
            Text("To-do", style = PType.section, modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 6.dp))
            todos.take(5).forEach { t -> TodoRow(t, onToggle = { scope.launch { c.tasks.toggleDone(t) } }, onClick = { onEdit(t) }) }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 12.dp).height(((24 - firstHour) * hourH + 40).dp)) {
            (firstHour until 24).forEach { h ->
                Row(Modifier.offset(y = ((h - firstHour) * hourH + 24).dp).height(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(LocalTime.of(h, 0).format(hourFmt), style = PType.caption, color = Pocket.Muted, modifier = Modifier.width(56.dp))
                    Box(Modifier.weight(1f).height(1.dp).background(Color(0xFFECECE7)))
                }
            }
            if (day == LocalDate.now()) {
                val now = LocalTime.now()
                val y = ((now.hour - firstHour) * hourH + now.minute * hourH / 60 + 34)
                if (now.hour >= firstHour) Row(Modifier.offset(x = 56.dp, y = y.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFA9BE4A)))
                    Box(Modifier.fillMaxWidth().height(2.dp).background(Color(0xFFA9BE4A)))
                }
            }
            tasks.forEach { t ->
                val s = t.startAt!!.toLocal()
                val top = (s.hour - firstHour) * hourH + s.minute * hourH / 60 + 2
                TaskPill(t, Modifier.offset(y = top.dp).padding(start = 62.dp)) { onEdit(t) }
            }
            if (tasks.isEmpty()) Text(
                "No timed tasks. Tap + or tell the chat “remind me tomorrow at 10 to…”",
                style = PType.caption, color = Pocket.Muted, modifier = Modifier.offset(x = 62.dp, y = 56.dp).padding(end = 70.dp),
            )
        }
    }
}

@Composable
private fun TaskPill(t: TaskItem, modifier: Modifier, onClick: () -> Unit) {
    val l = look(t.categoryEnum)
    val start = t.startAt!!.toLocal()
    val end = t.endAt?.toLocal()
    Row(
        modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(32.dp)).background(l.bg)
            .let { if (l.striped) it.stripes() else it }
            .clickable(role = Role.Button, onClick = onClick).padding(start = 18.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            t.title, style = PType.bodyStrong, color = l.ink.copy(alpha = if (t.done) 0.5f else 1f), maxLines = 2,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        if (t.highPriority) Box(Modifier.padding(horizontal = 6.dp).size(24.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
            Text("!", style = PType.caption, color = Pocket.Ink)
        }
        Box(
            Modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(l.pill).border(1.5.dp, l.ring, RoundedCornerShape(22.dp)).padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(listOfNotNull(start.format(timeFmt), end?.format(timeFmt)).joinToString("–"), style = PType.caption, color = l.ink)
        }
    }
}

@Composable
private fun TodoRow(t: TaskItem, onToggle: () -> Unit, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(24.dp).clip(CircleShape).background(if (t.done) Pocket.Ink else Color.Transparent)
                .border(2.dp, Pocket.Ink, CircleShape).clickable(role = Role.Checkbox, onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) { if (t.done) Icon(PocketIcons.Check, null, tint = Pocket.Lime, modifier = Modifier.size(12.dp)) }
        Text(t.title, style = PType.body, modifier = Modifier.padding(start = 12.dp))
    }
}

@Composable
private fun MonthView(day: LocalDate, onPick: (LocalDate) -> Unit, onOpenDay: (LocalDate) -> Unit, onEdit: (TaskItem) -> Unit) {
    val c = LocalContainer.current
    val ym = YearMonth.from(day)
    val from = ym.atDay(1).startMillis()
    val to = ym.plusMonths(1).atDay(1).startMillis()
    val flow = remember(ym) { c.tasks.observeRange(from, to) }
    val tasks by flow.collectAsState(initial = emptyList())
    val byDay = tasks.groupBy { it.startAt!!.toLocal().toLocalDate() }
    val lead = ym.atDay(1).dayOfWeek.value % 7

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = NavBarSpace + 12.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(PocketIcons.Back, "Previous month", size = 44.dp) { onPick(day.minusMonths(1)) }
            Text(
                "${ym.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${ym.year}", style = PType.section,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            )
            CircleButton(PocketIcons.Forward, "Next month", size = 44.dp) { onPick(day.plusMonths(1)) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            (0 until 7).forEach { i ->
                Text(
                    java.time.DayOfWeek.of(if (i == 0) 7 else i).getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    style = PType.label, color = Pocket.Muted, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        val cells = lead + ym.lengthOfMonth()
        (0 until (cells + 6) / 7).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                (0 until 7).forEach { col ->
                    val n = row * 7 + col - lead + 1
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (n in 1..ym.lengthOfMonth()) {
                            val d = ym.atDay(n)
                            val cat = byDay[d]?.firstOrNull()?.categoryEnum
                            val (bg, ink) = when (cat) {
                                TaskCategory.WORK -> Pocket.Lime to Pocket.Ink
                                TaskCategory.READING -> Pocket.Lavender to Pocket.LavenderInk
                                TaskCategory.RESEARCH -> Pocket.Ink to Color.White
                                TaskCategory.PERSONAL -> Pocket.Chip to Pocket.Ink
                                null -> Pocket.Soft to Pocket.Ink
                            }
                            Box(
                                Modifier.size(44.dp)
                                    .let { if (d == day) it.border(2.dp, Pocket.Ink, CircleShape).padding(4.dp) else it }
                                    .clip(CircleShape).background(bg)
                                    .clickable(role = Role.Button) { onPick(d) },
                                contentAlignment = Alignment.Center,
                            ) { Text("$n", style = PType.label, color = ink) }
                        }
                    }
                }
            }
        }
        Row(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            listOf(TaskCategory.WORK to "Work", TaskCategory.READING to "Reading", TaskCategory.RESEARCH to "Research").forEach { (cat, label) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(look(cat).bg))
                    Text(label, style = PType.caption, color = Pocket.Muted, modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
        val first = byDay[day]?.firstOrNull()
        val l = look(first?.categoryEnum ?: TaskCategory.PERSONAL)
        Column(
            Modifier.padding(16.dp).fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(l.bg)
                .let { if (l.striped) it.stripes() else it }.padding(start = 20.dp, end = 18.dp, top = 18.dp, bottom = 18.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text(first?.title ?: "Nothing planned for ${day.dayOfMonth} ${ym.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())}",
                    style = PType.title, color = l.ink, modifier = Modifier.weight(1f))
                CircleButton(PocketIcons.ArrowOut, "Open day", size = 52.dp, filled = Color.White) { onOpenDay(day) }
            }
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(PocketIcons.Clock, null, tint = l.ink, modifier = Modifier.size(16.dp))
                Text(
                    first?.startAt?.let { s -> listOfNotNull(s.toLocal().format(timeFmt), first?.endAt?.toLocal()?.format(timeFmt)).joinToString(" – ") }
                        ?: "Tap + or ask the chat", style = PType.label, color = l.ink, modifier = Modifier.weight(1f).padding(start = 8.dp),
                )
                val count = byDay[day]?.size ?: 0
                if (count > 0) Box(
                    Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).border(1.5.dp, l.ring, RoundedCornerShape(20.dp))
                        .clickable { first?.let(onEdit) }.padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(if (first?.highPriority == true) "High priority" else "$count task${if (count > 1) "s" else ""}", style = PType.caption, color = l.ink) }
            }
        }
    }
}

@Composable
private fun TaskEditor(task: TaskItem, onDone: () -> Unit) {
    val c = LocalContainer.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf(task.title) }
    var cat by remember { mutableStateOf(task.categoryEnum) }
    var high by remember { mutableStateOf(task.highPriority) }
    var remind by remember { mutableStateOf(task.remindAt != null) }
    var timed by remember { mutableStateOf(task.startAt != null) }
    val start = task.startAt?.toLocal() ?: java.time.ZonedDateTime.now().plusHours(1).withMinute(0)
    var dateText by remember { mutableStateOf(start.toLocalDate().toString()) }
    var timeText by remember { mutableStateOf(start.toLocalTime().withSecond(0).withNano(0).toString()) }
    var hours by remember { mutableStateOf(task.endAt?.let { e -> ((e - (task.startAt ?: e)) / 3_600_000.0).toString() } ?: "1.0") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDone,
        containerColor = Pocket.Paper,
        title = { Text(if (task.title.isBlank()) "New task" else "Edit task", style = PType.section) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Field(title, { title = it }, "What needs doing?")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Scheduled", style = PType.label, modifier = Modifier.weight(1f))
                    Switch(timed, { timed = it }, colors = SwitchDefaults.colors(checkedTrackColor = Pocket.Ink, checkedThumbColor = Pocket.Lime))
                }
                if (timed) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1.4f)) { Field(dateText, { dateText = it }, "yyyy-mm-dd", singleLine = true) }
                    Box(Modifier.weight(1f)) { Field(timeText, { timeText = it }, "hh:mm", singleLine = true) }
                    Box(Modifier.weight(0.8f)) { Field(hours, { hours = it }, "hrs", singleLine = true) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskCategory.entries.forEach { k ->
                        val on = k == cat
                        Box(
                            Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(if (on) look(k).bg else Pocket.Surface)
                                .border(1.dp, if (on) Color.Transparent else Pocket.Line, RoundedCornerShape(18.dp))
                                .clickable(role = Role.RadioButton) { cat = k }.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text(k.name.lowercase().replaceFirstChar { it.uppercase() }, style = PType.caption, color = if (on) look(k).ink else Pocket.Ink) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("High priority", style = PType.label, modifier = Modifier.weight(1f))
                    Switch(high, { high = it }, colors = SwitchDefaults.colors(checkedTrackColor = Pocket.Ink, checkedThumbColor = Pocket.Lime))
                }
                if (timed) Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Remind me", style = PType.label, modifier = Modifier.weight(1f))
                    Switch(remind, { remind = it }, colors = SwitchDefaults.colors(checkedTrackColor = Pocket.Ink, checkedThumbColor = Pocket.Lime))
                }
                error?.let { Text(it, style = PType.caption, color = Pocket.Danger) }
                if (task.title.isNotBlank()) Text(
                    "Delete task", style = PType.label, color = Pocket.Danger,
                    modifier = Modifier.clickable { scope.launch { c.tasks.delete(task); onDone() } }.padding(vertical = 6.dp),
                )
            }
        },
        confirmButton = {
            TextButton({
                val s = if (timed) runCatching {
                    LocalDate.parse(dateText.trim()).atTime(LocalTime.parse(timeText.trim())).atZone(zone).toInstant().toEpochMilli()
                }.getOrNull() else null
                if (title.isBlank()) { error = "Add a title."; return@TextButton }
                if (timed && s == null) { error = "Date must be yyyy-mm-dd and time hh:mm."; return@TextButton }
                val dur = ((hours.toDoubleOrNull() ?: 1.0) * 3_600_000).toLong().coerceAtLeast(900_000)
                scope.launch {
                    c.tasks.save(task.copy(
                        title = title.trim(), category = cat.name, highPriority = high,
                        startAt = s, endAt = s?.plus(dur), remindAt = if (timed && remind) s else null,
                    ))
                    onDone()
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onDone) { Text("Cancel") } },
    )
}
