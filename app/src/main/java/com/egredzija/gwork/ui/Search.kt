package com.egredzija.gwork.ui

import android.text.Html
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.egredzija.gwork.data.EventEntity
import com.egredzija.gwork.repo
import com.egredzija.gwork.ui.theme.LocalAdw
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.time.LocalDate
import java.time.ZoneId

/** Rezultati pretrage ostaju zapamćeni dok se ne pritisne „Poništi traženje”. */
class SearchResult(val label: String, val events: List<EventEntity>)

object SearchState {
    val result: MutableState<SearchResult?> = mutableStateOf(null)
}

private enum class SearchMode { MENU, RANGE, DATE, KEYWORD }

private fun norm(s: String): String =
    Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").replace('đ', 'd')

private fun LocalDate.ms(): Long = atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchSheet(colorOf: (EventEntity) -> Color, onDismiss: () -> Unit, onOpen: (EventEntity) -> Unit) {
    val c = LocalAdw.current
    val ctx = LocalContext.current
    val repo = ctx.repo
    val scope = rememberCoroutineScope()
    val result by SearchState.result
    var mode by remember { mutableStateOf(SearchMode.MENU) }
    var from by remember { mutableStateOf(LocalDate.now()) }
    var to by remember { mutableStateOf(LocalDate.now().plusDays(7)) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var word by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val accounts = remember { repo.prefs.value.accounts }
    var account by remember { mutableStateOf<String?>(null) }
    var accChosen by remember { mutableStateOf(accounts.size < 2) }

    fun pickDate(d: LocalDate, set: (LocalDate) -> Unit) =
        showDateWheel(d, set)

    fun run(label: String, start: LocalDate, endExcl: LocalDate, filter: (EventEntity) -> Boolean) {
        busy = true
        scope.launch {
            val s = repo.prefs.value.copy(viewAccount = "")
            val raw = repo.db.events().search(start.ms(), endExcl.ms())
            val list = applyConfirmAccount(raw.filter { (account == null || it.accountId == account) && isVisible(it, s) && filter(it) }, s)
                .sortedWith(compareByDescending<EventEntity> { it.startMs }.thenBy { !it.allDay })
            val who = if (accounts.size < 2) "" else " · " + (account?.substringBefore("@") ?: "svi mailovi")
            SearchState.result.value = SearchResult(label + who, list)
            busy = false
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.header) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 20.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val res = result
            if (res != null) {
                // ---- Rezultati ----
                Text("Rezultati pretrage", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = c.text, modifier = Modifier.padding(start = 4.dp))
                Text("${res.label} · ${res.events.size} ${if (res.events.size == 1) "događaj" else "događaja"}", fontSize = 13.sp, color = c.dim, modifier = Modifier.padding(start = 4.dp))
                if (res.events.isEmpty()) {
                    Text("Ništa nije pronađeno.", fontSize = 15.sp, color = c.dim, modifier = Modifier.padding(vertical = 20.dp, horizontal = 4.dp))
                } else {
                    LazyColumn(
                        Modifier.fillMaxWidth().heightIn(max = 420.dp).clip(RoundedCornerShape(12.dp)).background(c.card),
                    ) {
                        items(res.events, key = { it.key }) { e ->
                            Row(
                                Modifier.fillMaxWidth().clickable { onOpen(e) }.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(colorOf(e)))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(e.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val d = e.startMs.toDate()
                                    Text(
                                        fmtDayLong(d) + " ${d.year}. · " + if (e.allDay) "cijeli dan" else fmtTime(e.startMs),
                                        fontSize = 13.sp, color = c.dim, maxLines = 1,
                                    )
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = c.dim)
                            }
                        }
                    }
                }
                SearchOption(Icons.Filled.Close, "Poništi traženje", c.destructive) {
                    SearchState.result.value = null; mode = SearchMode.MENU; accChosen = accounts.size < 2
                }
                return@Column
            }

            when (mode) {
                SearchMode.MENU -> if (!accChosen) {
                    Text("Na kojem mailu tražiš?", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = c.text, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
                    accounts.forEach { a ->
                        AccountOption(a.id, Color(a.color)) { account = a.id; accChosen = true }
                    }
                    AccountOption("Svi", null) { account = null; accChosen = true }
                } else {
                    if (accounts.size >= 2) Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(CircleShape).clickable { accChosen = false }, contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Natrag", tint = c.text)
                        }
                        Column {
                            Text("Traži događaje", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = c.text)
                            Text(account ?: "Svi mailovi", fontSize = 13.sp, color = c.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    } else Text("Traži događaje", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = c.text, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
                    SearchOption(Icons.Outlined.DateRange, "Prema razdoblju", c.text) { mode = SearchMode.RANGE }
                    SearchOption(Icons.Outlined.CalendarMonth, "Točan datum", c.text) { mode = SearchMode.DATE }
                    SearchOption(Icons.Outlined.Search, "Ključna riječ", c.text) { mode = SearchMode.KEYWORD }
                    SearchOption(Icons.Filled.Close, "Poništi traženje", c.faint) { onDismiss() }
                }
                else -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(CircleShape).clickable { mode = SearchMode.MENU }, contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Natrag", tint = c.text)
                        }
                        Text(
                            when (mode) { SearchMode.RANGE -> "Prema razdoblju"; SearchMode.DATE -> "Točan datum"; else -> "Ključna riječ" },
                            fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = c.text,
                        )
                    }
                    when (mode) {
                        SearchMode.RANGE -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Od", fontSize = 12.sp, color = c.dim)
                                FieldButton(fmtDateShort(from) + " ${from.year}.") { pickDate(from) { from = it; if (to < it) to = it } }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Do", fontSize = 12.sp, color = c.dim)
                                FieldButton(fmtDateShort(to) + " ${to.year}.") { pickDate(to) { to = it; if (from > it) from = it } }
                            }
                        }
                        SearchMode.DATE -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Datum", fontSize = 12.sp, color = c.dim)
                            FieldButton(fmtDayLong(date) + " ${date.year}.") { pickDate(date) { date = it } }
                        }
                        else -> OutlinedTextField(
                            word, { word = it }, singleLine = true,
                            label = { Text("Riječ u naslovu, opisu ili mjestu") }, placeholder = { Text("npr. mario") },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    if (busy) Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(28.dp)) }
                    else PillButton("Traži", Modifier.fillMaxWidth(), primary = true, enabled = mode != SearchMode.KEYWORD || word.isNotBlank()) {
                        when (mode) {
                            SearchMode.RANGE -> run("${fmtDateShort(from)} – ${fmtDateShort(to)}", from, to.plusDays(1)) { true }
                            SearchMode.DATE -> run(fmtDayLong(date), date, date.plusDays(1)) { true }
                            else -> {
                                val q = norm(word.trim())
                                run("„${word.trim()}”", LocalDate.now().minusYears(5), LocalDate.now().plusYears(5)) { e ->
                                    val desc = runCatching { Html.fromHtml(e.description, Html.FROM_HTML_MODE_COMPACT).toString() }.getOrDefault(e.description)
                                    norm(e.title).contains(q) || norm(desc).contains(q) || norm(e.location).contains(q)
                                }
                            }
                        }
                    }
                    SearchOption(Icons.Filled.Close, "Poništi traženje", c.faint) { mode = SearchMode.MENU }
                }
            }
        }
    }
}

@Composable
private fun SearchOption(icon: ImageVector, text: String, color: Color, onClick: () -> Unit) {
    val c = LocalAdw.current
    Row(
        Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(12.dp)).background(c.button).clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = color, modifier = Modifier.weight(1f))
        if (color != c.destructive && color != c.faint) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = c.dim)
    }
}

@Composable
private fun AccountOption(text: String, color: Color?, onClick: () -> Unit) {
    val c = LocalAdw.current
    Row(
        Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(12.dp)).background(c.button).clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(color ?: c.accent), contentAlignment = Alignment.Center) {
            if (color != null) Text(text.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
            else Icon(Icons.Outlined.Search, null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = c.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = c.dim)
    }
}
