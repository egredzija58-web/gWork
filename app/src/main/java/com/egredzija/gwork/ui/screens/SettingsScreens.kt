package com.egredzija.gwork.ui.screens

import com.egredzija.gwork.ui.showTimeWheel
import android.content.Intent
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.egredzija.gwork.BuildConfig
import com.egredzija.gwork.data.NotifKind
import com.egredzija.gwork.data.NotifMode
import com.egredzija.gwork.data.ThemeMode
import com.egredzija.gwork.repo
import com.egredzija.gwork.sync.SyncWorker
import com.egredzija.gwork.ui.ActionRow
import com.egredzija.gwork.ui.BackBtn
import com.egredzija.gwork.ui.BoxedList
import com.egredzija.gwork.ui.ColorDot
import com.egredzija.gwork.ui.FlatButton
import com.egredzija.gwork.ui.HeaderBar
import com.egredzija.gwork.ui.IconBtn
import com.egredzija.gwork.ui.PagePadding
import com.egredzija.gwork.ui.RowSeparator
import com.egredzija.gwork.ui.SectionTitle
import com.egredzija.gwork.ui.SuggestedButton
import com.egredzija.gwork.ui.SwitchRow
import com.egredzija.gwork.ui.eventColor
import com.egredzija.gwork.ui.fmtTime
import com.egredzija.gwork.ui.theme.Accents
import com.egredzija.gwork.ui.theme.LocalAdw
import kotlinx.coroutines.launch

@Composable
private fun Chevron() = Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = LocalAdw.current.dim)

@Composable
private fun Page(title: String, back: () -> Unit, content: @Composable () -> Unit) {
    val c = LocalAdw.current
    Column(Modifier.fillMaxSize().background(c.window)) {
        HeaderBar(title, start = { BackBtn(back) })
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(PagePadding),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) { content() }
    }
}

@Composable
private fun Group(title: String? = null, footer: String? = null, trailing: @Composable () -> Unit = {}, content: @Composable () -> Unit) {
    val c = LocalAdw.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (title != null) SectionTitle(title) { trailing() }
        BoxedList { content() }
        if (footer != null) Text(footer, fontSize = 13.sp, color = c.dim, modifier = Modifier.padding(horizontal = 6.dp))
    }
}

