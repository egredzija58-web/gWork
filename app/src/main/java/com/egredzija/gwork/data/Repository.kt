package com.egredzija.gwork.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.provider.MediaStore
import com.egredzija.gwork.auth.AuthManager
import com.egredzija.gwork.sync.Notifier
import com.egredzija.gwork.sync.ReminderReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.text.Normalizer
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

data class Attachment(val title: String, val mime: String, val fileId: String, val fileUrl: String)
data class Attendee(val name: String, val email: String, val response: String, val organizer: Boolean, val self: Boolean)

fun EventEntity.attachments(): List<Attachment> = runCatching {
    val a = JSONArray(attachmentsJson)
    List(a.length()) {
        val o = a.getJSONObject(it)
        Attachment(o.optString("title", "Prilog"), o.optString("mimeType"), o.optString("fileId"), o.optString("fileUrl"))
    }
}.getOrDefault(emptyList())

fun EventEntity.attendees(): List<Attendee> = runCatching {
    val a = JSONArray(attendeesJson)
    List(a.length()) {
        val o = a.getJSONObject(it)
        Attendee(
            o.optString("displayName").ifBlank { o.optString("email") }, o.optString("email"),
            o.optString("responseStatus", "needsAction"), o.optBoolean("organizer"), o.optBoolean("self"),
        )
    }
}.getOrDefault(emptyList())

