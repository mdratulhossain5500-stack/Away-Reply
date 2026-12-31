package com.example

import android.app.Application
import com.example.data.local.AwayReplyDatabase
import com.example.data.local.SettingsStore
import com.example.data.repository.ReplyActivityRepository
import com.example.domain.CooldownTracker

class AppContainer(application: Application) {
    val settingsStore: SettingsStore = SettingsStore(application)
    private val database: AwayReplyDatabase = AwayReplyDatabase.getInstance(application)
    val replyActivityRepository: ReplyActivityRepository =
        ReplyActivityRepository(database.replyLogDao())
    val cooldownTracker: CooldownTracker = CooldownTracker()
}

class AwayReplyApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
