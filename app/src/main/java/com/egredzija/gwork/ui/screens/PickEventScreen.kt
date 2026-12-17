package com.egredzija.gwork.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.egredzija.gwork.data.EventEntity
import com.egredzija.gwork.repo
import com.egredzija.gwork.ui.BackBtn
import com.egredzija.gwork.ui.BoxedList
import com.egredzija.gwork.ui.HeaderBar
import com.egredzija.gwork.ui.ReminderSheet
import com.egredzija.gwork.ui.UiBus
import com.egredzija.gwork.ui.colorMap
import com.egredzija.gwork.ui.eventColor
import com.egredzija.gwork.ui.fmtDateShort
import com.egredzija.gwork.ui.fmtDayLong
import com.egredzija.gwork.ui.fmtTime
import com.egredzija.gwork.ui.isVisible
import com.egredzija.gwork.ui.nameMap
import com.egredzija.gwork.ui.startMs
import com.egredzija.gwork.ui.theme.LocalAdw
import com.egredzija.gwork.ui.toDate
import com.egredzija.gwork.ui.toLdt
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.time.LocalDate

private fun plain(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").replace('đ', 'd')

/** Odabir postojećeg događaja za osobni podsjetnik. */
@Composable
fun PickEventScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    val repo = ctx.repo
    val c = LocalAdw.current
    val scope = rememberCoroutineScope()
    val settings by repo.prefs.state.collectAsState()
    val cals by repo.db.calendars().all().collectAsState(initial = emptyList())
    val today = LocalDate.now()
    val flow = remember { repo.db.events().between(System.currentTimeMillis(), today.plusDays(120).startMs()) }
    val all by flow.collectAsState(initial = emptyList())
    var query by remember { mutableStateOf("") }
    var chosen by remember { mutableStateOf<EventEntity?>(null) }
    val snack = remember { SnackbarHostState() }
    val colors = colorMap(cals, settings)
    val names = nameMap(cals, settings)
    val list = all.filter { isVisible(it, settings) && (query.isBlank() || plain(it.title + " " + it.location).contains(plain(query.trim()))) }
    val groups = list.groupBy { it.startMs.toDate() }.toSortedMap()

    Box(Modifier.fillMaxSize().background(c.window)) {
        Column(Modifier.fillMaxSize()) {
            HeaderBar("Odaberi događaj", subtitle = "za osobni podsjetnik", start = { BackBtn(back) })
            OutlinedTextField(
                query, { query = it }, label = { Text("Traži po nazivu ili mjestu") }, singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            )
            LazyColumn(
                Modifier.fillMaxSize().navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (groups.isEmpty()) item { Text("Nema nadolazećih događaja.", color = c.dim, modifier = Modifier.padding(12.dp)) }
                groups.forEach { (day, evs) ->
                    item(key = day.toEpochDay()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(fmtDayLong(day), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.text, modifier = Modifier.padding(start = 6.dp))
                            BoxedList {
                                evs.forEachIndexed { i, e ->
                                    if (i > 0) com.egredzija.gwork.ui.RowSeparator()
                                    EventRow(e, com.egredzija.gwork.ui.evColor(e, colors), names[e.calendarId]) { chosen = e }
                                }
                            }
                        }
                    }
                }
            }
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).padding(12.dp).navigationBarsPadding()) { data ->
            SavedSnack(data.visuals.message, onOk = { data.dismiss() }, onShow = { data.performAction() })
        }
    }

    chosen?.let { ev ->
        ReminderSheet(ev, onDismiss = { chosen = null }) { at ->
            chosen = null
            scope.launch {
                val r = snack.showSnackbar(
                    message = "${fmtDateShort(at.toLdt().toLocalDate())} u ${fmtTime(at.toLdt())} · ${ev.title}",
                    actionLabel = "Prikaži u kalendaru", duration = SnackbarDuration.Long,
                )
                if (r == SnackbarResult.ActionPerformed) {
                    UiBus.focusEvent.value = ev.key
                    back()
                }
            }
        }
    }
}
