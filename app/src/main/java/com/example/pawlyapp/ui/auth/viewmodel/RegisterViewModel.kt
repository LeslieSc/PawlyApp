
package com.example.pawlyapp.ui.auth.viewmodel

// ==========================
// IMPORTACIONES
// ==========================

import android.os.SystemClock
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

// Modelos del registro
import com.example.pawlyapp.ui.auth.model.RegisterStep
import com.example.pawlyapp.ui.auth.model.RegisterUiState

// Comunicación con GraphQL
import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.auth.network.PawlyGraphQlError

// Manejo de corrutinas
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Manejo de estados
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

import java.io.IOException


class RegisterViewModel : ViewModel() {

    // ==========================
    // ESTADO DE LA INTERFAZ
    // ==========================

    // Estado privado que modifica el ViewModel
    private val _uiState = MutableStateFlow(
        RegisterUiState()
    )

    // Estado público que observa la interfaz
    val uiState: StateFlow<RegisterUiState> =
        _uiState.asStateFlow()


    // ==========================
    // REGISTRO TEMPORAL
    // ==========================

    // Ticket recibido desde el backend.
    // Se conserva únicamente en memoria.
    private var ticketRegistro: String? = null

    // Corrutina encargada de los temporizadores
    private var timerJob: Job? = null

    // Momentos de vencimiento de los temporizadores
    private var expirationDeadline: Long = 0L
    private var resendDeadline: Long = 0L

    // Caracteres especiales permitidos por el backend
    private val specialCharacters =
        "!@#${'$'}%^&*(),.?\":{}|<>_-+="


    // ==========================
    // ACTUALIZAR NOMBRE
    // ==========================

    fun onNombreChange(value: String) {

        _uiState.update {

            it.copy(
                nombre = value,
                error = null
            )
        }
    }


    // ==========================
    // ACTUALIZAR CORREO
    // ==========================

    fun onCorreoChange(value: String) {

        _uiState.update {

            it.copy(
                correo = value
                    .replace(" ", "")
                    .lowercase(),

                error = null
            )
        }
    }


    // ==========================
    // ACTUALIZAR CONTRASEÑA
    // ==========================

    fun onPasswordChange(value: String) {

        _uiState.update {

            it.copy(
                password = value,
                error = null
            )
        }
    }


    // ==========================
    // CONFIRMAR CONTRASEÑA
    // ==========================

    fun onConfirmPasswordChange(value: String) {

        _uiState.update {

            it.copy(
                confirmPassword = value,
                error = null
            )
        }
    }


    // ==========================
    // TÉRMINOS Y CONDICIONES
    // ==========================

    fun onTermsChange(value: Boolean) {

        _uiState.update {

            it.copy(
                acceptedTerms = value,
                error = null
            )
        }
    }


    // ==========================
    // CÓDIGO DE VERIFICACIÓN
    // ==========================

    fun onCodigoChange(value: String) {

        // Permite únicamente seis dígitos.
        // Conserva los ceros iniciales.
        val codigo = value
            .filter { it in '0'..'9' }
            .take(6)

        _uiState.update {

            it.copy(
                codigo = codigo,
                error = null
            )
        }
    }


    // ==========================
    // VALIDAR FORMULARIO
    // ==========================

    fun validateForm(): Boolean {

        val state = _uiState.value

        val error = when {

            // Valida la longitud del nombre
            state.nombre.trim().length !in 2..100 ->
                "Ingresa un nombre válido."

            // Comprueba que exista un correo
            state.correo.isBlank() ->
                "Ingresa tu correo electrónico."

            // Comprueba el formato del correo
            !Patterns.EMAIL_ADDRESS
                .matcher(state.correo.trim())
                .matches() ->
                "Ingresa un correo electrónico válido."

            // Longitud mínima de contraseña
            state.password.length < 8 ->
                "La contraseña debe tener al menos 8 caracteres."

            // Longitud máxima admitida por el backend
            state.password.toByteArray(Charsets.UTF_8).size > 72 ->
                "La contraseña es demasiado larga."

            // Comprueba los caracteres especiales permitidos
            state.password.none { it in specialCharacters } ->
                "La contraseña debe incluir un carácter especial válido."

            // Comprueba la confirmación
            state.confirmPassword.isBlank() ->
                "Confirma tu contraseña."

            // Comprueba que ambas contraseñas coincidan
            state.password != state.confirmPassword ->
                "Las contraseñas no coinciden."

            // Comprueba la aceptación de términos
            !state.acceptedTerms ->
                "Debes aceptar los términos y condiciones."

            // No existen errores
            else -> null
        }

        _uiState.update {
            it.copy(error = error)
        }

        return error == null
    }


