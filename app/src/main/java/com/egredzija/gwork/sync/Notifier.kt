package com.egredzija.gwork.sync

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.egredzija.gwork.R
import com.egredzija.gwork.data.NotifKind
import com.egredzija.gwork.data.NotifMode
import com.egredzija.gwork.data.Prefs
import com.egredzija.gwork.ui.MainActivity
import java.time.LocalTime
import kotlinx.coroutines.launch

/**
 * Android ne dopušta mijenjanje važnosti kanala nakon stvaranja,
 * pa za svaki način prikaza postoji vlastiti kanal.
 */
object Notifier {
    private const val CH_SYSTEM = "gw_system"
    private const val CH_BANNER_SOUND_VIB = "gw_banner_sound_vib"
    private const val CH_BANNER_SOUND = "gw_banner_sound"
    private const val CH_BANNER_SILENT = "gw_banner_silent"
    private const val CH_DOT = "gw_dot"

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_SYSTEM, com.egredzija.gwork.ui.I18n.t("Obavijesti (prema sustavu)"), NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(NotificationChannel(CH_BANNER_SOUND_VIB, com.egredzija.gwork.ui.I18n.t("Baner, zvuk i vibracija"), NotificationManager.IMPORTANCE_HIGH).apply {
            enableVibration(true)
        })
        nm.createNotificationChannel(NotificationChannel(CH_BANNER_SOUND, com.egredzija.gwork.ui.I18n.t("Baner i zvuk"), NotificationManager.IMPORTANCE_HIGH).apply {
            enableVibration(false); vibrationPattern = longArrayOf(0)
        })
        nm.createNotificationChannel(NotificationChannel(CH_BANNER_SILENT, com.egredzija.gwork.ui.I18n.t("Baner bez zvuka"), NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(null, null); enableVibration(false); vibrationPattern = longArrayOf(0)
        })
        nm.createNotificationChannel(NotificationChannel(CH_DOT, com.egredzija.gwork.ui.I18n.t("Samo točkica na ikoni"), NotificationManager.IMPORTANCE_MIN).apply {
            setShowBadge(true); setSound(null, null); enableVibration(false)
        })
    }

    private fun inQuiet(from: Int, to: Int): Boolean {
        val now = LocalTime.now().let { it.hour * 60 + it.minute }
        return if (from <= to) now in from until to else now >= from || now < to
    }

    private fun channelFor(prefs: Prefs, kind: NotifKind): String? {
        val s = prefs.value
        var mode = s.kindModes[kind] ?: s.notifMode
        if (mode != NotifMode.OFF && s.quietEnabled && inQuiet(s.quietFrom, s.quietTo)) mode = NotifMode.DOT
        return when (mode) {
            NotifMode.OFF -> null
            NotifMode.DOT -> CH_DOT
            NotifMode.SYSTEM -> CH_SYSTEM
            NotifMode.BANNER -> when {
                !s.sound -> CH_BANNER_SILENT
                s.vibration -> CH_BANNER_SOUND_VIB
                else -> CH_BANNER_SOUND
            }
        }
    }

    private val NEWS_KINDS = setOf(NotifKind.NEW_EVENT, NotifKind.CHANGE, NotifKind.REMOVED, NotifKind.INVITE,
        NotifKind.RESPONSE, NotifKind.ATTACHMENT, NotifKind.KEYWORD)

    /**
     * Ista novost (vrsta, događaj, naslov, tekst) javlja se samo jednom, pa ni nakon „Počisti” ne dolazi ponovno.
     * Vraća false ako je već bila prikazana.
     */
    @Synchronized
    private fun firstTime(ctx: Context, kind: NotifKind, title: String, text: String, eventKey: String?): Boolean {
        val sp = ctx.getSharedPreferences("gwork_news_sigs", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val sig = "${kind.name}|${eventKey ?: ""}|$title|$text".hashCode().toString()
        val old = sp.getStringSet("sigs", emptySet()) ?: emptySet()
        // zapis: "vrijeme:potpis"; stariji od 60 dana se brišu
        val fresh = old.filter { (it.substringBefore(':').toLongOrNull() ?: 0L) > now - 60L * 86_400_000 }
        if (fresh.any { it.substringAfter(':') == sig }) return false
        sp.edit().putStringSet("sigs", (fresh + "$now:$sig").toSet()).apply()
        return true
    }

    fun show(ctx: Context, prefs: Prefs, kind: NotifKind, id: Int, title0: String, text0: String, eventKey: String?, account: String? = null) {
        val title = com.egredzija.gwork.ui.I18n.t(title0)
        val text = com.egredzija.gwork.ui.I18n.t(text0)
        val acc = account ?: eventKey?.substringBefore('|')
        val accInfo = prefs.value.accounts.firstOrNull { it.id == acc }
        // Vrsta isključena za ovaj račun: ništa, ni u novostima.
        if (accInfo != null && kind.name in accInfo.notifOff) return
        if (kind in NEWS_KINDS) {
            if (!firstTime(ctx, kind, title, text, eventKey)) return
            val now = System.currentTimeMillis()
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                runCatching {
                    val dao = (ctx.applicationContext as com.egredzija.gwork.GWorkApp).repo.db.news()
                    dao.insert(com.egredzija.gwork.data.NewsItem(kind = kind.name, title = title, text = text, eventKey = eventKey, at = now, account = acc))
                    dao.prune(now - 30L * 86_400_000)
                }
            }
        }
        // Račun „samo u novostima”: zapisano je gore, obavijest se ne šalje.
        if (accInfo?.newsOnly == true && kind in NEWS_KINDS) return
        val channel = channelFor(prefs, kind) ?: return
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val open = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            eventKey?.let { putExtra("eventKey", it) }
        }
        val pi = PendingIntent.getActivity(ctx, id, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val group = "gwork_all"
        val n = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_stat_gwork)
            .setContentTitle(title)
            .setContentText(text)
            .setSubText(kind.label)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setColor(0xFFE95420.toInt())
            .setGroup(group)
            .setCategory(if (kind == NotifKind.REMINDER || kind == NotifKind.CAL_REMINDER) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_EVENT)
            .build()
        val nm = NotificationManagerCompat.from(ctx)
        nm.notify(id, n)

        // Sažetak grupe: sve obavijesti iste vrste skupljene pod jednom.
        val sp = ctx.getSharedPreferences("gwork_notif", Context.MODE_PRIVATE)
        val lines = (listOf("$title — $text".take(120)) + (sp.getString("lines_all", "") ?: "").split("\n").filter { it.isNotBlank() }).take(7)
        val total = sp.getInt("count_all", 0) + 1
        sp.edit().putString("lines_all", lines.joinToString("\n")).putInt("count_all", total).apply()
        val inbox = NotificationCompat.InboxStyle().setSummaryText("gWork")
        lines.take(6).forEach { inbox.addLine(it) }
        val summary = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_stat_gwork)
            .setContentTitle("gWork")
            .setContentText(if (total > 1) "$total obavijesti" else title)
            .setStyle(inbox)
            .setColor(0xFFE95420.toInt())
            .setGroup(group)
            .setGroupSummary(true)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setContentIntent(PendingIntent.getActivity(ctx, 900_000,
                Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            .setAutoCancel(true)
            .build()
        nm.notify(900_000, summary)
    }

    /** Pri otvaranju aplikacije zaboravi stare retke sažetaka. */
    fun resetSummaries(ctx: Context) {
        ctx.getSharedPreferences("gwork_notif", Context.MODE_PRIVATE).edit().apply {
            remove("lines_all"); remove("count_all")
        }.apply()
    }
}
