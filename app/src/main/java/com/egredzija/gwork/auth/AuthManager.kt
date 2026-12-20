package com.egredzija.gwork.auth

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.browser.customtabs.CustomTabsIntent
import kotlinx.coroutines.suspendCancellableCoroutine
import net.openid.appauth.AuthState
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationService
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.ResponseTypeValues
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class MissingCalendarPermission : Exception("Nedostaje dopuštenje za kalendar")

/** Šifrira tekst ključem iz Android Keystorea (ključ nikad ne napušta uređaj). */
object Crypto {
    private const val ALIAS = "gwork_auth_key"

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    fun encrypt(plain: String): String {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key())
        val out = c.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(c.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(out, Base64.NO_WRAP)
    }

    fun decrypt(data: String): String? = runCatching {
        val (iv, body) = data.split(":", limit = 2)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
        String(c.doFinal(Base64.decode(body, Base64.NO_WRAP)), Charsets.UTF_8)
    }.getOrNull()
}

/**
 * Google prijava samo unutar aplikacije (OAuth 2.0 + PKCE preko preglednika).
 * Račun se NE dodaje u Android račune pa ga druge aplikacije ne vide.
 */
class AuthManager(private val context: Context) {
    companion object {
        const val REDIRECT = "com.egredzija.gwork:/oauth2redirect"
        val SCOPES = listOf(
            "openid", "email", "profile",
            "https://www.googleapis.com/auth/calendar",
            "https://www.googleapis.com/auth/drive.readonly",
            "https://www.googleapis.com/auth/drive.file",
        )
        private val CONFIG = AuthorizationServiceConfiguration(
            Uri.parse("https://accounts.google.com/o/oauth2/v2/auth"),
            Uri.parse("https://oauth2.googleapis.com/token"),
        )

        // ---- Microsoft (Outlook / Hotmail / Microsoft 365) ----
        const val MS_CLIENT_ID = "d9ecffed-f821-4067-bc5b-cc95996a3da1"
        const val MS_REDIRECT = "com.egredzija.gwork://oauth2redirect"
        val MS_SCOPES = listOf(
            "openid", "email", "profile", "offline_access",
            "https://graph.microsoft.com/User.Read",
            "https://graph.microsoft.com/Calendars.ReadWrite",
        )
        private val MS_CONFIG = AuthorizationServiceConfiguration(
            Uri.parse("https://login.microsoftonline.com/common/oauth2/v2.0/authorize"),
            Uri.parse("https://login.microsoftonline.com/common/oauth2/v2.0/token"),
        )
    }

    /** Je li račun Microsoftov (Outlook) ili Googleov. */
    fun isMicrosoft(id: String): Boolean = sp.getString("prov_$id", "google") == "ms"

    private val sp = context.getSharedPreferences("gwork_auth", Context.MODE_PRIVATE)
    private val states = mutableMapOf<String, AuthState>()

    init {
        // Prijelaz sa stare verzije (jedan račun spremljen pod "state").
        sp.getString("state", null)?.let { enc ->
            val st = Crypto.decrypt(enc)?.let { runCatching { AuthState.jsonDeserialize(it) }.getOrNull() }
            if (st != null) {
                val id = emailFromIdToken(st.idToken) ?: "racun"
                save(id, st)
            }
            sp.edit().remove("state").apply()
        }
    }

    /** Računi za koje postoji spremljena prijava. */
    fun accountIds(): Set<String> = sp.getStringSet("ids", emptySet())?.toSet() ?: emptySet()

    private fun load(id: String): AuthState {
        states[id]?.let { return it }
        val enc = sp.getString("state_$id", null) ?: return AuthState()
        val json = Crypto.decrypt(enc) ?: return AuthState()
        return runCatching { AuthState.jsonDeserialize(json) }.getOrDefault(AuthState()).also { states[id] = it }
    }

    private fun save(id: String, st: AuthState) {
        states[id] = st
        sp.edit()
            .putString("state_$id", Crypto.encrypt(st.jsonSerializeString()))
            .putStringSet("ids", accountIds() + id)
            .apply()
    }

    fun isSignedIn(id: String): Boolean = load(id).let { it.isAuthorized && it.refreshToken != null }
    val hasAnyAccount: Boolean get() = accountIds().any { isSignedIn(it) }

    private var service: AuthorizationService? = null

    /** Unaprijed spaja Chrome Custom Tabs uslugu da se prozor za prijavu brže otvori. */
    fun prepare() {
        if (service == null) service = AuthorizationService(context)
    }