    // ==========================
    // INICIAR REGISTRO
    // ==========================

    fun register() {

        // Evita solicitudes duplicadas
        if (_uiState.value.isLoading) return

        // Solo permite iniciar desde el formulario
        if (_uiState.value.step != RegisterStep.FORM) return

        // Comprueba todos los campos
        if (!validateForm()) return

        val state = _uiState.value

        // Activa el estado de carga
        _uiState.update {

            it.copy(
                isLoading = true,
                error = null,
                successMessage = null
            )
        }

        viewModelScope.launch {

            try {

                // Solicita el registro al backend
                val result = PawlyGraphQl.iniciarRegistro(

                    nombre = state.nombre.trim(),

                    correo = state.correo
                        .trim()
                        .lowercase(),

                    password = state.password
                )

                // Comprueba que la solicitud fue aceptada
                if (!result.aceptado ||
                    result.ticketRegistro.isNullOrBlank()
                ) {

                    _uiState.update {

                        it.copy(
                            isLoading = false,
                            error = "No se pudo iniciar el registro."
                        )
                    }

                    return@launch
                }

                // Conserva el ticket únicamente en memoria
                ticketRegistro = result.ticketRegistro

                // Cambia a la etapa de verificación
                _uiState.update {

                    it.copy(
                        correo = state.correo.trim().lowercase(),

                        // Ya no necesitamos conservar las contraseñas
                        password = "",
                        confirmPassword = "",

                        step = RegisterStep.VERIFICATION,

                        codigo = "",

                        isLoading = false,

                        successMessage =
                            "Enviamos un código a tu correo."
                    )
                }

                // Inicia los temporizadores del código
                startTimers(
                    expiration = result.expiraEnSegundos,
                    resend = result.reenvioEnSegundos
                )

            } catch (e: CancellationException) {

                // Permite cancelar correctamente la corrutina
                throw e

            } catch (e: Exception) {

                handleError(e)
            }
        }
    }


    // ==========================
    // VERIFICAR CORREO
    // ==========================

    fun verificarCorreo() {

        val state = _uiState.value

        // Evita solicitudes duplicadas
        if (state.isLoading) return

        // Comprueba la etapa actual
        if (state.step != RegisterStep.VERIFICATION) return

        // Comprueba que exista un registro temporal
        val ticket = ticketRegistro

        if (ticket.isNullOrBlank()) {

            volverAlRegistro()

            _uiState.update {

                it.copy(
                    error = "Inicia el registro nuevamente."
                )
            }

            return
        }

        // Comprueba la longitud del código
        if (state.codigo.length != 6) {

            _uiState.update {

                it.copy(
                    error = "Ingresa los seis dígitos."
                )
            }

            return
        }

        // Comprueba si venció el código
        if (remainingSeconds(expirationDeadline) == 0) {

            _uiState.update {

                it.copy(
                    error = "El código expiró. Solicita uno nuevo."
                )
            }

            return
        }

        _uiState.update {

            it.copy(
                isLoading = true,
                error = null,
                successMessage = null
            )
        }

        viewModelScope.launch {

            try {

                // Envía el código y el ticket al backend
                val result = PawlyGraphQl.verificarCorreo(

                    correo = state.correo,

                    ticketRegistro = ticket,

                    codigo = state.codigo
                )

                // Comprueba que se completó el registro
                if (!result.aceptado) {

                    _uiState.update {

                        it.copy(
                            isLoading = false,
                            error = "No se pudo verificar el correo."
                        )
                    }

                    return@launch
                }

                // Elimina el ticket utilizado
                ticketRegistro = null

                // Detiene los temporizadores
                stopTimers()

                // La cuenta fue creada correctamente
                _uiState.update {

                    it.copy(
                        codigo = "",
                        password = "",
                        confirmPassword = "",

                        expiraEnSegundos = 0,
                        reenvioEnSegundos = 0,

                        step = RegisterStep.COMPLETED,

                        isRegistered = true,

                        isLoading = false,

                        successMessage =
                            "Tu cuenta fue creada correctamente."
                    )
                }

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                handleError(e)
            }
        }
    }


