package com.pocketai.app.tasks

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.pocketai.app.MainActivity
import com.pocketai.app.PocketApp
import com.pocketai.app.R
import com.pocketai.app.ai.AiClient
import com.pocketai.app.ai.AiRole
import com.pocketai.app.ai.ChatTurn
import com.pocketai.app.data.db.AppDatabase
import com.pocketai.app.data.db.Recurrence
import com.pocketai.app.data.db.TaskCategory
import com.pocketai.app.data.db.TaskItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class TaskRepository(private val context: Context, db: AppDatabase) {
    private val dao = db.tasks()

    fun observeDay(dayStart: Long): Flow<List<TaskItem>> = dao.observeBetween(dayStart, dayStart + 86_400_000L)
    fun observeRange(from: Long, to: Long) = dao.observeBetween(from, to)
    fun observeUnscheduled() = dao.observeUnscheduled()
    suspend fun get(id: String) = dao.get(id)

    suspend fun save(task: TaskItem) {
        val t = task.copy(updatedAt = System.currentTimeMillis())
        dao.upsert(t)
        Reminders.schedule(context, t)
    }

    suspend fun toggleDone(task: TaskItem) = save(task.copy(done = !task.done))

    suspend fun delete(task: TaskItem) { Reminders.cancel(context, task.id); dao.delete(task.id) }

    /** Called when a recurring reminder fires: moves the task to its next occurrence. */
    suspend fun advanceRecurring(id: String) {
        val t = dao.get(id) ?: return
        val step = when (runCatching { Recurrence.valueOf(t.recurrence) }.getOrDefault(Recurrence.NONE)) {
            Recurrence.DAILY -> 86_400_000L
            Recurrence.WEEKLY -> 7 * 86_400_000L
            Recurrence.MONTHLY -> 30 * 86_400_000L
            Recurrence.NONE -> return
        }
        save(t.copy(
            startAt = t.startAt?.plus(step), endAt = t.endAt?.plus(step), remindAt = t.remindAt?.plus(step), done = false,
        ))
    }

    suspend fun rescheduleAll() = dao.upcomingReminders(System.currentTimeMillis()).forEach { Reminders.schedule(context, it) }
}

/** Turns "remind me next Friday to review DropX" (any language) into a task, using the chat AI. */
class TaskParser(private val ai: AiClient) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun parse(text: String): TaskItem {
        val now = ZonedDateTime.now()
        val system = """
Extract one task from the person's message. Today is ${now.format(DateTimeFormatter.ofPattern("EEEE yyyy-MM-dd HH:mm"))} (${now.zone}).
Return ONLY JSON: {"title": string (same language as the message), "start": "yyyy-MM-ddTHH:mm" or null,
"end": "yyyy-MM-ddTHH:mm" or null, "remind": "yyyy-MM-ddTHH:mm" or null,
"category": "WORK"|"READING"|"RESEARCH"|"PERSONAL", "high_priority": boolean, "recurrence": "NONE"|"DAILY"|"WEEKLY"|"MONTHLY"}.
If a day is given without a time, use 09:00. If the person asks to be reminded, set "remind" equal to "start".
""".trim()
        val res = ai.run(AiRole.CHAT, system, listOf(ChatTurn("user", text)), maxTokens = 300)
        val raw = res.text.let { it.substring(it.indexOf('{').coerceAtLeast(0), (it.lastIndexOf('}') + 1).coerceAtLeast(1)) }
        val o = json.parseToJsonElement(raw).jsonObject
        fun s(k: String) = o[k]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() && it != "null" }
        fun time(k: String) = s(k)?.let { runCatching { LocalDateTime.parse(it).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }.getOrNull() }
        val start = time("start")
        return TaskItem(
            title = s("title") ?: text.take(80),
            startAt = start,
            endAt = time("end") ?: start?.plus(3_600_000L),
            remindAt = time("remind"),
            category = s("category")?.takeIf { c -> TaskCategory.entries.any { it.name == c } } ?: TaskCategory.WORK.name,
            highPriority = s("high_priority") == "true",
            recurrence = s("recurrence")?.takeIf { r -> Recurrence.entries.any { it.name == r } } ?: Recurrence.NONE.name,
        )
    }
}

object Reminders {
    const val CHANNEL = "reminders"

    fun createChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_HIGH))
    }

    private fun pending(context: Context, id: String, title: String?): PendingIntent {
        val i = Intent(context, ReminderReceiver::class.java).putExtra("id", id).putExtra("title", title)
        return PendingIntent.getBroadcast(context, id.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun schedule(context: Context, t: TaskItem) {
        val at = t.remindAt
        if (at == null || t.done || at <= System.currentTimeMillis()) { cancel(context, t.id); return }
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = pending(context, t.id, t.title)
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) // may arrive a few minutes late
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun cancel(context: Context, id: String) {
        context.getSystemService(AlarmManager::class.java).cancel(pending(context, id, null))
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra("id") ?: return
        val title = intent.getStringExtra("title") ?: "Reminder"
        if (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) {
            val open = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java).putExtra("route", "schedule"),
                PendingIntent.FLAG_IMMUTABLE,
            )
            val n = NotificationCompat.Builder(context, Reminders.CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText("Pocket AI reminder")
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(id.hashCode(), n)
        }
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { (context.applicationContext as PocketApp).container.tasks.advanceRecurring(id) } finally { pending.finish() }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { (context.applicationContext as PocketApp).container.tasks.rescheduleAll() } finally { pending.finish() }
        }
    }
}
