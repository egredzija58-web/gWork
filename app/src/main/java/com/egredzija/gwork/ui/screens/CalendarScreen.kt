@file:OptIn(ExperimentalFoundationApi::class)

package com.egredzija.gwork.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Reorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewDay
import androidx.compose.material.icons.outlined.ViewWeek
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import com.egredzija.gwork.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.egredzija.gwork.data.EventEntity
import com.egredzija.gwork.repo
import com.egredzija.gwork.ui.BoxedList
import com.egredzija.gwork.ui.ColorDot
import com.egredzija.gwork.ui.FlatButton
import com.egredzija.gwork.ui.HeaderBar
import com.egredzija.gwork.ui.Hr
import com.egredzija.gwork.ui.IconBtn
import com.egredzija.gwork.ui.RowSeparator
import com.egredzija.gwork.ui.colorMap
import com.egredzija.gwork.ui.coversDay
import com.egredzija.gwork.ui.isVisible
import com.egredzija.gwork.ui.GlassesIcon
import com.egredzija.gwork.ui.applyConfirmAccount
import com.egredzija.gwork.ui.nameMap
import com.egredzija.gwork.ui.eventColor
import com.egredzija.gwork.ui.fmtDayLong
import com.egredzija.gwork.ui.fmtDayMid
import com.egredzija.gwork.ui.mondayOfWeek
import com.egredzija.gwork.ui.relativeAgo
import com.egredzija.gwork.ui.startMs
import com.egredzija.gwork.ui.theme.LocalAdw
import com.egredzija.gwork.ui.timeLabel
import com.egredzija.gwork.ui.NewsDialog
import com.egredzija.gwork.ui.PlusSheet
import com.egredzija.gwork.ui.DaySheet
import com.egredzija.gwork.ui.EventActionSheet
import com.egredzija.gwork.ui.ReminderMark
import com.egredzija.gwork.ui.LocalReminderKeys
import com.egredzija.gwork.ui.evColor
import com.egredzija.gwork.ui.ReminderSheet
import com.egredzija.gwork.ui.SyncDialog
import com.egredzija.gwork.ui.SyncUi
import com.egredzija.gwork.ui.UiBus
import com.egredzija.gwork.ui.fmtDateShort
import com.egredzija.gwork.ui.fmtTime
import com.egredzija.gwork.ui.toLdt
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

enum class CalView(val label: String) { DAY("Dan"), WEEK("Tjedan"), MONTH("Mjesec"), YEAR("Godina") }
enum class ListFilter(val label: String) { ALL("Sve"), CONFIRMED("Potvrđeno"), MENTIONED("Spominju me") }