class Repository(
    private val ctx: Context,
    val prefs: Prefs,
    val auth: AuthManager,
    val db: AppDb,
) {
    val api = Api(auth)
    private val mutex = Mutex()
    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing
    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError

    // ---------- Sinkronizacija ----------

    /** Računi koji imaju valjanu prijavu. */
    fun activeAccounts(): List<AccountInfo> = prefs.value.accounts.filter { auth.isSignedIn(it.id) }

    suspend fun sync(): Result<Unit> = mutex.withLock {
        val accounts = activeAccounts()
        if (accounts.isEmpty()) return Result.failure(IllegalStateException("Nisi prijavljen"))
        _syncing.value = true
        val errors = mutableListOf<String>()
        try {
            val allCalKeys = mutableListOf<String>()
            val failedAccounts = mutableSetOf<String>()
            for (acc in accounts) {
                try {
                    syncAccount(acc, accounts.size > 1, allCalKeys)
                } catch (e: Exception) {
                    failedAccounts += acc.id
                    errors += "${acc.short}: ${e.message}"
                }
            }
            // Ukloni kalendare računa koji više ne postoje (samo za uspješno sinkronizirane račune).
            val keep = allCalKeys + prefs.value.accounts.filter { it.id in failedAccounts }.flatMap { a ->
                db.calendars().allNow().filter { it.accountId == a.id }.map { it.id }
            }
            db.calendars().deleteOthers(keep)
            db.events().deleteCalendarsNotIn(keep)
            prefs.update { it.copy(lastSync = System.currentTimeMillis()) }
            runCatching { scheduleGoogleReminders() }
            _lastError.value = errors.takeIf { it.isNotEmpty() }?.joinToString("; ")
            if (errors.size == accounts.size) Result.failure(IllegalStateException(errors.joinToString("; "))) else Result.success(Unit)
        } finally {
            _syncing.value = false
        }
    }

    private suspend fun syncAccount(acc: AccountInfo, multi: Boolean, allCalKeys: MutableList<String>) {
        val firstSync = db.calendars().allNow().none { it.accountId == acc.id }
        val cals = api.calendars(acc.id)
        db.calendars().upsert(cals)
        allCalKeys += cals.map { it.id }
        val now = Instant.now()
        val from = now.minus(62, ChronoUnit.DAYS)
        val to = now.plus(400, ChronoUnit.DAYS)
        val s = prefs.value
        val knownHits = db.keywords().keys().toSet()
        val newHits = mutableListOf<KeywordHit>()
        val suffix = if (multi) " · ${acc.short}" else ""
        val announced = mutableSetOf<String>()
        for (cal in cals) {
            val old = db.events().inWindow(cal.id, from.toEpochMilli(), to.toEpochMilli()).associateBy { it.key }
            val fresh = api.events(cal, from, to).map { e ->
                val kw = matchKeyword(e, s)
                if (kw != null && e.key !in knownHits && e.endMs > System.currentTimeMillis()) {
                    newHits += KeywordHit(e.key, kw, e.title, e.startMs, System.currentTimeMillis())
                }
                e.copy(keyword = kw)
            }
            if (!firstSync) notifyChanges(old, fresh, suffix, announced, cal.id)
            db.events().replaceWindow(cal.id, from.toEpochMilli(), to.toEpochMilli(), fresh)
        }
        if (newHits.isNotEmpty()) {
            db.keywords().upsert(newHits)
            if (!firstSync) newHits.forEach { h ->
                Notifier.show(
                    ctx, prefs, NotifKind.KEYWORD, h.eventKey.hashCode(),
                    "Spomenut si: ${h.word}", "${h.title} · ${fmtWhen(h.startMs)}$suffix", h.eventKey,
                )
            }
        }
    }

    private fun notifyChanges(old: Map<String, EventEntity>, fresh: List<EventEntity>, suffix: String, announced: MutableSet<String>, calKey: String) {
        val now = System.currentTimeMillis()
        val freshKeys = fresh.associateBy { it.key }
        val s = prefs.value
        val visible = calKey !in s.hiddenCalendars && s.accounts.firstOrNull { calKey.startsWith(it.id + "|") }?.visible != false
        for (e in fresh) {
            if (e.endMs < now) continue
            val prev = old[e.key]
            if (prev == null && e.selfResponse == "needsAction") {
                Notifier.show(ctx, prefs, NotifKind.INVITE, e.key.hashCode(), "Nova pozivnica", "${e.title} · ${fmtWhen(e.startMs)}$suffix", e.key)
            } else if (prev == null && visible && e.startMs < now + 90L * 86_400_000 && announced.add(calKey + "|" + e.title)) {
                // Ponavljajući događaj javi samo jednom (po naslovu u istoj sinkronizaciji).
                Notifier.show(ctx, prefs, NotifKind.NEW_EVENT, e.key.hashCode() + 3, "Novi događaj: ${e.title}", fmtWhen(e.startMs) + (if (e.location.isNotBlank()) " · ${e.location}" else "") + suffix, e.key)
            } else if (prev != null && prev.selfResponse == "accepted" &&
                (prev.startMs != e.startMs || prev.endMs != e.endMs || e.status == "cancelled")
            ) {
                val what = if (e.status == "cancelled") "Otkazano" else "Pomaknuto na ${fmtWhen(e.startMs)}"
                Notifier.show(ctx, prefs, NotifKind.CHANGE, e.key.hashCode() + 1, "Promjena: ${e.title}", what + suffix, e.key)
            }
        }
        for ((k, prev) in old) {
            if (k !in freshKeys && prev.selfResponse == "accepted" && prev.startMs > now) {
                Notifier.show(ctx, prefs, NotifKind.CHANGE, k.hashCode() + 2, "Uklonjeno: ${prev.title}", "Događaj je obrisan iz kalendara$suffix", null)
            }
        }
    }

    // ---------- Ključne riječi ----------

    private fun norm(s: String): String =
        Normalizer.normalize(s.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace('đ', 'd')

    fun matchKeyword(e: EventEntity, s: Settings): String? {
        if (s.keywords.isEmpty()) return null
        val hay = buildString {
            if (s.kwTitle) append(e.title).append(' ')
            if (s.kwDescription) append(e.description).append(' ')
            if (s.kwLocation) append(e.location)
        }.let(::norm)
        for (w in s.keywords) {
            val n = norm(w.trim())
            if (n.isEmpty()) continue
            val hit = if (s.kwWholeWords) Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(n) + "(?![\\p{L}\\p{N}])").containsMatchIn(hay)
            else hay.contains(n)
            if (hit) return w.trim()
        }
        return null
    }

    /** Ponovno označi sve događaje nakon promjene ključnih riječi (bez obavijesti). */
    suspend fun rematchKeywords() = withContext(Dispatchers.IO) {
        val s = prefs.value
        val cals = db.calendars().allNow()
        val now = System.currentTimeMillis()
        db.keywords().clear()
        for (c in cals) {
            val list = db.events().inWindow(c.id, 0, Long.MAX_VALUE)
            val updated = list.map { it.copy(keyword = matchKeyword(it, s)) }
            db.events().upsert(updated)
            db.keywords().upsert(updated.filter { it.keyword != null && it.endMs > now }
                .map { KeywordHit(it.key, it.keyword!!, it.title, it.startMs, now) })
        }
    }

    // ---------- Osobni podsjetnici (samo na uređaju) ----------

    suspend fun addReminder(eventKey: String, triggerAt: Long, label: String, note: String = "", files: List<String> = emptyList()) {
        val id = db.reminders().insert(LocalReminder(eventKey = eventKey, triggerAt = triggerAt, label = label, note = note, files = JSONArray(files).toString()))
        schedule(id, triggerAt)
    }

    suspend fun deleteReminder(id: Long) {
        db.reminders().delete(id)
        alarmManager().cancel(reminderIntent(id))
    }

    suspend fun rescheduleAll() {
        db.reminders().upcoming(System.currentTimeMillis()).forEach { schedule(it.id, it.triggerAt) }
    }

    private fun alarmManager() = ctx.getSystemService(AlarmManager::class.java)

    private fun reminderIntent(id: Long): PendingIntent = PendingIntent.getBroadcast(
        ctx, id.toInt(),
        Intent(ctx, ReminderReceiver::class.java).putExtra("reminderId", id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun schedule(id: Long, at: Long) {
        val am = alarmManager()
        val pi = reminderIntent(id)
        if (am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    // ---------- Podsjetnici iz Google kalendara (npr. 10 min prije) ----------

    private fun minutesOf(json: String): List<Int> = runCatching {
        val a = JSONArray(json); List(a.length()) { a.getInt(it) }
    }.getOrDefault(emptyList())

    private fun googleIntent(id: Int, key: String, minutes: Int): PendingIntent = PendingIntent.getBroadcast(
        ctx, id,
        Intent(ctx, com.egredzija.gwork.sync.CalendarReminderReceiver::class.java)
            .setData(android.net.Uri.parse("gwork://grem/$id"))
            .putExtra("eventKey", key).putExtra("minutes", minutes),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Zakazuje Googleove podsjetnike za događaje u sljedeća 3 dana (osvježava se pri svakoj sinkronizaciji). */
    suspend fun scheduleGoogleReminders() = withContext(Dispatchers.IO) {
        val s = prefs.value
        val now = System.currentTimeMillis()
        val cals = db.calendars().allNow().associateBy { it.id }
        val wanted = mutableMapOf<Int, Triple<Long, String, Int>>()
        for (e in db.events().startingBetween(now, now + 3L * 86_400_000)) {
            if (e.calendarId in s.hiddenCalendars) continue
            if (s.accounts.firstOrNull { it.id == e.accountId }?.visible == false) continue
            if (e.selfResponse == "declined") continue
            val mins = if (e.reminders == "default") minutesOf(cals[e.calendarId]?.defaultReminders ?: "[]") else minutesOf(e.reminders)
            for (m in mins.distinct().take(5)) {
                val at = e.startMs - m * 60_000L
                if (at > now) wanted[(e.key + "|" + m).hashCode()] = Triple(at, e.key, m)
            }
        }
        val sp = ctx.getSharedPreferences("gwork_grem", Context.MODE_PRIVATE)
        val prev = sp.getStringSet("ids", emptySet())!!.mapNotNull { it.toIntOrNull() }
        val am = alarmManager()
        prev.filter { it !in wanted.keys }.forEach { id -> am.cancel(googleIntent(id, "", 0)) }
        wanted.forEach { (id, t) ->
            val pi = googleIntent(id, t.second, t.third)
            if (am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.first, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.first, pi)
        }
        sp.edit().putStringSet("ids", wanted.keys.map { it.toString() }.toSet()).apply()
    }

    // ---------- Odgovori i događaji ----------

    suspend fun respond(ev: EventEntity, response: String) {
        api.respond(ev, response)
        db.events().upsert(listOf(ev.copy(selfResponse = response)))
    }

    // ---------- Prilozi ----------

    private fun safeName(s: String) = s.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "prilog" }

    /** Preuzima prilog u privremenu mapu aplikacije za prikaz. */
    suspend fun fetchAttachment(acc: String, a: Attachment): Pair<File, String> {
        val isDoc = a.mime.startsWith("application/vnd.google-apps")
        val name = safeName(a.title) + if (isDoc && !a.title.endsWith(".pdf")) ".pdf" else ""
        val file = File(ctx.cacheDir, "attachments/${a.fileId.ifBlank { a.title.hashCode().toString() }}/$name")
        if (file.exists() && file.length() > 0) return file to (if (isDoc) "application/pdf" else a.mime)
        val mime = api.downloadDriveFile(acc, a.fileId, a.mime, file)
        return file to mime
    }

    /** Sprema prilog u javnu mapu Preuzimanja (Download/gWork). */
    suspend fun saveToDownloads(acc: String, a: Attachment): String = withContext(Dispatchers.IO) {
        val (file, mime) = fetchAttachment(acc, a)
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, file.name)
            put(MediaStore.Downloads.MIME_TYPE, mime)
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/gWork")
        }
        val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("Spremanje nije uspjelo")
        ctx.contentResolver.openOutputStream(uri)!!.use { out -> file.inputStream().use { it.copyTo(out) } }
        file.name
    }

    /** Dodaje novi račun (nakon uspješne prijave) s prvom slobodnom bojom. */
    fun addAccount(id: String) {
        prefs.update { s ->
            if (s.accounts.any { it.id == id }) s
            else {
                val used = s.accounts.map { it.color }.toSet()
                val color = AccountPalette.firstOrNull { it !in used } ?: AccountPalette[s.accounts.size % AccountPalette.size]
                s.copy(accounts = s.accounts + AccountInfo(id, color))
            }
        }
    }

    /** Uklanja račun i sve njegove lokalne podatke s ovog telefona. */
    suspend fun removeAccount(id: String) = withContext(Dispatchers.IO) {
        auth.signOut(id)
        db.events().deleteAccount(id)
        db.calendars().deleteAccount(id)
        db.keywords().clear()
        prefs.update { s -> s.copy(accounts = s.accounts.filter { it.id != id }, hiddenCalendars = s.hiddenCalendars.filterNot { it.startsWith("$id|") }.toSet()) }
        rematchKeywords()
    }

    /** Prebacuje račune sa starije verzije (jedan račun) u novi popis. */
    fun migrateAccounts() {
        val ids = auth.accountIds()
        val known = prefs.value.accounts.map { it.id }.toSet()
        ids.filter { it !in known }.forEach { addAccount(it) }
    }

    companion object {
        private val WHEN = DateTimeFormatter.ofPattern("EEE d. MMM, HH:mm", Locale("hr"))
        fun fmtWhen(ms: Long): String = WHEN.format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()))
    }
}
