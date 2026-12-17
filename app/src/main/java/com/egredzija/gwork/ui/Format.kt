package com.egredzija.gwork.ui

import androidx.compose.ui.graphics.Color
import com.egredzija.gwork.data.EventEntity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object Hr {
    val monthsNom = listOf("Siječanj", "Veljača", "Ožujak", "Travanj", "Svibanj", "Lipanj", "Srpanj", "Kolovoz", "Rujan", "Listopad", "Studeni", "Prosinac")
    val monthsGen = listOf("siječnja", "veljače", "ožujka", "travnja", "svibnja", "lipnja", "srpnja", "kolovoza", "rujna", "listopada", "studenoga", "prosinca")
    val monthsShort = listOf("sij", "velj", "ožu", "tra", "svi", "lip", "srp", "kol", "ruj", "lis", "stu", "pro")
    val days = listOf("Ponedjeljak", "Utorak", "Srijeda", "Četvrtak", "Petak", "Subota", "Nedjelja")
    val daysShort = listOf("Pon", "Uto", "Sri", "Čet", "Pet", "Sub", "Ned")
    val daysLetter = listOf("P", "U", "S", "Č", "P", "S", "N")
}

val zone: ZoneId get() = ZoneId.systemDefault()

fun LocalDate.startMs(): Long = atStartOfDay(zone).toInstant().toEpochMilli()
fun Long.toLdt(): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(this), zone)
fun Long.toDate(): LocalDate = toLdt().toLocalDate()

fun LocalDate.mondayOfWeek(): LocalDate = minusDays((dayOfWeek.value - 1).toLong())

fun fmtDayLong(d: LocalDate): String = "${Hr.days[d.dayOfWeek.value - 1]}, ${d.dayOfMonth}. ${Hr.monthsGen[d.monthValue - 1]}"
fun fmtDayMid(d: LocalDate): String = "${Hr.daysShort[d.dayOfWeek.value - 1]}, ${d.dayOfMonth}. ${Hr.monthsGen[d.monthValue - 1]}"
fun fmtDateShort(d: LocalDate): String = "${Hr.daysShort[d.dayOfWeek.value - 1].lowercase()}, ${d.dayOfMonth}. ${Hr.monthsShort[d.monthValue - 1]}"
fun fmtTime(ms: Long): String = ms.toLdt().let { "%02d:%02d".format(it.hour, it.minute) }
fun fmtTime(t: LocalDateTime): String = "%02d:%02d".format(t.hour, t.minute)

fun EventEntity.timeLabel(): String =
    if (allDay) "Cijeli dan" else "${fmtTime(startMs)} – ${fmtTime(endMs)}"

/** Dani koje događaj pokriva (cjelodnevni događaji imaju isključiv kraj). */
fun EventEntity.coversDay(d: LocalDate): Boolean {
    val s = d.startMs()
    val e = d.plusDays(1).startMs()
    return startMs < e && (endMs > s || (endMs == startMs && startMs >= s))
}

fun eventColor(calColor: Long?): Color = Color(calColor ?: 0xFF3584E4)

fun relativeAgo(ms: Long): String {
    if (ms == 0L) return "Još nije sinkronizirano"
    val min = (System.currentTimeMillis() - ms) / 60000
    return when {
        min < 1 -> "Ažurirano upravo"
        min < 60 -> "Ažurirano prije $min min"
        min < 60 * 24 -> "Ažurirano prije ${min / 60} h"
        else -> "Ažurirano prije ${min / 1440} d"
    }
}

fun responseLabel(r: String): String = when (r) {
    "accepted" -> "Da"
    "tentative" -> "Možda"
    "declined" -> "Ne"
    else -> "Čeka odgovor"
}

/** Boja događaja: boja računa (ako je uključeno i ima više računa) ili boja kalendara. */
fun colorMap(cals: List<com.egredzija.gwork.data.CalendarEntity>, s: com.egredzija.gwork.data.Settings): Map<String, Long> {
    val acc = s.accounts.associate { it.id to it.color }
    val byAcc = s.colorByAccount && s.accounts.size > 1
    return cals.associate { it.id to if (byAcc) (acc[it.accountId] ?: it.color) else it.color }
}