@Composable
fun CalendarScreen(openEvent: (String) -> Unit, newEvent: (Long, String?) -> Unit, openSettings: () -> Unit, pickEvent: () -> Unit) {
    val ctx = LocalContext.current
    val repo = ctx.repo
    val c = LocalAdw.current
    val scope = rememberCoroutineScope()

    var view by rememberSaveable { mutableStateOf(CalView.MONTH) }
    var listMode by rememberSaveable { mutableStateOf(false) }
    var selEpoch by rememberSaveable { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    val sel = LocalDate.ofEpochDay(selEpoch)
    val setSel: (LocalDate) -> Unit = { selEpoch = it.toEpochDay() }

    val settings by repo.prefs.state.collectAsStateWithLifecycle()
    val syncing by repo.syncing.collectAsState()
    val error by repo.lastError.collectAsState()
    val cals by repo.db.calendars().all().collectAsState(initial = emptyList())
    val calColor = colorMap(cals, settings)
    val calName = nameMap(cals, settings)

    val (from, to) = when (view) {
        CalView.DAY -> sel.mondayOfWeek().let { it to it.plusDays(7) }
        CalView.WEEK -> sel.mondayOfWeek().let { it to it.plusDays(7) }
        CalView.MONTH -> YearMonth.from(sel).atDay(1).mondayOfWeek().let { it to it.plusDays(42) }
        CalView.YEAR -> LocalDate.of(sel.year, 1, 1).let { it to it.plusYears(1) }
    }
    val flow = remember(from, to) { repo.db.events().between(from.startMs(), to.startMs()) }
    val all by flow.collectAsState(initial = emptyList())
    val events = remember(all, settings) {
        val base = applyConfirmAccount(all.filter { isVisible(it, settings) }, settings)
        // Filtar „naočala” po odgovoru: samo pozivnice na koje si odgovorio tim odgovorom.
        when (settings.viewResponse) {
            "accepted" -> base.filter { it.selfResponse == "accepted" && !it.organizerSelf }
            "pending" -> base.filter { (it.selfResponse == "needsAction" || it.selfResponse == "tentative") && !it.organizerSelf }
            "declined" -> base.filter { it.selfResponse == "declined" && !it.organizerSelf }
            else -> base
        }
    }
    // Događaji koje si kreirao s računa koji ima boju markiranja (prije spajanja duplikata).
    val marked = remember(all, settings) {
        val colors = settings.accounts.filter { it.markColor != 0L }.associate { it.id to it.markColor }
        // Markiraj dane s događajima koje si kreirao ili potvrdio s tog maila.
        all.filter { e ->
            e.accountId in colors && isVisible(e, settings) &&
                (e.organizerSelf || com.egredzija.gwork.ui.confirmedFor(e, settings))
        }.map { it to colors.getValue(it.accountId) }
    }


    val step: (Int) -> Unit = { d ->
        setSel(
            when (view) {
                CalView.DAY -> sel.plusDays(d.toLong())
                CalView.WEEK -> sel.plusWeeks(d.toLong())
                CalView.MONTH -> sel.plusMonths(d.toLong()).let { m ->
                    if (YearMonth.from(m) == YearMonth.now()) LocalDate.now() else m.withDayOfMonth(1)
                }
                CalView.YEAR -> sel.plusYears(d.toLong())
            }
        )
    }
    val stepRef = rememberUpdatedState(step)
    val viewRef = rememberUpdatedState(view)

    val title = when (view) {
        CalView.DAY -> fmtDayMid(sel)
        CalView.WEEK -> sel.mondayOfWeek().let { m ->
            val e = m.plusDays(6)
            if (m.month == e.month) "${m.dayOfMonth}. – ${e.dayOfMonth}. ${Hr.monthsGen[e.monthValue - 1]}"
            else "${m.dayOfMonth}. ${Hr.monthsShort[m.monthValue - 1]} – ${e.dayOfMonth}. ${Hr.monthsShort[e.monthValue - 1]}"
        }
        CalView.MONTH -> Hr.monthsNom[sel.monthValue - 1]
        CalView.YEAR -> "Pregled godine"
    }
    val subtitle = when {
        syncing -> "Sinkronizacija…"
        error != null -> "Greška: ${error!!.take(40)}"
        else -> relativeAgo(settings.lastSync)
    }

    var viewMenu by remember { mutableStateOf(false) }
    var yearMenu by remember { mutableStateOf(false) }
    var syncUi by remember { mutableStateOf<SyncUi?>(null) }
    var plus by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    val searchActive = com.egredzija.gwork.ui.SearchState.result.value != null
    var reminderFor by remember { mutableStateOf<EventEntity?>(null) }
    var highlight by remember { mutableStateOf<String?>(null) }
    val snack = remember { SnackbarHostState() }
    val focus by UiBus.focusEvent.collectAsState()

    // Prikaži i istakni događaj (npr. nakon spremanja podsjetnika)
    LaunchedEffect(focus) {
        val key = focus ?: return@LaunchedEffect
        val ev = repo.db.events().byKeyNow(key)
        UiBus.focusEvent.value = null
        if (ev != null) {
            listMode = false
            view = CalView.MONTH
            setSel(ev.startMs.toLdt().toLocalDate())
            // Ako je prikazana kopija istog događaja s drugog maila, istakni nju.
            val shownKey = if (events.any { it.key == key }) key
                else events.firstOrNull { it.eventId == ev.eventId }?.key ?: key
            highlightCenter.value = null
            highlight = shownKey
            kotlinx.coroutines.delay(4000)
            if (highlight == shownKey) highlight = null
        }
    }

    var actionFor by remember { mutableStateOf<EventEntity?>(null) }
    var deleteFor by remember { mutableStateOf<EventEntity?>(null) }
    val onLong: (EventEntity) -> Unit = { actionFor = it }
    var dayAction by remember { mutableStateOf<LocalDate?>(null) }
    val remKeyList by remember { repo.db.reminders().activeKeys(System.currentTimeMillis()) }.collectAsState(initial = emptyList())
    val remKeySet = remember(remKeyList) { remKeyList.toSet() }

    // Novosti: sinkronizacija pri otvaranju i prozor s popisom novih stvari
    var newsList by remember { mutableStateOf<List<com.egredzija.gwork.data.NewsItem>?>(null) }
    var newsTitle by remember { mutableStateOf("Novosti") }
    val recentNews by repo.db.news().recent().collectAsState(initial = emptyList())
    val unseen by repo.db.news().unseenCount().collectAsState(initial = 0)
    var lastAuto by remember { mutableLongStateOf(0L) }
    var pendingNews by remember { mutableStateOf<List<com.egredzija.gwork.data.NewsItem>?>(null) }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        val now = System.currentTimeMillis()
        val coldStart = !com.egredzija.gwork.ui.Startup.handled
        com.egredzija.gwork.ui.Startup.handled = true
        if (repo.prefs.value.syncOnOpen && now - lastAuto > 60_000) {
            lastAuto = now
            scope.launch {
                val job = async { repo.sync() }
                var shownDialog = false
                if (coldStart) {
                    // Nakon početnog zaslona: ako sinkronizacija još traje, pokaži njenu animaciju.
                    kotlinx.coroutines.delay(com.egredzija.gwork.ui.Startup.msUntilSplashEnds())
                    if (job.isActive) { syncUi = SyncUi.Busy; shownDialog = true }
                }
                val r = job.await()
                val fresh = if (r.isSuccess) repo.db.news().unseenSince(now - 1000) else emptyList()
                if (shownDialog) {
                    syncUi = if (r.isSuccess) SyncUi.Done else SyncUi.Failed(r.exceptionOrNull()?.message ?: "Nepoznata greška")
                    if (fresh.isNotEmpty()) pendingNews = fresh
                } else if (fresh.isNotEmpty()) {
                    newsTitle = "Novo u kalendaru"; newsList = fresh
                }
            }
        }
    }

    fun doSync() {
        syncUi = SyncUi.Busy
        scope.launch {
            val r = repo.sync()
            syncUi = if (r.isSuccess) SyncUi.Done else SyncUi.Failed(r.exceptionOrNull()?.message ?: "Nepoznata greška")
        }
    }

    val markMap = remember(marked) { marked.associate { it.first.eventId to it.second } }
    androidx.compose.runtime.CompositionLocalProvider(LocalReminderKeys provides remKeySet, com.egredzija.gwork.ui.LocalMarkColors provides markMap) {
    Column(Modifier.fillMaxSize().background(c.window)) {
        HeaderBar(
            title = title, subtitle = subtitle,
            start = {
                Box(Modifier.padding(start = 4.dp)) {
                    DropButton(view.label, icon = viewIcon(view)) { viewMenu = true }
                    DropdownMenu(expanded = viewMenu, onDismissRequest = { viewMenu = false }) {
                        CalView.entries.forEach { v ->
                            DropdownMenuItem(
                                text = { Text(v.label, fontWeight = if (v == view) FontWeight.Bold else FontWeight.Normal) },
                                leadingIcon = { Icon(viewIcon(v), null) },
                                trailingIcon = { if (v == view) Icon(Icons.Filled.Check, null, tint = c.accentText) },
                                onClick = { viewMenu = false; view = v },
                            )
                        }
                    }
                }
            },
            end = {
                Box {
                    DropButton("${sel.year}") { yearMenu = true }
                    DropdownMenu(expanded = yearMenu, onDismissRequest = { yearMenu = false }) {
                        val now = LocalDate.now().year
                        ((now - 2)..(now + 3)).forEach { y ->
                            DropdownMenuItem(
                                text = { Text("$y", fontWeight = if (y == sel.year) FontWeight.Bold else FontWeight.Normal) },
                                trailingIcon = { if (y == sel.year) Icon(Icons.Filled.Check, null, tint = c.accentText) },
                                onClick = { yearMenu = false; setSel(sel.withYear(y)) },
                            )
                        }
                    }
                }
                IconBtn(Icons.Outlined.Refresh, "Sinkroniziraj") { doSync() }
            },
        )

        Box(
            Modifier.weight(1f).fillMaxWidth().pointerInput(Unit) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        if (viewRef.value != CalView.MONTH) {
                            if (total > 140) stepRef.value(-1) else if (total < -140) stepRef.value(1)
                        }
                    },
                ) { _, amount -> total += amount }
            },
        ) {
            if (listMode) {
                EventList(from, to, sel, events, calColor, calName, openEvent, onLong, highlight)
            } else when (view) {
                CalView.MONTH -> key(YearMonth.from(sel)) {
                    MonthView(sel, events, marked, calColor, calName, setSel, openEvent, onLong, highlight, { d -> step(d) }, { day -> dayAction = day }, onlyWithEvents = settings.viewResponse.isNotBlank())
                }
                CalView.WEEK -> WeekView(sel, events, calColor, setSel, openEvent, onLong) { d -> setSel(d); view = CalView.DAY }
                CalView.DAY -> DayView(sel, events, calColor, setSel, openEvent, onLong)
                CalView.YEAR -> YearView(sel.year, events) { m -> setSel(m.atDay(1)); view = CalView.MONTH }
            }
            SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).padding(12.dp)) { data ->
                if (data.visuals.actionLabel == null) InfoSnack(data.visuals.message)
                else SavedSnack(data.visuals.message, onOk = { data.dismiss() }, onShow = { data.performAction() })
            }
        }

        BottomBar(
            listMode = listMode,
            unseen = unseen,
            hasNews = recentNews.isNotEmpty(),
            onNews = { newsTitle = "Novosti"; newsList = recentNews.take(40) },
            onToday = { setSel(LocalDate.now()) },
            onPlus = { plus = true },
            searchActive = searchActive,
            onSearch = { searchOpen = true },
            onToggle = { listMode = it },
            onSettings = openSettings,
        )
    }
    }

    actionFor?.let { e ->
        val cal = cals.firstOrNull { it.id == e.calendarId }
        EventActionSheet(
            e = e, color = evColor(e, calColor),
            canDelete = cal != null && (cal.accessRole == "owner" || cal.accessRole == "writer") && com.egredzija.gwork.ui.canEditAccount(e.accountId, settings),
            onDismiss = { actionFor = null },
            onOpen = { actionFor = null; openEvent(e.key) },
            onReminder = { actionFor = null; reminderFor = e },
            onNewEvent = { actionFor = null; dayAction = e.startMs.toLdt().toLocalDate() },
            onDelete = { actionFor = null; deleteFor = e },
        )
    }
    deleteFor?.let { e ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { deleteFor = null },
            title = { Text("Obrisati događaj?") },
            text = { Text("„${e.title}” bit će obrisan iz Google kalendara i nestat će i drugima koji ga vide. Kod ponavljajućeg događaja briše se samo ovaj termin.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    deleteFor = null
                    scope.launch {
                        runCatching { repo.api.deleteEvent(e); repo.db.events().deleteKey(e.key) }
                            .onSuccess { snackText(snack, "Događaj obrisan") }
                            .onFailure { syncUi = SyncUi.Failed("Brisanje nije uspjelo: ${it.message}") }
                    }
                }) { Text("Obriši", color = c.destructive) }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { deleteFor = null }) { Text("Odustani") } },
        )
    }

    if (searchOpen) com.egredzija.gwork.ui.SearchSheet(
        colorOf = { evColor(it, calColor) },
        onDismiss = { searchOpen = false },
        onOpen = { e ->
            // Prebaci kalendar na taj dan i odmah otvori sam događaj.
            searchOpen = false
            listMode = false; view = CalView.MONTH
            setSel(e.startMs.toLdt().toLocalDate())
            openEvent(e.key)
        },
    )

    dayAction?.let { day ->
        val dayEvents = events.filter { it.coversDay(day) }
        val accs = settings.accounts.filter { repo.auth.isSignedIn(it.id) && it.editable }
        if (dayEvents.isEmpty() && accs.isEmpty()) {
            LaunchedEffect(day) { dayAction = null; snack.showSnackbar("Uređivanje je isključeno za sve račune", duration = SnackbarDuration.Short) }
        } else if (dayEvents.isEmpty() && accs.size == 1) {
            LaunchedEffect(day) { dayAction = null; newEvent(day.toEpochDay(), accs.first().id) }
        } else DaySheet(
            day = day, events = dayEvents, colorOf = { evColor(it, calColor) }, accounts = accs,
            onDismiss = { dayAction = null },
            onReminder = { e -> dayAction = null; reminderFor = e },
            onNewEvent = { acc -> dayAction = null; newEvent(day.toEpochDay(), acc) },
        )
    }

    syncUi?.let { st ->
        SyncDialog(st) {
            syncUi = null
            pendingNews?.let { newsTitle = "Novo u kalendaru"; newsList = it; pendingNews = null }
        }
    }
    // Jednom upozori ako štednja baterije koči pozadinsku sinkronizaciju.
    var askBattery by remember {
        mutableStateOf(
            settings.syncMinutes > 0 && !com.egredzija.gwork.ui.isIgnoringBattery(ctx) &&
                !ctx.getSharedPreferences("gwork_bg", android.content.Context.MODE_PRIVATE).getBoolean("asked", false)
        )
    }
    if (askBattery && newsList == null) {
        fun done() {
            askBattery = false
            ctx.getSharedPreferences("gwork_bg", android.content.Context.MODE_PRIVATE).edit().putBoolean("asked", true).apply()
        }
        AlertDialog(
            onDismissRequest = { done() },
            title = { Text("Sinkronizacija u pozadini") },
            text = { Text("Telefon štedi bateriju pa gWork ne može sam provjeravati kalendar dok je zatvoren. Dodirni „Dopusti” i potvrdi da gWork smije raditi u pozadini.\n\nKasnije: Postavke → Sinkronizacija → Rad u pozadini.") },
            confirmButton = { TextButton(onClick = { done(); com.egredzija.gwork.ui.requestIgnoreBattery(ctx) }) { Text("Dopusti") } },
            dismissButton = { TextButton(onClick = { done() }) { Text("Kasnije") } },
        )
    }

    newsList?.let { list ->
        NewsDialog(
            list, newsTitle, settings.accounts,
            onOpen = { n ->
                newsList = null
                scope.launch { repo.db.news().markSeen(listOf(n.id)) }
                n.eventKey?.let { UiBus.focusEvent.value = it }
            },
            onMarkSeen = { ids ->
                scope.launch { repo.db.news().markSeen(ids) }
                newsList = list.map { if (it.id in ids) it.copy(seen = true) else it }
            },
            onClear = { ids ->
                scope.launch { repo.db.news().deleteIds(ids) }
                newsList = list.filter { it.id !in ids }
            },
            onClose = { scope.launch { repo.db.news().markSeen(list.map { it.id }) }; newsList = null },
        )
    }
    if (plus) PlusSheet(
        onDismiss = { plus = false },
        newEvent = { plus = false; newEvent(selEpoch, null) },
        reminderForExisting = { plus = false; pickEvent() },
    )
    reminderFor?.let { ev ->
        ReminderSheet(ev, onDismiss = { reminderFor = null }) { at ->
            reminderFor = null
            scope.launch {
                val r = snack.showSnackbar(
                    message = "${fmtDateShort(at.toLdt().toLocalDate())} u ${fmtTime(at.toLdt())} · ${ev.title}",
                    actionLabel = "Prikaži u kalendaru",
                    duration = SnackbarDuration.Long,
                )
                if (r == SnackbarResult.ActionPerformed) UiBus.focusEvent.value = ev.key
            }
        }
    }
}

