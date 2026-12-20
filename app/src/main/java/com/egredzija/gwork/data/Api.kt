package com.egredzija.gwork.data

import com.egredzija.gwork.auth.AuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class ApiException(val code: Int, msg: String) : Exception(msg)

/** Izravni pozivi Google Calendar i Drive REST API-ja. */
class Api(private val auth: AuthManager) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
    private val base = "https://www.googleapis.com/calendar/v3"
    private val json = "application/json; charset=utf-8".toMediaType()

    private suspend fun call(acc: String, build: Request.Builder): String = withContext(Dispatchers.IO) {
        val token = auth.accessToken(acc)
        val req = build.header("Authorization", "Bearer $token").build()
        http.newCall(req).execute().use { r ->
            val body = r.body?.string() ?: ""
            if (!r.isSuccessful) {
                val msg = runCatching {
                    val err = JSONObject(body).getJSONObject("error")
                    val first = err.optJSONArray("errors")?.optJSONObject(0)
                    listOfNotNull(err.optString("message").ifBlank { null }, first?.optString("reason")?.ifBlank { null }).joinToString(" · ")
                }.getOrDefault(body.take(200))
                throw ApiException(r.code, "Google ${r.code}: $msg")
            }
            body
        }
    }

    // ================= Microsoft Graph (Outlook kalendar) =================
    private val graph = "https://graph.microsoft.com/v1.0"

    private suspend fun msCall(acc: String, build: Request.Builder): String = withContext(Dispatchers.IO) {
        val token = auth.accessToken(acc)
        val req = build.header("Authorization", "Bearer $token").header("Prefer", "outlook.timezone=\"UTC\"").build()
        http.newCall(req).execute().use { r ->
            val body = r.body?.string() ?: ""
            if (!r.isSuccessful) {
                val msg = runCatching { JSONObject(body).getJSONObject("error").optString("message") }.getOrDefault(body.take(200))
                throw ApiException(r.code, "Microsoft ${r.code}: $msg")
            }
            body
        }
    }

    private suspend fun msCalendars(acc: String): List<CalendarEntity> {
        val out = mutableListOf<CalendarEntity>()
        var url: String? = "$graph/me/calendars?\$top=100"
        while (url != null) {
            val o = JSONObject(msCall(acc, Request.Builder().url(url)))
            val items = o.optJSONArray("value") ?: JSONArray()
            for (i in 0 until items.length()) {
                val c = items.getJSONObject(i)
                val hex = c.optString("hexColor").ifBlank { "#0078D4" }
                out += CalendarEntity(
                    id = acc + "|" + c.getString("id"),
                    accountId = acc,
                    gId = c.getString("id"),
                    summary = c.optString("name", "Kalendar"),
                    color = parseColor(hex),
                    accessRole = if (c.optBoolean("canEdit")) (if (c.optBoolean("isDefaultCalendar")) "owner" else "writer") else "reader",
                    primary = c.optBoolean("isDefaultCalendar", false),
                    defaultReminders = "[15]",
                )
            }
            url = o.optString("@odata.nextLink").ifBlank { null }
        }
        return out
    }

    private suspend fun msEvents(cal: CalendarEntity, from: Instant, to: Instant): List<EventEntity> {
        val out = mutableListOf<EventEntity>()
        val acc = cal.accountId
        var url: String? = "$graph/me/calendars/${enc(cal.gId)}/calendarView".toHttpUrl().newBuilder()
            .addQueryParameter("startDateTime", from.toString())
            .addQueryParameter("endDateTime", to.toString())
            .addQueryParameter("\$top", "500")
            .build().toString()
        while (url != null) {
            val o = JSONObject(msCall(acc, Request.Builder().url(url)))
            val items = o.optJSONArray("value") ?: JSONArray()
            for (i in 0 until items.length()) parseMsEvent(acc, cal.gId, items.getJSONObject(i))?.let { out += it }
            url = o.optString("@odata.nextLink").ifBlank { null }
        }
        return out
    }

    private fun parseMsEvent(acc: String, calendarId: String, e: JSONObject): EventEntity? {
        val id = e.optString("id").ifBlank { return null }
        if (e.optBoolean("isCancelled")) return null
        val zone = ZoneId.systemDefault()
        val allDay = e.optBoolean("isAllDay")
        fun ms(o: JSONObject?): Long {
            val dt = o?.optString("dateTime").orEmpty().ifBlank { return 0L }.take(19)
            val ldt = java.time.LocalDateTime.parse(dt)
            return if (allDay) ldt.toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
            else ldt.atOffset(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val isOrg = e.optBoolean("isOrganizer")
        val resp = e.optJSONObject("responseStatus")?.optString("response").orEmpty()
        val self = when (resp) {
            "accepted" -> "accepted"
            "tentativelyAccepted" -> "tentative"
            "declined" -> "declined"
            "notResponded", "none" -> if (isOrg) null else "needsAction"
            else -> null
        }
        val org = e.optJSONObject("organizer")?.optJSONObject("emailAddress")
        val atts = JSONArray()
        val src = e.optJSONArray("attendees") ?: JSONArray()
        for (i in 0 until src.length()) {
            val a = src.getJSONObject(i)
            val ea = a.optJSONObject("emailAddress")
            val email = ea?.optString("address").orEmpty()
            val r = when (a.optJSONObject("status")?.optString("response")) {
                "accepted" -> "accepted"; "tentativelyAccepted" -> "tentative"; "declined" -> "declined"; else -> "needsAction"
            }
            atts.put(JSONObject().put("email", email).put("displayName", ea?.optString("name").orEmpty())
                .put("responseStatus", r).put("self", email.equals(acc, ignoreCase = true))
                .put("organizer", email.equals(org?.optString("address"), ignoreCase = true)))
        }
        val body = e.optJSONObject("body")
        val desc = if (body?.optString("contentType") == "html") body.optString("content") else body?.optString("content").orEmpty()
        return EventEntity(
            key = "$acc|$calendarId|$id",
            calendarId = "$acc|$calendarId",
            accountId = acc,
            gCalendarId = calendarId,
            eventId = id,
            title = e.optString("subject").ifBlank { "(bez naslova)" },
            description = if (desc.isBlank()) e.optString("bodyPreview") else desc,
            location = e.optJSONObject("location")?.optString("displayName").orEmpty(),
            startMs = ms(e.optJSONObject("start")),
            endMs = ms(e.optJSONObject("end")),
            allDay = allDay,
            status = "confirmed",
            selfResponse = self,
            organizerName = org?.optString("name")?.ifBlank { org.optString("address") } ?: "",
            organizerSelf = isOrg,
            attendeesJson = atts.toString(),
            attachmentsJson = "[]",
            meetLink = e.optJSONObject("onlineMeeting")?.optString("joinUrl").orEmpty(),
            htmlLink = e.optString("webLink"),
            updated = e.optString("lastModifiedDateTime"),
            keyword = null,
            colorId = null,
            reminders = if (e.optBoolean("isReminderOn")) "[${e.optInt("reminderMinutesBeforeStart", 15)}]" else "[]",
        )
    }

    suspend fun calendars(acc: String): List<CalendarEntity> {
        if (auth.isMicrosoft(acc)) return msCalendars(acc)
        val out = mutableListOf<CalendarEntity>()
        var page: String? = null
        do {
            val url = "$base/users/me/calendarList".toHttpUrl().newBuilder()
                .addQueryParameter("maxResults", "250")
                .apply { page?.let { addQueryParameter("pageToken", it) } }
                .build()
            val o = JSONObject(call(acc, Request.Builder().url(url)))
            val items = o.optJSONArray("items") ?: JSONArray()
            for (i in 0 until items.length()) {
                val c = items.getJSONObject(i)
                out += CalendarEntity(
                    id = acc + "|" + c.getString("id"),
                    accountId = acc,
                    gId = c.getString("id"),
                    summary = c.optString("summaryOverride").ifBlank { c.optString("summary", c.getString("id")) },
                    color = parseColor(c.optString("backgroundColor", "#3584e4")),
                    accessRole = c.optString("accessRole", "reader"),
                    primary = c.optBoolean("primary", false),
                    defaultReminders = popupMinutes(c.optJSONArray("defaultReminders")),
                )
            }
            page = o.optString("nextPageToken").ifBlank { null }
        } while (page != null)
        return out
    }

    suspend fun events(cal: CalendarEntity, from: Instant, to: Instant): List<EventEntity> {
        if (auth.isMicrosoft(cal.accountId)) return msEvents(cal, from, to)
        val calendarId = cal.gId
        val out = mutableListOf<EventEntity>()
        var page: String? = null
        do {
            val url = "$base/calendars/${enc(calendarId)}/events".toHttpUrl().newBuilder()
                .addQueryParameter("timeMin", from.toString())
                .addQueryParameter("timeMax", to.toString())
                .addQueryParameter("singleEvents", "true")
                .addQueryParameter("showDeleted", "false")
                .addQueryParameter("maxResults", "2500")
                .apply { page?.let { addQueryParameter("pageToken", it) } }
                .build()
            val o = JSONObject(call(cal.accountId, Request.Builder().url(url)))
            val items = o.optJSONArray("items") ?: JSONArray()
            for (i in 0 until items.length()) parseEvent(cal.accountId, calendarId, items.getJSONObject(i))?.let { out += it }
            page = o.optString("nextPageToken").ifBlank { null }
        } while (page != null)
        return out
    }

    /** Šalje tvoj odgovor (accepted/tentative/declined) organizatoru. */
    suspend fun respond(ev: EventEntity, response: String) {
        if (auth.isMicrosoft(ev.accountId)) {
            val action = when (response) { "accepted" -> "accept"; "tentative" -> "tentativelyAccept"; else -> "decline" }
            val body = JSONObject().put("sendResponse", true).toString().toRequestBody(json)
            msCall(ev.accountId, Request.Builder().url("$graph/me/events/${enc(ev.eventId)}/$action").post(body))
            return
        }
        val attendees = JSONArray(ev.attendeesJson)
        for (i in 0 until attendees.length()) {
            val a = attendees.getJSONObject(i)
            if (a.optBoolean("self")) a.put("responseStatus", response)
        }
        val body = JSONObject().put("attendees", attendees).toString().toRequestBody(json)
        val url = "$base/calendars/${enc(ev.gCalendarId)}/events/${enc(ev.eventId)}?sendUpdates=all"
        call(ev.accountId, Request.Builder().url(url).patch(body))
    }

    suspend fun createEvent(
        cal: CalendarEntity, title: String, location: String, description: String,
        allDay: Boolean, start: java.time.LocalDateTime, end: java.time.LocalDateTime,
        attachments: JSONArray = JSONArray(),
        colorId: String? = null,
    ) {
        val zone = ZoneId.systemDefault()
        if (auth.isMicrosoft(cal.accountId)) {
            val iso = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
            fun pt(t: java.time.LocalDateTime) = JSONObject().put("dateTime", iso.format(t)).put("timeZone", "UTC")
            val s0 = if (allDay) start.toLocalDate().atStartOfDay() else start.atZone(zone).withZoneSameInstant(ZoneId.of("UTC")).toLocalDateTime()
            val e0 = if (allDay) end.toLocalDate().plusDays(1).atStartOfDay() else end.atZone(zone).withZoneSameInstant(ZoneId.of("UTC")).toLocalDateTime()
            val o = JSONObject()
                .put("subject", title)
                .put("body", JSONObject().put("contentType", "text").put("content", description))
                .put("location", JSONObject().put("displayName", location))
                .put("isAllDay", allDay)
                .put("start", if (allDay) JSONObject().put("dateTime", iso.format(s0)).put("timeZone", zone.id) else pt(s0))
                .put("end", if (allDay) JSONObject().put("dateTime", iso.format(e0)).put("timeZone", zone.id) else pt(e0))
            msCall(cal.accountId, Request.Builder().url("$graph/me/calendars/${enc(cal.gId)}/events").post(o.toString().toRequestBody(json)))
            return
        }
        fun point(t: java.time.LocalDateTime, isEnd: Boolean): JSONObject =
            if (allDay) JSONObject().put("date", (if (isEnd) t.toLocalDate().plusDays(1) else t.toLocalDate()).toString())
            else JSONObject().put("dateTime", RFC3339.format(t.atZone(zone).toOffsetDateTime().withNano(0))).put("timeZone", zone.id)
        val o = JSONObject()
            .put("summary", title)
            .put("location", location)
            .put("description", description)
            .put("start", point(start, false))
            .put("end", point(end, true))
        if (attachments.length() > 0) o.put("attachments", attachments)
        if (colorId != null) o.put("colorId", colorId)
        call(cal.accountId, Request.Builder().url("$base/calendars/${enc(cal.gId)}/events?supportsAttachments=true").post(o.toString().toRequestBody(json)))
    }

    /** Sprema datoteku na Google Drive računa i vraća podatke za prilog događaja. */
    suspend fun uploadToDrive(acc: String, file: File, mime: String): JSONObject {
        if (auth.isMicrosoft(acc)) throw ApiException(400, "Prilozi za Outlook kalendar još nisu podržani")
        val meta = JSONObject().put("name", file.name).toString()
        val body = MultipartBody.Builder().setType("multipart/related".toMediaType())
            .addPart(meta.toRequestBody(json))
            .addPart(file.asRequestBody(mime.toMediaType()))
            .build()
        val url = "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,mimeType,webViewLink,iconLink"
        val r = try {
            JSONObject(call(acc, Request.Builder().url(url).post(body)))
        } catch (e: ApiException) {
            if (e.code == 403 || e.code == 401) throw ApiException(e.code, "Nema dopuštenja za spremanje na Google Drive. U Postavkama → Računi → ⋮ odaberi „Obnovi prijavu” i ostavi sve kvačice.")
            throw e
        }
        return JSONObject()
            .put("fileUrl", "https://drive.google.com/open?id=" + r.optString("id"))
            .put("title", r.optString("name", file.name))
            .put("mimeType", r.optString("mimeType", mime))
            .put("fileId", r.optString("id"))
    }

    suspend fun deleteEvent(ev: EventEntity) {
        if (auth.isMicrosoft(ev.accountId)) {
            msCall(ev.accountId, Request.Builder().url("$graph/me/events/${enc(ev.eventId)}").delete()); return
        }
        call(ev.accountId, Request.Builder().url("$base/calendars/${enc(ev.gCalendarId)}/events/${enc(ev.eventId)}").delete())
    }

    /** Preuzima Drive datoteku (Google dokumente izvozi u PDF). Vraća stvarni MIME tip. */
    suspend fun downloadDriveFile(acc: String, fileId: String, mime: String, target: File): String = withContext(Dispatchers.IO) {
        val isGoogleDoc = mime.startsWith("application/vnd.google-apps")
        val url = if (isGoogleDoc)
            "https://www.googleapis.com/drive/v3/files/${enc(fileId)}/export?mimeType=application%2Fpdf"
        else
            "https://www.googleapis.com/drive/v3/files/${enc(fileId)}?alt=media&supportsAllDrives=true"
        val token = auth.accessToken(acc)
        val req = Request.Builder().url(url).header("Authorization", "Bearer $token").build()
        http.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw ApiException(r.code, if (r.code == 403 || r.code == 401) "Nema dopuštenja za Google Drive. Ukloni i ponovno dodaj račun te ostavi sve kvačice označene." else "Preuzimanje nije uspjelo (${r.code})")
            target.parentFile?.mkdirs()
            target.outputStream().use { out -> r.body!!.byteStream().copyTo(out) }
        }
        if (isGoogleDoc) "application/pdf" else mime
    }

    companion object {
        /** RFC 3339 sa sekundama, npr. 2026-12-23T20:00:00+01:00 (Google odbija oblik bez sekundi). */
        val RFC3339: java.time.format.DateTimeFormatter = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX")

        fun enc(s: String): String = java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")

        fun popupMinutes(a: JSONArray?): String {
            val out = JSONArray()
            if (a != null) for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                if (o.optString("method", "popup") == "popup") out.put(o.optInt("minutes", 10))
            }
            return out.toString()
        }

        fun parseColor(hex: String): Long = runCatching {
            0xFF000000 or hex.removePrefix("#").toLong(16)
        }.getOrDefault(0xFF3584E4)

        fun parseEvent(acc: String, calendarId: String, e: JSONObject): EventEntity? {
            val id = e.optString("id").ifBlank { return null }
            val zone = ZoneId.systemDefault()
            val s = e.optJSONObject("start") ?: return null
            val en = e.optJSONObject("end") ?: s
            val allDay = s.has("date") && !s.has("dateTime")
            fun ms(o: JSONObject): Long =
                if (o.has("dateTime")) OffsetDateTime.parse(o.getString("dateTime")).toInstant().toEpochMilli()
                else LocalDate.parse(o.getString("date")).atStartOfDay(zone).toInstant().toEpochMilli()
            val attendees = e.optJSONArray("attendees") ?: JSONArray()
            var self: String? = null
            for (i in 0 until attendees.length()) {
                val a = attendees.getJSONObject(i)
                if (a.optBoolean("self")) self = a.optString("responseStatus", "needsAction")
            }
            val org = e.optJSONObject("organizer")
            var meet = e.optString("hangoutLink")
            if (meet.isBlank()) {
                val eps = e.optJSONObject("conferenceData")?.optJSONArray("entryPoints")
                if (eps != null) for (i in 0 until eps.length()) {
                    val ep = eps.getJSONObject(i)
                    if (ep.optString("entryPointType") == "video") { meet = ep.optString("uri"); break }
                }
            }
            return EventEntity(
                key = "$acc|$calendarId|$id",
                calendarId = "$acc|$calendarId",
                accountId = acc,
                gCalendarId = calendarId,
                eventId = id,
                title = e.optString("summary").ifBlank { "(bez naslova)" },
                description = e.optString("description"),
                location = e.optString("location"),
                startMs = ms(s),
                endMs = ms(en),
                allDay = allDay,
                status = e.optString("status", "confirmed"),
                selfResponse = self,
                organizerName = org?.optString("displayName")?.ifBlank { org.optString("email") } ?: "",
                organizerSelf = org?.optBoolean("self") ?: false,
                attendeesJson = attendees.toString(),
                attachmentsJson = (e.optJSONArray("attachments") ?: JSONArray()).toString(),
                meetLink = meet,
                htmlLink = e.optString("htmlLink"),
                updated = e.optString("updated"),
                keyword = null,
                colorId = e.optString("colorId").ifBlank { null },
                reminders = e.optJSONObject("reminders").let { r ->
                    if (r == null || r.optBoolean("useDefault", true)) "default" else popupMinutes(r.optJSONArray("overrides"))
                },
            )
        }
    }
}
