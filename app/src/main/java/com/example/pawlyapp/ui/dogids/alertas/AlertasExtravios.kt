package com.example.pawlyapp.ui.dogids.alertas

import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.auth.network.PawlySession

internal data class AlertaExtravio(val id: String, val nombre: String, val publicId: String, val fecha: String, val urlPublica: String?) {
    fun enlace() = urlPublica ?: PawlyGraphQl.localPublicPreview(publicId)
}

internal data class BandejaExtravios(val habilitadas: Boolean, val alertas: List<AlertaExtravio>)

internal object AlertasExtravios {
    suspend fun cargar(session: PawlySession): BandejaExtravios = PawlyGraphQl.request(
        "query AlertasAndroid { misAlertasExtravios { habilitadas alertas { id nombre publicId fecha urlPublica } } }",
        "misAlertasExtravios", BandejaExtravios::class.java, session.token
    )

    suspend fun consentimiento(session: PawlySession, enabled: Boolean) {
        PawlyGraphQl.request(
            "mutation ConsentimientoAndroid(\$enabled: Boolean!) { configurarAlertasExtravios(habilitadas: \$enabled) }",
            "configurarAlertasExtravios", Boolean::class.javaObjectType, session.token,
            mapOf("enabled" to enabled)
        )
    }
}