private suspend fun snackText(snack: SnackbarHostState, msg: String) {
    snack.showSnackbar(message = msg, actionLabel = null, duration = SnackbarDuration.Short)
}

/** Kratka obavijest (npr. „Događaj obrisan”) – tamna podloga, bijeli tekst, dobro čitljivo. */
@Composable
fun InfoSnack(message: String) {
    val c = LocalAdw.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.toastBg).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(c.successBg), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(message, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun SavedSnack(message: String, onOk: () -> Unit, onShow: () -> Unit) {
    val c = LocalAdw.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.toastBg).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(c.successBg), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Podsjetnik spremljen", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(message, fontSize = 13.sp, color = Color(0xFFB0B0B5), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp)).background(Color(0x22FFFFFF)).clickable(onClick = onOk), contentAlignment = Alignment.Center) {
                Text("U redu", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Box(Modifier.weight(1.4f).height(44.dp).clip(RoundedCornerShape(22.dp)).background(c.accent).clickable(onClick = onShow), contentAlignment = Alignment.Center) {
                Text("Prikaži u kalendaru", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

private fun viewIcon(v: CalView) = when (v) {
    CalView.DAY -> Icons.Outlined.ViewDay
    CalView.WEEK -> Icons.Outlined.ViewWeek
    CalView.MONTH -> Icons.Outlined.CalendarMonth
    CalView.YEAR -> Icons.Outlined.Apps
}

@Composable
private fun DropButton(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit) {
    val c = LocalAdw.current
    Row(
        Modifier.height(36.dp).clip(RoundedCornerShape(9.dp)).background(c.button).clickable(onClick = onClick).padding(start = 10.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = c.text, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)) }
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.text)
        Icon(Icons.Filled.KeyboardArrowDown, null, tint = c.text, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun BottomBar(
    listMode: Boolean, unseen: Int, hasNews: Boolean, onNews: () -> Unit, onToday: () -> Unit, onPlus: () -> Unit,
    searchActive: Boolean, onSearch: () -> Unit, onToggle: (Boolean) -> Unit, onSettings: () -> Unit,
) {
    val c = LocalAdw.current
    val repo = LocalContext.current.repo
    val settings by repo.prefs.state.collectAsState()
    var viewMenu by remember { mutableStateOf(false) }
    val viewAcc = settings.accounts.firstOrNull { it.id == settings.viewAccount }
    Column(Modifier.background(c.header).navigationBarsPadding()) {
        HorizontalDivider(color = c.separator, thickness = 1.dp)
        // Sve tipke s jednakim razmakom.
        Row(
            Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(Modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(c.button).clickable(onClick = onToday).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                Text("Danas", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.text)
            }
            Box(Modifier.size(44.dp).clip(CircleShape).background(c.accent).clickable(onClick = onPlus), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Add, "Dodaj", tint = Color.White, modifier = Modifier.size(22.dp))
            }
            // Pretraga: zelena dok postoje rezultati.
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(if (searchActive) c.successBg else c.button).clickable(onClick = onSearch),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.Search, "Traži", tint = if (searchActive) Color.White else c.text, modifier = Modifier.size(22.dp)) }
            Box(Modifier.size(44.dp)) {
                // Zeleno dok lista novosti nije počišćena.
                Box(Modifier.fillMaxSize().clip(CircleShape).background(if (hasNews) c.successBg else c.button).clickable(onClick = onNews), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Notifications, "Novosti", tint = if (hasNews) Color.White else c.text, modifier = Modifier.size(22.dp))
                }
                if (unseen > 0) Box(
                    Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp).size(20.dp).clip(CircleShape).background(c.errorBg),
                    contentAlignment = Alignment.Center,
                ) { Text(if (unseen > 9) "9+" else "$unseen", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            }
            // Naočale: čiji se događaji prikazuju (svi mailovi ili jedan).
            Box {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(if (viewAcc != null) Color(viewAcc.color) else c.button).clickable { viewMenu = true },
                    contentAlignment = Alignment.Center,
                ) { Icon(GlassesIcon, "Prikaz mailova", tint = if (viewAcc != null) Color.White else c.text, modifier = Modifier.size(24.dp)) }
                if (viewMenu) AccountViewSheet(settings.accounts, viewAcc?.id, settings.viewResponse, onDismiss = { viewMenu = false }) { id, resp ->
                    viewMenu = false; repo.prefs.update { it.copy(viewAccount = id ?: "", viewResponse = resp) }
                }
            }
            // Jedna tipka: mreža + popis ili samo popis; ikona pokazuje prikaz na koji se prelazi.
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(c.button).clickable { onToggle(!listMode) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (listMode) Icons.Outlined.GridView else Icons.Outlined.Reorder, if (listMode) "Prikaži mrežu" else "Prikaži samo popis", tint = c.text, modifier = Modifier.size(22.dp))
            }
            Box(Modifier.size(44.dp).clip(CircleShape).background(c.button).clickable(onClick = onSettings), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Settings, "Postavke", tint = c.text, modifier = Modifier.size(22.dp))
            }
        }
    }
}