private fun minutesLabel(m: Int) = "%02d:%02d".format(m / 60, m % 60)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(back: () -> Unit, openNotifications: () -> Unit, openKeywords: () -> Unit, addAccount: () -> Unit, signedOut: () -> Unit) {
    val ctx = LocalContext.current
    val repo = ctx.repo
    val c = LocalAdw.current
    val scope = rememberCoroutineScope()
    val s by repo.prefs.state.collectAsStateWithLifecycle()
    val cals by repo.db.calendars().all().collectAsState(initial = emptyList())
    val syncing by repo.syncing.collectAsState()
    var confirmOut by remember { mutableStateOf<String?>(null) }
    var colorFor by remember { mutableStateOf<String?>(null) }
    var markFor by remember { mutableStateOf<String?>(null) }
    var notifFor by remember { mutableStateOf<String?>(null) }
    var freqMenu by remember { mutableStateOf(false) }

    Page("Postavke", back) {
        Group("Računi", footer = "Svaki račun ostaje samo unutar gWorka. Dodirni boju za promjenu.") {
            s.accounts.forEachIndexed { i, a ->
                if (i > 0) RowSeparator()
                var menu by remember { mutableStateOf(false) }
                val count = cals.count { it.accountId == a.id }
                Box {
                    ActionRow(
                        a.id,
                        if (repo.auth.isSignedIn(a.id)) "$count kalendara" + if (!a.visible) " · skriveno" else "" else "Potrebna ponovna prijava",
                        leading = {
                            Box(
                                Modifier.size(40.dp).clip(CircleShape).background(Color(a.color)).clickable { colorFor = a.id },
                                contentAlignment = Alignment.Center,
                            ) { Text(a.id.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold) }
                        },
                        trailing = { IconBtn(Icons.Filled.MoreVert, "Mogućnosti računa") { menu = true } },
                        minHeight = 60.dp,
                        onClick = { menu = true },
                    )
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, modifier = Modifier) {
                        DropdownMenuItem(text = { Text("Promijeni boju") }, onClick = { menu = false; colorFor = a.id })
                        DropdownMenuItem(
                            text = { Text("Boja markiranja") },
                            trailingIcon = { if (a.markColor != 0L) Box(Modifier.size(14.dp).clip(CircleShape).background(Color(a.markColor))) },
                            onClick = { menu = false; markFor = a.id },
                        )
                        DropdownMenuItem(text = { Text(if (a.visible) "Sakrij događaje" else "Prikaži događaje") }, onClick = {
                            menu = false
                            repo.prefs.update { st -> st.copy(accounts = st.accounts.map { if (it.id == a.id) it.copy(visible = !it.visible) else it }) }
                        })
                        DropdownMenuItem(text = { Text(if (repo.auth.isSignedIn(a.id)) "Obnovi prijavu" else "Prijavi se ponovno") }, onClick = { menu = false; addAccount() })
                        DropdownMenuItem(text = { Text("Ukloni račun", color = c.destructive) }, onClick = { menu = false; confirmOut = a.id })
                    }
                }
            }
            if (s.accounts.isNotEmpty()) RowSeparator()
            ActionRow("Dodaj račun", titleColor = c.accentText, leading = { Icon(Icons.Filled.Add, null, tint = c.accentText) }, onClick = addAccount)
            if (s.accounts.size > 1) {
                RowSeparator()
                SwitchRow("Boji događaje bojom računa", "Inače se koristi boja kalendara", checked = s.colorByAccount) { on ->
                    repo.prefs.update { it.copy(colorByAccount = on) }
                }
            }
        }

        Group("Izgled") {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Tema", fontSize = 15.sp, color = c.text)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThemeMode.entries.forEach { m ->
                        val (l, r) = when (m) {
                            ThemeMode.SYSTEM -> Color(0xFFFAFAFB) to Color(0xFF242428)
                            ThemeMode.LIGHT -> Color(0xFFFAFAFB) to Color(0xFFFFFFFF)
                            ThemeMode.DARK -> Color(0xFF242428) to Color(0xFF36363A)
                        }
                        val on = s.theme == m
                        Column(Modifier.weight(1f).clickable { repo.prefs.update { it.copy(theme = m) }; com.egredzija.gwork.icon.DateIcon.refresh(ctx) }, horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(
                                Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(10.dp))
                                    .border(if (on) 3.dp else 1.dp, if (on) c.accent else c.separator, RoundedCornerShape(10.dp)),
                            ) {
                                Box(Modifier.weight(1f).fillMaxSize().background(l))
                                Box(Modifier.weight(1f).fillMaxSize().background(r))
                            }
                            Text(m.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.text, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
            RowSeparator()
            SwitchRow(
                "Ikona s datumom",
                "Ikona pokazuje današnji datum (tamna ili svijetla prema temi). Na nekim telefonima ikona pri promjeni nestane s početnog zaslona – tada je vrati iz ladice aplikacija ili koristi widget „gWork datum”.",
                checked = s.dateIcon,
            ) { on ->
                repo.prefs.update { it.copy(dateIcon = on) }
                com.egredzija.gwork.icon.DateIcon.refresh(ctx)
            }
            RowSeparator()
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Boja naglaska", fontSize = 15.sp, color = c.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Accents.forEach { (name, hex) ->
                        val on = s.accent == hex
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).clickable { repo.prefs.update { it.copy(accent = hex) } },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier.size(32.dp).clip(CircleShape).background(Color(hex))
                                    .then(if (on) Modifier.border(2.dp, c.text, CircleShape) else Modifier),
                                contentAlignment = Alignment.Center,
                            ) { if (on) Icon(Icons.Filled.Check, name, tint = Color.White, modifier = Modifier.size(18.dp)) }
                        }
                    }
                }
            }
        }

        Group("Općenito") {
            ActionRow("Obavijesti", s.notifMode.label + if (s.quietEnabled) " · tihi sati ${minutesLabel(s.quietFrom)}–${minutesLabel(s.quietTo)}" else "",
                trailing = { Chevron() }, onClick = openNotifications)
            RowSeparator()
            ActionRow("Ključne riječi", s.keywords.joinToString(", ").ifBlank { "Nijedna" }, trailing = { Chevron() }, onClick = openKeywords)
            RowSeparator()
            ActionRow("O aplikaciji gWork", "Inačica ${BuildConfig.VERSION_NAME}")
        }

        if (cals.isEmpty()) Group("Prikazani kalendari") { ActionRow("Još nema kalendara", "Pokreni sinkronizaciju") }
        s.accounts.forEach { a ->
            val list = cals.filter { it.accountId == a.id }
            if (list.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(Color(a.color)))
                    Spacer(Modifier.size(8.dp))
                    Text(if (s.accounts.size > 1) "Kalendari · ${a.short}" else "Prikazani kalendari", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.text)
                }
                BoxedList {
                    SwitchRow("Prikaži „Potvrđeno”", "Označava događaje koje si potvrdio s ovog računa", checked = a.confirmed) { on ->
                        repo.prefs.update { st -> st.copy(accounts = st.accounts.map { if (it.id == a.id) it.copy(confirmed = on) else it }) }
                    }
                    RowSeparator()
                    SwitchRow("Uređivanje", if (a.editable) "Možeš stvarati, brisati i odgovarati na događaje" else "Samo pregled – događaji se ne mogu mijenjati", checked = a.editable) { on ->
                        repo.prefs.update { st -> st.copy(accounts = st.accounts.map { if (it.id == a.id) it.copy(editable = on) else it }) }
                    }
                    RowSeparator()
                    SwitchRow("Ključne riječi", if (a.keywords) "Traži tvoje ključne riječi u događajima ovog računa" else "Ključne riječi se ovdje ne traže", checked = a.keywords) { on ->
                        repo.prefs.update { st -> st.copy(accounts = st.accounts.map { if (it.id == a.id) it.copy(keywords = on) else it }) }
                        scope.launch { repo.rematchKeywords() }
                    }
                    RowSeparator()
                    val offCount = a.notifOff.count { k -> AccountNotifKinds.any { it.name == k } }
                    ActionRow(
                        "Obavijesti",
                        when {
                            a.newsOnly && offCount > 0 -> "Samo u novostima · isključeno: $offCount"
                            a.newsOnly -> "Samo u novostima, bez obavijesti"
                            offCount > 0 -> "Uključeno, osim $offCount ${if (offCount == 1) "vrste" else "vrsta"}"
                            else -> "Sve uključeno"
                        },
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = c.dim) },
                        onClick = { notifFor = a.id },
                    )
                    list.forEachIndexed { i, cal ->
                        RowSeparator()
                        SwitchRow(cal.summary, checked = cal.id !in s.hiddenCalendars, leading = { ColorDot(eventColor(cal.color)) }) { on ->
                            repo.prefs.update { it.copy(hiddenCalendars = if (on) it.hiddenCalendars - cal.id else it.hiddenCalendars + cal.id) }
                        }
                    }
                }
            }
        }

        Group("Sinkronizacija", trailing = {
            FlatButton(if (syncing) "Sinkroniziram…" else "Sinkroniziraj sada") { scope.launch { repo.sync() } }
        }) {
            Box {
                ActionRow("Učestalost", trailing = {
                    Text(freqLabel(s.syncMinutes), color = c.dim, fontSize = 15.sp)
                }, onClick = { freqMenu = true })
                DropdownMenu(expanded = freqMenu, onDismissRequest = { freqMenu = false }) {
                    listOf(15, 30, 60, 120, 240, 0).forEach { m ->
                        DropdownMenuItem(text = { Text(freqLabel(m)) }, onClick = {
                            freqMenu = false
                            repo.prefs.update { it.copy(syncMinutes = m) }
                            SyncWorker.schedule(ctx, repo.prefs.value)
                            com.egredzija.gwork.sync.SyncAlarm.schedule(ctx, m)
                        })
                    }
                }
            }
            RowSeparator()
            SwitchRow("Sinkroniziraj pri otvaranju", "I pokaži što je novo", checked = s.syncOnOpen) { on ->
                repo.prefs.update { it.copy(syncOnOpen = on) }
            }
            RowSeparator()
            SwitchRow("Samo na Wi-Fi mreži", checked = s.wifiOnly) { on ->
                repo.prefs.update { it.copy(wifiOnly = on) }
                SyncWorker.schedule(ctx, repo.prefs.value)
            }
            if (s.syncMinutes > 0) {
                RowSeparator()
                // Osvježi stanje kad se korisnik vrati iz sistemskih postavki.
                var bgTick by remember { mutableStateOf(0) }
                androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { bgTick++ }
                val allowed = remember(bgTick) { com.egredzija.gwork.ui.isIgnoringBattery(ctx) }
                ActionRow(
                    "Rad u pozadini",
                    if (allowed) "Dopušteno – sinkronizacija radi i kad je aplikacija zatvorena"
                    else "Ograničeno štednjom baterije – dodirni i odaberi „Dopusti”",
                    trailing = {
                        Text(if (allowed) "✓" else "Dopusti", color = if (allowed) Color(0xFF2EC27E) else c.accentText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    },
                    onClick = { com.egredzija.gwork.ui.requestIgnoreBattery(ctx) },
                )
                RowSeparator()
                ActionRow("Postavke baterije za gWork", "Na nekim telefonima (OnePlus, OPPO, Xiaomi…) uključi i „Dopusti aktivnost u pozadini” ili „Automatsko pokretanje”",
                    onClick = { com.egredzija.gwork.ui.openAppDetails(ctx) })
                RowSeparator()
                val (bgAt, bgOk, bgErr) = remember(bgTick, s.lastSync) { com.egredzija.gwork.sync.BgLog.read(ctx) }
                ActionRow(
                    "Zadnja sinkronizacija u pozadini",
                    when {
                        bgAt == 0L -> "Još nije bilo"
                        bgOk -> java.time.Instant.ofEpochMilli(bgAt).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("d.M.  HH:mm")) + " · uspjela"
                        else -> java.time.Instant.ofEpochMilli(bgAt).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("d.M.  HH:mm")) + " · greška: " + (bgErr ?: "nepoznato")
                    },
                )
            }
        }
    }

    confirmOut?.let { id ->
        AlertDialog(
            onDismissRequest = { confirmOut = null },
            title = { Text("Ukloniti račun?") },
            text = { Text("Račun $id i njegovi događaji bit će uklonjeni s ovog telefona. Google kalendar ostaje netaknut.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmOut = null
                    scope.launch {
                        repo.removeAccount(id)
                        if (repo.activeAccounts().isEmpty()) { SyncWorker.cancel(ctx); signedOut() }
                    }
                }) { Text("Ukloni", color = c.destructive) }
            },
            dismissButton = { TextButton(onClick = { confirmOut = null }) { Text("Odustani") } },
        )
    }

    notifFor?.let { id ->
        s.accounts.firstOrNull { it.id == id }?.let { a -> AccountNotifSheet(a, onDismiss = { notifFor = null }) }
    }

    markFor?.let { id ->
        val current = s.accounts.firstOrNull { it.id == id }?.markColor ?: 0L
        fun setMark(v: Long) {
            repo.prefs.update { st -> st.copy(accounts = st.accounts.map { if (it.id == id) it.copy(markColor = v) else it }) }
            markFor = null
        }
        AlertDialog(
            onDismissRequest = { markFor = null },
            title = { Text("Boja markiranja") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(id, fontSize = 14.sp, color = c.dim)
                    Text("Dan u mreži kalendara bit će zaokružen ovom bojom kad na njemu imaš događaj koji si kreirao s ovog maila.", fontSize = 14.sp, color = c.text)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Accents.forEach { (name, hex) ->
                            Box(
                                Modifier.size(44.dp).clip(CircleShape).background(Color(hex)).clickable { setMark(hex) },
                                contentAlignment = Alignment.Center,
                            ) { if (hex == current) Icon(Icons.Filled.Check, name, tint = Color.White) }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (current == 0L) c.accent.copy(alpha = 0.18f) else c.button)
                            .clickable { setMark(0L) }.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Standardno (bez markiranja)", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.text, modifier = Modifier.weight(1f))
                        if (current == 0L) Icon(Icons.Filled.Check, null, tint = c.accentText)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { markFor = null }) { Text("Zatvori") } },
        )
    }

    colorFor?.let { id ->
        val current = s.accounts.firstOrNull { it.id == id }?.color
        AlertDialog(
            onDismissRequest = { colorFor = null },
            title = { Text("Boja računa") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(id, fontSize = 14.sp, color = c.dim)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Accents.forEach { (name, hex) ->
                            Box(
                                Modifier.size(44.dp).clip(CircleShape).background(Color(hex)).clickable {
                                    repo.prefs.update { st -> st.copy(accounts = st.accounts.map { if (it.id == id) it.copy(color = hex) else it }) }
                                    colorFor = null
                                },
                                contentAlignment = Alignment.Center,
                            ) { if (hex == current) Icon(Icons.Filled.Check, name, tint = Color.White) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { colorFor = null }) { Text("Zatvori") } },
        )
    }
}