    // ==========================
    // REENVIAR CÓDIGO
    // ==========================

    fun reenviarCodigo() {

        val state = _uiState.value

        // Evita solicitudes duplicadas
        if (state.isLoading) return

        // Comprueba la etapa actual
        if (state.step != RegisterStep.VERIFICATION) return

        // Comprueba el tiempo de espera
        if (remainingSeconds(resendDeadline) > 0) return

        val ticket = ticketRegistro

        if (ticket.isNullOrBlank()) {

            volverAlRegistro()

            _uiState.update {

                it.copy(
                    error = "Inicia el registro nuevamente."
                )
            }

            return
        }

        _uiState.update {

            it.copy(
                isLoading = true,
                error = null,
                successMessage = null
            )
        }

        viewModelScope.launch {

            try {

                // Solicita un nuevo código al backend
                val result =
                    PawlyGraphQl.reenviarCodigoVerificacion(
                        ticketRegistro = ticket
                    )

                if (!result.aceptado) {

                    _uiState.update {

                        it.copy(
                            isLoading = false,
                            error = "No se pudo reenviar el código."
                        )
                    }

                    return@launch
                }

                // Limpia el código anterior
                _uiState.update {

                    it.copy(
                        codigo = "",
                        isLoading = false,

                        successMessage =
                            "Enviamos un nuevo código a tu correo."
                    )
                }

                // Reinicia ambos temporizadores
                startTimers(
                    expiration = result.expiraEnSegundos,
                    resend = result.reenvioEnSegundos
                )

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                handleError(e)
            }
        }
    }


    // ==========================
    // INICIAR TEMPORIZADORES
    // ==========================

    private fun startTimers(
        expiration: Int,
        resend: Int
    ) {

        // Utiliza un reloj monotónico para evitar
        // problemas si cambia la hora del dispositivo.
        val now = SystemClock.elapsedRealtime()

        expirationDeadline =
            now + expiration.coerceAtLeast(0) * 1000L

        resendDeadline =
            now + resend.coerceAtLeast(0) * 1000L

        runTimers()
    }


    // ==========================
    // CALCULAR TIEMPO RESTANTE
    // ==========================

    private fun remainingSeconds(
        deadline: Long
    ): Int {

        val remaining = (
                deadline - SystemClock.elapsedRealtime()
                ).coerceAtLeast(0L)

        // Redondea hacia arriba al segundo siguiente
        return ((remaining + 999L) / 1000L).toInt()
    }


    // ==========================
    // EJECUTAR TEMPORIZADORES
    // ==========================

    private fun runTimers() {

        // Cancela cualquier temporizador anterior
        timerJob?.cancel()

        timerJob = viewModelScope.launch {

            while (true) {

                // Calcula los tiempos reales restantes
                val expiration =
                    remainingSeconds(expirationDeadline)

                val resend =
                    remainingSeconds(resendDeadline)

                // Actualiza la interfaz
                _uiState.update {

                    it.copy(
                        expiraEnSegundos = expiration,
                        reenvioEnSegundos = resend
                    )
                }

                // Termina cuando ambos llegan a cero
                if (expiration == 0 && resend == 0) {
                    break
                }

                // Actualiza cada segundo
                delay(1000)
            }
        }
    }


    // ==========================
    // DETENER TEMPORIZADORES
    // ==========================