/** Izbor čiji se događaji prikazuju – izgleda i ponaša se kao izbornik pretrage. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun AccountViewSheet(
    accounts: List<com.egredzija.gwork.data.AccountInfo>, current: String?, currentResp: String,
    onDismiss: () -> Unit, onPick: (String?, String) -> Unit,
) {
    val c = LocalAdw.current
    // Nakon izbora maila: izbor odgovora (potvrđeno / neodgovoreno / odbijeno / sve).
    var chosen by remember { mutableStateOf<com.egredzija.gwork.data.AccountInfo?>(null) }
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.header,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 20.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val a = chosen
            if (a == null) {
                Text("Čije događaje prikazati?", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = c.text, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
                accounts.forEach { acc -> ViewOption(acc.id, Color(acc.color), acc.id == current) { chosen = acc } }
                ViewOption("Svi mailovi", null, current == null) { onPick(null, "") }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(CircleShape).clickable { chosen = null }, contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Natrag", tint = c.text)
                    }
                    Column {
                        Text("Koje događaje?", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = c.text)
                        Text(a.id, fontSize = 13.sp, color = c.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                val sel = if (a.id == current) currentResp else null
                RespOption("Potvrđeno", Icons.Filled.Check, c.successBg, sel == "accepted") { onPick(a.id, "accepted") }
                RespOption("Neodgovoreno", Icons.AutoMirrored.Outlined.HelpOutline, c.warningBg, sel == "pending") { onPick(a.id, "pending") }
                RespOption("Odbijeno", Icons.Filled.Close, c.errorBg, sel == "declined") { onPick(a.id, "declined") }
                RespOption("Sve", GlassesIcon, Color(a.color), sel == "") { onPick(a.id, "") }
            }
        }
    }
}

@Composable
private fun RespOption(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, selected: Boolean, onClick: () -> Unit) {
    val c = LocalAdw.current
    Row(
        Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(12.dp))
            .background(if (selected) c.accent.copy(alpha = 0.22f) else c.button)
            .then(if (selected) Modifier.border(1.5.dp, c.accent, RoundedCornerShape(12.dp)) else Modifier)
            .clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = c.text, modifier = Modifier.weight(1f))
        if (selected) Icon(Icons.Filled.Check, null, tint = c.accentText)
    }
}

@Composable
private fun ViewOption(text: String, color: Color?, selected: Boolean, onClick: () -> Unit) {
    val c = LocalAdw.current
    Row(
        Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(12.dp))
            .background(if (selected) c.accent.copy(alpha = 0.22f) else c.button)
            .then(if (selected) Modifier.border(1.5.dp, c.accent, RoundedCornerShape(12.dp)) else Modifier)
            .clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(color ?: c.accent), contentAlignment = Alignment.Center) {
            if (color != null) Text(text.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
            else Icon(GlassesIcon, null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = c.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (selected) Icon(Icons.Filled.Check, null, tint = c.accentText)
    }
}

/** Položaj (sredina, u pikselima zaslona) trenutno istaknutog događaja. */
private val highlightCenter = androidx.compose.runtime.mutableStateOf<Float?>(null)

