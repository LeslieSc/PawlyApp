
package com.example.pawlyapp.ui.auth.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import com.example.pawlyapp.ui.auth.model.LoginRequest
import com.example.pawlyapp.ui.auth.model.LoginResponse
import com.example.pawlyapp.ui.auth.model.LoginUiState
import com.example.pawlyapp.ui.auth.network.AuthRetrofitClient
import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.auth.network.PawlyGraphQlError
import androidx.biometric.BiometricManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.net.SocketTimeoutException
import javax.crypto.Cipher

class LoginViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val session = SessionPreferences(application)

    private var pendingUserId: String? = null
    private var pendingEmail: String? = null
    private var pendingPassword: String? = null

    private val authService = AuthRetrofitClient.authService
    private val _uiState = MutableStateFlow(LoginUiState())

    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()
    val pawlyLoginAvailable = PawlyGraphQl.isConfigured

    fun loginToPawly(email: String, password: String) {
        if (_uiState.value.isLoading) return

        if (email.isBlank() || password.isBlank()) {
            setCustomError(
                "Ingresa el correo y la contraseña de tu cuenta Pawly."
            )
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, error = null)
            }

            try {
                val verifiedSession = PawlyGraphQl.login(
                    email.trim(),
                    password
                )

                try {
                    session.savePawlySession(verifiedSession)
                } catch (_: Exception) {
                    runCatching {
                        PawlyGraphQl.logout(verifiedSession.token)
                    }

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = "No se pudo guardar la sesión de forma segura."
                        )
                    }

                    return@launch
                }

                val canUseBiometrics =
                    BiometricManager.from(getApplication())
                        .canAuthenticate(
                            BiometricManager.Authenticators.BIOMETRIC_STRONG
                        ) == BiometricManager.BIOMETRIC_SUCCESS

                val biometricCredentials = session.biometricCredentials
                val registeredOwner = biometricCredentials.ownerId()
                val currentUserId = verifiedSession.usuario.id

                if (registeredOwner != null && registeredOwner != currentUserId) {
                    session.setBiometricEnabled(false)
                    biometricCredentials.clearCredentials()
                }

                if (
                    canUseBiometrics &&
                    !biometricCredentials.belongsTo(currentUserId) &&
                    (
                            !session.hasAskedBiometric() ||
                                    session.isBiometricEnabled()
                            )
                ) {
                    pendingUserId = verifiedSession.usuario.id
                    pendingEmail = email.trim()
                    pendingPassword = password

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            showBiometricPromptDialog = true
                        )
                    }
                } else {
                    clearPendingBiometricCredentials()

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isLoggedIn = true
                        )
                    }
                }

            } catch (error: CancellationException) {
                throw error

            } catch (error: PawlyGraphQlError) {
                val message = if (error.code == "CONFIGURATION") {
                    "La conexión con BDpawlyapp no está configurada."
                } else {
                    "BDpawlyapp rechazó el inicio de sesión. Revisa tu cuenta Pawly."
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = message
                    )
                }

            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = "No se pudo conectar con BDpawlyapp."
                    )
                }
            }
        }
    }

    fun login(
        username: String,
        password: String
    ) {
        if (username.isBlank() || password.isBlank()) {
            _uiState.update {
                it.copy(
                    error = "Ingresa usuario y contraseña"
                )
            }

            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    error = null
                )
            }

            try {
                val response = loginWithRetry(
                    LoginRequest(
                        username = username.trim(),
                        password = password
                    )
                )

                session.saveSession(
                    response.access,
                    response.refresh,
                    response.user,
                    password = password
                )

                val canUseBiometrics =
                    BiometricManager.from(getApplication())
                        .canAuthenticate(
                            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                                    BiometricManager.Authenticators.BIOMETRIC_WEAK
                        ) == BiometricManager.BIOMETRIC_SUCCESS

                if (
                    canUseBiometrics &&
                    !session.isBiometricEnabled() &&
                    !session.hasAskedBiometric()
                ) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            showBiometricPromptDialog = true
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isLoggedIn = true
                        )
                    }
                }

            } catch (e: HttpException) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = messageForHttp(e.code())
                    )
                }

            } catch (e: SocketTimeoutException) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = "El servidor está iniciando. Vuelve a intentar."
                    )
                }

            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = "Sin conexión. Revisa tu internet e intenta de nuevo."
                    )
                }
            }
        }
    }

    // ==========================
    // CONFIGURACIÓN BIOMÉTRICA
    // ==========================

    fun prepareBiometricEnrollment(): Cipher {
        check(!pendingUserId.isNullOrBlank())
        check(!pendingEmail.isNullOrBlank())
        check(!pendingPassword.isNullOrBlank())

        return session.biometricCredentials.encryptionCipher()
    }

    fun completeBiometricEnrollment(cipher: Cipher) {
        try {
            val userId = requireNotNull(pendingUserId)
            val email = requireNotNull(pendingEmail)
            val password = requireNotNull(pendingPassword)

            check(session.pawlySession()?.usuario?.id == userId)

            session.biometricCredentials.saveCredentials(
                cipher,
                userId,
                email,
                password
            )

            session.setBiometricEnabled(true)

            clearPendingBiometricCredentials()

            _uiState.update {
                it.copy(
                    showBiometricPromptDialog = false,
                    isLoggedIn = true,
                    error = null
                )
            }

        } catch (_: Exception) {
            setCustomError(
                "No se pudo configurar el acceso biométrico. Intenta nuevamente."
            )
        }
    }

    private fun clearPendingBiometricCredentials() {
        pendingUserId = null
        pendingEmail = null
        pendingPassword = null
    }

    fun enableBiometricAndProceed() {
        session.setBiometricEnabled(true)

        _uiState.update {
            it.copy(
                showBiometricPromptDialog = false,
                isLoggedIn = true
            )
        }
    }

    fun disableBiometricAndProceed() {
        clearPendingBiometricCredentials()
        session.setBiometricEnabled(false)

        runCatching {
            session.biometricCredentials.clearCredentials()
        }

        _uiState.update {
            it.copy(
                showBiometricPromptDialog = false,
                isLoggedIn = true,
                error = null
            )
        }
    }

    // ==========================
    // INICIO DE SESIÓN BIOMÉTRICO
    // ==========================

    fun hasBiometricCredentials(): Boolean {
        return session.isBiometricEnabled() &&
                session.biometricCredentials.hasCredentials()
    }

    fun prepareBiometricLogin(): Cipher {
        check(hasBiometricCredentials())

        return session.biometricCredentials.decryptionCipher()
    }

    fun loginWithBiometric(cipher: Cipher) {
        if (_uiState.value.isLoading) return

        try {
            check(hasBiometricCredentials())

            val credentials =
                session.biometricCredentials.readCredentials(cipher)

            viewModelScope.launch {
                _uiState.update {
                    it.copy(
                        isLoading = true,
                        error = null
                    )
                }

                try {
                    val verifiedSession = PawlyGraphQl.login(
                        credentials.email,
                        credentials.password
                    )

                    if (
                        verifiedSession.usuario.id != credentials.userId
                    ) {
                        PawlyGraphQl.logout(verifiedSession.token)
                        error("La cuenta no coincide")
                    }

                    session.savePawlySession(verifiedSession)

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isLoggedIn = true
                        )
                    }

                } catch (error: CancellationException) {
                    throw error

                } catch (_: Exception) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = "No se pudo iniciar sesión. Ingresa con tu contraseña."
                        )
                    }
                }
            }

        } catch (_: Exception) {
            setCustomError(
                "No se pudo recuperar la credencial biométrica."
            )
        }
    }

    // ==========================
    // MANEJO DE ERRORES
    // ==========================

    fun clearError() {
        _uiState.update {
            it.copy(error = null)
        }
    }

    fun setCustomError(message: String) {
        _uiState.update {
            it.copy(error = message)
        }
    }

    private suspend fun loginWithRetry(
        request: LoginRequest
    ): LoginResponse {
        return try {
            authService.login(request)
        } catch (e: SocketTimeoutException) {
            authService.login(request)
        }
    }

    private fun messageForHttp(
        code: Int
    ): String {
        return when (code) {
            401 -> "Usuario o contraseña incorrectos"
            400 -> "Revisa los datos ingresados"
            else -> "No se pudo iniciar sesión (error $code)"
        }
    }
}
