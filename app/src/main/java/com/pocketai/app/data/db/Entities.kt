package com.pocketai.app.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

/** Kinds of things a user can save. Stored as the enum name. */
enum class ItemKind { LINK, ARTICLE, VIDEO, POST, IMAGE, PDF, DOCUMENT, AUDIO, NOTE }

/**
 * Processing status. Never show something as "ready" unless processing really finished.
 * LIMITED = saved, but the source did not expose its content (e.g. a login-walled post).
 */
enum class ItemStatus { SAVED, PROCESSING, READY, LIMITED, FAILED }

@Entity(
    tableName = "saved_items",
    indices = [Index("folderId"), Index("createdAt"), Index("status")]
)
data class SavedItem(
    @PrimaryKey val id: String = newId(),
    val kind: String = ItemKind.LINK.name,
    val url: String? = null,
    val title: String = "",
    val sourceApp: String? = null,
    val sourceDomain: String? = null,
    val description: String? = null,
    val summary: String? = null,
    /** Newline-separated key takeaways produced by AI. */
    val keyPoints: String? = null,
    /** Extracted readable text (article body, transcript, OCR…), capped in size. */
    val contentText: String? = null,
    val language: String? = null,
    val folderId: String? = null,
    /** Comma-separated tags without '#'. */
    val tags: String = "",
    val note: String? = null,
    val localPath: String? = null,
    val mimeType: String? = null,
    val fileSize: Long? = null,
    val checksum: String? = null,
    val thumbnailUrl: String? = null,
    val status: String = ItemStatus.SAVED.name,
    val statusNote: String? = null,
    /** True once the user edited title/folder/tags by hand: AI must not overwrite them. */
    val userEdited: Boolean = false,
    val favorite: Boolean = false,
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val version: Int = 1,
)

val SavedItem.kindEnum: ItemKind get() = runCatching { ItemKind.valueOf(kind) }.getOrDefault(ItemKind.LINK)
val SavedItem.statusEnum: ItemStatus get() = runCatching { ItemStatus.valueOf(status) }.getOrDefault(ItemStatus.SAVED)
val SavedItem.tagList: List<String> get() = tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }

@Entity(tableName = "folders", indices = [Index(value = ["name"], unique = true)])
data class Folder(
    @PrimaryKey val id: String = newId(),
    val name: String,
    /** One of: lime, lavender, ink, soft */
    val color: String = "soft",
    val parentId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

enum class TaskCategory { WORK, READING, RESEARCH, PERSONAL }
enum class Recurrence { NONE, DAILY, WEEKLY, MONTHLY }

@Entity(tableName = "tasks", indices = [Index("startAt"), Index("done")])
data class TaskItem(
    @PrimaryKey val id: String = newId(),
    val title: String,
    val notes: String? = null,
    /** Epoch millis; null = unscheduled to-do. */
    val startAt: Long? = null,
    val endAt: Long? = null,
    val category: String = TaskCategory.WORK.name,
    val highPriority: Boolean = false,
    val done: Boolean = false,
    val remindAt: Long? = null,
    val recurrence: String = Recurrence.NONE.name,
    val linkedItemId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

val TaskItem.categoryEnum: TaskCategory get() = runCatching { TaskCategory.valueOf(category) }.getOrDefault(TaskCategory.WORK)

@Entity(tableName = "conversations")
data class Conversation(
    @PrimaryKey val id: String = newId(),
    val title: String = "New chat",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "messages", indices = [Index("conversationId")])
data class Message(
    @PrimaryKey val id: String = newId(),
    val conversationId: String,
    /** user | assistant | error */
    val role: String,
    val content: String,
    /** Comma-separated SavedItem ids the answer was grounded on. */
    val sourceIds: String = "",
    val model: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

enum class ResearchStatus { PLANNING, RESEARCHING, WRITING, COMPLETED, FAILED, CANCELLED }

@Entity(tableName = "research_projects")
data class ResearchProject(
    @PrimaryKey val id: String = newId(),
    val question: String,
    val status: String = ResearchStatus.PLANNING.name,
    /** Newline-separated plan questions. */
    val plan: String = "",
    val stepIndex: Int = 0,
    val useVault: Boolean = true,
    val webAccess: Boolean = false,
    /** Notes gathered per plan question, separated by "\n\n---\n\n". */
    val findings: String = "",
    /** Web sources as "title\turl" lines. */
    val sources: String = "",
    val report: String? = null,
    val error: String? = null,
    val model: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

val ResearchProject.statusEnum: ResearchStatus get() = runCatching { ResearchStatus.valueOf(status) }.getOrDefault(ResearchStatus.PLANNING)