/** Događaji jednog dana; ako su s više računa, odvojeni po računu (sitno ime maila pa njegovi događaji). */
@Composable
private fun DayEvents(
    list: List<EventEntity>, calColor: Map<String, Long>, calName: Map<String, String>, highlight: String?,
    onLong: (EventEntity) -> Unit, openEvent: (String) -> Unit,
) {
    val c = LocalAdw.current
    val settings by LocalContext.current.repo.prefs.state.collectAsState()
    val byAcc = list.groupBy { it.accountId }
    if (byAcc.size < 2) {
        BoxedList {
            list.forEachIndexed { i, e ->
                if (i > 0) RowSeparator()
                EventRow(e, evColor(e, calColor), calName[e.calendarId], highlighted = e.key == highlight, onLongClick = { onLong(e) }) { openEvent(e.key) }
            }
        }
        return
    }
    val order = settings.accounts.map { it.id }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        byAcc.entries.sortedBy { order.indexOf(it.key).let { i -> if (i < 0) Int.MAX_VALUE else i } }.forEach { (acc, evs) ->
            val color = settings.accounts.firstOrNull { it.id == acc }?.color
            Row(Modifier.padding(start = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (color != null) Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(Color(color)))
                Spacer(Modifier.width(6.dp))
                Text(acc, fontSize = 11.sp, color = c.dim, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BoxedList {
                evs.forEachIndexed { i, e ->
                    if (i > 0) RowSeparator()
                    EventRow(e, evColor(e, calColor), calName[e.calendarId], highlighted = e.key == highlight, onLongClick = { onLong(e) }) { openEvent(e.key) }
                }
            }
        }
    }
}

// ---------------- Redak događaja ----------------

@Composable
fun EventRow(e: EventEntity, color: Color, calName: String?, highlighted: Boolean = false, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    val c = LocalAdw.current
    // Obrub u boji markiranja (kao krug oko datuma u mreži)
    val mark = com.egredzija.gwork.ui.LocalMarkColors.current[e.eventId]?.let { Color(it) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 58.dp)
            .then(if (mark != null) Modifier.padding(3.dp).border(2.dp, mark, RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp)) else Modifier)
            .then(if (highlighted) Modifier.onGloballyPositioned { highlightCenter.value = it.positionInRoot().y + it.size.height / 2f } else Modifier)
            .background(if (highlighted) c.accent.copy(alpha = 0.28f) else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ColorDot(color)
        Column(Modifier.weight(1f)) {
            Text(e.title, fontSize = 15.sp, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (calName != null) Text(calName, fontSize = 13.sp, color = c.dim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (e.selfResponse == "accepted") {
                    Icon(Icons.Filled.Check, null, tint = c.success, modifier = Modifier.size(13.dp))
                    Text("Potvrđeno", fontSize = 13.sp, color = c.success, fontWeight = FontWeight.SemiBold)
                }
                if (e.keyword != null) Text("· ${e.keyword}", fontSize = 13.sp, color = c.accentText, fontWeight = FontWeight.SemiBold)
            }
        }
        if (e.key in LocalReminderKeys.current) ReminderMark()
        Column(horizontalAlignment = Alignment.End) {
            Text(if (e.allDay) "Cijeli dan" else com.egredzija.gwork.ui.fmtTime(e.startMs), fontSize = 13.sp, color = c.dim)
            if (e.attachmentsJson.length > 4) Icon(Icons.Outlined.AttachFile, "Ima priloge", tint = c.dim, modifier = Modifier.size(14.dp))
        }
    }
}

private fun eventsOn(events: List<EventEntity>, d: LocalDate) = events.filter { it.coversDay(d) }

// ---------------- Mjesec ----------------

@Composable
private fun MonthView(
    sel: LocalDate, events: List<EventEntity>, marked: List<Pair<EventEntity, Long>>, calColor: Map<String, Long>, calName: Map<String, String>,
    onSelect: (LocalDate) -> Unit, openEvent: (String) -> Unit, onLong: (EventEntity) -> Unit, highlight: String?,
    stepMonth: (Int) -> Unit, onDayLong: (LocalDate) -> Unit, onlyWithEvents: Boolean = false,
) {
    val remKeys = LocalReminderKeys.current
    val c = LocalAdw.current
    val month = YearMonth.from(sel)
    val gridStart = month.atDay(1).mondayOfWeek()
    val today = LocalDate.now()
    val days = remember(month) { (1..month.lengthOfMonth()).map { month.atDay(it) } }
    // Uz filtar po odgovoru popis pokazuje samo dane koji imaju takve događaje.
    val listDays = remember(days, events, onlyWithEvents) {
        if (onlyWithEvents) days.filter { eventsOn(events, it).isNotEmpty() } else days
    }
    /** Indeks dana u popisu (2 = prvi dan); za dan bez događaja uzmi najbliži sljedeći. */
    fun idxOf(d: LocalDate): Int {
        if (listDays.isEmpty()) return 1
        val i = listDays.indexOfFirst { !it.isBefore(d) }.let { if (it < 0) listDays.size - 1 else it }
        return i + 2
    }
    // Popis: 0 = gornji razmak, 1 = „Prethodni mjesec”, 2..n+1 = dani, n+2 = „Sljedeći mjesec”, n+3 = donji razmak.
    // Označeni dan je uvijek onaj koji se nalazi na sredini popisa.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = idxOf(sel) - 1)
    var programmatic by remember { mutableStateOf(false) }
    var listCenter by remember { mutableStateOf(0f) }
    val selRef = rememberUpdatedState(sel)
    val onSelectRef = rememberUpdatedState(onSelect)
    val ctx = LocalContext.current

    fun centerY(): Float {
        val info = listState.layoutInfo
        return (info.viewportStartOffset + info.viewportEndOffset) / 2f
    }

    /** Pomakni popis tako da dan idx bude na sredini popisa. */
    suspend fun scrollDayToCenter(idx: Int, animate: Boolean) {
        programmatic = true
        try {
            if (listState.layoutInfo.visibleItemsInfo.none { it.index == idx }) listState.scrollToItem(idx)
            repeat(3) { attempt ->
                val info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == idx } ?: return@repeat
                val mid = centerY()
                // Visok dan (puno događaja): vrh mu stavi malo iznad sredine da se vidi naslov.
                val anchor = kotlin.math.min(info.size / 2f, mid * 0.5f)
                val delta = info.offset + anchor - mid
                if (kotlin.math.abs(delta) < 1f) return
                if (animate && attempt == 0) listState.animateScrollBy(delta) else listState.scrollBy(delta)
            }
        } finally {
            programmatic = false
        }
    }

    // Dan koji prolazi sredinom popisa postaje označen u mreži, uz kratku vibraciju.
    LaunchedEffect(listState) {
        snapshotFlow {
            val y = centerY()
            val hit = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.offset <= y && it.offset + it.size > y }
            hit?.key to listState.isScrollInProgress
        }.collect { (key, scrolling) ->
            if (scrolling && !programmatic && key is Long) {
                val d = LocalDate.ofEpochDay(key)
                if (d != selRef.value) { onSelectRef.value(d); tick(ctx) }
            }
        }
    }
    // Pri otvaranju: odabrani dan odmah na sredini.
    LaunchedEffect(Unit) {
        snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > 0 }
        scrollDayToCenter(idxOf(sel), animate = false)
    }
    // Istaknuti događaj (iz obavijesti, novosti ili pretrage) stavi točno na sredinu popisa.
    LaunchedEffect(highlight) {
        if (highlight == null) return@LaunchedEffect
        kotlinx.coroutines.delay(500) // pričekaj da dan klizne na mjesto
        repeat(4) {
            val p = highlightCenter.value ?: run { kotlinx.coroutines.delay(150); return@repeat }
            val delta = p - listCenter
            if (kotlin.math.abs(delta) < 2f) return@LaunchedEffect
            programmatic = true
            try { listState.animateScrollBy(delta) } finally { programmatic = false }
            kotlinx.coroutines.delay(80)
        }
    }

    // Dodir na dan u mreži ili „Danas” -> dan klizne na sredinu.
    LaunchedEffect(sel, listDays.size) {
        if (!listState.isScrollInProgress && !programmatic) scrollDayToCenter(idxOf(sel), animate = true)
    }
    // Kad se događaji učitaju ili promijene (npr. povratak iz događaja, sinkronizacija), dani promijene visinu –
    // ponovno postavi odabrani dan na sredinu da popis i oznaka u mreži ostanu usklađeni.
    LaunchedEffect(events) {
        androidx.compose.runtime.withFrameNanos { }
        if (!listState.isScrollInProgress && !programmatic && highlight == null) scrollDayToCenter(idxOf(sel), animate = false)
    }

    // Povlačenje mreže lijevo/desno mijenja mjesec (uz bočne strelice).
    val swipe = remember { androidx.compose.animation.core.Animatable(0f) }
    val swipeScope = rememberCoroutineScope()
    var gridW by remember { mutableStateOf(1f) }
    fun animateStep(dir: Int) = swipeScope.launch {
        swipe.animateTo(-dir * gridW, androidx.compose.animation.core.tween(140))
        stepMonth(dir)
        swipe.snapTo(dir * gridW * 0.6f)
        swipe.animateTo(0f, androidx.compose.animation.core.tween(200))
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.padding(start = 8.dp, end = 8.dp, top = 10.dp)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val dx = swipe.value
                            when {
                                dx < -gridW * 0.22f -> animateStep(1)
                                dx > gridW * 0.22f -> animateStep(-1)
                                else -> swipeScope.launch { swipe.animateTo(0f, androidx.compose.animation.core.spring()) }
                            }
                        },
                        onDragCancel = { swipeScope.launch { swipe.animateTo(0f) } },
                    ) { change, drag ->
                        change.consume()
                        swipeScope.launch { swipe.snapTo(swipe.value + drag) }
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
        Box(Modifier.size(36.dp, 48.dp).clip(RoundedCornerShape(9.dp)).background(c.button).clickable { animateStep(-1) }, contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Prethodni mjesec", tint = c.text)
        }
        Column(
            Modifier.weight(1f).padding(horizontal = 6.dp)
                .onGloballyPositioned { gridW = it.size.width.toFloat().coerceAtLeast(1f) }
                .graphicsLayer {
                    translationX = swipe.value
                    alpha = 1f - (kotlin.math.abs(swipe.value) / gridW).coerceIn(0f, 1f) * 0.7f
                }
                .clip(RoundedCornerShape(12.dp)).background(c.card),
        ) {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Hr.daysLetter.forEach {
                    Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = c.dim)
                }
            }
            HorizontalDivider(color = c.separator)
            for (w in 0 until 6) {
                Row(Modifier.fillMaxWidth()) {
                    for (d in 0 until 7) {
                        val day = gridStart.plusDays((w * 7 + d).toLong())
                        val inMonth = day.month == month.month
                        val isSel = day == sel
                        val isToday = day == today
                        val dayEvents = eventsOn(events, day)
                        val dots = dayEvents.take(3).map { evColor(it, calColor) }
                        val hasRem = dayEvents.any { it.key in remKeys }
                        Column(
                            Modifier.weight(1f).height(42.dp)
                                .background(if (d >= 5) c.window.copy(alpha = 0.6f) else Color.Transparent)
                                .combinedClickable(onClick = { onSelect(day) }, onLongClick = { onSelect(day); onDayLong(day) }).padding(top = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box {
                            val mark = marked.firstOrNull { it.first.coversDay(day) }?.second?.let { Color(it) }
                            Box(
                                Modifier.size(28.dp, 22.dp)
                                    .then(if (mark != null) Modifier.border(2.dp, mark, RoundedCornerShape(11.dp)) else Modifier)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (isSel) c.accent else mark?.copy(alpha = 0.30f) ?: Color.Transparent)
                                    .then(if (isSel && mark != null) Modifier.border(2.dp, mark, RoundedCornerShape(11.dp)) else Modifier)
                                    .then(if (isToday && !isSel && mark == null) Modifier.border(1.5.dp, c.accent, RoundedCornerShape(11.dp)) else Modifier),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "${day.dayOfMonth}", fontSize = 13.sp,
                                    fontWeight = if (isSel || isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = when { isSel -> Color.White; !inMonth -> c.faint; else -> c.text },
                                )
                            }
                            if (hasRem) ReminderMark(Modifier.align(Alignment.TopEnd).offset(x = 7.dp, y = (-2).dp), small = true)
                            }
                            Column(Modifier.width(24.dp).padding(top = 3.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                dots.forEach { Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(it)) }
                            }
                        }
                    }
                }
            }
        }

        Box(Modifier.size(36.dp, 48.dp).clip(RoundedCornerShape(9.dp)).background(c.button).clickable { animateStep(1) }, contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Sljedeći mjesec", tint = c.text)
        }
        }
        HorizontalDivider(color = if (c.dark) Color(0x24FFFFFF) else Color(0x24000006), thickness = 1.dp, modifier = Modifier.padding(top = 12.dp))

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val viewportH = maxHeight
        val edge = (viewportH / 2 - 68.dp).coerceAtLeast(0.dp)
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize().onGloballyPositioned { listCenter = it.positionInRoot().y + it.size.height / 2f }) {
            // Razmak da i 1. dan može doći na sredinu.
            item(key = "top") { Spacer(Modifier.fillMaxWidth().height(edge)) }
            item(key = "prev") {
                val pm = month.minusMonths(1)
                MonthJump("Prethodni mjesec · ${Hr.monthsNom[pm.monthValue - 1]}", forward = false) { stepMonth(-1) }
            }
            if (listDays.isEmpty()) item(key = "empty") {
                Text("Nema takvih događaja u ovom mjesecu.", fontSize = 15.sp, color = c.dim, modifier = Modifier.fillMaxWidth().padding(24.dp))
            }
            itemsIndexed(listDays, key = { _, d -> d.toEpochDay() }) { _, d ->
                val list = eventsOn(events, d)
                val isSel = d == sel
                Column(
                    Modifier.fillMaxWidth()
                        .combinedClickable(onClick = { onSelect(d) }, onLongClick = { onDayLong(d) })
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Row(Modifier.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            fmtDayLong(d), fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            color = if (isSel) c.accentText else c.text, modifier = Modifier.weight(1f),
                        )
                        if (d == today) Text("Danas", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White,
                            modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(c.accent).padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                    if (list.isEmpty()) {
                        Text("Nema događaja", fontSize = 13.sp, color = c.faint, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    } else DayEvents(list, calColor, calName, highlight, onLong, openEvent)
                }
            }
            item(key = "next") {
                val nm = month.plusMonths(1)
                MonthJump("Sljedeći mjesec · ${Hr.monthsNom[nm.monthValue - 1]}", forward = true) { stepMonth(1) }
            }
            // Razmak da i zadnji dan može doći na sredinu.
            item(key = "bottom") { Spacer(Modifier.fillMaxWidth().height(edge)) }
        }
        }
    }
}

