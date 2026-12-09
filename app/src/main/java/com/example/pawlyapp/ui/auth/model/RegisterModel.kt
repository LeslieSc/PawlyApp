
package com.example.pawlyapp.ui.auth.model

// ==========================
// ETAPAS DEL REGISTRO
// ==========================

// Define las etapas por las que pasa el usuario.
enum class RegisterStep {

    // Formulario de información personal
    FORM,

    // Verificación del correo electrónico
    VERIFICATION,

    // Registro completado correctamente
    COMPLETED
}


// ==========================
// ESTADO DEL REGISTRO
// ==========================

data class RegisterUiState(

    // ==========================
    // INFORMACIÓN PERSONAL
    // ==========================

    // Nombre completo del usuario
    val nombre: String = "",

    // Correo electrónico
    val correo: String = "",

    // Contraseña
    val password: String = "",

    // Confirmación de contraseña
    val confirmPassword: String = "",

    // Aceptación de términos y condiciones
    val acceptedTerms: Boolean = false,


    // ==========================
    // VERIFICACIÓN DE CORREO
    // ==========================

    // Código de seis dígitos recibido por correo
    val codigo: String = "",

    // Segundos restantes antes de expirar el código
    val expiraEnSegundos: Int = 0,

    // Segundos restantes antes de poder reenviar
    val reenvioEnSegundos: Int = 0,

    // Etapa actual del proceso de registro
    val step: RegisterStep = RegisterStep.FORM,


    // ==========================
    // ESTADOS DE LA INTERFAZ
    // ==========================

    // Indica si existe una solicitud en proceso
    val isLoading: Boolean = false,

    // Mensaje de error
    val error: String? = null,

    // Mensaje informativo o de confirmación
    val successMessage: String? = null,

    // Indica si la cuenta se creó correctamente
    val isRegistered: Boolean = false
)
