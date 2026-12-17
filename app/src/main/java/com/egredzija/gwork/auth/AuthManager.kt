package com.egredzija.gwork.auth

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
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
        )
        private val CONFIG = AuthorizationServiceConfiguration(
            Uri.parse("https://accounts.google.com/o/oauth2/v2/auth"),
            Uri.parse("https://oauth2.googleapis.com/token"),
        )
    }

    private val sp = context.getSharedPreferences("gwork_auth", Context.MODE_PRIVATE)
    private var state: AuthState = load()

    private fun load(): AuthState {
        val enc = sp.getString("state", null) ?: return AuthState()
        val json = Crypto.decrypt(enc) ?: return AuthState()
        return runCatching { AuthState.jsonDeserialize(json) }.getOrDefault(AuthState())
    }

    private fun save() {
        sp.edit().putString("state", Crypto.encrypt(state.jsonSerializeString())).apply()
    }

    val isSignedIn: Boolean get() = state.isAuthorized && state.refreshToken != null

    fun signInIntent(clientId: String): Intent {
        val req = AuthorizationRequest.Builder(CONFIG, clientId, ResponseTypeValues.CODE, Uri.parse(REDIRECT))
            .setScopes(SCOPES)
            .setPrompt("consent")
            .build()
        val service = AuthorizationService(context)
        return service.getAuthorizationRequestIntent(req)
    }

    /** Obrađuje povratak iz preglednika; vraća e-mail adresu ili baca grešku. */
    suspend fun handleResult(data: Intent?): String {
        val resp = data?.let { AuthorizationResponse.fromIntent(it) }
        val ex = data?.let { AuthorizationException.fromIntent(it) }
        if (resp == null) throw IllegalStateException(ex?.errorDescription ?: ex?.error ?: "Prijava je prekinuta")
        state = AuthState(resp, ex)
        val service = AuthorizationService(context)
        try {
            val token = suspendCancellableCoroutine { cont ->
                service.performTokenRequest(resp.createTokenExchangeRequest()) { r, e ->
                    if (r != null) cont.resume(r) else cont.resumeWithException(e ?: IllegalStateException("Token greška"))
                }
            }
            state.update(token, null)
            save()
        } finally {
            service.dispose()
        }
        return emailFromIdToken(state.idToken) ?: ""
    }

    private fun emailFromIdToken(idToken: String?): String? = runCatching {
        val payload = idToken!!.split(".")[1]
        val json = String(Base64.decode(payload, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP))
        JSONObject(json).optString("email").ifBlank { null }
    }.getOrNull()

    /** Vraća svjež access token (osvježava ga po potrebi). */
    suspend fun accessToken(): String {
        val service = AuthorizationService(context)
        try {
            return suspendCancellableCoroutine { cont ->
                state.performActionWithFreshTokens(service) { access, _, e ->
                    if (access != null) cont.resume(access)
                    else cont.resumeWithException(e ?: IllegalStateException("Nema tokena"))
                }
            }
        } finally {
            save()
            service.dispose()
        }
    }

    fun signOut() {
        state = AuthState()
        sp.edit().remove("state").apply()
    }
}
