package com.egredzija.gwork.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.egredzija.gwork.repo
import com.egredzija.gwork.ui.screens.AttachmentScreen
import com.egredzija.gwork.ui.screens.CalendarScreen
import com.egredzija.gwork.ui.screens.EventDetailScreen
import com.egredzija.gwork.ui.screens.KeywordsScreen
import com.egredzija.gwork.ui.screens.LoginScreen
import com.egredzija.gwork.ui.screens.NewEventScreen
import com.egredzija.gwork.ui.screens.NotificationsScreen
import com.egredzija.gwork.ui.screens.PickEventScreen
import com.egredzija.gwork.ui.screens.SettingsScreen
import com.egredzija.gwork.ui.theme.GWorkTheme
import com.egredzija.gwork.ui.theme.LocalAdw

fun enc(s: String): String = Uri.encode(s)

/** Početni zaslon traje 1,5 s; za to vrijeme već teče sinkronizacija. */
object Startup {
    const val SPLASH_MS = 1500L
    var coldStart = 0L
    var handled = false
    fun splashVisible() = coldStart > 0 && android.os.SystemClock.elapsedRealtime() - coldStart < SPLASH_MS
    fun msUntilSplashEnds() = (SPLASH_MS - (android.os.SystemClock.elapsedRealtime() - coldStart)).coerceAtLeast(0)
}

class MainActivity : ComponentActivity() {
    private val pendingEvent = mutableStateOf<String?>(null)
    private val pendingDraft = mutableStateOf<com.egredzija.gwork.ui.EventDraft?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        if (savedInstanceState == null) Startup.coldStart = android.os.SystemClock.elapsedRealtime()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingEvent.value = intent?.getStringExtra("eventKey")
        if (savedInstanceState == null) pendingDraft.value = com.egredzija.gwork.ui.CalendarIntent.parse(this, intent)

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            registerForActivityResult(ActivityResultContracts.RequestPermission()) {}.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val repo = applicationContext.repo
        setContent {
            val settings by repo.prefs.state.collectAsStateWithLifecycle()
            GWorkTheme(settings.theme, settings.accent) {
                Box(Modifier.fillMaxSize().background(LocalAdw.current.window)) {
                    val nav = rememberNavController()
                    AppNav(nav, start = if (repo.activeAccounts().isNotEmpty()) "home" else "login")
                    com.egredzija.gwork.ui.TimeWheelHost()
                    SplashOverlay()
                    val pe by pendingEvent
                    LaunchedEffect(pe) {
                        pe?.let { if (repo.auth.hasAnyAccount) nav.navigate("event/${enc(it)}") }
                        pendingEvent.value = null
                    }
                    // „Dodaj u kalendar” iz druge aplikacije ili .ics datoteka → novi događaj s upisanim podacima
                    val pd by pendingDraft
                    LaunchedEffect(pd) {
                        val d = pd ?: return@LaunchedEffect
                        pendingDraft.value = null
                        if (repo.auth.hasAnyAccount) {
                            com.egredzija.gwork.ui.UiBus.draft = d
                            val day = (d.start?.toLocalDate() ?: java.time.LocalDate.now()).toEpochDay()
                            nav.navigate("new/$day/-")
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        com.egredzija.gwork.icon.DateIcon.inForeground = true
    }

    override fun onStop() {
        super.onStop()
        com.egredzija.gwork.icon.DateIcon.inForeground = false
        // Ikonu mijenjaj tek kad aplikacija ode s zaslona (ne pri okretanju ili promjeni teme).
        if (!isChangingConfigurations) runCatching { com.egredzija.gwork.icon.DateIcon.refresh(this) }
    }

    override fun onResume() {
        super.onResume()
        com.egredzija.gwork.sync.Notifier.resetSummaries(this)
        runCatching { com.egredzija.gwork.icon.DateIcon.refresh(this) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra("eventKey")?.let { pendingEvent.value = it }
        com.egredzija.gwork.ui.CalendarIntent.parse(this, intent)?.let { pendingDraft.value = it }
    }
}

@Composable
fun AppNav(nav: NavHostController, start: String) {
    NavHost(navController = nav, startDestination = start) {
        composable("login") {
            LoginScreen(addMode = false, onDone = { nav.navigate("home") { popUpTo("login") { inclusive = true } } })
        }
        composable("addAccount") {
            LoginScreen(addMode = true, onDone = { nav.popBackStack() }, back = { nav.popBackStack() })
        }
        composable("home") {
            CalendarScreen(
                openEvent = { nav.navigate("event/${enc(it)}") },
                newEvent = { day, acc -> nav.navigate("new/$day/${enc(acc ?: "-")}") },
                openSettings = { nav.navigate("settings") },
                pickEvent = { nav.navigate("pickEvent") },
            )
        }
        composable("pickEvent") {
            PickEventScreen(back = { nav.popBackStack() })
        }
        composable("event/{key}") { e ->
            val key = Uri.decode(e.arguments?.getString("key") ?: "")
            EventDetailScreen(
                key = key,
                back = { nav.popBackStack() },
                openAttachment = { idx -> nav.navigate("attachment/${enc(key)}/$idx") },
            )
        }
        composable("attachment/{key}/{idx}") { e ->
            AttachmentScreen(
                key = Uri.decode(e.arguments?.getString("key") ?: ""),
                index = e.arguments?.getString("idx")?.toIntOrNull() ?: 0,
                back = { nav.popBackStack() },
            )
        }
        composable("new/{day}/{acc}") { e ->
            NewEventScreen(
                day = e.arguments?.getString("day")?.toLongOrNull(),
                account = Uri.decode(e.arguments?.getString("acc") ?: "-").takeIf { it != "-" },
                back = { nav.popBackStack() },
            )
        }
        composable("settings") {
            SettingsScreen(
                back = { nav.popBackStack() },
                openNotifications = { nav.navigate("notifications") },
                openKeywords = { nav.navigate("keywords") },
                addAccount = { nav.navigate("addAccount") },
                signedOut = { nav.navigate("login") { popUpTo(0) } },
            )
        }
        composable("notifications") { NotificationsScreen(back = { nav.popBackStack() }) }
        composable("keywords") {
            KeywordsScreen(back = { nav.popBackStack() }, openEvent = { nav.navigate("event/${enc(it)}") })
        }
    }
}
