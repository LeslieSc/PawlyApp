package com.example.pawlyapp.ui.dogids.alertas

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class AlertasState(
    val bandeja: BandejaExtravios? = null,
    val loading: Boolean = true,
    val error: String? = null
)

class AlertasExtraviosViewModel(private val app: Application) : AndroidViewModel(app) {
    private val preferences = SessionPreferences(app)
    private val mutableState = MutableStateFlow(AlertasState())
    internal val state = mutableState.asStateFlow()

    init { cargar() }

    fun cargar() = actualizar(null)

    fun cambiarConsentimiento(habilitadas: Boolean) = actualizar(habilitadas)

    private fun actualizar(consentimiento: Boolean?) {
        mutableState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val session = requireNotNull(preferences.pawlySession())
                if (consentimiento != null) {
                    AlertasExtravios.consentimiento(session, consentimiento)
                    if (consentimiento) AlertasExtraviosJob.programar(app)
                    else AlertasExtraviosJob.cancelar(app)
                    mutableState.update { it.copy(bandeja = BandejaExtravios(consentimiento, emptyList())) }
                }
                val bandeja = AlertasExtravios.cargar(session)
                if (bandeja.habilitadas) AlertasExtraviosJob.programar(app)
                mutableState.update { it.copy(bandeja = bandeja) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutableState.update { it.copy(error = "No se pudieron actualizar las alertas. Verifica tu sesión y conexión.") }
            } finally {
                mutableState.update { it.copy(loading = false) }
            }
        }
    }
}
