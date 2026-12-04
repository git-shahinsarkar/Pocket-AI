package com.pocketai.app

import android.app.Application
import android.content.Context
import com.pocketai.app.ai.AiClient
import com.pocketai.app.ai.AiSettings
import com.pocketai.app.ai.OpenRouterAuth
import com.pocketai.app.assistant.ChatService
import com.pocketai.app.capture.Organizer
import com.pocketai.app.data.OrganizeSettings
import com.pocketai.app.data.VaultRepository
import com.pocketai.app.data.db.AppDatabase
import com.pocketai.app.data.secure.SecretStore
import com.pocketai.app.tasks.Reminders
import com.pocketai.app.tasks.TaskParser
import com.pocketai.app.tasks.TaskRepository

/** Simple manual dependency container — one instance per app process. */
class AppContainer(context: Context) {
    val db = AppDatabase.build(context)
    val secrets = SecretStore(context)
    val aiSettings = AiSettings(context, secrets)
    val ai = AiClient(aiSettings)
    val openRouter = OpenRouterAuth(aiSettings)
    val organizeSettings = OrganizeSettings(context)
    val organizer = Organizer(ai, organizeSettings)
    val vault = VaultRepository(context, db)
    val tasks = TaskRepository(context, db)
    val taskParser = TaskParser(ai)
    val chat = ChatService(db, vault, ai)
}

class PocketApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Reminders.createChannel(this)
    }
}
