package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.ReplyLogEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface ReplyLogDao {
    @Query("SELECT * FROM reply_logs ORDER BY timestampMillis DESC LIMIT 150")
    fun observeRecentLogs(): Flow<List<ReplyLogEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(entry: ReplyLogEntry)

    @Query("DELETE FROM reply_logs")
    suspend fun clearAll()

    @Query(
        "DELETE FROM reply_logs WHERE id NOT IN " +
            "(SELECT id FROM reply_logs ORDER BY timestampMillis DESC LIMIT :keepCount)"
    )
    suspend fun pruneToLatest(keepCount: Int = 200)
}
