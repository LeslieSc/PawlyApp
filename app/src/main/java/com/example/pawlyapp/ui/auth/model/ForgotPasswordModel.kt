
package com.example.pawlyapp.ui.auth.model

// ==========================
// ETAPAS DE RECUPERACIÓN
// ==========================

// Define las etapas para recuperar una contraseña.
enum class ForgotPasswordStep {

    // Solicitar código mediante correo electrónico
    EMAIL,

    // Verificar el código recibido
    VERIFICATION,

    // Establecer una nueva contraseña
    NEW_PASSWORD,

    // Recuperación completada correctamente
    COMPLETED
}


// ==========================
// ESTADO DE LA RECUPERACIÓN
// ==========================

data class ForgotPasswordUiState(

    // ==========================
    // CORREO ELECTRÓNICO
    // ==========================

    // Correo de la cuenta que se desea recuperar
    val correo: String = "",


    // ==========================
    // VERIFICACIÓN DEL CÓDIGO
    // ==========================

    // Código de seis dígitos recibido por correo
    val codigo: String = "",

    // Tiempo restante antes de que expire el código
    val expiraEnSegundos: Int = 0,

    // Tiempo restante antes de solicitar otro código
    val reenvioEnSegundos: Int = 0,


    // ==========================
    // NUEVA CONTRASEÑA
    // ==========================

    // Nueva contraseña del usuario
    val nuevaPassword: String = "",

    // Confirmación de la nueva contraseña
    val confirmPassword: String = "",

    // Tiempo restante de la autorización temporal
    val autorizacionExpiraEnSegundos: Int = 0,


    // ==========================
    // ESTADOS DE LA INTERFAZ
    // ==========================

    // Etapa actual de la recuperación
    val step: ForgotPasswordStep =
        ForgotPasswordStep.EMAIL,

    // Indica si existe una solicitud activa
    val isLoading: Boolean = false,

    // Mensaje de error
    val error: String? = null,

    // Mensaje informativo o de confirmación
    val successMessage: String? = null,

    // Indica si la contraseña fue restablecida
    val isPasswordReset: Boolean = false
)
