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
