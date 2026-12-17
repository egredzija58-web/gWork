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

    suspend fun calendars(acc: String): List<CalendarEntity> {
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
