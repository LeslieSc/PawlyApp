package com.example.pawlyapp.ui.mascotas

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.auth.network.PawlyPet
import com.example.pawlyapp.ui.auth.network.ownedPawlyPets
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RazaPawly(val id: String, val nombre: String)

data class MascotasState(
    val mascotas: List<PawlyPet> = emptyList(),
    val razas: List<RazaPawly> = emptyList(),
    val loading: Boolean = true,
    val guardando: Boolean = false,
    val registrado: Int = 0,
    val error: String? = null
)

data class DatosMascota(
    val nombre: String = "",
    val razaId: String = "",
    val sexo: String = "",
    val nacimiento: String = "",
    val peso: String = "",
    val tamano: String = ""
)

class MascotasViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = SessionPreferences(application)
    private val mutableState = MutableStateFlow(MascotasState())
    val state = mutableState.asStateFlow()

    init { cargar() }

    fun cargar() {
        viewModelScope.launch {
            mutableState.update { it.copy(loading = true, error = null) }
            try {
                val session = requireNotNull(preferences.pawlySession())
                val mascotas = ownedPawlyPets(session)
                val razas = PawlyGraphQl.request(
                    "query RazasAndroid { listarRazas { id nombre } }",
                    "listarRazas", Array<RazaPawly>::class.java, session.token
                )
                mutableState.update { it.copy(mascotas = mascotas, razas = razas.sortedBy(RazaPawly::nombre)) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutableState.update { it.copy(error = "No se pudieron cargar las mascotas o razas. Verifica tu sesión y conexión.") }
            } finally {
                mutableState.update { it.copy(loading = false) }
            }
        }
    }

    fun registrar(datos: DatosMascota) {
        if (state.value.guardando) return
        val session = preferences.pawlySession()
        val nombre = datos.nombre.trim()
        val peso = datos.peso.trim().replace(',', '.').toDoubleOrNull()
        val fecha = runCatching { LocalDate.parse(datos.nacimiento.trim()) }.getOrNull()
        val error = when {
            session == null -> "Inicia sesión con Cuenta Pawly."
            nombre.isEmpty() || nombre.length > 80 -> "Escribe un nombre de hasta 80 caracteres."
            state.value.razas.none { it.id == datos.razaId } -> "Selecciona una raza."
            datos.sexo !in setOf("MACHO", "HEMBRA") -> "Selecciona el sexo."
            fecha == null || fecha.year !in 1..9999 || fecha.isAfter(LocalDate.now()) ->
                "Escribe una fecha de nacimiento válida en formato AAAA-MM-DD."
            peso == null || !peso.isFinite() || peso < 0.1 -> "Escribe un peso de al menos 0.1 kg."
            datos.tamano !in setOf("PEQUEÑO", "MEDIANO", "GRANDE") -> "Selecciona el tamaño."
            else -> null
        }
        if (error != null || session == null) {
            mutableState.update { it.copy(error = error) }
            return
        }

        mutableState.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            try {
                val creada = PawlyGraphQl.request(
                    "mutation RegistrarMascotaAndroid(\$input: CrearPerroInput!) { crearPerro(input: \$input) { id nombre } }",
                    "crearPerro", PawlyPet::class.java, session.token,
                    mapOf("input" to mapOf(
                        "usuarioId" to session.usuario.id, "nombre" to nombre, "razaId" to datos.razaId,
                        "sexo" to datos.sexo, "fechaNacimiento" to fecha.toString(),
                        "peso" to peso, "tamano" to datos.tamano
                    ))
                )
                mutableState.update { it.copy(mascotas = it.mascotas + creada, registrado = it.registrado + 1) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutableState.update { it.copy(error = "No se pudo confirmar el registro. Actualiza la lista antes de reintentar.") }
            } finally {
                mutableState.update { it.copy(guardando = false) }
            }
        }
    }
}
