package com.example.data.repository

import com.example.data.local.ReplyLogDao
import com.example.data.model.ReplyLogEntry
import kotlinx.coroutines.flow.Flow

class ReplyActivityRepository(private val dao: ReplyLogDao) {

    val recentLogs: Flow<List<ReplyLogEntry>> = dao.observeRecentLogs()

    suspend fun recordEvent(entry: ReplyLogEntry) {
        dao.insertLog(entry)
        dao.pruneToLatest(keepCount = 200)
    }

    suspend fun clearLogs() {
        dao.clearAll()
    }
}
