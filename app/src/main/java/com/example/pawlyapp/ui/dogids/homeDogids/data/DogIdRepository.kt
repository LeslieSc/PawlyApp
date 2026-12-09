package com.example.pawlyapp.ui.dogids.homeDogids.data

import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.auth.network.PawlyGraphQlError
import com.example.pawlyapp.ui.auth.network.PawlySession
import com.example.pawlyapp.ui.auth.network.ownedPawlyPets
import com.example.pawlyapp.ui.dogids.homeDogids.model.DogIdDraft
import com.example.pawlyapp.ui.dogids.homeDogids.model.DogIdPet
import com.example.pawlyapp.ui.dogids.homeDogids.model.mergeOwnedPetsWithPlates
import kotlinx.coroutines.CancellationException

internal data class DogIdRoster(val pets: List<DogIdPet>, val settingsUnavailable: Boolean = false)

internal class DogIdRepository {
    /** Primero recupera las mascotas propias y luego consulta su configuración QR privada. */
    suspend fun roster(session: PawlySession): DogIdRoster {
        val pets = ownedPawlyPets(session)
        if (pets.isEmpty()) return DogIdRoster(emptyList())
        return try {
            DogIdRoster(mergeOwnedPetsWithPlates(pets, list(session.token)))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            if (error is PawlyGraphQlError && error.code == "UNAUTHENTICATED") throw error
            // Mantiene visibles los perfiles reales, pero impide guardar sobre ajustes desconocidos.
            DogIdRoster(mergeOwnedPetsWithPlates(pets, emptyList()), settingsUnavailable = true)
        }
    }

    internal suspend fun list(token: String): List<DogIdPet> = PawlyGraphQl.request(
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
