package com.egredzija.gwork.ui

import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.egredzija.gwork.data.EventEntity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object Hr {
    private val hrMonthsNom = listOf("Siječanj", "Veljača", "Ožujak", "Travanj", "Svibanj", "Lipanj", "Srpanj", "Kolovoz", "Rujan", "Listopad", "Studeni", "Prosinac")
    private val hrMonthsGen = listOf("siječnja", "veljače", "ožujka", "travnja", "svibnja", "lipnja", "srpnja", "kolovoza", "rujna", "listopada", "studenoga", "prosinca")
    private val hrMonthsShort = listOf("sij", "velj", "ožu", "tra", "svi", "lip", "srp", "kol", "ruj", "lis", "stu", "pro")
    private val hrDays = listOf("Ponedjeljak", "Utorak", "Srijeda", "Četvrtak", "Petak", "Subota", "Nedjelja")
    private val hrDaysShort = listOf("Pon", "Uto", "Sri", "Čet", "Pet", "Sub", "Ned")
    private val hrDaysLetter = listOf("P", "U", "S", "Č", "P", "S", "N")
    private val enMonths = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    private val enMonthsShort = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val enDays = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    private val enDaysShort = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val enDaysLetter = listOf("M", "T", "W", "T", "F", "S", "S")

    val monthsNom get() = if (I18n.en) enMonths else hrMonthsNom
    val monthsGen get() = if (I18n.en) enMonths else hrMonthsGen
    val monthsShort get() = if (I18n.en) enMonthsShort else hrMonthsShort
    val days get() = if (I18n.en) enDays else hrDays
    val daysShort get() = if (I18n.en) enDaysShort else hrDaysShort
    val daysLetter get() = if (I18n.en) enDaysLetter else hrDaysLetter
}

val zone: ZoneId get() = ZoneId.systemDefault()

fun LocalDate.startMs(): Long = atStartOfDay(zone).toInstant().toEpochMilli()
fun Long.toLdt(): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(this), zone)
fun Long.toDate(): LocalDate = toLdt().toLocalDate()

fun LocalDate.mondayOfWeek(): LocalDate = minusDays((dayOfWeek.value - 1).toLong())

fun fmtDayLong(d: LocalDate): String =
    if (I18n.en) "${Hr.days[d.dayOfWeek.value - 1]}, ${d.dayOfMonth} ${Hr.monthsGen[d.monthValue - 1]}"
    else "${Hr.days[d.dayOfWeek.value - 1]}, ${d.dayOfMonth}. ${Hr.monthsGen[d.monthValue - 1]}"
fun fmtDayMid(d: LocalDate): String =
    if (I18n.en) "${Hr.daysShort[d.dayOfWeek.value - 1]}, ${d.dayOfMonth} ${Hr.monthsGen[d.monthValue - 1]}"
    else "${Hr.daysShort[d.dayOfWeek.value - 1]}, ${d.dayOfMonth}. ${Hr.monthsGen[d.monthValue - 1]}"
fun fmtDateShort(d: LocalDate): String =
    if (I18n.en) "${Hr.daysShort[d.dayOfWeek.value - 1]}, ${d.dayOfMonth} ${Hr.monthsShort[d.monthValue - 1]}"
    else "${Hr.daysShort[d.dayOfWeek.value - 1].lowercase()}, ${d.dayOfMonth}. ${Hr.monthsShort[d.monthValue - 1]}"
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
    e.calendarId !in s.hiddenCalendars && s.accounts.firstOrNull { it.id == e.accountId }?.visible != false &&
        (s.viewAccount.isBlank() || s.accounts.none { it.id == s.viewAccount } || e.accountId == s.viewAccount)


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

/** Boja markiranja po eventId (događaji koje si kreirao ili potvrdio s maila koji ima boju markiranja). */
val LocalMarkColors = androidx.compose.runtime.compositionLocalOf<Map<String, Long>> { emptyMap() }


/** Ikona naočala (za izbor čiji se događaji prikazuju). */
val GlassesIcon: androidx.compose.ui.graphics.vector.ImageVector by lazy {
    androidx.compose.ui.graphics.vector.ImageVector.Builder("Glasses", 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                // dva okvira, most i ručice
                "M2.5,14 a3.75,3.75 0 1,0 7.5,0 a3.75,3.75 0 1,0 -7.5,0 Z " +
                    "M14,14 a3.75,3.75 0 1,0 7.5,0 a3.75,3.75 0 1,0 -7.5,0 Z " +
                    "M10,13 Q12,11.6 14,13 M2.6,13 L2,8 Q2,6.8 3.2,6.8 M21.4,13 L22,8 Q22,6.8 20.8,6.8"
            ).toNodes(),
            fill = null,
            stroke = androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round,
            strokeLineJoin = androidx.compose.ui.graphics.StrokeJoin.Round,
        )
    }.build()
}


/** Je li aplikacija izuzeta od štednje baterije (pozadinska sinkronizacija tada radi pouzdano). */
fun isIgnoringBattery(ctx: android.content.Context): Boolean =
    ctx.getSystemService(android.os.PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)

@android.annotation.SuppressLint("BatteryLife")
fun requestIgnoreBattery(ctx: android.content.Context) {
    val i = if (!isIgnoringBattery(ctx))
        android.content.Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, android.net.Uri.parse("package:" + ctx.packageName))
    else android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    runCatching { ctx.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { openAppDetails(ctx) }
}

fun openAppDetails(ctx: android.content.Context) {
    runCatching {
        ctx.startActivity(
            android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + ctx.packageName))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
