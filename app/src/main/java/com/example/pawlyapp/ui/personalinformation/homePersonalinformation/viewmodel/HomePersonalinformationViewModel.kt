package com.example.pawlyapp.ui.personalinformation.homePersonalinformation.viewmodel

import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.HomePersonalinformationModel
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.example.pawlyapp.common.preferences.AppPreferences
class HomePersonalinformationViewModel(application: Application): AndroidViewModel(application) {
    val homeModel = HomePersonalinformationModel()
    private val session = SessionPreferences(application)
    private val preferences = AppPreferences(application)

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


}