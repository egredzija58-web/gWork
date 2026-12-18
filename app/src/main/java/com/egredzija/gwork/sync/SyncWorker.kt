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
        BgLog.write(applicationContext, r.isSuccess, r.exceptionOrNull()?.message)
        return if (r.isSuccess) Result.success() else Result.retry()
    }

    /** Potrebno za hitni (expedited) posao na Androidu 10–11; tamo se nakratko pokaže tiha obavijest. */
    override suspend fun getForegroundInfo(): androidx.work.ForegroundInfo {
        val nm = applicationContext.getSystemService(android.app.NotificationManager::class.java)
        nm.createNotificationChannel(android.app.NotificationChannel("gw_sync_bg", "Sinkronizacija u pozadini", android.app.NotificationManager.IMPORTANCE_MIN))
        val n = androidx.core.app.NotificationCompat.Builder(applicationContext, "gw_sync_bg")
            .setSmallIcon(com.egredzija.gwork.R.drawable.ic_stat_gwork)
            .setContentTitle("Sinkronizacija…").setSilent(true).build()
        return androidx.work.ForegroundInfo(4242, n)
    }

    companion object {
        private const val NAME = "gwork_sync"
        private const val NOW = "gwork_sync_now"

        fun schedule(ctx: Context, s: Settings) {
            // Ručno: nema sinkronizacije u pozadini.
            if (s.syncMinutes <= 0) { cancel(ctx); return }
            val req = PeriodicWorkRequestBuilder<SyncWorker>(s.syncMinutes.coerceAtLeast(15).toLong(), TimeUnit.MINUTES)
                .setConstraints(constraints(s))
                .build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
            // Dodatni budilnik: radi i kad telefon spava (Doze) ili kad proizvođač odgađa WorkManager.
            SyncAlarm.ensure(ctx, s.syncMinutes)
        }

        private fun constraints(s: Settings) = Constraints.Builder()
            .setRequiredNetworkType(if (s.wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()

        /** Pokreni sinkronizaciju odmah (hitni posao). */
        fun runNow(ctx: Context, s: Settings) {
            val req = androidx.work.OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints(s))
                .setExpedited(androidx.work.OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .build()
            WorkManager.getInstance(ctx).enqueueUniqueWork(NOW, androidx.work.ExistingWorkPolicy.KEEP, req)
        }

        fun cancel(ctx: Context) {
            WorkManager.getInstance(ctx).cancelUniqueWork(NAME)
            SyncAlarm.cancel(ctx)
        }
    }
}

/** Budilnik koji u zadanom razmaku pokreće sinkronizaciju, i dok telefon spava. */
object SyncAlarm {
    private fun intent(ctx: Context) = android.app.PendingIntent.getBroadcast(
        ctx, 7700, Intent(ctx, SyncAlarmReceiver::class.java),
        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
    )

    fun schedule(ctx: Context, minutes: Int) {
        if (minutes <= 0) { cancel(ctx); return }
        val am = ctx.getSystemService(android.app.AlarmManager::class.java)
        val at = System.currentTimeMillis() + minutes * 60_000L
        if (am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, at, intent(ctx))
        else am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, at, intent(ctx))
    }

    /** Postavi budilnik samo ako već ne postoji (da ga pokretanje aplikacije ne odgađa stalno). */
    fun ensure(ctx: Context, minutes: Int) {
        val existing = android.app.PendingIntent.getBroadcast(
            ctx, 7700, Intent(ctx, SyncAlarmReceiver::class.java),
            android.app.PendingIntent.FLAG_NO_CREATE or android.app.PendingIntent.FLAG_IMMUTABLE,
        )
        if (existing == null) schedule(ctx, minutes)
    }

    fun cancel(ctx: Context) {
        val pi = intent(ctx)
        ctx.getSystemService(android.app.AlarmManager::class.java).cancel(pi)
        pi.cancel()
    }
}

class SyncAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val s = context.repo.prefs.value
        if (s.syncMinutes <= 0) return
        // Ako je nedavno već sinkronizirano (npr. WorkManager ili otvaranje aplikacije), preskoči.
        if (System.currentTimeMillis() - s.lastSync > s.syncMinutes * 60_000L / 2) SyncWorker.runNow(context, s)
        SyncAlarm.schedule(context, s.syncMinutes)
    }
}

/** Zapis zadnje pozadinske sinkronizacije, za prikaz u postavkama. */
object BgLog {
    fun write(ctx: Context, ok: Boolean, err: String?) {
        ctx.getSharedPreferences("gwork_bg", Context.MODE_PRIVATE).edit()
            .putLong("at", System.currentTimeMillis()).putBoolean("ok", ok).putString("err", err).apply()
    }
    fun read(ctx: Context): Triple<Long, Boolean, String?> {
        val sp = ctx.getSharedPreferences("gwork_bg", Context.MODE_PRIVATE)
        return Triple(sp.getLong("at", 0L), sp.getBoolean("ok", true), sp.getString("err", null))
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
                SyncAlarm.schedule(context, context.repo.prefs.value.syncMinutes)
                runCatching { com.egredzija.gwork.icon.DateIcon.refresh(context) }
            } finally { pending.finish() }
        }
    }
}
