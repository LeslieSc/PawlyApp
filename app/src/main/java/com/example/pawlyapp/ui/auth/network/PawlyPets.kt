package com.example.pawlyapp.ui.auth.network

import java.net.URI

data class PawlyPet(val id: String, val nombre: String, val fotoPerfil: String? = null)

/** La API obtiene el propietario del JWT, igual que en Mis mascotas de Pawly Web. */
internal suspend fun ownedPawlyPets(session: PawlySession): List<PawlyPet> =
    PawlyGraphQl.request(
        "query MascotasAndroid { listarPerros { id nombre fotoPerfil } }",
        "listarPerros",
        Array<PawlyPet>::class.java,
        session.token
    ).distinctBy(PawlyPet::id).map { pet ->
        // Conserva la restricción de las fotografías de placas también en el padrón común.
        pet.copy(fotoPerfil = pet.fotoPerfil?.takeIf { value ->
            val url = runCatching { URI(value) }.getOrNull()
            url?.scheme.equals("https", ignoreCase = true) && url?.host != null && url.userInfo == null
        })
    }
