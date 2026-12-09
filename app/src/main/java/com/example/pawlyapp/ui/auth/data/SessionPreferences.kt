package com.example.pawlyapp.ui.auth.data

import android.content.Context
import android.util.Base64
import com.example.pawlyapp.common.preferences.AppPreferences
import com.example.pawlyapp.ui.auth.model.UserDto
import com.example.pawlyapp.ui.auth.network.PawlyAccount
import com.example.pawlyapp.ui.auth.network.PawlySession
import com.google.gson.Gson
import com.google.gson.JsonParser

private const val KEY_ACCESS = "auth_access"
private const val KEY_REFRESH = "auth_refresh"
private const val KEY_USERNAME = "auth_username"
private const val KEY_EMAIL = "auth_email"
private const val KEY_PASSWORD = "auth_password"
private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
private const val KEY_BIOMETRIC_ASKED = "biometric_asked"
private const val KEY_PAWLY_SESSION = "session"

internal data class CredentialChangeCleanup(val sessionCleared: Boolean, val biometricsCleared: Boolean)

class SessionPreferences(context: Context) {

    private val appPreferences = AppPreferences(context)
    private val pawlyPreferences by lazy { AppPreferences(context, "pawly_graphql_credentials") }
    private val gson = Gson()

    internal val biometricCredentials = BiometricCredentials(context)

    fun saveSession(
        access: String,
        refresh: String,
        user: UserDto,
        password: String? = null
    ) {
        runCatching { pawlyPreferences.remove(KEY_PAWLY_SESSION) }
        appPreferences.putString(KEY_ACCESS, access)
        appPreferences.putString(KEY_REFRESH, refresh)
        appPreferences.putString(KEY_USERNAME, user.username)
        appPreferences.putString(KEY_EMAIL, user.email)
        if (!password.isNullOrBlank()) {
            appPreferences.putString(KEY_PASSWORD, password)
        }
    }

    fun accessToken(): String? =
        appPreferences.getString(KEY_ACCESS)

    fun refreshToken(): String? =
        appPreferences.getString(KEY_REFRESH)

    fun username(): String? =
        appPreferences.getString(KEY_USERNAME)

    internal fun legacyEmail(): String? =
        appPreferences.getString(KEY_EMAIL)

    fun savedPassword(): String? =
        appPreferences.getString(KEY_PASSWORD)

    internal fun savePawlySession(session: PawlySession) {
        check(!isExpired(session.token))
        pawlyPreferences.putString(KEY_PAWLY_SESSION, gson.toJson(session))
        appPreferences.remove(KEY_ACCESS, KEY_REFRESH)
    }

    private fun storedPawlySession(): PawlySession? = runCatching {
        pawlyPreferences.getString(KEY_PAWLY_SESSION)?.let { gson.fromJson(it, PawlySession::class.java) }
    }.getOrNull()

    internal fun pawlySession(): PawlySession? = storedPawlySession()?.takeUnless { isExpired(it.token) }

    internal fun clearExpiredPawlySession(): Boolean {
        val current = storedPawlySession() ?: return false
        return isExpired(current.token) && clearPawlySession(current.token)
    }

    // Una respuesta tardía solo puede escribir en la sesión que originó la solicitud.
    internal fun updatePawlyAccount(token: String, account: PawlyAccount): Boolean {
        val current = storedPawlySession() ?: return false
        if (current.token != token || current.usuario.id != account.id) return false
        pawlyPreferences.putString(KEY_PAWLY_SESSION, gson.toJson(current.copy(usuario = account)))
        return true
    }

    internal fun clearPawlySession(token: String): Boolean {
        if (storedPawlySession()?.token != token) return false
        pawlyPreferences.remove(KEY_PAWLY_SESSION)
        return true
    }

    internal fun endPawlySessionAfterCredentialChange(active: PawlySession): CredentialChangeCleanup {
        val biometricsCleared = runCatching {
            biometricCredentials.clearCredentialsFor(active.usuario.id)
        }.isSuccess
        return CredentialChangeCleanup(clearPawlySession(active.token), biometricsCleared)
    }

    fun healthAccountKey(): String = storedPawlySession()?.let { "pawly:${it.usuario.id}" }
        ?: if (!refreshToken().isNullOrBlank()) username().orEmpty() else ""

    fun isLoggedIn(): Boolean = storedPawlySession()?.let { !isExpired(it.token) }
        ?: !refreshToken().isNullOrBlank()

    fun isBiometricEnabled(): Boolean =
        appPreferences.getString(KEY_BIOMETRIC_ENABLED) == "true"

    fun hasAskedBiometric(): Boolean =
        appPreferences.getString(KEY_BIOMETRIC_ASKED) == "true"
    fun setBiometricEnabled(enabled: Boolean) {
        appPreferences.putString(KEY_BIOMETRIC_ENABLED, if (enabled) "true" else "false")
        appPreferences.putString(KEY_BIOMETRIC_ASKED, "true")
    }

    fun clearSession() {
        runCatching { pawlyPreferences.remove(KEY_PAWLY_SESSION) }
        appPreferences.remove(
            KEY_ACCESS,
            KEY_REFRESH,
            KEY_EMAIL
        )
    }

    // Expiry is a local sign-in hint. The API validates the JWT signature and Redis session.
    private fun isExpired(jwt: String): Boolean = runCatching {
        val payload = Base64.decode(jwt.split('.')[1], Base64.URL_SAFE or Base64.NO_WRAP)
        val expiry = JsonParser.parseString(payload.decodeToString()).asJsonObject.get("exp").asLong
        expiry <= System.currentTimeMillis() / 1000
    }.getOrDefault(true)
}
