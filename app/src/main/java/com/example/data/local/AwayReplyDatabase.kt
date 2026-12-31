package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.ReplyLogEntry

@Database(
    entities = [ReplyLogEntry::class],
    version = 1,
    exportSchema = false
)
abstract class AwayReplyDatabase : RoomDatabase() {
    abstract fun replyLogDao(): ReplyLogDao

    companion object {
        @Volatile
        private var instance: AwayReplyDatabase? = null

        fun getInstance(context: Context): AwayReplyDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AwayReplyDatabase::class.java,
                    "away_reply_local.db"
                ).build().also { instance = it }
            }
        }
    }
}
