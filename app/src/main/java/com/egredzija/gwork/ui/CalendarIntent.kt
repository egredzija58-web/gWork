package com.egredzija.gwork.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Podaci događaja koje je poslala druga aplikacija („Dodaj u kalendar”) ili .ics datoteka. */
data class EventDraft(
    val title: String = "",
    val location: String = "",
    val description: String = "",
    val start: LocalDateTime? = null,
    val end: LocalDateTime? = null,
    val allDay: Boolean = false,
)

object CalendarIntent {
    /** Vraća nacrt događaja ako je intent „dodaj u kalendar” ili .ics, inače null. */
    fun parse(ctx: Context, intent: Intent?): EventDraft? {
        intent ?: return null
        val type = intent.type ?: intent.data?.let { ctx.contentResolver.getType(it) } ?: ""
        return when {
            (intent.action == Intent.ACTION_INSERT || intent.action == Intent.ACTION_EDIT) && type.contains("event") -> fromExtras(intent)
            intent.action == Intent.ACTION_VIEW && (type.contains("calendar") || intent.data?.path?.endsWith(".ics", true) == true) ->
                intent.data?.let { fromIcs(ctx, it) }
            intent.action == Intent.ACTION_SEND && type.contains("calendar") ->
                @Suppress("DEPRECATION") (intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))?.let { fromIcs(ctx, it) }
            else -> null
        }
    }

    private fun fromExtras(i: Intent): EventDraft {
        val zone = ZoneId.systemDefault()
        val allDay = i.getBooleanExtra("allDay", false)
        fun t(key: String): LocalDateTime? = i.getLongExtra(key, -1L).takeIf { it > 0 }?.let {
            // cjelodnevni događaji dolaze kao ponoć UTC
            if (allDay) Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().atStartOfDay()
            else Instant.ofEpochMilli(it).atZone(zone).toLocalDateTime()
        }
        var end = t("endTime")
        if (allDay && end != null) end = end.minusDays(1)
        return EventDraft(
            title = i.getStringExtra("title").orEmpty(),
            location = i.getStringExtra("eventLocation").orEmpty(),
            description = i.getStringExtra("description").orEmpty(),
            start = t("beginTime"), end = end, allDay = allDay,
        )
    }

    private fun fromIcs(ctx: Context, uri: Uri): EventDraft? = runCatching {
        val raw = ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }
        // „presavijeni” redovi (nastavak počinje razmakom)
        val lines = raw.replace("\r\n", "\n").replace(Regex("\n[ \t]"), "").split("\n")
        val ev = lines.dropWhile { !it.startsWith("BEGIN:VEVENT") }.takeWhile { !it.startsWith("END:VEVENT") }
        if (ev.isEmpty()) return null
        fun field(name: String): Pair<String, String>? = ev.firstOrNull { it.startsWith("$name:") || it.startsWith("$name;") }
            ?.let { it.substringBefore(':') to it.substringAfter(':') }
        fun text(name: String) = field(name)?.second.orEmpty()
            .replace("\\n", "\n").replace("\\N", "\n").replace("\\,", ",").replace("\\;", ";").replace("\\\\", "\\")
        var allDay = false
        fun time(name: String): LocalDateTime? {
            val (params, v) = field(name) ?: return null
            if (params.contains("VALUE=DATE") && !params.contains("DATE-TIME") || v.length == 8) {
                allDay = true
                return LocalDate.parse(v.take(8), DateTimeFormatter.BASIC_ISO_DATE).atStartOfDay()
            }
            val ldt = LocalDateTime.parse(v.take(15), DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss"))
            val src = when {
                v.endsWith("Z") -> ZoneOffset.UTC
                params.contains("TZID=") -> runCatching { ZoneId.of(params.substringAfter("TZID=").substringBefore(';')) }.getOrDefault(ZoneId.systemDefault())
                else -> ZoneId.systemDefault()
            }
            return ldt.atZone(src).withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime()
        }
        val start = time("DTSTART")
        var end = time("DTEND")
        if (allDay && end != null) end = end.minusDays(1)
        EventDraft(text("SUMMARY"), text("LOCATION"), text("DESCRIPTION"), start, end, allDay)
    }.getOrNull()
}
