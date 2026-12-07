package com.example.pawlyapp.ui.dogids.homeDogids.data

import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.dogids.homeDogids.model.DogIdDraft
import com.example.pawlyapp.ui.dogids.homeDogids.model.DogIdPet

internal class DogIdRepository {
    suspend fun list(token: String): List<DogIdPet> = PawlyGraphQl.request(
        "query MisPlacasAndroid { misDogIds { $fields } }",
        "misDogIds", Array<DogIdPet>::class.java, token
    ).toList()

    suspend fun save(token: String, pet: DogIdPet, draft: DogIdDraft): DogIdPet = PawlyGraphQl.request(
        """
        mutation ConfigurarPlacaAndroid(${'$'}id: ID!, ${'$'}input: ConfigurarDogIdInput!) {
            configurarDogId(perroId: ${'$'}id, input: ${'$'}input) { $fields }
        }
        """.trimIndent(),
        "configurarDogId", DogIdPet::class.java, token,
        mapOf("id" to pet.id, "input" to mapOf(
            "publicado" to draft.published,
            "mostrarFoto" to draft.showPhoto,
            "permitirLlamada" to draft.allowCall,
            "permitirWhatsApp" to draft.allowWhatsApp,
            "extraviado" to draft.lost,
            "telefono" to draft.phone.trim(),
            "fotoPerfil" to draft.photo.trim().takeUnless { it == pet.fotoPerfil.orEmpty() }
        ))
    )

    private companion object {
        const val fields = "id nombre fotoPerfil publicId urlPublica publicado mostrarFoto " +
            "permitirLlamada permitirWhatsApp extraviado telefono"
    }
}
