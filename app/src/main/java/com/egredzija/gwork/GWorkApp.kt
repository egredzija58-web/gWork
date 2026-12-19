package com.egredzija.gwork

import android.app.Application
import com.egredzija.gwork.auth.AuthManager
import com.egredzija.gwork.data.AppDb
import com.egredzija.gwork.data.Prefs
import com.egredzija.gwork.data.Repository
import com.egredzija.gwork.sync.Notifier
import com.egredzija.gwork.sync.SyncWorker

class GWorkApp : Application() {
    lateinit var repo: Repository
        private set

    override fun onCreate() {
        super.onCreate()
        val prefs = Prefs(this)
        if (BuildConfig.GOOGLE_CLIENT_ID.isNotBlank() && prefs.value.clientId != BuildConfig.GOOGLE_CLIENT_ID) {
            prefs.update { it.copy(clientId = BuildConfig.GOOGLE_CLIENT_ID) }
        }
        repo = Repository(this, prefs, AuthManager(this), AppDb.create(this))
        repo.migrateAccounts()
        com.egredzija.gwork.ui.I18n.set(prefs.value.language)
        Notifier.createChannels(this)
        runCatching { com.egredzija.gwork.icon.DateIcon.refresh(this, allowIcon = false) }
        if (repo.auth.hasAnyAccount) {
            SyncWorker.schedule(this, prefs.value)
            repo.scheduleDaily()
        }
    }
}

val android.content.Context.repo: Repository get() = (applicationContext as GWorkApp).repo
