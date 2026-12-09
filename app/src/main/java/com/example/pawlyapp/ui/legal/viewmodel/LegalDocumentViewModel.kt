package com.example.pawlyapp.ui.legal.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pawlyapp.ui.legal.model.LegalDocumentType
import com.example.pawlyapp.ui.legal.model.LegalDocumentUiState
import com.example.pawlyapp.ui.legal.network.LegalService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Vive mientras la pantalla está en la pila. Cada vez que se abre el documento se crea
 * una entrada nueva y se vuelve a consultar la versión vigente.
 */
class LegalDocumentViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    val type: LegalDocumentType? = LegalDocumentType.fromRoute(savedStateHandle.get<String>(LEGAL_TYPE_ARG))

    private val mutableState = MutableStateFlow<LegalDocumentUiState>(LegalDocumentUiState.Loading)
    val state = mutableState.asStateFlow()
    private var job: Job? = null

    init { load() }

    fun load() {
        val selected = type
        if (selected == null || !LegalService.isConfigured) {
            mutableState.value = LegalDocumentUiState.Unavailable
            return
        }
        job?.cancel()
        mutableState.value = LegalDocumentUiState.Loading
        job = viewModelScope.launch {
            mutableState.value = try {
                LegalService.load(selected)
                    ?.let { LegalDocumentUiState.Loaded(it) }
                    ?: LegalDocumentUiState.NotPublished
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                LegalDocumentUiState.ConnectionError
            }
        }
    }

    companion object {
        const val LEGAL_TYPE_ARG = "tipo"
        const val ROUTE = "legal/{$LEGAL_TYPE_ARG}"
        fun route(type: LegalDocumentType) = "legal/${type.name}"
    }
}
