package com.egredzija.gwork.icon

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.widget.RemoteViews
import com.egredzija.gwork.R
import com.egredzija.gwork.data.ThemeMode
import com.egredzija.gwork.repo
import com.egredzija.gwork.ui.MainActivity
import java.time.LocalDate
import java.time.ZoneId

/** Ikona i widget s današnjim datumom; stil prati temu aplikacije (A tamna / C svijetla). */
object DateIcon {
    private val DAYS = listOf("Ponedjeljak", "Utorak", "Srijeda", "Četvrtak", "Petak", "Subota", "Nedjelja")
    private const val CLASSIC = "com.egredzija.gwork.ic.Classic"

    fun isDark(ctx: Context): Boolean = when (ctx.repo.prefs.value.theme) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }

    private fun aliasFor(ctx: Context): String {
        if (!ctx.repo.prefs.value.dateIcon) return CLASSIC
        val d = LocalDate.now()
        val st = if (isDark(ctx)) "dk" else "lt"
        return "com.egredzija.gwork.ic.D_${st}_${d.dayOfMonth}_${d.dayOfWeek.value}"
    }

    /** Uključi pravu ikonu (alias) i isključi prethodnu. */
    fun applyIcon(ctx: Context) {
        val sp = ctx.getSharedPreferences("gwork_icon", Context.MODE_PRIVATE)
        val want = aliasFor(ctx)
        val current = sp.getString("alias", CLASSIC) ?: CLASSIC
        if (want == current) return
        val pm = ctx.packageManager
        runCatching {
            pm.setComponentEnabledSetting(ComponentName(ctx.packageName, want), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
            pm.setComponentEnabledSetting(ComponentName(ctx.packageName, current), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
            sp.edit().putString("alias", want).apply()
        }
    }

    /** Osvježi ikonu, sve widgete i postavi budilnik za ponoć. */
    fun refresh(ctx: Context) {
        applyIcon(ctx)
        DateWidget.updateAll(ctx)
        scheduleMidnight(ctx)
    }

    private fun scheduleMidnight(ctx: Context) {
        val at = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 2_000
        val pi = PendingIntent.getBroadcast(
            ctx, 7800, Intent(ctx, IconReceiver::class.java).setAction("gwork.MIDNIGHT"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val am = ctx.getSystemService(AlarmManager::class.java)
        if (am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    fun views(ctx: Context): RemoteViews {
        val d = LocalDate.now()
        val dark = isDark(ctx)
        return RemoteViews(ctx.packageName, R.layout.widget_date).apply {
            setInt(R.id.wd_root, "setBackgroundResource", if (dark) R.drawable.widget_bg_dark else R.drawable.widget_bg_light)
            setTextViewText(R.id.wd_num, d.dayOfMonth.toString())
            setTextColor(R.id.wd_num, if (dark) Color.WHITE else Color.parseColor("#242428"))
            val name = DAYS[d.dayOfWeek.value - 1]
            setTextViewText(R.id.wd_day, name)
            setFloat(R.id.wd_day, "setTextSize", if (name.length > 8) 9f else 11f)
            val open = PendingIntent.getActivity(
                ctx, 7801, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            setOnClickPendingIntent(R.id.wd_root, open)
        }
    }
}

class IconReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = DateIcon.refresh(context)
}

class DateWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { manager.updateAppWidget(it, DateIcon.views(context)) }
        DateIcon.refresh(context)
    }

    companion object {
        fun updateAll(ctx: Context) {
            val m = AppWidgetManager.getInstance(ctx)
            val ids = m.getAppWidgetIds(ComponentName(ctx, DateWidget::class.java))
            if (ids.isNotEmpty()) m.updateAppWidget(ids, DateIcon.views(ctx))
        }
    }
}
