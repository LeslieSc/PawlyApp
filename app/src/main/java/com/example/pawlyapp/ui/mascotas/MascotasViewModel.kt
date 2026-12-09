package com.example.pawlyapp.ui.mascotas

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.auth.network.PawlyGraphQlError
import com.example.pawlyapp.ui.auth.network.PawlyPet
import com.example.pawlyapp.ui.auth.network.PawlySession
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
    val listError: String? = null,
    val breedsLoading: Boolean = true,
    val breedsError: String? = null,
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

class MascotasViewModel internal constructor(
    application: Application,
    private val sessionNow: () -> PawlySession?,
    private val readPets: suspend (PawlySession) -> List<PawlyPet>,
    private val readBreeds: suspend () -> List<RazaPawly>
) : AndroidViewModel(application) {
    constructor(application: Application) : this(
        application,
        SessionPreferences(application)::pawlySession,
        ::ownedPawlyPets,
        {
            PawlyGraphQl.request(
                "query RazasAndroid { listarRazas { id nombre } }",
                "listarRazas", Array<RazaPawly>::class.java
            ).toList()
        }
    )

    private val mutableState = MutableStateFlow(MascotasState())
    val state = mutableState.asStateFlow()
    private var ownerId: String? = null
    private var loadingPets = false
    private var loadingBreeds = false

    /** Consulta solo el padrón del JWT. El catálogo se carga aparte para el formulario. */
    fun cargar() {
        if (loadingPets) return
        val session = sessionNow()
        if (ownerId != session?.usuario?.id || session == null) {
            ownerId = session?.usuario?.id
            mutableState.update { it.copy(mascotas = emptyList(), registrado = 0, error = null) }
        }
        if (session == null) {
            mutableState.update { it.copy(loading = false, listError = "Inicia sesión con Cuenta Pawly.") }
            return
        }
        loadingPets = true
        mutableState.update { it.copy(loading = true, listError = null) }
        viewModelScope.launch {
            try {
                val mascotas = readPets(session).distinctBy(PawlyPet::id)
                // Una respuesta tardía no puede repoblar la lista de otra sesión.
                if (sessionNow()?.token == session.token) {
                    mutableState.update { it.copy(mascotas = mascotas) }
                } else clearSessionList()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (sessionNow()?.token != session.token || (error as? PawlyGraphQlError)?.code == "UNAUTHENTICATED") {
                    clearSessionList()
                } else {
                    val message = if ((error as? PawlyGraphQlError)?.code == "FORBIDDEN") {
                        "Tu cuenta aún no tiene permiso para consultar mascotas."
                    } else "No se pudo actualizar la lista. Revisa tu conexión y vuelve a intentarlo."
                    mutableState.update { it.copy(listError = message) }
                }
            } finally {
                loadingPets = false
                mutableState.update { it.copy(loading = false) }
            }
        }
    }

    /** El catálogo público puede fallar sin impedir consultar o actualizar mascotas. */
    fun cargarRazas() {
        if (loadingBreeds) return
        loadingBreeds = true
        mutableState.update { it.copy(breedsLoading = true, breedsError = null) }
        viewModelScope.launch {
            try {
                val razas = readBreeds().sortedBy(RazaPawly::nombre)
                mutableState.update { it.copy(razas = razas) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutableState.update { it.copy(breedsError = "No se pudieron cargar las razas para el registro.") }
            } finally {
                loadingBreeds = false
                mutableState.update { it.copy(breedsLoading = false) }
            }
        }
    }

    private fun clearSessionList() {
        ownerId = null
        mutableState.update {
            it.copy(mascotas = emptyList(), registrado = 0, listError = "Vuelve a iniciar sesión con Cuenta Pawly.")
        }
    }

    fun registrar(datos: DatosMascota) {
        if (state.value.guardando) return
        val session = sessionNow()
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
                if (sessionNow()?.token != session.token) {
                    clearSessionList()
                    return@launch
                }
                // Muestra la confirmación del servidor y vuelve a consultar el padrón completo.
                mutableState.update {
                    it.copy(mascotas = (it.mascotas.filterNot { pet -> pet.id == creada.id } + creada), registrado = it.registrado + 1)
                }
                cargar()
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
