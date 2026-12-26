package com.egredzija.gwork.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.egredzija.gwork.data.EventEntity
import com.egredzija.gwork.repo
import com.egredzija.gwork.ui.theme.LocalAdw
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID

/** Zahtjev da kalendar prikaže i istakne događaj (npr. nakon spremanja podsjetnika). */
object UiBus {
    val focusEvent = MutableStateFlow<String?>(null)
    /** Događaj koji je poslala druga aplikacija; preuzima ga ekran „Novi događaj”. */
    var draft: EventDraft? = null
}

fun guessMime(name: String): String =
    MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase()) ?: "application/octet-stream"

private fun displayName(ctx: Context, uri: Uri): String =
    runCatching {
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull() ?: "datoteka_${System.currentTimeMillis()}"

/** Kopira odabranu datoteku u mapu aplikacije (da ostane dostupna i kad je original obrisan). */
suspend fun copyIntoApp(ctx: Context, uri: Uri, dir: File): File = withContext(Dispatchers.IO) {
    dir.mkdirs()
    val name = displayName(ctx, uri).replace(Regex("[\\\\/:*?\"<>|]"), "_")
    val out = File(dir, "${UUID.randomUUID().toString().take(6)}_$name")
    ctx.contentResolver.openInputStream(uri)!!.use { inp -> out.outputStream().use { inp.copyTo(it) } }
    out
}

fun File.prettyName(): String = name.substringAfter('_', name)

/** Tipke Slika / Kamera / Datoteka i popis dodanih datoteka. */
@Composable
fun AttachmentPicker(files: MutableList<File>, dir: File) {
    val ctx = LocalContext.current
    val c = LocalAdw.current
    val scope = rememberCoroutineScope()
    var cameraFile by remember { mutableStateOf<File?>(null) }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { runCatching { copyIntoApp(ctx, uri, dir) }.onSuccess { files += it } }
    }
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { runCatching { copyIntoApp(ctx, uri, dir) }.onSuccess { files += it } }
    }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = cameraFile
        if (ok && f != null && f.length() > 0) files += f else f?.delete()
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PickButton(Icons.Outlined.Image, "Slika", Modifier.weight(1f)) {
                pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            PickButton(Icons.Outlined.PhotoCamera, "Kamera", Modifier.weight(1f)) {
                dir.mkdirs()
                val f = File(dir, "${UUID.randomUUID().toString().take(6)}_foto_${System.currentTimeMillis()}.jpg")
                cameraFile = f
                takePhoto.launch(FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f))
            }
            PickButton(Icons.Outlined.AttachFile, "Datoteka", Modifier.weight(1f)) {
                pickFile.launch(arrayOf("*/*"))
            }
        }
        files.toList().forEach { f ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(c.button).padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val ext = f.name.substringAfterLast('.', "").uppercase().take(4).ifBlank { "DAT" }
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(c.accent.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                    Text(ext, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = c.accentText)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(f.prettyName(), fontSize = 14.sp, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("%.1f MB".format(f.length() / 1_048_576.0), fontSize = 12.sp, color = c.dim)
                }
                IconBtn(Icons.Filled.Close, "Ukloni ${f.prettyName()}", tint = c.dim) { files.remove(f) }
            }
        }
    }
}

@Composable
private fun PickButton(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalAdw.current
    Row(
        modifier.height(44.dp).clip(RoundedCornerShape(10.dp)).background(c.button).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = c.text, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.text)
    }
}

