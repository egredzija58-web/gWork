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
import androidx.compose.material3.Text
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
    Toast.makeText(ctx, "Kopirano: $label", Toast.LENGTH_SHORT).show()
}

@Composable
fun AppIcon(size: Int = 112) {
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.24).dp)).background(Color(0xFF303034)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.size((size * 0.62).dp).clip(RoundedCornerShape((size * 0.13).dp))
                .background(Color(0xFF303034)),
        ) {
            Box(Modifier.fillMaxWidth().height((size * 0.19).dp).background(Color(0xFFE95420)), contentAlignment = Alignment.Center) {
                Text("PRO", color = Color.White, fontSize = (size * 0.09).sp, fontWeight = FontWeight.ExtraBold)
            }
            Box(
                Modifier.fillMaxSize().background(Color(0xFF303034)),
                contentAlignment = Alignment.Center,
            ) { Text("17", color = Color.White, fontSize = (size * 0.3).sp, fontWeight = FontWeight.ExtraBold) }
        }
    }
}

@Composable
fun LoginScreen(addMode: Boolean, onDone: () -> Unit, back: () -> Unit = {}) {
    val ctx = LocalContext.current
    val repo = ctx.repo
    val c = LocalAdw.current
    val scope = rememberCoroutineScope()
    var clientId by remember { mutableStateOf(repo.prefs.value.clientId) }
    var email by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var showSetup by remember { mutableStateOf(clientId.isBlank()) }

    LaunchedEffect(Unit) { repo.auth.prepare() }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        scope.launch {
            busy = "Povezivanje računa…"
            try {
                val acc = repo.auth.handleResult(res.data)
                repo.prefs.update { it.copy(clientId = clientId.trim()) }
                repo.addAccount(acc)
                SyncWorker.schedule(ctx, repo.prefs.value)
                busy = "Sinkronizacija kalendara…"
                repo.sync()
                onDone()
            } catch (e: Exception) {
                error = if (res.resultCode != android.app.Activity.RESULT_OK && res.data == null) "Prijava je prekinuta" else (e.message ?: "Prijava nije uspjela")
            } finally {
                busy = null
            }
        }
    }

    fun start() {
        error = null
        if (clientId.isBlank()) { showSetup = true; error = "Najprije upiši Client ID (Napredno)"; return }
        repo.prefs.update { it.copy(clientId = clientId.trim()) }
        val h = (ctx.resources.displayMetrics.heightPixels * 0.82).toInt()
        runCatching { launcher.launch(repo.auth.signInIntent(clientId.trim(), email, h)) }
            .onFailure { error = "Nije moguće otvoriti prozor za prijavu: ${it.message}" }
    }

    Column(
        Modifier.fillMaxSize().background(c.window).statusBarsPadding().navigationBarsPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (addMode) Row(Modifier.fillMaxWidth()) { com.egredzija.gwork.ui.BackBtn(back) }
        Spacer(Modifier.height(if (addMode) 8.dp else 32.dp))
        AppIcon(96)
        Text(if (addMode) "Dodaj račun" else "Prijava u gWork", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = c.text, modifier = Modifier.padding(top = 24.dp, bottom = 8.dp))
        Text(
            "Upiši Gmail adresu. Lozinku upisuješ u malom Googleovom prozoru koji se otvori preko aplikacije. Račun ostaje samo u gWorku.",
            fontSize = 15.sp, color = c.dim, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))

        BoxedList {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = email, onValueChange = { email = it.trim() },
                    label = { Text("Gmail adresa") }, singleLine = true,
                    placeholder = { Text("ime@gmail.com") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { if (busy == null) start() }),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (busy != null) Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = c.accent, strokeWidth = 2.5.dp)
                    Spacer(Modifier.size(12.dp))
                    Text(busy!!, color = c.text, fontSize = 15.sp)
                } else SuggestedButton("Nastavi", pill = true, enabled = email.contains("@") || email.isBlank(), modifier = Modifier.fillMaxWidth()) { start() }
            }
        }
        error?.let { Text(it, color = c.destructive, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp)) }

        Spacer(Modifier.height(20.dp))
        BoxedList {
            ActionRow("Lozinku vidi samo Google", "gWork dobiva samo pristupni ključ", leading = { Icon(Icons.Outlined.VpnKey, null, tint = c.text) })
            RowSeparator()
            ActionRow("Šifrirano na uređaju", "Ključ čuva Android Keystore", leading = { Icon(Icons.Outlined.Lock, null, tint = c.text) })
            RowSeparator()
            ActionRow("Radi bez interneta", "Prikazuje zadnje sinkronizirano stanje", leading = { Icon(Icons.Outlined.CloudOff, null, tint = c.text) })
        }

        Spacer(Modifier.height(16.dp))
        Text(if (showSetup) "Sakrij napredno" else "Napredno: Google OAuth klijent", color = c.accentText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable { showSetup = !showSetup }.padding(8.dp))
        if (showSetup) {
            BoxedList {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Jednokratno: u Google Cloud Consoleu napravi OAuth klijent tipa Android s ovim podacima, u naprednim postavkama uključi „Custom URI scheme” i zalijepi Client ID.",
                        fontSize = 13.sp, color = c.dim,
                    )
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
