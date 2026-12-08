package com.example.pawlyapp.ui.dogids.homeDogids.model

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

internal data class HomeDogidsModel(
    val signedIn: Boolean = false,
    val busy: Boolean = false,
    val pets: List<DogIdPet> = emptyList(),
    val selectedId: String? = null,
    val feedback: String? = null
)