    private fun stopTimers() {

        timerJob?.cancel()

        timerJob = null

        expirationDeadline = 0L
        resendDeadline = 0L
    }


    // ==========================
    // MANEJO DE ERRORES
    // ==========================

    private fun handleError(error: Exception) {

        // Obtiene el error específico de GraphQL
        val graphQlError = error as? PawlyGraphQlError

        val code = graphQlError?.code


        // ==========================
        // REGISTRO EXPIRADO
        // ==========================

        if (code == "REGISTRATION_EXPIRED") {

            stopTimers()

            ticketRegistro = null

            _uiState.update {

                it.copy(
                    step = RegisterStep.FORM,

                    codigo = "",
                    password = "",
                    confirmPassword = "",

                    expiraEnSegundos = 0,
                    reenvioEnSegundos = 0,

                    isLoading = false,

                    successMessage = null,

                    error =
                        "El registro expiró. Inténtalo nuevamente."
                )
            }

            return
        }


        // ==========================
        // LÍMITE DE SOLICITUDES
        // ==========================

        if (code == "RATE_LIMITED" &&
            _uiState.value.step == RegisterStep.VERIFICATION
        ) {

            // Utiliza el tiempo indicado por el servidor.
            // Conserva el vencimiento original del código.
            val retryAfter = graphQlError.retryAfter
                ?.coerceAtLeast(0)
                ?: 60

            val retryDeadline =
                SystemClock.elapsedRealtime() +
                        retryAfter * 1000L

            resendDeadline = maxOf(
                resendDeadline,
                retryDeadline
            )

            runTimers()
        }


        // ==========================
        // MENSAJES PARA EL USUARIO
        // ==========================

        val message = when (code) {

            "EMAIL_UNAVAILABLE" ->
                "Ese correo electrónico no está disponible."

            "INVALID_CODE" ->
                "El código es incorrecto, expiró o ya fue utilizado."

            "BAD_USER_INPUT" ->
                "Revisa la información proporcionada."

            "RATE_LIMITED" ->
                graphQlError?.retryAfter?.let {

                    "Demasiados intentos. Espera $it segundos."

                } ?: "Demasiados intentos. Inténtalo más tarde."

            "SERVICE_UNAVAILABLE" ->
                "El servicio no está disponible. Inténtalo más tarde."

            "CONFIGURATION" ->
                "El servidor no está configurado correctamente."

            "VERIFICATION_REQUIRED" ->
                "Debes verificar tu correo electrónico."

            else -> {

                if (error is IOException &&
                    error !is PawlyGraphQlError
                ) {

                    "No se pudo conectar con el servidor."

                } else {

                    "Ocurrió un error. Inténtalo nuevamente."
                }
            }
        }

        // Actualiza el estado de la pantalla
        _uiState.update {

            it.copy(
                isLoading = false,
                successMessage = null,
                error = message
            )
        }
    }


    // ==========================
    // REGRESAR AL FORMULARIO
    // ==========================

    fun volverAlRegistro() {

        // Evita interrumpir una solicitud activa
        if (_uiState.value.isLoading) return

        // Elimina el registro temporal local
        ticketRegistro = null

        // Detiene los temporizadores
        stopTimers()

        // Regresa al formulario conservando nombre y correo
        _uiState.update {

            RegisterUiState(
                nombre = it.nombre,
                correo = it.correo,
                acceptedTerms = it.acceptedTerms
            )
        }
    }


    // ==========================
    // LIMPIAR MENSAJES
    // ==========================

    fun clearError() {

        _uiState.update {

            it.copy(error = null)
        }
    }

    fun clearSuccessMessage() {

        _uiState.update {

            it.copy(successMessage = null)
        }
    }


    // ==========================
    // LIMPIEZA DEL VIEWMODEL
    // ==========================

    override fun onCleared() {

        // Elimina el ticket temporal
        ticketRegistro = null

        // Cancela los temporizadores
        stopTimers()

        // Elimina los datos sensibles del estado
        _uiState.value = RegisterUiState()

        super.onCleared()
    }
}