/** Ploča odozdo: osobni podsjetnik na događaj, s vremenom, napomenom i prilozima. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReminderSheet(e: EventEntity, onDismiss: () -> Unit, onSaved: (Long) -> Unit) {
    val ctx = LocalContext.current
    val repo = ctx.repo
    val c = LocalAdw.current
    val scope = rememberCoroutineScope()
    val zoneId = ZoneId.systemDefault()
    val now = System.currentTimeMillis()
    val start = e.startMs
    val startDate = start.toDate()
    val presets = listOf(
        "15 min prije" to start - 15 * 60_000,
        "1 sat prije" to start - 60 * 60_000,
        "Dan prije u 19:00" to startDate.minusDays(1).atTime(19, 0).atZone(zoneId).toInstant().toEpochMilli(),
        "Ujutro u 7:00" to startDate.atTime(7, 0).atZone(zoneId).toInstant().toEpochMilli(),
    ).filter { it.second > now && it.second <= start }
    var at by remember { mutableStateOf(presets.firstOrNull { it.first.startsWith("Dan prije") }?.second ?: presets.firstOrNull()?.second ?: (now + 60 * 60_000)) }
    var label by remember { mutableStateOf(presets.firstOrNull { it.second == at }?.first ?: "Prilagođeno") }
    var note by remember { mutableStateOf("") }
    val files = remember { mutableStateListOf<File>() }
    var saving by remember { mutableStateOf(false) }
    val dir = File(ctx.filesDir, "reminder_files")
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val atLdt = at.toLdt()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = c.header) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column {
                Text("Želiš li podsjetnik?", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = c.text)
                Text("${e.title} · ${fmtDateShort(startDate)}${if (e.allDay) "" else ", " + fmtTime(start)}", fontSize = 14.sp, color = c.dim, maxLines = 2)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { (l, v) ->
                    val on = v == at
                    Text(
                        l, fontSize = 14.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (on) Color.White else c.text,
                        modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(if (on) c.accent else c.button)
                            .clickable { at = v; label = l }.padding(horizontal = 12.dp, vertical = 9.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Datum", fontSize = 12.sp, color = c.dim)
                    FieldButton(fmtDateShort(atLdt.toLocalDate())) {
                        showDateWheel(atLdt.toLocalDate()) { nd ->
                            at = atLdt.with(nd).atZone(zoneId).toInstant().toEpochMilli(); label = "Prilagođeno"
                        }
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Vrijeme", fontSize = 12.sp, color = c.dim)
                    FieldButton(fmtTime(atLdt)) {
                        showTimeWheel(atLdt.hour, atLdt.minute) { h, min ->
                            at = atLdt.withHour(h).withMinute(min).atZone(zoneId).toInstant().toEpochMilli(); label = "Prilagođeno"
                        }
                    }
                }
            }
            OutlinedTextField(note, { note = it }, label = { Text("Napomena (neobavezno)") }, placeholder = { Text("npr. ponijeti alat i nacrt") }, modifier = Modifier.fillMaxWidth())
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Prilozi (neobavezno)", fontSize = 12.sp, color = c.dim)
                AttachmentPicker(files, dir)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Lock, null, tint = c.dim, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("Vidiš ga samo ti, ne upisuje se u Google kalendar.", fontSize = 13.sp, color = c.dim)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton("Odustani", Modifier.weight(1f), primary = false) {
                    files.forEach { it.delete() }; onDismiss()
                }
                PillButton(if (saving) "Spremam…" else "Spremi podsjetnik", Modifier.weight(1f), primary = true, enabled = !saving && at > System.currentTimeMillis()) {
                    saving = true
                    scope.launch {
                        repo.addReminder(e.key, at, label, note.trim(), files.map { it.absolutePath })
                        onSaved(at)
                    }
                }
            }
        }
    }
}

@Composable
fun FieldButton(text: String, onClick: () -> Unit) {
    val c = LocalAdw.current
    Box(
        Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(10.dp)).background(c.button).clickable(onClick = onClick).padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) { Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.text) }
}

@Composable
fun PillButton(text: String, modifier: Modifier = Modifier, primary: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val c = LocalAdw.current
    Box(
        modifier.height(46.dp).clip(RoundedCornerShape(23.dp))
            .background(if (!enabled) mix(c.card, c.text, 0.12f) else if (primary) c.accent else mix(c.header, c.text, 0.1f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (!enabled) c.dim else if (primary) Color.White else c.text, textAlign = TextAlign.Center)
    }
}

/** Ploča za tipku +: novi događaj ili podsjetnik na postojeći događaj. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlusSheet(onDismiss: () -> Unit, newEvent: () -> Unit, reminderForExisting: () -> Unit) {
    val c = LocalAdw.current
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.header) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Što želiš dodati?", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = c.text, modifier = Modifier.padding(start = 4.dp))
            PlusOption(Icons.Filled.Add, c.accent, "Novi događaj", "Upisuje se u Google kalendar", newEvent)
            PlusOption(Icons.Outlined.NotificationsNone, Color(0xFF3584E4), "Podsjetnik na postojeći događaj", "Odabereš događaj iz kalendara · vidiš ga samo ti", reminderForExisting)
            PillButton("Odustani", Modifier.fillMaxWidth(), primary = false, onClick = onDismiss)
        }
    }
}

@Composable
private fun PlusOption(icon: ImageVector, bg: Color, title: String, sub: String, onClick: () -> Unit) {
    val c = LocalAdw.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.button).clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.text)
            Text(sub, fontSize = 13.sp, color = c.dim)
        }
    }
}

sealed interface SyncUi {
    data object Busy : SyncUi
    data object Done : SyncUi
    data class Failed(val msg: String) : SyncUi
}

/** Mali prozor: vrteći krug dok traje sinkronizacija, zatim zelena kvačica koja sama nestane. */
@Composable
fun SyncDialog(state: SyncUi, onClose: () -> Unit) {
    val c = LocalAdw.current
    LaunchedEffect(state) { if (state is SyncUi.Done) { delay(1200); onClose() } }
    Dialog(onDismissRequest = { if (state !is SyncUi.Busy) onClose() }) {
        Column(
            Modifier.width(230.dp).clip(RoundedCornerShape(20.dp)).background(c.header).padding(horizontal = 20.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (state) {
                SyncUi.Busy -> {
                    CircularProgressIndicator(Modifier.size(56.dp), color = c.accent, strokeWidth = 5.dp, trackColor = c.button)
                    Text("Sinkronizacija…", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.text)
                    Text("Dohvaćam kalendare s Googlea", fontSize = 13.sp, color = c.dim, textAlign = TextAlign.Center)
                }
                SyncUi.Done -> {
                    var shown by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) { shown = true }
                    val s by animateFloatAsState(if (shown) 1f else 0.5f, label = "pop")
                    Box(Modifier.size(56.dp).scale(s).clip(CircleShape).background(c.successBg), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    Text("Sinkronizirano", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.text)
                }
                is SyncUi.Failed -> {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(c.destructive), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Close, null, tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    Text("Sinkronizacija nije uspjela", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.text, textAlign = TextAlign.Center)
                    Text(state.msg, fontSize = 13.sp, color = c.dim, textAlign = TextAlign.Center, maxLines = 4)
                    PillButton("Zatvori", Modifier.fillMaxWidth(), primary = false, onClick = onClose)
                }
            }
        }
    }
}

/** Prozor „Novosti”: što se promijenilo u kalendaru; dodir vodi na događaj. */
@Composable
fun NewsDialog(
    items: List<com.egredzija.gwork.data.NewsItem>,
    title: String,
    accounts: List<com.egredzija.gwork.data.AccountInfo>,
    onOpen: (com.egredzija.gwork.data.NewsItem) -> Unit,
    onMarkSeen: (List<Long>) -> Unit,
    onClear: (List<Long>) -> Unit,
    onClose: () -> Unit,
) {
    val c = LocalAdw.current
    fun accOf(n: com.egredzija.gwork.data.NewsItem) = n.account ?: n.eventKey?.substringBefore('|')
    // null = popis mailova; "kw" = ključne riječi; "other" = bez računa; inače id računa
    var filter by remember { mutableStateOf<String?>(null) }
    val shown = when (filter) {
        null -> items
        "kw" -> items.filter { it.kind == com.egredzija.gwork.data.NotifKind.KEYWORD.name }
        "other" -> items.filter { n -> accounts.none { it.id == accOf(n) } }
        else -> items.filter { accOf(it) == filter }
    }
    Dialog(onDismissRequest = onClose, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.82f).clip(RoundedCornerShape(22.dp)).background(c.header).padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Naslov (u pod-popisu s tipkom natrag)
            Row(Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (filter != null) {
                    Box(Modifier.size(42.dp).clip(CircleShape).clickable { filter = null }, contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Natrag", tint = c.text)
                    }
                } else Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        when (filter) { null -> title; "kw" -> "Ključne riječi"; "other" -> "Ostalo"; else -> filter!! },
                        fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    if (filter != null) Text("${shown.size} ${if (shown.size == 1) "novost" else "novosti"}", fontSize = 13.sp, color = c.dim)
                }
            }

            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
                if (filter == null) {
                    // ---- Popis mailova ----
                    if (items.isEmpty()) Text("Nema novosti.", fontSize = 15.sp, color = c.dim, modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp))
                    Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        accounts.forEach { a ->
                            val list = items.filter { accOf(it) == a.id }
                            NewsGroupRow(a.id, Color(a.color), null, list.size, list.count { !it.seen }) { filter = a.id }
                        }
                        val other = items.filter { n -> accounts.none { it.id == accOf(n) } }
                        if (other.isNotEmpty()) NewsGroupRow("Ostalo", c.dim, null, other.size, other.count { !it.seen }) { filter = "other" }
                        val kw = items.filter { it.kind == com.egredzija.gwork.data.NotifKind.KEYWORD.name }
                        Spacer(Modifier.height(4.dp))
                        NewsGroupRow("Ključne riječi", Color(0xFF9141AC), "#", kw.size, kw.count { !it.seen }) { filter = "kw" }
                    }
                } else {
                    // ---- Novosti odabrane skupine ----
                    if (shown.isEmpty()) Text("Nema novosti.", fontSize = 15.sp, color = c.dim, modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp))
                    shown.forEach { n ->
                        val kind = runCatching { com.egredzija.gwork.data.NotifKind.valueOf(n.kind) }.getOrNull()
                        val dot = when (kind) {
                            com.egredzija.gwork.data.NotifKind.NEW_EVENT -> c.successBg
                            com.egredzija.gwork.data.NotifKind.CHANGE -> c.accent
                            com.egredzija.gwork.data.NotifKind.REMOVED -> c.errorBg
                            com.egredzija.gwork.data.NotifKind.INVITE -> Color(0xFF3584E4)
                            com.egredzija.gwork.data.NotifKind.KEYWORD -> Color(0xFF9141AC)
                            else -> c.dim
                        }
                        Row(
                            Modifier.fillMaxWidth().clickable(enabled = n.eventKey != null) { onOpen(n) }
                                .background(if (!n.seen) c.accent.copy(alpha = 0.08f) else Color.Transparent)
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(dot))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(n.title, fontSize = 15.sp, fontWeight = if (n.seen) FontWeight.Normal else FontWeight.Bold, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(n.text, fontSize = 13.sp, color = c.dim, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                Text(
                                    java.time.Instant.ofEpochMilli(n.at).atZone(java.time.ZoneId.systemDefault())
                                        .format(java.time.format.DateTimeFormatter.ofPattern("d.M. 'u' HH:mm")) +
                                        (if (filter == "kw") " · " + (accOf(n) ?: "") else ""),
                                    fontSize = 11.sp, color = c.faint, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (n.eventKey != null) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = c.dim)
                        }
                    }
                }
            }

            if (shown.isNotEmpty()) Row(Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton(if (filter == null) "Počisti sve" else "Počisti", Modifier.weight(1f), primary = false) { onClear(shown.map { it.id }) }
                if (shown.any { !it.seen }) PillButton("Označi pročitano", Modifier.weight(1f), primary = false) { onMarkSeen(shown.filter { !it.seen }.map { it.id }) }
            }
            PillButton("Zatvori", Modifier.fillMaxWidth().padding(horizontal = 18.dp), primary = true, onClick = onClose)
        }
    }
}

