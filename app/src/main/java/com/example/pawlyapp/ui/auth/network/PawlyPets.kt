package com.example.pawlyapp.ui.auth.network

data class PawlyPet(val id: String, val nombre: String)

internal suspend fun ownedPawlyPets(session: PawlySession): List<PawlyPet> =
    PawlyGraphQl.request(
        "query MascotasAndroid(\$user: ID!) { listarPerrosPorUsuario(usuarioId: \$user) { id nombre } }",
        "listarPerrosPorUsuario",
        Array<PawlyPet>::class.java,
        session.token,
        mapOf("user" to session.usuario.id)
    ).toList()