@Composable
fun NotificationsScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    val repo = ctx.repo
    val c = LocalAdw.current
    val s by repo.prefs.state.collectAsStateWithLifecycle()

    fun pickTime(min: Int, set: (Int) -> Unit) =
        showTimeWheel(min / 60, min % 60) { h, m -> set(h * 60 + m) }

    Page("Obavijesti", back) {
        Group("Način prikaza") {
            NotifMode.entries.forEachIndexed { i, m ->
                if (i > 0) RowSeparator()
                val sub = when (m) {
                    NotifMode.SYSTEM -> "Android odlučuje kako prikazati"
                    NotifMode.BANNER -> "Iskače na vrhu i ostaje u popisu"
                    NotifMode.DOT -> "Bez banera i bez zvuka"
                    NotifMode.OFF -> "Nikakve obavijesti"
                }
                ActionRow(m.label, sub, leading = { Radio(s.notifMode == m) }, onClick = { repo.prefs.update { it.copy(notifMode = m) } })
            }
        }
        Group("Zvuk i vibracija", footer = "Vrijedi za način „Baner”. Kod „Prati postavke sustava” zvuk biraš u postavkama Androida.") {
            SwitchRow("Zvuk", checked = s.sound) { on -> repo.prefs.update { it.copy(sound = on) } }
            RowSeparator()
            SwitchRow("Vibracija", checked = s.vibration) { on -> repo.prefs.update { it.copy(vibration = on) } }
            RowSeparator()
            ActionRow("Sistemske postavke obavijesti", "Ton, zaključani zaslon, točkica", trailing = { Chevron() }, onClick = {
                ctx.startActivity(Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(AndroidSettings.EXTRA_APP_PACKAGE, ctx.packageName))
            })
        }
        Group("Po vrsti obavijesti", footer = "Svaka vrsta može imati svoj način. Ako ništa ne mijenjaš, prati gornji izbor.") {
            NotifKind.entries.forEachIndexed { i, k ->
                if (i > 0) RowSeparator()
                var open by remember { mutableStateOf(false) }
                Box {
                    ActionRow(k.label, k.sub, trailing = {
                        Text(s.kindModes[k]?.let { shortMode(it) } ?: "Kao gore", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.text,
                            modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(c.button).padding(horizontal = 9.dp, vertical = 5.dp))
                    }, minHeight = 60.dp, onClick = { open = true })
                    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        DropdownMenuItem(text = { Text("Kao gore") }, onClick = { open = false; repo.prefs.update { it.copy(kindModes = it.kindModes + (k to null)) } })
                        NotifMode.entries.forEach { m ->
                            DropdownMenuItem(text = { Text(m.label) }, onClick = { open = false; repo.prefs.update { it.copy(kindModes = it.kindModes + (k to m)) } })
                        }
                    }
                }
            }
        }
        Group("Jutarnji pregled", footer = "Svako jutro jedna obavijest s popisom današnjih događaja. Isključuje se gore pod „Jutarnji pregled”.") {
            ActionRow("Vrijeme", trailing = {
                FlatButton(minutesLabel(s.dailyTime)) { pickTime(s.dailyTime) { v -> repo.prefs.update { it.copy(dailyTime = v) }; repo.scheduleDaily() } }
            })
        }
        Group("Tihi sati", footer = "U tihim satima obavijesti se prikazuju samo kao točkica.") {
            SwitchRow("Utišaj noću", checked = s.quietEnabled) { on -> repo.prefs.update { it.copy(quietEnabled = on) } }
            RowSeparator()
            ActionRow("Od – do", trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FlatButton(minutesLabel(s.quietFrom)) { pickTime(s.quietFrom) { v -> repo.prefs.update { it.copy(quietFrom = v) } } }
                    FlatButton(minutesLabel(s.quietTo)) { pickTime(s.quietTo) { v -> repo.prefs.update { it.copy(quietTo = v) } } }
                }
            })
        }
    }
}

