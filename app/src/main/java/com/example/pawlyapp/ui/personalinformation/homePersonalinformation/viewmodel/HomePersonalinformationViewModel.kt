package com.example.pawlyapp.ui.personalinformation.homePersonalinformation.viewmodel

import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.HomePersonalinformationModel
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.example.pawlyapp.common.preferences.AppPreferences
import com.example.pawlyapp.ui.theme.ThemeMode
class HomePersonalinformationViewModel(application: Application): AndroidViewModel(application) {
    private val session = SessionPreferences(application)
    private val preferences = AppPreferences(application)

    internal fun readProfile(): HomePersonalinformationModel {
        val account = session.pawlySession()?.usuario
        if (account != null) {
            return HomePersonalinformationModel(account.nombre, account.correo, isPawlyAccount = true)
        }
        if (!session.refreshToken().isNullOrBlank()) {
            return HomePersonalinformationModel(session.username(), session.legacyEmail())
        }
        return HomePersonalinformationModel()
    }

    private val _isBiometricEnabled = MutableStateFlow(session.isBiometricEnabled())
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled.asStateFlow()

    fun toggleBiometric(enabled: Boolean) {
        session.setBiometricEnabled(enabled)
        _isBiometricEnabled.value = enabled
    }

    private val _isDarkModeEnabled = MutableStateFlow(
        preferences.getBoolean("dark_mode", false)
    )

    val isDarkModeEnabled: StateFlow<Boolean> =
        _isDarkModeEnabled.asStateFlow()

    fun toggleDarkMode(enabled:Boolean){
        preferences.putBoolean("dark_mode", enabled)
        _isDarkModeEnabled.value = enabled
    }

    private val _themeMode = MutableStateFlow(
        preferences.getString("theme_mode")?.let {
            runCatching { ThemeMode.valueOf(it) }.getOrNull()
        } ?: ThemeMode.SYSTEM
    )

    val themeMode: StateFlow<ThemeMode> =
        _themeMode.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        preferences.putString("theme_mode", mode.name)
        _themeMode.value = mode
    }

    private val _isNotificationsEnabled = MutableStateFlow(
        preferences.getBoolean("notifications_enabled", false)
    )
    val isNotificationsEnabled: StateFlow<Boolean> =
        _isNotificationsEnabled.asStateFlow()

    fun toggleNotifications(enabled: Boolean) {
        preferences.putBoolean("notifications_enabled", enabled)
        _isNotificationsEnabled.value = enabled
    }

}
