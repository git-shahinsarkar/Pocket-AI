package com.pocketai.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SavedItem::class, Folder::class, TaskItem::class, Conversation::class, Message::class, ResearchProject::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun items(): ItemDao
    abstract fun folders(): FolderDao
    abstract fun tasks(): TaskDao
    abstract fun chat(): ChatDao
    abstract fun research(): ResearchDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "pocket.db").build()
    }
}
