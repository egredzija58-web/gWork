package com.egredzija.gwork.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.egredzija.gwork.ui.theme.LocalAdw

/** Zahtjev za odabir vremena; prikazuje ga TimeWheelHost u korijenu aplikacije. */
class TimeRequest(val hour: Int, val minute: Int, val onPick: (Int, Int) -> Unit)

/** Zahtjev za odabir datuma. */
class DateRequest(val date: java.time.LocalDate, val onPick: (java.time.LocalDate) -> Unit)

object TimeWheel {
    val request: MutableState<TimeRequest?> = mutableStateOf(null)
    val dateRequest: MutableState<DateRequest?> = mutableStateOf(null)
}

/** Otvori birač datuma u stilu aplikacije (kotačići dan, mjesec, godina). */
fun showDateWheel(date: java.time.LocalDate, onPick: (java.time.LocalDate) -> Unit) {
    TimeWheel.dateRequest.value = DateRequest(date, onPick)
}

/** Otvori birač vremena u stilu aplikacije (kotačići sati i minuta). */
fun showTimeWheel(hour: Int, minute: Int, onPick: (Int, Int) -> Unit) {
    TimeWheel.request.value = TimeRequest(hour, minute, onPick)
}

@Composable
fun TimeWheelHost() {
    TimeWheel.dateRequest.value?.let { dr ->
        DateWheelDialog(dr.date, onDismiss = { TimeWheel.dateRequest.value = null }) { d ->
            TimeWheel.dateRequest.value = null
            dr.onPick(d)
        }
    }
    val req = TimeWheel.request.value ?: return
    TimeWheelDialog(req.hour, req.minute, onDismiss = { TimeWheel.request.value = null }) { h, m ->
        TimeWheel.request.value = null
        req.onPick(h, m)
    }
}

private val ItemH = 52.dp
private const val VISIBLE = 5

@Composable
fun TimeWheelDialog(hour: Int, minute: Int, onDismiss: () -> Unit, onPick: (Int, Int) -> Unit) {
    val c = LocalAdw.current
    var h by remember { mutableIntStateOf(hour) }
    var m by remember { mutableIntStateOf(minute) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.card).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Odaberi vrijeme", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = c.text)
            Spacer(Modifier.height(4.dp))
            Text("Povuci brojeve gore ili dolje", fontSize = 13.sp, color = c.dim)
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Wheel(count = 24, initial = hour) { h = it }
                Text(":", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = c.text, modifier = Modifier.padding(horizontal = 10.dp))
                Wheel(count = 60, initial = minute) { m = it }
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(24.dp)).background(c.button).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) { Text("Odustani", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.text) }
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(24.dp)).background(c.accent).clickable { onPick(h, m) },
                    contentAlignment = Alignment.Center,
                ) { Text("U redu", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White) }
            }
        }
    }
}

@Composable
fun DateWheelDialog(date: java.time.LocalDate, onDismiss: () -> Unit, onPick: (java.time.LocalDate) -> Unit) {
    val c = LocalAdw.current
    val firstYear = minOf(date.year, java.time.LocalDate.now().year) - 5
    val years = maxOf(date.year, java.time.LocalDate.now().year) + 10 - firstYear + 1
    var d by remember { mutableIntStateOf(date.dayOfMonth) }
    var m by remember { mutableIntStateOf(date.monthValue) }
    var y by remember { mutableIntStateOf(date.year) }
    val ym = java.time.YearMonth.of(y, m)
    val result = ym.atDay(d.coerceAtMost(ym.lengthOfMonth()))
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.card).padding(vertical = 20.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Odaberi datum", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = c.text)
            Spacer(Modifier.height(4.dp))
            Text(fmtDayLong(result) + " ${result.year}.", fontSize = 14.sp, color = c.accentText, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Wheel(count = 31, initial = date.dayOfMonth - 1, width = 64.dp, label = { "${it + 1}." }, fontSize = 24.sp) { d = it + 1 }
                Wheel(count = 12, initial = date.monthValue - 1, width = 118.dp, label = { Hr.monthsNom[it] }, fontSize = 18.sp) { m = it + 1 }
                Wheel(count = years, initial = date.year - firstYear, width = 78.dp, loop = false, label = { "${firstYear + it}" }, fontSize = 22.sp) { y = firstYear + it }
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(24.dp)).background(c.button).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) { Text("Odustani", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.text) }
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(24.dp)).background(c.accent).clickable { onPick(result) },
                    contentAlignment = Alignment.Center,
                ) { Text("U redu", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White) }
            }
        }
    }
}

/** Jedan kotačić: fiksna kockica u sredini, brojevi klize kroz nju i kruže (23 → 00). */
@Composable
private fun Wheel(
    count: Int, initial: Int,
    width: androidx.compose.ui.unit.Dp = 92.dp,
    loop: Boolean = true,
    fontSize: androidx.compose.ui.unit.TextUnit = 30.sp,
    label: (Int) -> String = { "%02d".format(it) },
    onValue: (Int) -> Unit,
) {
    val c = LocalAdw.current
    val ctx = LocalContext.current
    val loops = if (loop) 400 else 1
    val start = count * (loops / 2) + initial
    // Uz gornji razmak od 2 stavke, prva vidljiva stavka je ona u sredini.
    val state = rememberLazyListState(initialFirstVisibleItemIndex = start)
    val fling = rememberSnapFlingBehavior(state)
    val centered by remember {
        derivedStateOf {
            val info = state.layoutInfo
            val mid = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo.minByOrNull { kotlin.math.abs(it.offset + it.size / 2 - mid) }?.index ?: start
        }
    }
    LaunchedEffect(state) {
        var last = -1
        snapshotFlow { centered }.collect { idx ->
            val v = idx % count
            if (last != -1 && v != last) tickWheel(ctx)
            last = v
            onValue(v)
        }
    }
    Box(Modifier.width(width).height(ItemH * VISIBLE), contentAlignment = Alignment.Center) {
        // Fiksna kockica za odabranu vrijednost.
        Box(Modifier.fillMaxWidth().height(ItemH).clip(RoundedCornerShape(14.dp)).background(c.accent.copy(alpha = 0.18f)))
        LazyColumn(
            state = state, flingBehavior = fling,
            contentPadding = PaddingValues(vertical = ItemH * (VISIBLE / 2)),
            modifier = Modifier.fillMaxWidth().height(ItemH * VISIBLE),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items(count * loops) { i ->
                val dist = kotlin.math.abs(i - centered)
                val sel = dist == 0
                Box(
                    Modifier.height(ItemH).fillMaxWidth().graphicsLayer {
                        alpha = when (dist) { 0 -> 1f; 1 -> 0.55f; else -> 0.25f }
                        val s = if (sel) 1f else 0.85f
                        scaleX = s; scaleY = s
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label(i % count), fontSize = fontSize, maxLines = 1,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (sel) c.accentText else c.text,
                    )
                }
            }
        }
    }
}

private fun tickWheel(ctx: android.content.Context) {
    runCatching {
        val vib = if (android.os.Build.VERSION.SDK_INT >= 31)
            ctx.getSystemService(android.os.VibratorManager::class.java).defaultVibrator
        else @Suppress("DEPRECATION") ctx.getSystemService(android.os.Vibrator::class.java)
        vib.vibrate(android.os.VibrationEffect.createPredefined(android.os.VibrationEffect.EFFECT_TICK))
    }
}
