package com.example.pawlyapp.ui.auth.model

data class RegisterUiState(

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

    // Estado de carga
    val isLoading: Boolean = false,

    // Mensajes de error
    val error: String? = null,

    // Estado del registro
    val isRegistered: Boolean = false
)