/** Kratka vibracija kad dan prijeđe zatamnjenu traku. */
private fun tick(ctx: android.content.Context) {
    runCatching {
        val vib = if (android.os.Build.VERSION.SDK_INT >= 31)
            ctx.getSystemService(android.os.VibratorManager::class.java).defaultVibrator
        else @Suppress("DEPRECATION") ctx.getSystemService(android.os.Vibrator::class.java)
        vib.vibrate(android.os.VibrationEffect.createPredefined(android.os.VibrationEffect.EFFECT_TICK))
    }
}

// ---------------- Popis ----------------

@Composable
private fun EventList(
    from: LocalDate, to: LocalDate, sel: LocalDate, events: List<EventEntity>,
    calColor: Map<String, Long>, calName: Map<String, String>, openEvent: (String) -> Unit,
    onLong: (EventEntity) -> Unit, highlight: String?,
) {
    val c = LocalAdw.current
    var filter by rememberSaveable { mutableStateOf(ListFilter.ALL) }
    val filtered = events.filter {
        when (filter) {
            ListFilter.ALL -> true
            ListFilter.CONFIRMED -> it.selfResponse == "accepted"
            ListFilter.MENTIONED -> it.keyword != null
        }
    }
    val groups = remember(filtered, from, to) {
        generateSequence(from) { it.plusDays(1) }.takeWhile { it < to }
            .map { d -> d to filtered.filter { it.coversDay(d) } }
            .filter { it.second.isNotEmpty() }.toList()
    }
    val state = rememberLazyListState()
    LaunchedEffect(groups.size, sel) {
        val idx = groups.indexOfFirst { it.first >= sel }
        if (idx >= 0) state.scrollToItem(idx + 1)
    }
    LazyColumn(state = state, modifier = Modifier.fillMaxSize()) {
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ListFilter.entries.forEach { f ->
                    val on = f == filter
                    Row(
                        Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(if (on) c.accent else c.button)
                            .clickable { filter = f }.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (f == ListFilter.CONFIRMED) Icon(Icons.Filled.Check, null, tint = if (on) Color.White else c.text, modifier = Modifier.size(15.dp).padding(end = 2.dp))
                        if (f == ListFilter.MENTIONED) Icon(Icons.Outlined.Search, null, tint = if (on) Color.White else c.text, modifier = Modifier.size(15.dp).padding(end = 2.dp))
                        Text(f.label, color = if (on) Color.White else c.text, fontSize = 14.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold)
                    }
                }
            }
        }
        if (groups.isEmpty()) item {
            Text("Nema događaja u ovom razdoblju.", color = c.dim, fontSize = 15.sp, modifier = Modifier.padding(24.dp))
        }
        itemsIndexed(groups, key = { _, g -> g.first.toEpochDay() }) { _, (d, list) ->
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(Modifier.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(fmtDayLong(d), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.text, modifier = Modifier.weight(1f))
                    if (d == LocalDate.now()) Text("Danas", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White,
                        modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(c.accent).padding(horizontal = 8.dp, vertical = 2.dp))
                }
                DayEvents(list, calColor, calName, highlight, onLong, openEvent)
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

// ---------------- Satnica (dan / tjedan) ----------------

private data class Placed(val e: EventEntity, val top: Int, val dur: Int, val lane: Int, val lanes: Int)

private fun layoutDay(day: LocalDate, events: List<EventEntity>): List<Placed> {
    val start = day.startMs()
    val timed = events.filter { !it.allDay && it.coversDay(day) }
        .map { e ->
            val s = ((e.startMs - start) / 60000).toInt().coerceIn(0, 1440)
            val en = ((e.endMs - start) / 60000).toInt().coerceIn(s + 15, 1440)
            Triple(e, s, en)
        }.sortedBy { it.second }
    val out = mutableListOf<Placed>()
    var cluster = mutableListOf<Triple<EventEntity, Int, Int>>()
    var clusterEnd = -1
    fun flush() {
        val laneEnds = mutableListOf<Int>()
        val assigned = cluster.map { t ->
            var lane = laneEnds.indexOfFirst { it <= t.second }
            if (lane < 0) { laneEnds += t.third; lane = laneEnds.size - 1 } else laneEnds[lane] = t.third
            t to lane
        }
        assigned.forEach { (t, lane) -> out += Placed(t.first, t.second, t.third - t.second, lane, laneEnds.size) }
        cluster = mutableListOf()
    }
    for (t in timed) {
        if (cluster.isNotEmpty() && t.second >= clusterEnd) flush()
        cluster += t
        clusterEnd = maxOf(clusterEnd, t.third)
    }
    if (cluster.isNotEmpty()) flush()
    return out
}

@Composable
private fun TimeColumn(
    day: LocalDate, events: List<EventEntity>, calColor: Map<String, Long>, hourH: Dp,
    compact: Boolean, openEvent: (String) -> Unit, modifier: Modifier = Modifier, onLong: (EventEntity) -> Unit = {},
) {
    val c = LocalAdw.current
    val placed = remember(day, events) { layoutDay(day, events) }
    val sepColor = c.separator
    BoxWithConstraints(
        modifier.height(hourH * 24).drawBehind {
            val h = hourH.toPx()
            for (i in 0..23) drawLine(sepColor, Offset(0f, i * h), Offset(size.width, i * h), 1f)
        },
    ) {
        val w = maxWidth
        placed.forEach { p ->
            val color = evColor(p.e, calColor)
            val rem = p.e.key in LocalReminderKeys.current
            val height = (hourH * p.dur / 60).coerceAtLeast(22.dp)
            Column(
                Modifier.offset(x = w * p.lane / p.lanes, y = hourH * p.top / 60)
                    .width(w / p.lanes).height(height).padding(1.dp)
                    .clip(RoundedCornerShape(if (compact) 5.dp else 8.dp))
                    .background(color.copy(alpha = if (c.dark) 0.35f else 0.22f))
                    .combinedClickable(onClick = { openEvent(p.e.key) }, onLongClick = { onLong(p.e) })
                    .padding(horizontal = if (compact) 3.dp else 8.dp, vertical = 3.dp),
            ) {
                Text((if (rem) "! " else "") + p.e.title, fontSize = if (compact) 11.sp else 14.sp, fontWeight = FontWeight.Bold, color = c.text,
                    lineHeight = if (compact) 13.sp else 17.sp, overflow = TextOverflow.Ellipsis)
                if (!compact && p.dur >= 45) {
                    Text(p.e.timeLabel() + if (p.e.location.isNotBlank()) " · ${p.e.location}" else "", fontSize = 12.sp, color = c.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (p.e.selfResponse == "accepted") Text("✓ Potvrđeno", fontSize = 12.sp, color = c.success, fontWeight = FontWeight.Bold)
                        if (p.e.keyword != null) Text(p.e.keyword!!, fontSize = 12.sp, color = c.accentText, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (day == LocalDate.now()) {
            val now = LocalTime.now()
            val y = hourH * (now.hour * 60 + now.minute) / 60
            Box(Modifier.offset(y = y - 1.dp).fillMaxWidth().height(2.dp).background(c.errorBg))
        }
    }
}

@Composable
private fun HourGutter(hourH: Dp) {
    val c = LocalAdw.current
    Column(Modifier.width(44.dp)) {
        for (h in 0..23) {
            Box(Modifier.height(hourH).fillMaxWidth()) {
                if (h > 0) Text("%02d:00".format(h), fontSize = 11.sp, color = c.dim,
                    modifier = Modifier.align(Alignment.TopEnd).offset(y = (-7).dp).padding(end = 6.dp))
            }
        }
    }
}

@Composable
private fun AllDayRow(days: List<LocalDate>, events: List<EventEntity>, calColor: Map<String, Long>, gutter: Boolean, openEvent: (String) -> Unit) {
    val c = LocalAdw.current
    val any = days.any { d -> events.any { it.allDay && it.coversDay(d) } }
    if (!any) return
    Row(Modifier.fillMaxWidth().background(c.header).padding(vertical = 3.dp)) {
        if (gutter) Text("cijeli\ndan", fontSize = 10.sp, color = c.dim, lineHeight = 11.sp, textAlign = TextAlign.End, modifier = Modifier.width(44.dp).padding(end = 6.dp))
        days.forEach { d ->
            Column(Modifier.weight(1f).padding(horizontal = 1.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                events.filter { it.allDay && it.coversDay(d) }.take(3).forEach { e ->
                    Text(
                        e.title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp))
                            .background(evColor(e, calColor).copy(alpha = 0.25f))
                            .clickable { openEvent(e.key) }.padding(horizontal = 4.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberHourScroll(hourH: Dp) = rememberScrollState().also { s ->
    val px = with(LocalDensity.current) { (hourH * 7).roundToPx() }
    LaunchedEffect(Unit) { s.scrollTo(px) }
}

@Composable
private fun WeekView(
    sel: LocalDate, events: List<EventEntity>, calColor: Map<String, Long>,
    onSelect: (LocalDate) -> Unit, openEvent: (String) -> Unit, onLong: (EventEntity) -> Unit, openDay: (LocalDate) -> Unit,
) {
    val c = LocalAdw.current
    val days = (0..6).map { sel.mondayOfWeek().plusDays(it.toLong()) }
    val hourH = 48.dp
    val scroll = rememberHourScroll(hourH)
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(c.header).padding(top = 6.dp, bottom = 6.dp)) {
            Spacer(Modifier.width(44.dp))
            days.forEachIndexed { i, d ->
                val today = d == LocalDate.now()
                Column(Modifier.weight(1f).clickable { openDay(d) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(Hr.daysLetter[i], fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.dim)
                    Box(Modifier.size(30.dp).clip(CircleShape).background(if (today) c.accent else Color.Transparent), contentAlignment = Alignment.Center) {
                        Text("${d.dayOfMonth}", fontSize = 14.sp, fontWeight = if (today) FontWeight.Bold else FontWeight.Normal, color = if (today) Color.White else c.text)
                    }
                }
            }
        }
        AllDayRow(days, events, calColor, gutter = true, openEvent = openEvent)
        HorizontalDivider(color = c.separator)
        Row(Modifier.fillMaxSize().verticalScroll(scroll).padding(top = 8.dp, end = 4.dp)) {
            HourGutter(hourH)
            days.forEachIndexed { i, d ->
                TimeColumn(
                    d, events, calColor, hourH, compact = true, openEvent = openEvent, onLong = onLong,
                    modifier = Modifier.weight(1f).background(if (i >= 5) c.separator.copy(alpha = 0.3f) else Color.Transparent),
                )
            }
        }
    }
}

@Composable
private fun DayView(sel: LocalDate, events: List<EventEntity>, calColor: Map<String, Long>, onSelect: (LocalDate) -> Unit, openEvent: (String) -> Unit, onLong: (EventEntity) -> Unit) {
    val c = LocalAdw.current
    val days = (0..6).map { sel.mondayOfWeek().plusDays(it.toLong()) }
    val hourH = 56.dp
    val scroll = rememberHourScroll(hourH)
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(c.header).padding(6.dp)) {
            days.forEachIndexed { i, d ->
                val isSel = d == sel
                val has = events.any { it.coversDay(d) }
                Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { onSelect(d) }.padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(Hr.daysLetter[i], fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.dim)
                    Box(Modifier.size(34.dp).clip(CircleShape).background(if (isSel) c.accent else Color.Transparent), contentAlignment = Alignment.Center) {
                        Text("${d.dayOfMonth}", fontSize = 15.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSel) Color.White else if (d == LocalDate.now()) c.accentText else c.text)
                    }
                    Box(Modifier.size(5.dp).clip(CircleShape).background(if (has && !isSel) c.dim else Color.Transparent))
                }
            }
        }
        AllDayRow(listOf(sel), events, calColor, gutter = false, openEvent = openEvent)
        HorizontalDivider(color = c.separator)
        Row(Modifier.fillMaxSize().verticalScroll(scroll).padding(top = 8.dp, end = 12.dp)) {
            HourGutter(hourH)
            TimeColumn(sel, events, calColor, hourH, compact = false, openEvent = openEvent, modifier = Modifier.weight(1f), onLong = onLong)
        }
    }
}

// ---------------- Godina ----------------

@Composable
private fun YearView(year: Int, events: List<EventEntity>, openMonth: (YearMonth) -> Unit) {
    val c = LocalAdw.current
    val busy = remember(events) {
        val set = HashSet<LocalDate>()
        events.forEach { e ->
            var d = e.startMs.toLdt().toLocalDate()
            val end = (if (e.endMs > e.startMs) e.endMs - 1 else e.endMs).toLdt().toLocalDate()
            var guard = 0
            while (!d.isAfter(end) && guard++ < 62) { set += d; d = d.plusDays(1) }
        }
        set
    }
    val today = LocalDate.now()
    LazyVerticalGrid(
        columns = GridCells.Fixed(3), modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items((1..12).toList()) { m ->
            val ym = YearMonth.of(year, m)
            val cur = ym == YearMonth.from(today)
            Column(
                Modifier.clip(RoundedCornerShape(10.dp)).background(if (cur) c.card else Color.Transparent)
                    .clickable { openMonth(ym) }.padding(4.dp),
            ) {
                Text(Hr.monthsNom[m - 1], fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (cur) c.accentText else c.text, modifier = Modifier.padding(start = 2.dp, bottom = 2.dp))
                Row { Hr.daysLetter.forEach { Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = c.dim) } }
                val first = ym.atDay(1).dayOfWeek.value - 1
                val cells = List(first) { null } + (1..ym.lengthOfMonth()).map { ym.atDay(it) }
                cells.chunked(7).forEach { week ->
                    Row {
                        for (i in 0 until 7) {
                            val d = week.getOrNull(i)
                            Box(Modifier.weight(1f).height(16.dp), contentAlignment = Alignment.Center) {
                                if (d != null) {
                                    val isToday = d == today
                                    val isBusy = d in busy
                                    Box(
                                        Modifier.size(15.dp).clip(CircleShape).background(
                                            when { isToday -> c.accent; isBusy -> Color(0xFFE66100).copy(alpha = 0.25f); else -> Color.Transparent }
                                        ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("${d.dayOfMonth}", fontSize = 9.sp, color = if (isToday) Color.White else c.text,
                                            fontWeight = if (isToday || isBusy) FontWeight.Bold else FontWeight.Normal)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun MonthJump(text: String, forward: Boolean, onClick: () -> Unit) {
    val c = LocalAdw.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp).height(48.dp)
            .clip(RoundedCornerShape(24.dp)).background(c.button).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        if (!forward) Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = c.text)
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.text, modifier = Modifier.padding(horizontal = 6.dp))
        if (forward) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = c.text)
    }
}
