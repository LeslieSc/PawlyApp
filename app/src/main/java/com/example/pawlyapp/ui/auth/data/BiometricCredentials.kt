
package com.example.pawlyapp.ui.auth.data

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class BiometricCredentials(context: Context) {

    private val preferences = context.getSharedPreferences(
        "pawly_biometric_credentials",
        Context.MODE_PRIVATE
    )

    private val keyAlias = "pawly_biometric_key"

    private val keyStore by lazy {
        KeyStore.getInstance("AndroidKeyStore").apply {
            load(null)
        }
    }

    data class Credentials(
        val userId: String,
        val email: String,
        val password: String
    )

    // ==========================
    // CREAR CLAVE SEGURA
    // ==========================

    private fun createKey(): SecretKey {

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )

        val builder = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or
                    KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(
                KeyProperties.ENCRYPTION_PADDING_NONE
            )
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(
                0,
                KeyProperties.AUTH_BIOMETRIC_STRONG
            )
        } else {
            builder.setUserAuthenticationValidityDurationSeconds(-1)
        }

        generator.init(builder.build())

        return generator.generateKey()
    }

    // ==========================
    // OBTENER CLAVE
    // ==========================

    private fun getKey(): SecretKey {

        return keyStore.getKey(keyAlias, null) as? SecretKey
            ?: error("No existe una clave biométrica")
    }

    // ==========================
    // PREPARAR CIFRADO
    // ==========================

    fun encryptionCipher(): Cipher {

        val key = keyStore.getKey(keyAlias, null)
                as? SecretKey ?: createKey()

        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, key)
        }
    }

    // ==========================
    // GUARDAR CREDENCIALES
    // ==========================

    fun saveCredentials(
        cipher: Cipher,
        userId: String,
        email: String,
        password: String
    ) {

        require(userId.isNotBlank())
        require(email.isNotBlank())
        require(password.isNotBlank())

        val data = JSONObject()
            .put("userId", userId)
            .put("email", email)
            .put("password", password)
            .toString()
            .toByteArray(Charsets.UTF_8)

        try {

            val encrypted = cipher.doFinal(data)

            check(
                preferences.edit()
                    .putString(
                        "credentials",
                        Base64.encodeToString(
                            encrypted,
                            Base64.NO_WRAP
                        )
                    )
                    .putString(
                        "iv",
                        Base64.encodeToString(
                            cipher.iv,
                            Base64.NO_WRAP
                        )
                    )
                    .putString("ownerId", userId)
                    .commit()
            )

        } finally {
            data.fill(0)
        }
    }

    // ==========================
    // IDENTIFICAR CUENTA
    // ==========================

    fun ownerId(): String? {

        return preferences.getString("ownerId", null)
    }

    fun belongsTo(userId: String): Boolean {

        return hasCredentials() &&
                ownerId() == userId
    }

    // ==========================
    // COMPROBAR CREDENCIALES
    // ==========================

    fun hasCredentials(): Boolean {

        return try {

            preferences.contains("credentials") &&
                    preferences.contains("iv") &&
                    !ownerId().isNullOrBlank() &&
                    keyStore.containsAlias(keyAlias)

        } catch (_: Exception) {
            false
        }
    }

    // ==========================
    // PREPARAR DESCIFRADO
    // ==========================

    fun decryptionCipher(): Cipher {

        check(hasCredentials()) {
            "No existen credenciales biométricas válidas"
        }

        val iv = Base64.decode(
            preferences.getString("iv", null)
                ?: error("No existe IV"),
            Base64.NO_WRAP
        )

        return Cipher.getInstance("AES/GCM/NoPadding").apply {

            init(
                Cipher.DECRYPT_MODE,
                getKey(),
                GCMParameterSpec(128, iv)
            )
        }
    }

    // ==========================
    // RECUPERAR CREDENCIALES
    // ==========================

    fun readCredentials(cipher: Cipher): Credentials {

        check(hasCredentials())

        val encrypted = Base64.decode(
            preferences.getString("credentials", null)
                ?: error("No existen credenciales"),
            Base64.NO_WRAP
        )

        val decrypted = cipher.doFinal(encrypted)

        try {

            val data = JSONObject(
                decrypted.toString(Charsets.UTF_8)
            )

            val credentials = Credentials(
                userId = data.getString("userId"),
                email = data.getString("email"),
                password = data.getString("password")
            )

            check(credentials.userId == ownerId()) {
                "Las credenciales no pertenecen a la cuenta registrada"
            }

            return credentials

        } finally {
            decrypted.fill(0)
        }
    }

    // ==========================
    // ELIMINAR CREDENCIALES
    // ==========================

    // El almacén actual tiene un titular. Conserva sus credenciales si es otra cuenta.
    internal fun clearCredentialsFor(userId: String) {
        if (ownerId() == userId) clearCredentials()
    }

    fun clearCredentials() {

        try {

            if (keyStore.containsAlias(keyAlias)) {
                keyStore.deleteEntry(keyAlias)
            }

        } finally {

            check(
                preferences.edit()
                    .clear()
                    .commit()
            )
        }
    }
}