/** Naziv kalendara, uz kratko ime računa kad ih ima više. */
fun nameMap(cals: List<com.egredzija.gwork.data.CalendarEntity>, s: com.egredzija.gwork.data.Settings): Map<String, String> {
    val multi = s.accounts.size > 1
    return cals.associate { it.id to if (multi) "${it.summary} · ${it.accountId.substringBefore('@')}" else it.summary }
}

fun isVisible(e: EventEntity, s: com.egredzija.gwork.data.Settings): Boolean =
    e.calendarId !in s.hiddenCalendars && s.accounts.firstOrNull { it.id == e.accountId }?.visible != false


/**
 * Isti događaj koji je na više računa (npr. firma ga kreira, a pozivnica stigne na tvoj mail)
 * prikazuje se samo jednom – prednost ima kopija s računa kojem je uključeno „Potvrđeno”.
 * Za račune kojima je „Potvrđeno” isključeno ne prikazuje se da je potvrđeno.
 */
fun applyConfirmAccount(events: List<EventEntity>, s: com.egredzija.gwork.data.Settings): List<EventEntity> {
    if (s.accounts.size < 2) return events.map { if (!confirmOn(it, s) && it.selfResponse == "accepted") it.copy(selfResponse = null) else it }
    val groups = events.groupBy { it.eventId }
    val keep = HashSet<String>()
    groups.values.forEach { g ->
        if (g.map { it.accountId }.distinct().size < 2) g.forEach { keep += it.key }
        else {
            val best = g.firstOrNull { confirmOn(it, s) && it.selfResponse != null }
                ?: g.firstOrNull { confirmOn(it, s) } ?: g.first()
            // zadrži sve kopije s računa najbolje kopije (npr. različiti kalendari istog računa)
            g.filter { it.accountId == best.accountId }.forEach { keep += it.key }
        }
    }
    return events.filter { it.key in keep }.map { if (!confirmOn(it, s) && it.selfResponse == "accepted") it.copy(selfResponse = null) else it }
}

private fun confirmOn(e: EventEntity, s: com.egredzija.gwork.data.Settings) =
    s.accounts.firstOrNull { it.id == e.accountId }?.confirmed != false

/** Je li događaj potvrđen, uz poštivanje postavke „Potvrđeno” računa. */
fun confirmedFor(e: EventEntity, s: com.egredzija.gwork.data.Settings): Boolean = e.selfResponse == "accepted" && confirmOn(e, s)

/** Je li za račun dopušteno uređivanje. */
fun canEditAccount(accountId: String?, s: com.egredzija.gwork.data.Settings): Boolean =
    s.accounts.firstOrNull { it.id == accountId }?.editable != false

/** Googleove boje događaja (colorId 1–11). */
val EventPalette: List<Triple<String, String, Long>> = listOf(
    Triple("1", "Lavanda", 0xFF7986CB), Triple("2", "Kadulja", 0xFF33B679), Triple("3", "Grožđe", 0xFF8E24AA),
    Triple("4", "Flamingo", 0xFFE67C73), Triple("5", "Banana", 0xFFF6BF26), Triple("6", "Mandarina", 0xFFF4511E),
    Triple("7", "Paun", 0xFF039BE5), Triple("8", "Grafit", 0xFF616161), Triple("9", "Borovnica", 0xFF3F51B5),
    Triple("10", "Bosiljak", 0xFF0B8043), Triple("11", "Rajčica", 0xFFD50000),
)

/** Boja događaja: vlastita boja događaja, inače boja računa/kalendara. */
fun evColor(e: EventEntity, calColor: Map<String, Long>): Color =
    e.colorId?.let { id -> EventPalette.firstOrNull { it.first == id }?.third }?.let { Color(it) } ?: eventColor(calColor[e.calendarId])

/** Ključevi događaja za koje postoji osobni podsjetnik (za oznaku „!”). */
val LocalReminderKeys = androidx.compose.runtime.compositionLocalOf<Set<String>> { emptySet() }
