package com.egredzija.gwork.sync

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.egredzija.gwork.data.NotifKind
import com.egredzija.gwork.data.Repository
import com.egredzija.gwork.data.Settings
import com.egredzija.gwork.repo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val r = applicationContext.repo.sync()
        return if (r.isSuccess) Result.success() else Result.retry()
    }

    companion object {
        private const val NAME = "gwork_sync"

        fun schedule(ctx: Context, s: Settings) {
            // Ručno: nema sinkronizacije u pozadini.
            if (s.syncMinutes <= 0) { cancel(ctx); return }
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(if (s.wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<SyncWorker>(s.syncMinutes.coerceAtLeast(15).toLong(), TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
        }

        fun cancel(ctx: Context) = WorkManager.getInstance(ctx).cancelUniqueWork(NAME)
    }
}

/** Okida osobni podsjetnik (spremljen samo na uređaju). */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("reminderId", -1)
        if (id < 0) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = context.repo
                val r = repo.db.reminders().byId(id) ?: return@launch
                val ev = repo.db.events().byKeyNow(r.eventKey)
                val title = ev?.title ?: "Podsjetnik"
                val base = ev?.let { "Počinje ${Repository.fmtWhen(it.startMs)}" + (if (it.location.isNotBlank()) " · ${it.location}" else "") } ?: r.label
                val text = if (r.note.isNotBlank()) "$base\n${r.note}" else base
                Notifier.show(context, repo.prefs, NotifKind.REMINDER, (100000 + id).toInt(), title, text, r.eventKey)
            } finally {
                pending.finish()
            }
        }
    }
}

/** Okida podsjetnik postavljen u Google kalendaru (npr. 10 min prije početka). */
class CalendarReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val key = intent.getStringExtra("eventKey") ?: return
        val minutes = intent.getIntExtra("minutes", 0)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = context.repo
                val ev = repo.db.events().byKeyNow(key) ?: return@launch
                if (ev.status == "cancelled") return@launch
                val whenTxt = when {
                    minutes <= 0 -> "Počinje sada"
                    minutes < 60 -> "Za $minutes min"
                    minutes % 1440 == 0 -> "Za ${minutes / 1440} d"
                    minutes % 60 == 0 -> "Za ${minutes / 60} h"
                    else -> "Za ${minutes / 60} h ${minutes % 60} min"
                }
                val text = "$whenTxt · ${Repository.fmtWhen(ev.startMs)}" + if (ev.location.isNotBlank()) " · ${ev.location}" else ""
                Notifier.show(context, repo.prefs, NotifKind.CAL_REMINDER, (key + "|" + minutes).hashCode(), ev.title, text, key)
            } finally {
                pending.finish()
            }
        }
    }
}

/** Jutarnji pregled današnjih događaja; nakon prikaza zakazuje sljedeći dan. */
class DailyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = context.repo
                if (repo.prefs.value.syncMinutes > 0) runCatching { repo.sync() }
                repo.showDailySummary()
                repo.scheduleDaily()
            } finally {
                pending.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                context.repo.rescheduleAll()
                runCatching { context.repo.scheduleGoogleReminders() }
                context.repo.scheduleDaily()
            } finally { pending.finish() }
        }
    }
}
