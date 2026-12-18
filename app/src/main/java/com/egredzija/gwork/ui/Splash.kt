package com.egredzija.gwork.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.egredzija.gwork.R
import com.egredzija.gwork.icon.DateIcon
import com.egredzija.gwork.repo
import kotlinx.coroutines.delay
import java.time.LocalDate

/** Ista ikona kakva je na početnom zaslonu (klasična ili s datumom, tamna/svijetla). */
@Composable
fun CurrentAppIcon(size: Dp) {
    val ctx = LocalContext.current
    val dateIcon = ctx.repo.prefs.value.dateIcon
    val (bg, fg, tileColor) = if (dateIcon) {
        val d = LocalDate.now()
        val st = if (DateIcon.isDark(ctx)) "dk" else "lt"
        val b = ctx.resources.getIdentifier("dic_b${d.dayOfMonth}_$st", "drawable", ctx.packageName)
        val f = ctx.resources.getIdentifier("dic_w${d.dayOfWeek.value}", "drawable", ctx.packageName)
        Triple(b, f, Color.Transparent)
    } else Triple(0, R.drawable.ic_launcher_foreground, Color(0xFF242428))
    // Adaptivna ikona: vidi se unutarnjih 72 od 108 jedinica, pa sloj povećamo 1,5×.
    Box(
        Modifier.size(size).shadow(16.dp, RoundedCornerShape(size * 0.24f)).clip(RoundedCornerShape(size * 0.24f)).background(tileColor),
        contentAlignment = Alignment.Center,
    ) {
        if (bg != 0) Image(painterResource(bg), null, Modifier.requiredSize(size * 1.5f), contentScale = ContentScale.FillBounds)
        if (fg != 0) Image(painterResource(fg), null, Modifier.requiredSize(size * 1.5f), contentScale = ContentScale.FillBounds)
    }
}

/** Početni zaslon (1,5 s) s trenutnom ikonom aplikacije; u međuvremenu ide sinkronizacija. */
@Composable
fun SplashOverlay() {
    val ctx = LocalContext.current
    var show by remember { mutableStateOf(Startup.splashVisible()) }
    if (!show && !Startup.splashVisible()) return
    val dark = remember { DateIcon.isDark(ctx) }
    val scale = remember { Animatable(0.82f) }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(Startup.msUntilSplashEnds())
        show = false
    }
    AnimatedVisibility(show, enter = fadeIn(tween(0)), exit = fadeOut(tween(300))) {
        Box(
            Modifier.fillMaxSize().background(if (dark) Color(0xFF1C1C1F) else Color(0xFFFAFAFB)),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value }) { CurrentAppIcon(132.dp) }
        }
    }
}