    /**
     * Prijava se otvara u malom Chrome prozoru preko aplikacije (Partial Custom Tab).
     * Gmail adresa je unaprijed upisana; lozinku upisuješ izravno Googleu, aplikacija je ne vidi.
     */
    fun signInIntent(clientId: String, email: String?, heightPx: Int): Intent {
        val req = AuthorizationRequest.Builder(CONFIG, clientId, ResponseTypeValues.CODE, Uri.parse(REDIRECT))
            .setScopes(SCOPES)
            .setPrompt(if (email.isNullOrBlank()) "select_account consent" else "consent")
            .apply { if (!email.isNullOrBlank()) setLoginHint(email.trim()) }
            .build()
        prepare()
        val svc = service!!
        val tab = svc.createCustomTabsIntentBuilder(req.toUri())
            .setInitialActivityHeightPx(heightPx, CustomTabsIntent.ACTIVITY_HEIGHT_ADJUSTABLE)
            .setToolbarCornerRadiusDp(16)
            .setShowTitle(true)
            .setUrlBarHidingEnabled(true)
            .build()
        return svc.getAuthorizationRequestIntent(req, tab)
    }

    /** Prijava Microsoft računom (Outlook, Hotmail, poslovni Microsoft 365). */
    fun msSignInIntent(heightPx: Int): Intent {
        val req = AuthorizationRequest.Builder(MS_CONFIG, MS_CLIENT_ID, ResponseTypeValues.CODE, Uri.parse(MS_REDIRECT))
            .setScopes(MS_SCOPES)
            .setPrompt("select_account")
            .build()
        prepare()
        val svc = service!!
        val tab = svc.createCustomTabsIntentBuilder(req.toUri())
            .setInitialActivityHeightPx(heightPx, CustomTabsIntent.ACTIVITY_HEIGHT_ADJUSTABLE)
            .setToolbarCornerRadiusDp(16)
            .setShowTitle(true)
            .setUrlBarHidingEnabled(true)
            .build()
        return svc.getAuthorizationRequestIntent(req, tab)
    }

    /** Obrađuje povratak iz preglednika, sprema prijavu i vraća e-mail računa. */
    suspend fun handleResult(data: Intent?): String {
        val resp = data?.let { AuthorizationResponse.fromIntent(it) }
        val ex = data?.let { AuthorizationException.fromIntent(it) }
        if (resp == null) throw IllegalStateException(ex?.errorDescription ?: ex?.error ?: "Prijava je prekinuta")
        val st = AuthState(resp, ex)
        val service = AuthorizationService(context)
        try {
            val token = suspendCancellableCoroutine { cont ->
                service.performTokenRequest(resp.createTokenExchangeRequest()) { r, e ->
                    if (r != null) cont.resume(r) else cont.resumeWithException(e ?: IllegalStateException("Token greška"))
                }
            }
            st.update(token, null)
        } finally {
            service.dispose()
        }
        val ms = resp.request.configuration.authorizationEndpoint.host?.contains("microsoftonline") == true
        if (ms) {
            val email = emailFromIdToken(st.idToken) ?: throw IllegalStateException("Microsoft nije vratio e-mail adresu")
            sp.edit().putString("prov_$email", "ms").apply()
            save(email, st)
            return email
        }
        val granted = st.scopeSet
        if (granted != null && SCOPES.none { it.endsWith("/auth/calendar") && it in granted }) {
            throw MissingCalendarPermission()
        }
        val email = emailFromIdToken(st.idToken) ?: throw IllegalStateException("Google nije vratio e-mail adresu")
        save(email, st)
        return email
    }

    private fun emailFromIdToken(idToken: String?): String? = runCatching {
        val payload = idToken!!.split(".")[1]
        val json = String(Base64.decode(payload, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP))
        val o = JSONObject(json)
        (o.optString("email").ifBlank { o.optString("preferred_username") }).ifBlank { null }?.lowercase()
    }.getOrNull()

    /** Vraća svjež access token za račun (osvježava ga po potrebi). */
    suspend fun accessToken(id: String): String {
        val st = load(id)
        val service = AuthorizationService(context)
        try {
            return suspendCancellableCoroutine { cont ->
                st.performActionWithFreshTokens(service) { access, _, e ->
                    if (access != null) cont.resume(access)
                    else cont.resumeWithException(e ?: IllegalStateException("Račun $id treba ponovnu prijavu"))
                }
            }
        } finally {
            save(id, st)
            service.dispose()
        }
    }

    fun signOut(id: String) {
        states.remove(id)
        sp.edit().remove("state_$id").putStringSet("ids", accountIds() - id).apply()
    }
}
