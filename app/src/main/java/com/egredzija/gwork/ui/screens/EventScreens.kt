package com.egredzija.gwork.ui.screens

import android.app.DatePickerDialog
import com.egredzija.gwork.ui.showTimeWheel
import com.egredzija.gwork.ui.showDateWheel
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.text.Html
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Email
import com.egredzija.gwork.ui.PersonSheet
import com.egredzija.gwork.ui.mailTo
import com.egredzija.gwork.ui.copyText
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import com.egredzija.gwork.ui.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.egredzija.gwork.data.Attachment
import com.egredzija.gwork.data.EventEntity
import com.egredzija.gwork.data.attachments
import com.egredzija.gwork.data.attendees
import com.egredzija.gwork.repo
import com.egredzija.gwork.ui.ActionRow
import com.egredzija.gwork.ui.AdwSwitch
import com.egredzija.gwork.ui.BackBtn
import com.egredzija.gwork.ui.BoxedList
import com.egredzija.gwork.ui.Chip
import com.egredzija.gwork.ui.ColorDot
import com.egredzija.gwork.ui.FlatButton
import com.egredzija.gwork.ui.HeaderBar
import com.egredzija.gwork.ui.IconBtn
import com.egredzija.gwork.ui.PagePadding
import com.egredzija.gwork.ui.RowSeparator
import com.egredzija.gwork.ui.SectionTitle
import com.egredzija.gwork.ui.Segmented
import com.egredzija.gwork.ui.SuggestedButton
import com.egredzija.gwork.ui.colorMap
import com.egredzija.gwork.ui.eventColor
import com.egredzija.gwork.ui.nameMap
import com.egredzija.gwork.ui.fmtDateShort
import com.egredzija.gwork.ui.fmtDayLong
import com.egredzija.gwork.ui.fmtTime
import com.egredzija.gwork.ui.responseLabel
import com.egredzija.gwork.ui.startMs
import com.egredzija.gwork.ui.theme.LocalAdw
import com.egredzija.gwork.ui.timeLabel
import com.egredzija.gwork.ui.toDate
import com.egredzija.gwork.ui.toLdt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

fun openUrl(ctx: Context, url: String) {
    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    catch (e: ActivityNotFoundException) { Toast.makeText(ctx, com.egredzija.gwork.ui.I18n.t("Nema aplikacije za otvaranje"), Toast.LENGTH_SHORT).show() }
}

fun openFileExternally(ctx: Context, file: File, mime: String) {
    val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file)
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(ctx, com.egredzija.gwork.ui.I18n.t("Nema aplikacije za ovu vrstu datoteke"), Toast.LENGTH_SHORT).show()
    }
}

private fun kindOf(a: Attachment): Triple<String, Color, Color> = when {
    a.mime.contains("pdf") -> Triple("PDF", Color(0x1FE01B24), Color(0xFFC01C28))
    a.mime.startsWith("image") -> Triple("IMG", Color(0x243584E4), Color(0xFF1C5FB8))
    a.mime.contains("spreadsheet") || a.mime.contains("excel") -> Triple("XLS", Color(0x262EC27E), Color(0xFF1B7A4F))
    a.mime.contains("document") || a.mime.contains("word") -> Triple("DOC", Color(0x243584E4), Color(0xFF1C5FB8))
    a.mime.contains("presentation") -> Triple("PPT", Color(0x26E66100), Color(0xFF8A3A00))
    else -> Triple("DAT", Color(0x1A000006), Color(0xFF66666B))
}

