
package com.example.pawlyapp.ui.auth.viewmodel

// ==========================
// IMPORTACIONES
// ==========================

import android.os.SystemClock
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

// Modelos de recuperación
import com.example.pawlyapp.ui.auth.model.ForgotPasswordStep
import com.example.pawlyapp.ui.auth.model.ForgotPasswordUiState

// Comunicación con el backend
import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.auth.network.PawlyGraphQlError

// Corrutinas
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


class ForgotPasswordViewModel : ViewModel() {

    // ==========================
    // ESTADO DE LA INTERFAZ
    // ==========================

    private val _uiState = MutableStateFlow(
        ForgotPasswordUiState()
    )

    val uiState: StateFlow<ForgotPasswordUiState> =
        _uiState.asStateFlow()


    // ==========================
    // AUTORIZACIÓN TEMPORAL
    // ==========================

    // Se conserva exclusivamente en memoria.
    // Permite restablecer la contraseña después
    // de verificar correctamente el código.
    private var autorizacion: String? = null


    // ==========================
    // TEMPORIZADORES
    // ==========================

    private var timerJob: Job? = null

    private var expirationDeadline = 0L
    private var resendDeadline = 0L
    private var authorizationDeadline = 0L

    // Caracteres especiales permitidos por el backend
    private val specialCharacters =
        "!@#${'$'}%^&*(),.?\":{}|<>_-+="


    // ==========================
    // ACTUALIZAR CORREO
    // ==========================

