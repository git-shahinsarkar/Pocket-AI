package com.pocketai.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class FolderCount(val id: String, val name: String, val color: String, val count: Int)

@Dao
interface ItemDao {
    @Upsert suspend fun upsert(item: SavedItem)
    @Query("SELECT * FROM saved_items WHERE id = :id") suspend fun get(id: String): SavedItem?
    @Query("SELECT * FROM saved_items WHERE id = :id") fun observe(id: String): Flow<SavedItem?>

    @Query(
        """SELECT * FROM saved_items WHERE archived = 0
           AND (:kinds IS NULL OR kind IN (:kindList))
           AND (:folderId IS NULL OR folderId = :folderId)
           ORDER BY createdAt DESC"""
    )
    fun observeList(kinds: String?, kindList: List<String>, folderId: String?): Flow<List<SavedItem>>

    @Query("SELECT * FROM saved_items WHERE archived = 0 ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<SavedItem>>

    @Query(
        """SELECT * FROM saved_items WHERE archived = 0 AND (
             title LIKE '%' || :q || '%' OR summary LIKE '%' || :q || '%' OR tags LIKE '%' || :q || '%'
             OR description LIKE '%' || :q || '%' OR contentText LIKE '%' || :q || '%' OR note LIKE '%' || :q || '%')
           ORDER BY createdAt DESC LIMIT :limit"""
    )
    suspend fun search(q: String, limit: Int = 30): List<SavedItem>

    @Query("SELECT * FROM saved_items WHERE createdAt >= :since AND archived = 0 ORDER BY createdAt DESC")
    suspend fun since(since: Long): List<SavedItem>

    @Query("SELECT * FROM saved_items WHERE status IN ('SAVED','PROCESSING')")
    suspend fun pending(): List<SavedItem>

    @Query("SELECT COUNT(*) FROM saved_items WHERE archived = 0") fun observeCount(): Flow<Int>

    @Query(
        """SELECT f.id AS id, f.name AS name, f.color AS color, COUNT(i.id) AS count
           FROM folders f LEFT JOIN saved_items i ON i.folderId = f.id AND i.archived = 0
           GROUP BY f.id ORDER BY count DESC, f.name"""
    )
    fun observeFolderCounts(): Flow<List<FolderCount>>

    @Query("DELETE FROM saved_items WHERE id = :id") suspend fun delete(id: String)
}

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY name") fun observeAll(): Flow<List<Folder>>
    @Query("SELECT * FROM folders ORDER BY name") suspend fun all(): List<Folder>
    @Query("SELECT * FROM folders WHERE name = :name COLLATE NOCASE LIMIT 1") suspend fun byName(name: String): Folder?
    @Query("SELECT * FROM folders WHERE id = :id") suspend fun get(id: String): Folder?
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(folder: Folder): Long
    @Delete suspend fun delete(folder: Folder)
}

@Dao
interface TaskDao {
    @Upsert suspend fun upsert(task: TaskItem)
    @Query("SELECT * FROM tasks WHERE id = :id") suspend fun get(id: String): TaskItem?
    @Query("SELECT * FROM tasks WHERE startAt >= :from AND startAt < :to ORDER BY startAt")
    fun observeBetween(from: Long, to: Long): Flow<List<TaskItem>>
    @Query("SELECT * FROM tasks WHERE startAt >= :from AND startAt < :to ORDER BY startAt")
    suspend fun between(from: Long, to: Long): List<TaskItem>
    @Query("SELECT * FROM tasks WHERE startAt IS NULL AND done = 0 ORDER BY createdAt DESC")
    fun observeUnscheduled(): Flow<List<TaskItem>>
    @Query("SELECT * FROM tasks WHERE remindAt IS NOT NULL AND remindAt > :now AND done = 0")
    suspend fun upcomingReminders(now: Long): List<TaskItem>
    @Query("DELETE FROM tasks WHERE id = :id") suspend fun delete(id: String)
}

@Dao
interface ChatDao {
    @Upsert suspend fun upsertConversation(c: Conversation)
    @Insert suspend fun insertMessage(m: Message)
    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC") fun observeConversations(): Flow<List<Conversation>>
    @Query("SELECT * FROM conversations WHERE id = :id") suspend fun conversation(id: String): Conversation?
    @Query("SELECT * FROM messages WHERE conversationId = :cid ORDER BY createdAt") fun observeMessages(cid: String): Flow<List<Message>>
    @Query("SELECT * FROM messages WHERE conversationId = :cid ORDER BY createdAt") suspend fun messages(cid: String): List<Message>
    @Query("DELETE FROM conversations WHERE id = :id") suspend fun deleteConversation(id: String)
    @Query("DELETE FROM messages WHERE conversationId = :id") suspend fun deleteMessages(id: String)
}

@Dao
interface ResearchDao {
    @Upsert suspend fun upsert(p: ResearchProject)
    @Query("SELECT * FROM research_projects WHERE id = :id") suspend fun get(id: String): ResearchProject?
    @Query("SELECT * FROM research_projects WHERE id = :id") fun observe(id: String): Flow<ResearchProject?>
    @Query("SELECT * FROM research_projects ORDER BY createdAt DESC") fun observeAll(): Flow<List<ResearchProject>>
    @Query("DELETE FROM research_projects WHERE id = :id") suspend fun delete(id: String)
}