@Composable
fun EventDetailScreen(key: String, back: () -> Unit, openAttachment: (Int) -> Unit) {
    val ctx = LocalContext.current
    val repo = ctx.repo
    val c = LocalAdw.current
    val scope = rememberCoroutineScope()
    val ev by remember(key) { repo.db.events().byKey(key) }.collectAsState(initial = null)
    val reminders by remember(key) { repo.db.reminders().forEvent(key) }.collectAsState(initial = emptyList())
    val cals by repo.db.calendars().all().collectAsState(initial = emptyList())
    val settings by repo.prefs.state.collectAsState()
    var menu by remember { mutableStateOf(false) }
    var addReminder by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var busyDownload by remember { mutableStateOf(false) }

    val e = ev
    Column(Modifier.fillMaxSize().background(c.window)) {
        HeaderBar(
            "Događaj",
            start = { BackBtn(back) },
            end = {
                Box {
                    IconBtn(Icons.Filled.MoreVert, "Više") { menu = true }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        if (e != null && e.htmlLink.isNotBlank()) DropdownMenuItem(text = { Text("Otvori u Google kalendaru") }, onClick = { menu = false; openUrl(ctx, e.htmlLink) })
                        val cal = cals.firstOrNull { it.id == e?.calendarId }
                        if (cal != null && (cal.accessRole == "owner" || cal.accessRole == "writer") && com.egredzija.gwork.ui.canEditAccount(e?.accountId, settings))
                            DropdownMenuItem(text = { Text("Obriši događaj") }, onClick = { menu = false; confirmDelete = true })
                    }
                }
            },
        )
        if (e == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Događaj nije pronađen", color = c.dim) }
            return@Column
        }
        val cal = cals.firstOrNull { it.id == e.calendarId }
        val color = com.egredzija.gwork.ui.evColor(e, colorMap(cals, settings))
        val account = settings.accounts.firstOrNull { it.id == e.accountId }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(PagePadding),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            // Naslov
            Column(Modifier.padding(horizontal = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ColorDot(color, 10.dp); Spacer(Modifier.size(8.dp))
                    Text(cal?.summary ?: "", fontSize = 13.sp, color = c.dim)
                }
                if (account != null && settings.accounts.size > 1) Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(Color(account.color)))
                    Spacer(Modifier.size(8.dp))
                    Text(account.id, fontSize = 13.sp, color = c.dim)
                }
                Text(e.title, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = c.text, lineHeight = 29.sp)
                val sd = e.startMs.toDate()
                val ed = (if (e.allDay) e.endMs - 1 else e.endMs).toDate()
                Text(if (sd == ed) fmtDayLong(sd) + " ${sd.year}." else "${fmtDateShort(sd)} – ${fmtDateShort(ed)}", fontSize = 15.sp, color = c.text)
                Text(e.timeLabel(), fontSize = 15.sp, color = c.dim)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (com.egredzija.gwork.ui.confirmedFor(e, settings)) Chip("Potvrdio si", c.success, c.success.copy(alpha = 0.15f), Icons.Filled.Check)
                    if (e.selfResponse == "needsAction") Chip("Čeka tvoj odgovor", c.accentText, c.accent.copy(alpha = 0.14f))
                    if (e.keyword != null) Chip("Ključna riječ: ${e.keyword}", c.accentText, c.accent.copy(alpha = 0.14f), Icons.Outlined.Search)
                }
            }

            // Odgovor
            if (e.selfResponse != null && !e.organizerSelf && com.egredzija.gwork.ui.canEditAccount(e.accountId, settings)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("Tvoj odgovor")
                    Segmented(
                        listOf("accepted" to "Da", "tentative" to "Možda", "declined" to "Ne"),
                        selected = e.selfResponse,
                    ) { r ->
                        scope.launch {
                            runCatching { repo.respond(e, r) }
                                .onFailure { Toast.makeText(ctx, it.message, Toast.LENGTH_LONG).show() }
                        }
                    }
                    Text("Promjena se šalje organizatoru.", fontSize = 13.sp, color = c.dim, modifier = Modifier.padding(horizontal = 6.dp))
                }
            }

            // Osobni podsjetnici
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Lock, null, tint = c.text, modifier = Modifier.size(16.dp)); Spacer(Modifier.size(6.dp))
                    Text("Moji podsjetnici", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.text)
                }
                BoxedList {
                    reminders.forEach { r ->
                        ActionRow(
                            title = r.triggerAt.toLdt().let { "${fmtDateShort(it.toLocalDate())} u ${fmtTime(it)}" },
                            subtitle = listOf(r.label, r.note).filter { it.isNotBlank() }.joinToString(" · "),
                            leading = { Icon(Icons.Outlined.NotificationsNone, null, tint = c.text) },
                            trailing = { IconBtn(Icons.Filled.Close, "Ukloni podsjetnik", tint = c.dim) { scope.launch { repo.deleteReminder(r.id) } } },
                        )
                        val rf = remember(r.files) { runCatching { org.json.JSONArray(r.files).let { a -> List(a.length()) { File(a.getString(it)) } } }.getOrDefault(emptyList()).filter { it.exists() } }
                        rf.forEach { f ->
                            Row(
                                Modifier.fillMaxWidth().clickable { openFileExternally(ctx, f, com.egredzija.gwork.ui.guessMime(f.name)) }.padding(start = 50.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Outlined.AttachFile, null, tint = c.dim, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(f.name.substringAfter('_', f.name), fontSize = 14.sp, color = c.accentText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        RowSeparator()
                    }
                    ActionRow(
                        "Dodaj podsjetnik", titleColor = c.accentText,
                        leading = { Icon(Icons.Filled.Add, null, tint = c.accentText) },
                        onClick = { addReminder = true },
                    )
                }
                Text("Vidiš ih samo ti, u ovoj aplikaciji na ovom telefonu. Ne spremaju se u Google kalendar.",
                    fontSize = 13.sp, color = c.dim, modifier = Modifier.padding(horizontal = 6.dp))
            }

            // Detalji
            if (e.location.isNotBlank() || e.meetLink.isNotBlank() || e.organizerName.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("Detalji")
                    BoxedList {
                        var first = true
                        if (e.location.isNotBlank()) {
                            first = false
                            ActionRow(e.location, "Otvori u kartama", leading = { Icon(Icons.Outlined.Place, null, tint = c.text) },
                                onClick = { openUrl(ctx, "geo:0,0?q=" + Uri.encode(e.location)) })
                        }
                        if (e.meetLink.isNotBlank()) {
                            if (!first) RowSeparator(); first = false
                            ActionRow("Videopoziv", e.meetLink.removePrefix("https://"), leading = { Icon(Icons.Outlined.Videocam, null, tint = c.text) },
                                trailing = { FlatButton("Pridruži se") { openUrl(ctx, e.meetLink) } })
                        }
                        if (e.organizerName.isNotBlank()) {
                            if (!first) RowSeparator()
                            ActionRow(e.organizerName, "Organizator", leading = { Icon(Icons.Outlined.Person, null, tint = c.text) })
                        }
                    }
                }
            }

            // Sudionici
            val people = e.attendees()
            var person by remember { mutableStateOf<com.egredzija.gwork.data.Attendee?>(null) }
            if (people.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("Sudionici (${people.size})")
                    BoxedList {
                        people.forEachIndexed { i, p ->
                            if (i > 0) RowSeparator()
                            val showEmail = p.email.isNotBlank() && p.email != p.name
                            ActionRow(
                                title = if (p.self) "Ti" else p.name,
                                subtitle = listOfNotNull(if (p.organizer) "Organizator" else null, if (showEmail) p.email else null)
                                    .joinToString(" · ").ifBlank { null },
                                onClick = if (!p.self && p.email.isNotBlank()) ({ person = p }) else null,
                                leading = {
                                    Box(Modifier.size(32.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.8f)), contentAlignment = Alignment.Center) {
                                        Text(p.name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                },
                                trailing = {
                                    Text(responseLabel(p.response), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                        color = when (p.response) { "accepted" -> c.success; "declined" -> c.destructive; else -> c.dim })
                                },
                            )
                        }
                    }
                    val others = people.filter { !it.self && it.email.isNotBlank() }.map { it.email }
                    if (others.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PillAction(Icons.Outlined.Email, if (others.size > 1) "Mail svima" else "Pošalji mail", Modifier.weight(1f)) {
                                mailTo(ctx, others, e.title)
                            }
                            PillAction(Icons.Outlined.ContentCopy, if (others.size > 1) "Kopiraj adrese" else "Kopiraj adresu", Modifier.weight(1f)) {
                                copyText(ctx, "E-pošta", others.joinToString(", "), if (others.size > 1) "Adrese kopirane" else "Adresa kopirana")
                            }
                        }
                    }
                }
            }
            person?.let { p -> PersonSheet(p.name, p.email, e.title) { person = null } }

            // Opis
            if (e.description.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("Opis")
                    BoxedList {
                        val text = remember(e.description) {
                            Html.fromHtml(e.description, Html.FROM_HTML_MODE_COMPACT).toString().trim()
                        }
                        Text(text, fontSize = 15.sp, color = c.text, lineHeight = 22.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp))
                    }
                }
            }

            // Prilozi
            val files = e.attachments()
            if (files.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("Prilozi (${files.size})") {
                        if (busyDownload) CircularProgressIndicator(Modifier.size(20.dp), color = c.accent, strokeWidth = 2.dp)
                        else FlatButton("Preuzmi sve") {
                            scope.launch {
                                busyDownload = true
                                var ok = 0
                                files.filter { it.fileId.isNotBlank() }.forEach { a -> if (runCatching { repo.saveToDownloads(e.accountId, a) }.isSuccess) ok++ }
                                busyDownload = false
                                Toast.makeText(ctx, com.egredzija.gwork.ui.I18n.t("Spremljeno u Preuzimanja/gWork: $ok"), Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                    BoxedList {
                        files.forEachIndexed { i, a ->
                            if (i > 0) RowSeparator()
                            val (label, bg, fg) = kindOf(a)
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Row(
                                    Modifier.weight(1f).clickable {
                                        if (a.fileId.isNotBlank()) openAttachment(i) else openUrl(ctx, a.fileUrl)
                                    }.padding(start = 14.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(bg), contentAlignment = Alignment.Center) {
                                        Text(label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(a.title, fontSize = 15.sp, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(if (a.mime.startsWith("application/vnd.google-apps")) "Google dokument · otvara se kao PDF" else a.mime.substringAfter('/').uppercase(),
                                            fontSize = 13.sp, color = c.dim, maxLines = 1)
                                    }
                                }
                                if (a.fileId.isNotBlank()) Box(Modifier.padding(6.dp)) {
                                    IconBtn(Icons.Outlined.Download, "Preuzmi ${a.title}") {
                                        scope.launch {
                                            runCatching { repo.saveToDownloads(e.accountId, a) }
                                                .onSuccess { Toast.makeText(ctx, com.egredzija.gwork.ui.I18n.t("Spremljeno u Preuzimanja/gWork"), Toast.LENGTH_SHORT).show() }
                                                .onFailure { Toast.makeText(ctx, it.message, Toast.LENGTH_LONG).show() }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (addReminder) ReminderDialog(e, onDismiss = { addReminder = false }) { at, label ->
            addReminder = false
            scope.launch { repo.addReminder(e.key, at, label) }
        }
        if (confirmDelete) AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Obrisati događaj?") },
            text = { Text("Događaj „${e.title}” bit će obrisan iz Google kalendara za sve koji ga vide.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    scope.launch {
                        runCatching { repo.api.deleteEvent(e); repo.sync() }
                            .onSuccess { back() }
                            .onFailure { Toast.makeText(ctx, it.message, Toast.LENGTH_LONG).show() }
                    }
                }) { Text("Obriši", color = c.destructive) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Odustani") } },
        )
    }
}

@Composable
private fun ReminderDialog(e: EventEntity, onDismiss: () -> Unit, onPick: (Long, String) -> Unit) {
    val ctx = LocalContext.current
    val zoneId = ZoneId.systemDefault()
    val start = e.startMs
    val dayBefore19 = e.startMs.toDate().minusDays(1).atTime(19, 0).atZone(zoneId).toInstant().toEpochMilli()
    val presets = listOf(
        "U trenutku početka" to start,
        "15 min prije" to start - 15 * 60_000,
        "1 sat prije" to start - 60 * 60_000,
        "Dan prije u 19:00" to dayBefore19,
    ).filter { it.second > System.currentTimeMillis() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novi osobni podsjetnik") },
        text = {
            Column {
                presets.forEach { (label, at) ->
                    Text(label, fontSize = 16.sp, modifier = Modifier.fillMaxWidth().clickable { onPick(at, label) }.padding(vertical = 12.dp))
                }
                Text("Odaberi datum i vrijeme…", fontSize = 16.sp, color = LocalAdw.current.accentText,
                    modifier = Modifier.fillMaxWidth().clickable {
                        val now = LocalDateTime.now()
                        showDateWheel(now.toLocalDate()) { nd ->
                            showTimeWheel(now.hour, now.minute) { h, min ->
                                val at = nd.atTime(h, min).atZone(zoneId).toInstant().toEpochMilli()
                                onPick(at, "Prilagođeno")
                            }
                        }
                    }.padding(vertical = 12.dp))
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Odustani") } },
    )
}

// ---------------- Pregled priloga ----------------

@Composable
fun AttachmentScreen(key: String, index: Int, back: () -> Unit) {
    val ctx = LocalContext.current
    val repo = ctx.repo
    val c = LocalAdw.current
    val scope = rememberCoroutineScope()
    val ev by remember(key) { repo.db.events().byKey(key) }.collectAsState(initial = null)
    val att = ev?.attachments()?.getOrNull(index)
    var file by remember { mutableStateOf<Pair<File, String>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var pages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var image by remember { mutableStateOf<Bitmap?>(null) }
    val snack = remember { SnackbarHostState() }
    val screenW = ctx.resources.displayMetrics.widthPixels

    LaunchedEffect(att) {
        val a = att ?: return@LaunchedEffect
        val acc = ev?.accountId ?: return@LaunchedEffect
        try {
            val f = repo.fetchAttachment(acc, a)
            file = f
            withContext(Dispatchers.IO) {
                if (f.second.contains("pdf")) {
                    ParcelFileDescriptor.open(f.first, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { r ->
                            val list = mutableListOf<Bitmap>()
                            for (i in 0 until minOf(r.pageCount, 50)) {
                                r.openPage(i).use { p ->
                                    val w = screenW
                                    val h = (w.toFloat() * p.height / p.width).toInt()
                                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                    bmp.eraseColor(android.graphics.Color.WHITE)
                                    p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    list += bmp
                                }
                            }
                            pages = list
                        }
                    }
                } else if (f.second.startsWith("image")) {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(f.first.path, opts)
                    var sample = 1
                    while (opts.outWidth / sample > 2 * screenW) sample *= 2
                    image = BitmapFactory.decodeFile(f.first.path, BitmapFactory.Options().apply { inSampleSize = sample })
                }
            }
        } catch (ex: Exception) {
            error = ex.message ?: "Prilog nije moguće otvoriti"
        }
    }

    fun download() {
        val a = att ?: return
        val acc = ev?.accountId ?: return
        scope.launch {
            runCatching { repo.saveToDownloads(acc, a) }
                .onSuccess { snack.showSnackbar("Spremljeno u Preuzimanja/gWork") }
                .onFailure { snack.showSnackbar(it.message ?: "Greška") }
        }
    }

    Box(Modifier.fillMaxSize().background(if (c.dark) Color(0xFF1D1D20) else Color(0xFFE8E8EB))) {
        Column(Modifier.fillMaxSize()) {
            var menu by remember { mutableStateOf(false) }
            HeaderBar(
                att?.title ?: "Prilog",
                subtitle = when {
                    pages.isNotEmpty() -> "${pages.size} str."
                    file != null -> file!!.second.substringAfter('/').uppercase()
                    else -> "Učitavanje…"
                },
                start = { BackBtn(back) },
                end = {
                    IconBtn(Icons.Outlined.Download, "Preuzmi") { download() }
                    Box {
                        IconBtn(Icons.Filled.MoreVert, "Više") { menu = true }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("Otvori u drugoj aplikaciji") }, onClick = {
                                menu = false; file?.let { openFileExternally(ctx, it.first, it.second) }
                            })
                            if (att?.fileUrl?.isNotBlank() == true) DropdownMenuItem(text = { Text("Otvori na Google Driveu") }, onClick = {
                                menu = false; openUrl(ctx, att?.fileUrl ?: "")
                            })
                        }
                    }
                },
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    error != null -> Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(error!!, color = c.text, fontSize = 15.sp)
                        Spacer(Modifier.height(12.dp))
                        if (att?.fileUrl?.isNotBlank() == true) FlatButton("Otvori u pregledniku") { openUrl(ctx, att?.fileUrl ?: "") }
                    }
                    pages.isNotEmpty() -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 10.dp)) {
                        items(pages) { bmp ->
                            Image(bmp.asImageBitmap(), null, Modifier.fillMaxWidth().aspectRatio(bmp.width.toFloat() / bmp.height), contentScale = ContentScale.FillWidth)
                        }
                    }
                    image != null -> Image(image!!.asImageBitmap(), att?.title, Modifier.fillMaxSize().padding(8.dp), contentScale = ContentScale.Fit)
                    file != null -> Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Ovu vrstu datoteke nije moguće prikazati unutar aplikacije.", color = c.text, fontSize = 15.sp)
                        Spacer(Modifier.height(12.dp))
                        FlatButton("Otvori u drugoj aplikaciji") { openFileExternally(ctx, file!!.first, file!!.second) }
                    }
                    else -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = c.accent)
                }
            }
            Row(
                Modifier.fillMaxWidth().background(c.header).navigationBarsPadding().padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.End,
            ) { SuggestedButton("Preuzmi", pill = true) { download() } }
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp))
    }
}

// ---------------- Novi događaj ----------------

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun NewEventScreen(day: Long?, account: String?, back: () -> Unit) {
    val ctx = LocalContext.current
    val repo = ctx.repo
    val c = LocalAdw.current
    val scope = rememberCoroutineScope()
    val cals by repo.db.calendars().all().collectAsState(initial = emptyList())
    val settings by repo.prefs.state.collectAsState()
    val writableAll = cals.filter { (it.accessRole == "owner" || it.accessRole == "writer") && com.egredzija.gwork.ui.canEditAccount(it.accountId, settings) }
    // Najprije se bira mail koji kreira događaj.
    val accChoices = settings.accounts.filter { a -> writableAll.any { it.accountId == a.id } }
    var acc by remember { mutableStateOf(account) }
    if (acc == null && accChoices.size == 1) acc = accChoices.first().id
    val writable = if (acc != null) writableAll.filter { it.accountId == acc } else writableAll
    val names = nameMap(cals, settings)
    val colors = colorMap(cals, settings)
    val baseDay = day?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now()
    val nextHour = LocalTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0)
    // Podaci iz druge aplikacije („Dodaj u kalendar”) ili .ics datoteke
    val draft = remember { com.egredzija.gwork.ui.UiBus.draft.also { com.egredzija.gwork.ui.UiBus.draft = null } }
    var title by remember { mutableStateOf(draft?.title.orEmpty()) }
    var location by remember { mutableStateOf(draft?.location.orEmpty()) }
    var notes by remember { mutableStateOf(draft?.description.orEmpty()) }
    var allDay by remember { mutableStateOf(draft?.allDay ?: false) }
    var start by remember { mutableStateOf(draft?.start ?: baseDay.atTime(nextHour)) }
    var end by remember { mutableStateOf(draft?.end ?: (draft?.start ?: baseDay.atTime(nextHour)).plusHours(1)) }
    var calId by remember { mutableStateOf<String?>(null) }
    var calMenu by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    val files = remember { androidx.compose.runtime.mutableStateListOf<File>() }
    val uploadDir = File(ctx.cacheDir, "uploads")
    var colorId by remember { mutableStateOf<String?>(null) }
    var saveError by remember { mutableStateOf<String?>(null) }
    val cal = writable.firstOrNull { it.id == calId }
        ?: writable.firstOrNull { it.primary }
        ?: writable.firstOrNull { it.primary } ?: writable.firstOrNull()

    fun pickDate(t: LocalDateTime, set: (LocalDateTime) -> Unit) =
        showDateWheel(t.toLocalDate()) { nd -> set(t.with(nd)) }
    fun pickTime(t: LocalDateTime, set: (LocalDateTime) -> Unit) =
        showTimeWheel(t.hour, t.minute) { h, min -> set(t.withHour(h).withMinute(min)) }

    saveError?.let { msg ->
        AlertDialog(
            onDismissRequest = { saveError = null },
            title = { Text("Događaj nije spremljen") },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = { saveError = null }) { Text("U redu") } },
        )
    }
    if (acc == null && accChoices.size > 1) {
        Column(Modifier.fillMaxSize().background(c.window)) {
            HeaderBar("Novi događaj", start = { Box(Modifier.padding(start = 4.dp)) { FlatButton("Odustani", onClick = back) } })
            Column(Modifier.fillMaxSize().padding(PagePadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("S kojeg maila kreiraš događaj?", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = c.text, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
                accChoices.forEach { a ->
                    Row(
                        Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(14.dp)).background(c.card).clickable { acc = a.id; calId = null }.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(38.dp).clip(CircleShape).background(Color(a.color)), contentAlignment = Alignment.Center) {
                            Text(a.id.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.size(14.dp))
                        Text(a.id, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = c.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = c.dim)
                    }
                }
            }
        }
        return
    }
    Column(Modifier.fillMaxSize().background(c.window).imePadding()) {
        HeaderBar(
            "Novi događaj",
            start = { Box(Modifier.padding(start = 4.dp)) { FlatButton("Odustani", onClick = back) } },
            end = {
                Box(Modifier.padding(end = 4.dp)) {
                    SuggestedButton(if (saving) "Spremam…" else "Spremi", enabled = title.isNotBlank() && cal != null && !saving) {
                        saving = true
                        scope.launch {
                            runCatching {
                                val att = org.json.JSONArray()
                                files.forEach { f -> att.put(runCatching { repo.api.uploadToDrive(cal!!.accountId, f, com.egredzija.gwork.ui.guessMime(f.name).let { m -> if (m == "application/octet-stream") "application/octet-stream" else m }).put("title", f.name.substringAfter('_', f.name)) }.getOrElse { throw IllegalStateException("Prilog „${f.name.substringAfter('_', f.name)}” nije spremljen na Drive: ${it.message}") }) }
                                repo.api.createEvent(cal!!, title.trim(), location.trim(), notes.trim(), allDay, start, if (end.isAfter(start)) end else start.plusHours(1), att, colorId)
                                files.forEach { it.delete() }
                                repo.sync()
                            }.onSuccess { back() }.onFailure {
                                saving = false
                                saveError = it.message ?: "Nepoznata greška"
                            }
                        }
                    }
                }
            },
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(PagePadding),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            BoxedList {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Naslov") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(location, { location = it }, label = { Text("Lokacija") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle("Vrijeme")
                BoxedList {
                    ActionRow("Cijeli dan", trailing = { AdwSwitch(allDay) { allDay = it } }, onClick = { allDay = !allDay })
                    RowSeparator()
                    ActionRow("Početak", trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FlatButton(fmtDateShort(start.toLocalDate())) { pickDate(start) { n -> val d = java.time.Duration.between(start, end); start = n; end = n.plus(d) } }
                            if (!allDay) FlatButton(fmtTime(start)) { pickTime(start) { n -> val d = java.time.Duration.between(start, end); start = n; end = n.plus(d) } }
                        }
                    })
                    RowSeparator()
                    ActionRow("Završetak", trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FlatButton(fmtDateShort(end.toLocalDate())) { pickDate(end) { end = it } }
                            if (!allDay) FlatButton(fmtTime(end)) { pickTime(end) { end = it } }
                        }
                    })
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle("Prilozi")
                BoxedList {
                    Box(Modifier.padding(12.dp)) { com.egredzija.gwork.ui.AttachmentPicker(files, uploadDir) }
                }
                Text("Prilozi se spremaju na Google Drive računa i dodaju događaju, pa ih vide svi sudionici.",
                    fontSize = 13.sp, color = c.dim, modifier = Modifier.padding(horizontal = 6.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle("Detalji")
                BoxedList {
                    Box {
                        ActionRow("Kalendar", trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ColorDot(eventColor(colors[cal?.id ?: ""])); Spacer(Modifier.size(8.dp))
                                Text(cal?.let { names[it.id] } ?: "Nema kalendara za pisanje", color = c.dim, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }, onClick = { calMenu = true })
                        DropdownMenu(expanded = calMenu, onDismissRequest = { calMenu = false }) {
                            writable.forEach { w ->
                                DropdownMenuItem(text = { Text(names[w.id] ?: w.summary) }, leadingIcon = { ColorDot(eventColor(colors[w.id])) }, onClick = { calId = w.id; calMenu = false })
                            }
                        }
                    }
                    RowSeparator()
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Boja u kalendaru", fontSize = 15.sp, color = c.text)
                        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val calCol = eventColor(colors[cal?.id ?: ""])
                            ColorChoice(calCol, colorId == null, "Boja kalendara") { colorId = null }
                            com.egredzija.gwork.ui.EventPalette.forEach { (id, name, hex) ->
                                ColorChoice(Color(hex), colorId == id, name) { colorId = id }
                            }
                        }
                        Text(com.egredzija.gwork.ui.EventPalette.firstOrNull { it.first == colorId }?.second ?: "Boja kalendara", fontSize = 13.sp, color = c.dim)
                    }
                    RowSeparator()
                    Column(Modifier.padding(12.dp)) {
                        OutlinedTextField(notes, { notes = it }, label = { Text("Bilješke") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}


@Composable
private fun ColorChoice(color: Color, selected: Boolean, name: String, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            if (selected) Icon(Icons.Filled.Check, name, tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}


@Composable
private fun PillAction(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalAdw.current
    Row(
        modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(c.button).clickable(onClick = onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = c.text, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.text, maxLines = 1)
    }
}
