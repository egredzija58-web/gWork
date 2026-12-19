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
    // Samo vektorski slojevi (painterResource ne podržava layer-list).
    val layers: List<Int>
    val tileColor: Color
    if (dateIcon) {
        val d = LocalDate.now()
        val st = if (DateIcon.isDark(ctx)) "dk" else "lt"
        fun id(n: String) = ctx.resources.getIdentifier(n, "drawable", ctx.packageName)
        layers = listOf(id("dic_bg_$st"), id("dic_n${d.dayOfMonth}_$st"), id("dic_w${d.dayOfWeek.value}" + if (I18n.en) "_en" else "")).filter { it != 0 }
        tileColor = if (st == "dk") Color(0xFF2C2C2C) else Color(0xFFFAFAFB)
    } else {
        layers = listOf(R.drawable.ic_launcher_foreground)
        tileColor = Color(0xFF2C2C2C)
    }
    val accent = Color(ctx.repo.prefs.value.accent)
    // Adaptivna ikona: vidi se unutarnjih 72 od 108 jedinica, pa slojeve povećamo 1,5×.
    Box(
        Modifier.size(size).shadow(16.dp, RoundedCornerShape(size * 0.24f)).clip(RoundedCornerShape(size * 0.24f)).background(tileColor),
        contentAlignment = Alignment.Center,
    ) {
        layers.forEachIndexed { i, res ->
            // Dan i crtica ikone s datumom prate boju naglaska.
            val tint = if (dateIcon && i == layers.lastIndex) androidx.compose.ui.graphics.ColorFilter.tint(accent) else null
            Image(painterResource(res), null, Modifier.requiredSize(size * 1.5f), contentScale = ContentScale.FillBounds, colorFilter = tint)
        }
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
            Modifier.fillMaxSize().background(if (dark) Color(0xFF1D1D1D) else Color(0xFFFAFAFB)),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value }) { CurrentAppIcon(132.dp) }
        }
    }
}
