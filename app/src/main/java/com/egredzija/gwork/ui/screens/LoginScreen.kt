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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showSetup by remember { mutableStateOf(clientId.isBlank()) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        scope.launch {
            busy = true
            try {
                val email = repo.auth.handleResult(res.data)
                repo.prefs.update { it.copy(clientId = clientId.trim()) }
                repo.addAccount(email)
                SyncWorker.schedule(ctx, repo.prefs.value)
                repo.sync()
                onDone()
            } catch (e: Exception) {
                error = e.message ?: "Prijava nije uspjela"
            } finally {
                busy = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize().background(c.window).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (addMode) Row(Modifier.fillMaxWidth()) { com.egredzija.gwork.ui.BackBtn(back) }
        Spacer(Modifier.height(24.dp))
        AppIcon()
        Text(if (addMode) "Dodaj još jedan račun" else "Dobrodošli u gWork", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = c.text, modifier = Modifier.padding(top = 28.dp, bottom = 10.dp))
        Text(
            if (addMode) "U pregledniku odaberi ili upiši drugi Google račun. I on ostaje samo unutar gWorka i dobiva svoju boju."
            else "Google račun povezuje se samo unutar ove aplikacije. Ne pojavljuje se u postavkama telefona ni u drugim aplikacijama.",
            fontSize = 15.sp, color = c.dim, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        BoxedList {
            ActionRow("Šifrirano na uređaju", "Token čuva Android Keystore", leading = { Icon(Icons.Outlined.Lock, null, tint = c.text) })
            RowSeparator()
            ActionRow("Dvosmjerna sinkronizacija", "Promjene idu u oba smjera", leading = { Icon(Icons.Outlined.Sync, null, tint = c.text) })
            RowSeparator()
            ActionRow("Radi bez interneta", "Prikazuje zadnje sinkronizirano stanje", leading = { Icon(Icons.Outlined.CloudOff, null, tint = c.text) })
        }
        Spacer(Modifier.height(20.dp))

        if (showSetup) {
            BoxedList {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Google OAuth klijent", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c.text)
                    Text(
                        "U Google Cloud Consoleu napravi OAuth klijent tipa Android s ovim podacima, u naprednim postavkama uključi „Custom URI scheme” i ovdje zalijepi Client ID.",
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
            Spacer(Modifier.height(20.dp))
        } else {
            Text("Promijeni OAuth klijent", color = c.accentText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { showSetup = true }.padding(8.dp))
        }

        error?.let { Text(it, color = c.destructive, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 12.dp)) }

        if (busy) CircularProgressIndicator(color = c.accent)
        else SuggestedButton("Prijavi se Google računom", pill = true, enabled = clientId.isNotBlank()) {
            error = null
            repo.prefs.update { it.copy(clientId = clientId.trim()) }
            runCatching { launcher.launch(repo.auth.signInIntent(clientId.trim())) }
                .onFailure { error = "Nije moguće otvoriti preglednik: ${it.message}" }
        }
        Text("Prijava se otvara u pregledniku", fontSize = 13.sp, color = c.dim, modifier = Modifier.padding(top = 12.dp))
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