    fun onCorreoChange(value: String) {

        if (_uiState.value.isLoading) return

        if (_uiState.value.step != ForgotPasswordStep.EMAIL) return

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
    // ACTUALIZAR CÓDIGO
    // ==========================

    fun onCodigoChange(value: String) {

        if (_uiState.value.isLoading) return

        // Conserva únicamente seis dígitos.
        // También permite códigos que empiezan en cero.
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
    // ACTUALIZAR CONTRASEÑA
    // ==========================

    fun onNuevaPasswordChange(value: String) {

        if (_uiState.value.isLoading) return

        _uiState.update {

            it.copy(
                nuevaPassword = value,
                error = null
            )
        }
    }


    // ==========================
    // CONFIRMAR CONTRASEÑA
    // ==========================

    fun onConfirmPasswordChange(value: String) {

        if (_uiState.value.isLoading) return

        _uiState.update {

            it.copy(
                confirmPassword = value,
                error = null
            )
        }
    }


    // ==========================
    // SOLICITAR CÓDIGO
    // ==========================

    fun solicitarCodigo() {

        val state = _uiState.value

        // Evita solicitudes duplicadas
        if (state.isLoading) return

        // Comprueba que estamos en la etapa correcta
        if (
            state.step != ForgotPasswordStep.EMAIL &&
            state.step != ForgotPasswordStep.VERIFICATION
        ) return

        // Comprueba el límite de reenvío
        if (remainingSeconds(resendDeadline) > 0) return

        val correo = state.correo.trim().lowercase()

        // Valida el formato del correo
        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {

            _uiState.update {

                it.copy(
                    error = "Ingresa un correo electrónico válido."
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

                // Solicita el código al backend
                val result =
                    PawlyGraphQl.solicitarRecuperacionPassword(
                        correo = correo
                    )

                if (!result.aceptado) {

                    _uiState.update {

                        it.copy(
                            isLoading = false,
                            error = "No se pudo procesar la solicitud."
                        )
                    }

                    return@launch
                }

                // Cambia a la etapa de verificación
                _uiState.update {

                    it.copy(
                        correo = correo,
                        codigo = "",
                        step = ForgotPasswordStep.VERIFICATION,
                        isLoading = false,

                        // No revela si la cuenta existe
                        successMessage =
                            "Si el correo es elegible, recibirás un código."
                    )
                }

                // Configura los tiempos entregados
                // por el servidor.
                startCodeTimers(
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
    // REENVIAR CÓDIGO
    // ==========================

    fun reenviarCodigo() {

        if (
            _uiState.value.step !=
            ForgotPasswordStep.VERIFICATION
        ) return

        // El backend utiliza la misma mutación
        // para solicitar y reenviar códigos.
        solicitarCodigo()
    }


    // ==========================
    // VERIFICAR CÓDIGO
    // ==========================

    fun verificarCodigo() {

        val state = _uiState.value

        if (state.isLoading) return

        if (
            state.step !=
            ForgotPasswordStep.VERIFICATION
        ) return

        // Comprueba que existan seis dígitos
        if (state.codigo.length != 6) {

            _uiState.update {

                it.copy(
                    error = "Ingresa los seis dígitos."
                )
            }

            return
        }

        // Comprueba que el código siga vigente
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

                // Verifica el código con GraphQL
                val result =
                    PawlyGraphQl.verificarCodigoRecuperacion(

                        correo = state.correo,

                        codigo = state.codigo
                    )

                // Comprueba la autorización recibida
                if (
                    result.autorizacion.isNullOrBlank() ||
                    result.expiraEnSegundos <= 0
                ) {

                    _uiState.update {

                        it.copy(
                            isLoading = false,
                            error = "No se pudo autorizar la recuperación."
                        )
                    }

                    return@launch
                }

                // Guarda la autorización únicamente
                // en una variable privada en memoria.
                autorizacion = result.autorizacion

                // Detiene los temporizadores del código
                stopTimers()

                // Cambia a la etapa de nueva contraseña
                _uiState.update {

                    it.copy(
                        codigo = "",
                        expiraEnSegundos = 0,
                        reenvioEnSegundos = 0,

                        step = ForgotPasswordStep.NEW_PASSWORD,

                        isLoading = false,

                        successMessage =
                            "Código verificado correctamente."
                    )
                }

                // Inicia el temporizador de autorización
                startAuthorizationTimer(
                    result.expiraEnSegundos
                )

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                handleError(e)
            }
        }
    }


    // ==========================
    // VALIDAR NUEVA CONTRASEÑA
    // ==========================

    private fun validatePassword(): Boolean {

        val state = _uiState.value

        val error = when {

            state.nuevaPassword.length < 8 ->
                "La contraseña debe tener al menos 8 caracteres."

            state.nuevaPassword
                .toByteArray(Charsets.UTF_8).size > 72 ->
                "La contraseña es demasiado larga."

            state.nuevaPassword.none {
                it in specialCharacters
            } ->
                "Incluye al menos un carácter especial válido."

            state.confirmPassword.isBlank() ->
                "Confirma tu contraseña."

            state.nuevaPassword != state.confirmPassword ->
                "Las contraseñas no coinciden."

            else -> null
        }

        _uiState.update {

            it.copy(error = error)
        }

        return error == null
    }


    // ==========================
    // RESTABLECER CONTRASEÑA
    // ==========================

    fun restablecerPassword() {

        val state = _uiState.value

        if (state.isLoading) return

        if (
            state.step !=
            ForgotPasswordStep.NEW_PASSWORD
        ) return

        if (!validatePassword()) return

        val authorization = autorizacion

        // Comprueba que la autorización siga vigente
        if (
            authorization.isNullOrBlank() ||
            remainingSeconds(authorizationDeadline) == 0
        ) {

            reiniciarRecuperacion(
                "La autorización expiró. Solicita un nuevo código."
            )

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

                // Envía la autorización y nueva contraseña
                val result = PawlyGraphQl.restablecerPassword(

                    autorizacion = authorization,

                    nuevaPassword = state.nuevaPassword
                )

                // El contrato indica que el backend
                // revoca las sesiones anteriores.
                if (!result.requiereNuevoLogin) {

                    _uiState.update {

                        it.copy(
                            isLoading = false,
                            error = "No se pudo confirmar la actualización."
                        )
                    }

                    return@launch
                }

                // Elimina la autorización utilizada
                autorizacion = null

                stopTimers()

                // PENDIENTE:
                // Integrar la limpieza de sesión y biométricos
                // únicamente si corresponden a esta cuenta.

                // Finaliza el proceso de recuperación
                _uiState.update {

                    it.copy(
                        codigo = "",
                        nuevaPassword = "",
                        confirmPassword = "",

                        expiraEnSegundos = 0,
                        reenvioEnSegundos = 0,
                        autorizacionExpiraEnSegundos = 0,

                        step = ForgotPasswordStep.COMPLETED,

                        isPasswordReset = true,

                        isLoading = false,

                        successMessage =
                            "Tu contraseña fue actualizada correctamente."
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
    // TEMPORIZADORES DEL CÓDIGO
    // ==========================

    private fun startCodeTimers(
        expiration: Int,
        resend: Int
    ) {

        val now = SystemClock.elapsedRealtime()

        expirationDeadline =
            now + expiration.coerceAtLeast(0) * 1000L

        resendDeadline =
            now + resend.coerceAtLeast(0) * 1000L

        runTimers()
    }


    // ==========================
    // TEMPORIZADOR DE AUTORIZACIÓN
    // ==========================

    private fun startAuthorizationTimer(
        expiration: Int
    ) {

        authorizationDeadline =
            SystemClock.elapsedRealtime() +
                    expiration.coerceAtLeast(0) * 1000L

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

        return ((remaining + 999L) / 1000L).toInt()
    }


    // ==========================
    // EJECUTAR TEMPORIZADORES
    // ==========================

    private fun runTimers() {

        timerJob?.cancel()

        timerJob = viewModelScope.launch {

            while (true) {

                val expiration =
                    remainingSeconds(expirationDeadline)

                val resend =
                    remainingSeconds(resendDeadline)

                val authorization =
                    remainingSeconds(authorizationDeadline)

                _uiState.update {

                    it.copy(
                        expiraEnSegundos = expiration,
                        reenvioEnSegundos = resend,

                        autorizacionExpiraEnSegundos =
                            authorization
                    )
                }

                // Finaliza cuando todos llegan a cero
                if (
                    expiration == 0 &&
                    resend == 0 &&
                    authorization == 0
                ) break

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
        authorizationDeadline = 0L
    }


    // ==========================
    // MANEJO DE ERRORES
    // ==========================

    private fun handleError(error: Exception) {

        val graphQlError =
            error as? PawlyGraphQlError

        val code = graphQlError?.code

        // Una autorización inválida requiere iniciar
        // nuevamente el proceso de recuperación.
        if (
            code == "INVALID_CODE" &&
            _uiState.value.step ==
            ForgotPasswordStep.NEW_PASSWORD
        ) {

            reiniciarRecuperacion(
                "La autorización ya no es válida. Solicita otro código."
            )

            return
        }

        // Controla los límites de solicitudes
        if (code == "RATE_LIMITED") {

            val retryAfter = graphQlError?.retryAfter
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

        // Selecciona el mensaje para el usuario
        val message = when (code) {

            "INVALID_CODE" ->
                "El código es incorrecto, expiró o ya fue utilizado."

            "BAD_USER_INPUT" ->
                "Revisa la información proporcionada."

            "RATE_LIMITED" ->
                "Demasiados intentos. Inténtalo más tarde."

            "SERVICE_UNAVAILABLE" ->
                "El servicio no está disponible. Inténtalo más tarde."

            "CONFIGURATION" ->
                "El servidor no está configurado correctamente."

            else -> {

                if (
                    error is IOException &&
                    error !is PawlyGraphQlError
                ) {

                    "No se pudo conectar con el servidor."

                } else {

                    "Ocurrió un error. Inténtalo nuevamente."
                }
            }
        }

        _uiState.update {

            it.copy(
                isLoading = false,
                successMessage = null,
                error = message
            )
        }
    }


    // ==========================
    // REINICIAR RECUPERACIÓN
    // ==========================

    private fun reiniciarRecuperacion(
        message: String? = null
    ) {

        // Conserva cualquier espera de reenvío activa
        val previousResendDeadline = resendDeadline

        stopTimers()

        autorizacion = null

        resendDeadline = previousResendDeadline

        // Conserva únicamente el correo electrónico
        _uiState.update {

            ForgotPasswordUiState(

                correo = it.correo,

                error = message,

                reenvioEnSegundos =
                    remainingSeconds(resendDeadline)
            )
        }

        if (remainingSeconds(resendDeadline) > 0) {

            runTimers()
        }
    }


    // ==========================
    // REGRESAR AL CORREO
    // ==========================

    fun volverAlCorreo() {

        if (_uiState.value.isLoading) return

        reiniciarRecuperacion()
    }


    // ==========================
    // LIMPIEZA DEL VIEWMODEL
    // ==========================

    override fun onCleared() {

        // Elimina la autorización y los datos sensibles
        autorizacion = null

        stopTimers()

        _uiState.value = ForgotPasswordUiState()

        super.onCleared()
    }
}
