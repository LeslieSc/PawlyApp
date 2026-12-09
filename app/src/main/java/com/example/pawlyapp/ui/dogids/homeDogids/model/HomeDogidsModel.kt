package com.example.pawlyapp.ui.dogids.homeDogids.model

import com.example.pawlyapp.ui.auth.network.PawlyPet

internal data class DogIdPet(
    val id: String,
    val nombre: String,
    val fotoPerfil: String?,
    val publicId: String?,
    val urlPublica: String?,
    val publicado: Boolean,
    val mostrarFoto: Boolean,
    val permitirLlamada: Boolean,
    val permitirWhatsApp: Boolean,
    val extraviado: Boolean,
    val telefono: String
)

internal data class DogIdDraft(
    val published: Boolean,
    val showPhoto: Boolean,
    val allowCall: Boolean,
    val allowWhatsApp: Boolean,
    val lost: Boolean,
    val phone: String,
    val photo: String
)

internal fun DogIdPet.toDraft() = DogIdDraft(
    publicado, mostrarFoto, permitirLlamada, permitirWhatsApp, extraviado, telefono, fotoPerfil.orEmpty()
)

/** Las placas añaden configuración al padrón autenticado sin poder agregar mascotas a él. */
internal fun mergeOwnedPetsWithPlates(pets: List<PawlyPet>, plates: List<DogIdPet>): List<DogIdPet> {
    val platesById = plates.associateBy(DogIdPet::id)
    return pets.distinctBy(PawlyPet::id).map { pet ->
        platesById[pet.id]?.copy(nombre = pet.nombre, fotoPerfil = pet.fotoPerfil)
            ?: DogIdPet(pet.id, pet.nombre, pet.fotoPerfil, null, null, false, false, false, false, false, "")
    }
}

internal data class HomeDogidsModel(
    val signedIn: Boolean = false,
    val busy: Boolean = false,
    val pets: List<DogIdPet> = emptyList(),
    val selectedId: String? = null,
    val feedback: String? = null,
    val settingsUnavailable: Boolean = false,
    val listLoaded: Boolean = false
)
