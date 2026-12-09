package com.example.pawlyapp.ui.dogids

import com.example.pawlyapp.ui.auth.network.PawlyPet
import com.example.pawlyapp.ui.dogids.homeDogids.model.DogIdPet
import com.example.pawlyapp.ui.dogids.homeDogids.model.mergeOwnedPetsWithPlates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class OwnedDogIdsTest {
    @Test
    fun reconoceMascotasSinPlacaYConservaLaPlacaExistente() {
        val configured = DogIdPet(
            "id-1", "Nombre anterior", null, "public-id", "https://example.org/p/public-id",
            true, true, false, false, true, ""
        )
        val currentPet = PawlyPet("id-1", "Nombre actualizado", "https://example.org/foto")
        val result = mergeOwnedPetsWithPlates(
            listOf(currentPet, PawlyPet("id-2", "Sin placa"), currentPet),
            listOf(configured, configured.copy(id = "ajena"))
        )

        assertEquals(listOf("id-1", "id-2"), result.map(DogIdPet::id))
        assertEquals(configured.copy(nombre = currentPet.nombre, fotoPerfil = currentPet.fotoPerfil), result.first())
        assertNull(result.last().publicId)
        assertFalse(result.last().publicado)
    }

    @Test
    fun unaPlacaNoAgregaUnaMascotaFueraDelPadronAutorizado() {
        val unmatched = DogIdPet("ajena", "Ajena", null, null, null, false, false, false, false, false, "")
        assertEquals(emptyList<DogIdPet>(), mergeOwnedPetsWithPlates(emptyList(), listOf(unmatched)))
    }
}
