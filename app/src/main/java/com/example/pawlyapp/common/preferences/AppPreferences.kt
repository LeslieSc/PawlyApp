package com.example.pawlyapp.common.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class AppPreferences(context: Context, requiredEncryptedFile: String? = null) {

    private val prefs: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            requiredEncryptedFile ?: "pawly_encrypted_preferences",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (error: Exception) {
        if (requiredEncryptedFile != null) throw error
        context.getSharedPreferences("pawly_preferences", Context.MODE_PRIVATE)
    }

    fun putString(
        key: String,
        value: String
    ) {
        prefs.edit()
            .putString(key, value)
            .apply()
    }

    fun getString(
        key: String
    ): String? {
        return prefs.getString(key, null)
    }

    fun putBoolean(
        key: String,
        value: Boolean
    ){
        prefs.edit()
            .putBoolean(key, value)
            .apply()

    }

    fun getBoolean(
        key: String,
        defaultValue: Boolean = false
    ): Boolean {
        return prefs.getBoolean(key, defaultValue)
    }

    fun remove(
        vararg keys: String
    ) {
        prefs.edit().apply {
            keys.forEach {
                remove(it)
            }
        }.apply()
    }
}