private fun shortMode(m: NotifMode) = when (m) {
    NotifMode.SYSTEM -> "Sustav"
    NotifMode.BANNER -> "Baner"
    NotifMode.DOT -> "Točkica"
    NotifMode.OFF -> "Isključeno"
}

@Composable
private fun Radio(on: Boolean) {
    val c = LocalAdw.current
    Box(
        Modifier.size(20.dp).clip(CircleShape)
            .then(if (on) Modifier.background(c.accent) else Modifier.border(2.dp, c.dim, CircleShape)),
        contentAlignment = Alignment.Center,
    ) { if (on) Box(Modifier.size(8.dp).clip(CircleShape).background(Color.White)) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeywordsScreen(back: () -> Unit, openEvent: (String) -> Unit) {
    val ctx = LocalContext.current
    val repo = ctx.repo
    val c = LocalAdw.current
    val scope = rememberCoroutineScope()
    val s by repo.prefs.state.collectAsStateWithLifecycle()
    val hits by repo.db.keywords().recent().collectAsState(initial = emptyList())
    var input by remember { mutableStateOf("") }

    fun changed() { scope.launch { repo.rematchKeywords() } }
    fun add() {
        val w = input.trim()
        if (w.isNotEmpty() && s.keywords.none { it.equals(w, ignoreCase = true) }) {
            repo.prefs.update { it.copy(keywords = it.keywords + w) }
            changed()
        }
        input = ""
    }

    Page("Ključne riječi", back) {
        Text("Aplikacija pretražuje događaje u kalendaru i javi ti kad pronađe neku od ovih riječi, i kad ti nitko nije poslao pozivnicu.",
            fontSize = 14.sp, color = c.dim, modifier = Modifier.padding(horizontal = 6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BoxedList {
                Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(input, { input = it }, label = { Text("Nova riječ") }, singleLine = true, modifier = Modifier.weight(1f))
                    SuggestedButton("Dodaj", enabled = input.isNotBlank()) { add() }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                s.keywords.forEach { w ->
                    Row(
                        Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(c.accent.copy(alpha = 0.15f)).padding(start = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(w, color = c.accentText, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        IconBtn(Icons.Filled.Close, "Ukloni $w", tint = c.accentText) {
                            repo.prefs.update { it.copy(keywords = it.keywords - w) }
                            changed()
                        }
                    }
                }
            }
        }
        Group("Gdje tražiti", footer = "Velika i mala slova i kvačice se ne razlikuju: „mario” pronalazi i „MARIO” i „Mário”.") {
            SwitchRow("Naslov događaja", checked = s.kwTitle) { on -> repo.prefs.update { it.copy(kwTitle = on) }; changed() }
            RowSeparator()
            SwitchRow("Opis i bilješke", checked = s.kwDescription) { on -> repo.prefs.update { it.copy(kwDescription = on) }; changed() }
            RowSeparator()
            SwitchRow("Lokacija", checked = s.kwLocation) { on -> repo.prefs.update { it.copy(kwLocation = on) }; changed() }
            RowSeparator()
            SwitchRow("Samo cijele riječi", checked = s.kwWholeWords) { on -> repo.prefs.update { it.copy(kwWholeWords = on) }; changed() }
        }
        Group("Pronađeno") {
            if (hits.isEmpty()) ActionRow("Još ništa nije pronađeno")
            hits.forEachIndexed { i, h ->
                if (i > 0) RowSeparator()
                ActionRow(h.title, com.egredzija.gwork.data.Repository.fmtWhen(h.startMs), minHeight = 60.dp, trailing = {
                    Text(h.word, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = c.accentText,
                        modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(c.accent.copy(alpha = 0.14f)).padding(horizontal = 8.dp, vertical = 4.dp))
                }, onClick = { openEvent(h.eventKey) })
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

private fun freqLabel(m: Int) = when {
    m <= 0 -> "Ručno (bez pozadine)"
    m < 60 -> "Svakih $m min"
    else -> "Svakih ${m / 60} h"
}


/** Vrste obavijesti koje se mogu podesiti po računu. */
val AccountNotifKinds = listOf(
    NotifKind.NEW_EVENT, NotifKind.CHANGE, NotifKind.REMOVED, NotifKind.INVITE, NotifKind.RESPONSE,
    NotifKind.ATTACHMENT, NotifKind.KEYWORD, NotifKind.CAL_REMINDER, NotifKind.REMINDER, NotifKind.ACCOUNT,
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun AccountNotifSheet(a: com.egredzija.gwork.data.AccountInfo, onDismiss: () -> Unit) {
    val c = LocalAdw.current
    val repo = LocalContext.current.repo
    fun upd(f: (com.egredzija.gwork.data.AccountInfo) -> com.egredzija.gwork.data.AccountInfo) =
        repo.prefs.update { st -> st.copy(accounts = st.accounts.map { if (it.id == a.id) f(it) else it }) }
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.header,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Obavijesti", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = c.text, modifier = Modifier.padding(start = 4.dp))
            Text(a.id, fontSize = 13.sp, color = c.dim, modifier = Modifier.padding(start = 4.dp))
            BoxedList {
                SwitchRow(
                    "Šalji obavijesti",
                    if (a.newsOnly) "Isključeno – novosti s ovog maila vide se samo u prozoru Novosti"
                    else "Novosti s ovog maila stižu kao obavijest i u Novosti",
                    checked = !a.newsOnly,
                ) { on -> upd { it.copy(newsOnly = !on) } }
            }
            Text("Vrste obavijesti", fontSize = 13.sp, color = c.dim, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
            BoxedList {
                AccountNotifKinds.forEachIndexed { i, k ->
                    if (i > 0) RowSeparator()
                    SwitchRow(k.label, k.sub, checked = k.name !in a.notifOff) { on ->
                        upd { it.copy(notifOff = if (on) it.notifOff - k.name else it.notifOff + k.name) }
                    }
                }
            }
            Text(
                "Isključena vrsta se za ovaj mail uopće ne javlja – ni kao obavijest ni u Novostima.",
                fontSize = 12.sp, color = c.dim, modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}