@Composable
private fun NewsGroupRow(text: String, color: Color, glyph: String?, count: Int, unseen: Int, onClick: () -> Unit) {
    val c = LocalAdw.current
    Row(
        Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(14.dp)).background(c.card).clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Text(glyph ?: text.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (count == 0) "Nema novosti" else "$count ${if (count == 1) "novost" else "novosti"}", fontSize = 12.sp, color = c.dim)
        }
        if (unseen > 0) Box(
            Modifier.clip(RoundedCornerShape(10.dp)).background(c.errorBg).padding(horizontal = 7.dp, vertical = 2.dp),
        ) { Text("$unseen", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.width(6.dp))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = c.dim)
    }
}


/** Mala narančasta oznaka „!” za događaje s osobnim podsjetnikom. */
@Composable
fun ReminderMark(modifier: Modifier = Modifier, small: Boolean = false) {
    val c = LocalAdw.current
    Box(
        modifier.size(if (small) 12.dp else 18.dp).clip(CircleShape).background(c.accent),
        contentAlignment = Alignment.Center,
    ) { Text("!", color = Color.White, fontSize = if (small) 9.sp else 12.sp, fontWeight = FontWeight.ExtraBold, lineHeight = if (small) 10.sp else 13.sp) }
}

/** Dugi pritisak na dan: podsjetnik na događaj tog dana ili novi događaj (uz izbor računa). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DaySheet(
    day: java.time.LocalDate, events: List<EventEntity>, colorOf: (EventEntity) -> Color,
    accounts: List<com.egredzija.gwork.data.AccountInfo>,
    onDismiss: () -> Unit, onReminder: (EventEntity) -> Unit, onNewEvent: (String?) -> Unit,
) {
    val c = LocalAdw.current
    val remKeys = LocalReminderKeys.current
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.header) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(fmtDayLong(day), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = c.text, modifier = Modifier.padding(start = 4.dp))
            if (events.isNotEmpty()) {
                Text("Podsjetnik na događaj ovog dana", fontSize = 13.sp, color = c.dim, modifier = Modifier.padding(start = 4.dp))
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.button)) {
                    events.forEach { e ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onReminder(e) }.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(colorOf(e)))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(e.title, fontSize = 15.sp, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (e.allDay) "Cijeli dan" else fmtTime(e.startMs), fontSize = 13.sp, color = c.dim)
                            }
                            if (e.key in remKeys) ReminderMark()
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Outlined.NotificationsNone, "Podsjetnik", tint = c.accentText)
                        }
                    }
                }
            }
            if (accounts.isNotEmpty()) Text("Novi događaj", fontSize = 13.sp, color = c.dim, modifier = Modifier.padding(start = 4.dp))
            if (accounts.isEmpty()) {
                // Uređivanje je isključeno za sve račune.
            } else if (accounts.size > 1) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.button)) {
                    accounts.forEach { a ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onNewEvent(a.id) }.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(32.dp).clip(CircleShape).background(Color(a.color)), contentAlignment = Alignment.Center) {
                                Text(a.id.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Novi događaj", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                                Text(a.id, fontSize = 13.sp, color = c.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Filled.Add, null, tint = c.accentText)
                        }
                    }
                }
            } else {
                PillButton("Novi događaj", Modifier.fillMaxWidth(), primary = true) { onNewEvent(accounts.firstOrNull()?.id) }
            }
            PillButton("Odustani", Modifier.fillMaxWidth(), primary = false, onClick = onDismiss)
        }
    }
}


/** Dugi pritisak na događaj: podsjetnik, otvaranje, novi događaj tog dana ili brisanje. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventActionSheet(
    e: EventEntity, color: Color, canDelete: Boolean,
    onDismiss: () -> Unit, onOpen: () -> Unit, onReminder: () -> Unit, onNewEvent: () -> Unit, onDelete: () -> Unit,
) {
    val c = LocalAdw.current
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.header) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp)) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(color))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(e.title, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(fmtDayLong(e.startMs.toDate()) + if (e.allDay) " · cijeli dan" else " · " + fmtTime(e.startMs), fontSize = 13.sp, color = c.dim)
                }
            }
            ActionLine(Icons.Outlined.NotificationsNone, "Postavi podsjetnik", c.text, onReminder)
            ActionLine(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Otvori događaj", c.text, onOpen)
            ActionLine(Icons.Filled.Add, "Novi događaj ovog dana", c.text, onNewEvent)
            if (canDelete) ActionLine(Icons.Filled.Close, "Obriši događaj", c.destructive, onDelete)
            PillButton("Odustani", Modifier.fillMaxWidth(), primary = false, onClick = onDismiss)
        }
    }
}

@Composable
private fun ActionLine(icon: ImageVector, text: String, color: Color, onClick: () -> Unit) {
    val c = LocalAdw.current
    Row(
        Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(12.dp)).background(c.button).clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

// ---------------- Sudionik: kopiraj adresu / pošalji mail ----------------

/** Otvori aplikaciju za e-poštu s upisanim primateljima i naslovom. */
fun mailTo(ctx: Context, emails: List<String>, subject: String) {
    val to = emails.filter { it.isNotBlank() }.distinct()
    if (to.isEmpty()) return
    val i = android.content.Intent(android.content.Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
        putExtra(android.content.Intent.EXTRA_EMAIL, to.toTypedArray())
        putExtra(android.content.Intent.EXTRA_SUBJECT, subject)
    }
    runCatching { ctx.startActivity(android.content.Intent.createChooser(i, "Pošalji mail").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { android.widget.Toast.makeText(ctx, com.egredzija.gwork.ui.I18n.t("Nema aplikacije za e-poštu"), android.widget.Toast.LENGTH_SHORT).show() }
}

/** Kopiraj tekst u međuspremnik i kratko potvrdi. */
fun copyText(ctx: Context, label: String, text: String, toast: String) {
    val cm = ctx.getSystemService(android.content.ClipboardManager::class.java)
    cm.setPrimaryClip(android.content.ClipData.newPlainText(label, text))
    // Android 13+ sam prikaže potvrdu kopiranja.
    if (android.os.Build.VERSION.SDK_INT < 33) android.widget.Toast.makeText(ctx, I18n.t(toast), android.widget.Toast.LENGTH_SHORT).show()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonSheet(name: String, email: String, subject: String, onDismiss: () -> Unit) {
    val c = LocalAdw.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.header) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.8f)), contentAlignment = Alignment.Center) {
                    Text(name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(name, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (email != name) Text(email, fontSize = 14.sp, color = c.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            ActionLine(Icons.Outlined.Email, "Pošalji mail", c.text) { onDismiss(); mailTo(ctx, listOf(email), subject) }
            ActionLine(Icons.Outlined.ContentCopy, "Kopiraj adresu", c.text) {
                copyText(ctx, "E-pošta", email, "Adresa kopirana"); onDismiss()
            }
        }
    }
}
