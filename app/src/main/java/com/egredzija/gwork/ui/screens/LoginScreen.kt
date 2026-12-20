package com.egredzija.gwork.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import com.egredzija.gwork.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.egredzija.gwork.auth.AuthManager
import com.egredzija.gwork.repo
import com.egredzija.gwork.sync.SyncWorker
import com.egredzija.gwork.ui.ActionRow
import com.egredzija.gwork.ui.BoxedList
import com.egredzija.gwork.ui.RowSeparator
import com.egredzija.gwork.ui.SuggestedButton
import com.egredzija.gwork.ui.theme.LocalAdw
import kotlinx.coroutines.launch
import java.security.MessageDigest

fun signingSha1(ctx: Context): String = runCatching {
    val info = ctx.packageManager.getPackageInfo(ctx.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
    val cert = info.signingInfo!!.apkContentsSigners[0].toByteArray()
    MessageDigest.getInstance("SHA-1").digest(cert).joinToString(":") { "%02X".format(it) }
}.getOrDefault("?")

fun copy(ctx: Context, label: String, text: String) {
    ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(ctx, com.egredzija.gwork.ui.I18n.t("Kopirano: $label"), Toast.LENGTH_SHORT).show()
}

@Composable
fun AppIcon(size: Int = 112) {
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.24).dp)).background(Color(0xFF2C2C2C)),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(com.egredzija.gwork.R.drawable.ic_launcher_foreground),
            contentDescription = "gWork",
            modifier = Modifier.fillMaxSize().scale(1.25f),
        )
    }
}

@Composable
private fun StepRow(n: Int, title: String, sub: String) {
    val c = LocalAdw.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).background(c.accent), contentAlignment = Alignment.Center) {
            Text("$n", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = c.text, fontWeight = FontWeight.SemiBold)
            Text(sub, fontSize = 13.sp, color = c.dim)
        }
    }
}

@Composable
fun LoginScreen(addMode: Boolean, onDone: () -> Unit, back: () -> Unit = {}) {
    val ctx = LocalContext.current
    val repo = ctx.repo
    val c = LocalAdw.current
    val scope = rememberCoroutineScope()
    val builtIn = com.egredzija.gwork.BuildConfig.GOOGLE_CLIENT_ID
    var clientId by remember { mutableStateOf(builtIn.ifBlank { repo.prefs.value.clientId }) }
    var busy by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var showSetup by remember { mutableStateOf(builtIn.isBlank() && clientId.isBlank()) }

    LaunchedEffect(Unit) { repo.auth.prepare() }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        scope.launch {
            busy = "Povezivanje računa…"
            try {
                val acc = repo.auth.handleResult(res.data)
                repo.prefs.update { it.copy(clientId = clientId.trim()) }
                repo.addAccount(acc)
                SyncWorker.schedule(ctx, repo.prefs.value)
                busy = "Učitavanje kalendara…"
                repo.sync()
                onDone()
            } catch (e: com.egredzija.gwork.auth.MissingCalendarPermission) {
                error = "Nedostaje dopuštenje za kalendar.\nDodirni „Prijavi se” ponovno i na Googleovom zaslonu ostavi SVE kvačice označene."
            } catch (e: Exception) {
                error = if (res.data == null) "Prijava je prekinuta. Dodirni „Prijavi se” za ponovni pokušaj."
                else "Prijava nije uspjela: ${e.message ?: "nepoznata greška"}"
            } finally {
                busy = null
            }
        }
    }

    fun start(microsoft: Boolean = false) {
        error = null
        val h = (ctx.resources.displayMetrics.heightPixels * 0.85).toInt()
        if (microsoft) {
            runCatching { launcher.launch(repo.auth.msSignInIntent(h)) }
                .onFailure { error = "Nije moguće otvoriti prozor za prijavu: ${it.message}" }
            return
        }
        if (clientId.isBlank()) { showSetup = true; error = "Nedostaje Client ID"; return }
        runCatching { launcher.launch(repo.auth.signInIntent(clientId.trim(), null, h)) }
            .onFailure { error = "Nije moguće otvoriti prozor za prijavu: ${it.message}" }
    }

    Column(
        Modifier.fillMaxSize().background(c.window).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (addMode) Row(Modifier.fillMaxWidth()) { com.egredzija.gwork.ui.BackBtn(back) }
        Spacer(Modifier.height(if (addMode) 8.dp else 32.dp))
        AppIcon(96)
        Text(if (addMode) "Dodaj račun" else "Dobrodošli u gWork", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = c.text, modifier = Modifier.padding(top = 24.dp, bottom = 8.dp))
        Text("Prijava traje pola minute. Lozinku vidi samo Google.", fontSize = 15.sp, color = c.dim, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))

        if (busy != null) {
            Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(Modifier.size(24.dp), color = c.accent, strokeWidth = 2.5.dp)
                Spacer(Modifier.size(12.dp))
                Text(busy!!, color = c.text, fontSize = 16.sp)
            }
        } else {
            Box(
                Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(30.dp)).background(c.accent).clickable { start() },
                contentAlignment = Alignment.Center,
            ) { Text("Prijavi se Google računom", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(28.dp)).background(c.button).clickable { start(microsoft = true) },
                contentAlignment = Alignment.Center,
            ) { Text("Prijavi se Microsoft računom", color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            Text("Outlook, Hotmail ili poslovni Microsoft 365", fontSize = 13.sp, color = c.dim, modifier = Modifier.padding(top = 6.dp))
        }
        error?.let {
            Text(it, color = c.destructive, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 14.dp))
        }

        Spacer(Modifier.height(28.dp))
        Text("Što će se dogoditi", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.text, modifier = Modifier.fillMaxWidth().padding(start = 6.dp, bottom = 8.dp))
        BoxedList {
            StepRow(1, "Odaberi svoj račun", "Nema ga na popisu? Dodirni „Upotrijebi drugi račun”, upiši poslovni ili Gmail mail, lozinku i potvrdni kod ako ga Google traži")
            RowSeparator()
            StepRow(2, "„Google nije provjerio ovu aplikaciju”", "Dodirni Napredno, zatim Idi na gWork. To je normalno.")
            RowSeparator()
            StepRow(3, "Ostavi sve kvačice označene", "Zatim dodirni Nastavi")
            RowSeparator()
            StepRow(4, "Gotovo", "Prozor se sam zatvori i kalendar se učita")
        }
        Text("Račun ostaje samo u gWorku i ne dodaje se u postavke telefona.", fontSize = 13.sp, color = c.dim, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp))

        if (builtIn.isBlank()) {
            Spacer(Modifier.height(16.dp))
            Text(if (showSetup) "Sakrij napredno" else "Napredno: Google OAuth klijent", color = c.accentText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { showSetup = !showSetup }.padding(8.dp))
            if (showSetup) BoxedList {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CopyLine("Package name", ctx.packageName)
                    CopyLine("SHA-1", signingSha1(ctx))
                    CopyLine("Redirect URI", AuthManager.REDIRECT)
                    OutlinedTextField(
                        value = clientId, onValueChange = { clientId = it },
                        label = { Text("Client ID") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun CopyLine(label: String, value: String) {
    val ctx = LocalContext.current
    val c = LocalAdw.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(c.button)
            .clickable { copy(ctx, label, value) }.padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 12.sp, color = c.dim)
            Text(value, fontSize = 13.sp, color = c.text, fontFamily = FontFamily.Monospace)
        }
        Text("Kopiraj", fontSize = 13.sp, color = c.accentText, fontWeight = FontWeight.Bold)
    }
}
