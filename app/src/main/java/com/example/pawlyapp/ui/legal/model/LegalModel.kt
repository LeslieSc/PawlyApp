package com.example.pawlyapp.ui.legal.model

/** Tipos que acepta la consulta pública `documentoLegal` de BDpawlyapp. */
enum class LegalDocumentType(val label: String) {
    TERMINOS_CONDICIONES("Términos y condiciones"),
    AVISO_PRIVACIDAD("Aviso de privacidad");

    companion object {
        fun fromRoute(value: String?): LegalDocumentType? = entries.firstOrNull { it.name == value }
    }
}

/** Versión vigente leída de MongoDB (colección documentos_legales). */
data class LegalDocument(
    val tipo: String,
    val titulo: String,
    val contenido: String,
    val version: Int,
    val fechaActualizacion: String?
)

sealed interface LegalDocumentUiState {
    data object Loading : LegalDocumentUiState
    data class Loaded(val document: LegalDocument) : LegalDocumentUiState
    /** La API respondió, pero ese tipo todavía no tiene un registro publicado. */
    data object NotPublished : LegalDocumentUiState
    /** Esta compilación no tiene una URL de API válida. */
    data object Unavailable : LegalDocumentUiState
    /** Falló la red o el servidor; la pantalla ofrece reintentar. */
    data object ConnectionError : LegalDocumentUiState
}

/** Una línea en blanco separa párrafos; los saltos simples se conservan dentro de cada uno. */
fun legalParagraphs(text: String): List<String> =
    text.replace("\r\n", "\n").replace('\r', '\n')
        .split(Regex("\n[ \t]*\n"))
        .map { it.trim() }
        .filter { it.isNotEmpty() }
