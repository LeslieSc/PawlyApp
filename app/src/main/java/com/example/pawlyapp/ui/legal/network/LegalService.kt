package com.example.pawlyapp.ui.legal.network

import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.legal.model.LegalDocument
import com.example.pawlyapp.ui.legal.model.LegalDocumentType

/** Consulta pública: se usa en Registro antes de iniciar sesión, por eso no envía token. */
internal object LegalService {
    private val query = """
        query DocumentoLegalAndroid(${'$'}tipo: TipoDocumentoLegal!) {
            documentoLegal(tipo: ${'$'}tipo) { tipo titulo contenido version fechaActualizacion }
        }
    """.trimIndent()

    val isConfigured: Boolean get() = PawlyGraphQl.isConfigured

    /** Devuelve null si el documento todavía no está publicado en MongoDB. */
    suspend fun load(type: LegalDocumentType): LegalDocument? = PawlyGraphQl.requestOrNull(
        document = query,
        field = "documentoLegal",
        type = LegalDocument::class.java,
        variables = mapOf("tipo" to type.name)
    )
}
