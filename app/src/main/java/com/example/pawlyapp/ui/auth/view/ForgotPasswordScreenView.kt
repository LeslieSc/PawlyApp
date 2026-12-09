
package com.example.pawlyapp.ui.auth.view

// ==========================
// IMPORTACIONES
// ==========================

// Control del botón de retroceso
import androidx.activity.compose.BackHandler

// Componentes básicos de Compose
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions

// Iconos de visibilidad
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff

// Material Design 3
import androidx.compose.material3.*

// Manejo de estados
import androidx.compose.runtime.*

// Propiedades visuales
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

// Conexión con el ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

// Recursos propios de PawlyApp
import com.example.pawlyapp.R
import com.example.pawlyapp.ui.auth.model.ForgotPasswordStep
import com.example.pawlyapp.ui.auth.viewmodel.ForgotPasswordViewModel
import com.example.pawlyapp.ui.components.PawLoaderOverlay


// ==========================
// PANTALLA DE RECUPERACIÓN
// ==========================

@Composable
fun ForgotPasswordScreenView(

    // Acción para regresar al inicio de sesión
    onBackToLogin: () -> Unit,

    // ViewModel de recuperación de contraseña
    viewModel: ForgotPasswordViewModel = viewModel()

) {

    // ==========================
    // ESTADOS DE LA INTERFAZ
    // ==========================

    // Observa los datos del ViewModel
    val uiState by viewModel.uiState.collectAsState()

    // Control de visibilidad de las contraseñas
    var passwordVisible by remember {
        mutableStateOf(false)
    }

    var confirmPasswordVisible by remember {
        mutableStateOf(false)
    }


    // ==========================
    // COLORES DEL TEMA
    // ==========================

    val backgroundColor =
        MaterialTheme.colorScheme.background

    val cardColor =
        MaterialTheme.colorScheme.surface

    val primaryColor =
        MaterialTheme.colorScheme.primary

    val textColor =
        MaterialTheme.colorScheme.onSurface

    val textSoft =
        MaterialTheme.colorScheme.onSurfaceVariant

    val fieldOutline =
        MaterialTheme.colorScheme.outlineVariant


    // ==========================
    // CONFIGURACIÓN DE CAMPOS
    // ==========================

    // Colores reutilizables para todos los campos
    val fieldColors = OutlinedTextFieldDefaults.colors(

        focusedBorderColor = primaryColor,

        unfocusedBorderColor = fieldOutline,

        focusedLabelColor = primaryColor,

        unfocusedLabelColor = textSoft,

        cursorColor = primaryColor,

        focusedContainerColor = cardColor,

        unfocusedContainerColor = cardColor
    )


    // ==========================
    // BOTÓN DE RETROCESO
    // ==========================

    BackHandler(enabled = true) {

        // Evita abandonar una solicitud activa
        if (!uiState.isLoading) {

            when (uiState.step) {

                ForgotPasswordStep.EMAIL,
                ForgotPasswordStep.COMPLETED -> {
                    onBackToLogin()
                }

                ForgotPasswordStep.VERIFICATION,
                ForgotPasswordStep.NEW_PASSWORD -> {
                    viewModel.volverAlCorreo()
                }
            }
        }
    }


    // ==========================
    // CAMBIO DE ETAPA
    // ==========================

    // Oculta las contraseñas al cambiar de etapa
    LaunchedEffect(uiState.step) {

        passwordVisible = false

        confirmPasswordVisible = false
    }


    // ==========================
    // CONTENEDOR PRINCIPAL
    // ==========================

    Box(

        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .imePadding()
            .padding(24.dp),

        contentAlignment = Alignment.Center

    ) {

        // ==========================
        // TARJETA PRINCIPAL
        // ==========================

        Card(

            modifier = Modifier.fillMaxWidth(),

            shape = RoundedCornerShape(28.dp),

            colors = CardDefaults.cardColors(
                containerColor = cardColor
            ),

            elevation = CardDefaults.cardElevation(
                defaultElevation = 8.dp
            )

        ) {

            Column(

                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = 24.dp,
                        vertical = 28.dp
                    ),

                horizontalAlignment =
                    Alignment.CenterHorizontally

            ) {

                // ==========================
                // LOGOTIPO
                // ==========================

                Image(

                    painter = painterResource(
                        id = R.drawable.logo
                    ),

                    contentDescription = "PawlyApp Logo",

                    modifier = Modifier.size(110.dp),

                    colorFilter = ColorFilter.tint(
                        primaryColor
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))


                // ==========================
                // ETAPAS DE RECUPERACIÓN
                // ==========================

                when (uiState.step) {


                    // ==========================
                    // ETAPA 1: CORREO
                    // ==========================

                    ForgotPasswordStep.EMAIL -> {

                        Text(

                            text = "Recuperar contraseña",

                            style =
                                MaterialTheme.typography.headlineMedium,

                            fontWeight = FontWeight.Bold,

                            color = textColor,

                            textAlign = TextAlign.Center
                        )

                        Spacer(
                            modifier = Modifier.height(8.dp)
                        )

                        Text(

                            text = "Ingresa el correo electrónico " +
                                    "asociado a tu cuenta.",

                            color = textSoft,

                            style =
                                MaterialTheme.typography.bodyMedium,

                            textAlign = TextAlign.Center
                        )

                        Spacer(
                            modifier = Modifier.height(24.dp)
                        )


                        // Campo de correo electrónico
                        OutlinedTextField(

                            value = uiState.correo,

                            onValueChange =
                                viewModel::onCorreoChange,

                            label = {
                                Text("Correo electrónico")
                            },

                            placeholder = {
                                Text("Ingresa tu correo")
                            },

                            modifier = Modifier.fillMaxWidth(),

                            singleLine = true,

                            enabled = !uiState.isLoading,

                            shape = RoundedCornerShape(18.dp),

                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email
                            ),

                            colors = fieldColors
                        )

                        Spacer(
                            modifier = Modifier.height(20.dp)
                        )


                        // Botón para solicitar el código
                        Button(

                            onClick = {
                                viewModel.solicitarCodigo()
                            },

                            enabled = !uiState.isLoading &&
                                    uiState.correo.isNotBlank() &&
                                    uiState.reenvioEnSegundos == 0,

                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),

                            shape = RoundedCornerShape(18.dp)

                        ) {

                            Text(

                                text = if (
                                    uiState.reenvioEnSegundos > 0
                                ) {

                                    "Espera " +
                                            "${uiState.reenvioEnSegundos} s"

                                } else {

                                    "Enviar código"
                                },

                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(
                            modifier = Modifier.height(12.dp)
                        )


                        // Regresar al inicio de sesión
                        TextButton(

                            onClick = onBackToLogin,

                            enabled = !uiState.isLoading

                        ) {

                            Text("Regresar al login")
                        }
                    }


                    // ==========================
                    // ETAPA 2: VERIFICAR CÓDIGO
                    // ==========================

                    ForgotPasswordStep.VERIFICATION -> {

                        Text(

                            text = "Verifica tu correo",

                            style =
                                MaterialTheme.typography.headlineMedium,

                            color = textColor,

                            fontWeight = FontWeight.Bold,

                            textAlign = TextAlign.Center
                        )

                        Spacer(
                            modifier = Modifier.height(8.dp)
                        )

                        // No revela si el correo está registrado
                        Text(

                            text = "Si el correo es elegible, " +
                                    "recibirás un código de seis dígitos.",

                            style =
                                MaterialTheme.typography.bodyMedium,

                            color = textSoft,

                            textAlign = TextAlign.Center
                        )

                        Spacer(
                            modifier = Modifier.height(12.dp)
                        )

                        // Muestra el correo utilizado
                        Text(

                            text = uiState.correo,

                            color = primaryColor,

                            fontWeight = FontWeight.SemiBold,

                            textAlign = TextAlign.Center
                        )

                        Spacer(
                            modifier = Modifier.height(24.dp)
                        )


                        // Campo del código
                        OutlinedTextField(

                            value = uiState.codigo,

                            onValueChange =
                                viewModel::onCodigoChange,

                            label = {
                                Text("Código de verificación")
                            },

                            placeholder = {
                                Text("000000")
                            },

                            modifier = Modifier.fillMaxWidth(),

                            singleLine = true,

                            enabled = !uiState.isLoading,

                            shape = RoundedCornerShape(18.dp),

                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number
                            ),

                            textStyle =
                                MaterialTheme.typography
                                    .headlineSmall.copy(

                                        textAlign =
                                            TextAlign.Center,

                                        fontWeight =
                                            FontWeight.Bold
                                    ),

                            colors = fieldColors
                        )

                        Spacer(
                            modifier = Modifier.height(12.dp)
                        )


                        // Temporizador de vencimiento
                        Text(

                            text = if (
                                uiState.expiraEnSegundos > 0
                            ) {

                                "El código vence en " +
                                        formatRecoveryTime(
                                            uiState.expiraEnSegundos
                                        )

                            } else {

                                "El código ha expirado."
                            },

                            style =
                                MaterialTheme.typography.bodySmall,

                            color = if (
                                uiState.expiraEnSegundos > 0
                            ) {

                                textSoft

                            } else {

                                MaterialTheme.colorScheme.error
                            }
                        )

                        Spacer(
                            modifier = Modifier.height(24.dp)
                        )


                        // Botón de verificación
                        Button(

                            onClick = {
                                viewModel.verificarCodigo()
                            },

                            enabled = !uiState.isLoading &&
                                    uiState.codigo.length == 6 &&
                                    uiState.expiraEnSegundos > 0,

                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),

                            shape = RoundedCornerShape(18.dp)

                        ) {

                            Text(

                                text = "Verificar código",

                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(
                            modifier = Modifier.height(16.dp)
                        )

                        Text(

                            text = "¿No recibiste el código?",

                            color = textSoft,

                            style =
                                MaterialTheme.typography.bodySmall
                        )


                        // Botón para reenviar el código
                        TextButton(

                            onClick = {
                                viewModel.reenviarCodigo()
                            },

                            enabled = !uiState.isLoading &&
                                    uiState.reenvioEnSegundos == 0

                        ) {

                            Text(

                                text = if (
                                    uiState.reenvioEnSegundos > 0
                                ) {

                                    "Reenviar código en " +
                                            "${uiState.reenvioEnSegundos} s"

                                } else {

                                    "Reenviar código"
                                }
                            )
                        }


                        // Permite regresar al correo
                        TextButton(

                            onClick = {
                                viewModel.volverAlCorreo()
                            },

                            enabled = !uiState.isLoading

                        ) {

                            Text("Cambiar correo")
                        }
                    }


                    // ==========================
                    // ETAPA 3: NUEVA CONTRASEÑA
                    // ==========================

                    ForgotPasswordStep.NEW_PASSWORD -> {

                        Text(

                            text = "Nueva contraseña",

                            style =
                                MaterialTheme.typography.headlineMedium,

                            fontWeight = FontWeight.Bold,

                            color = textColor,

                            textAlign = TextAlign.Center
                        )

                        Spacer(
                            modifier = Modifier.height(8.dp)
                        )

                        Text(

                            text = "Crea una nueva contraseña " +
                                    "para recuperar tu cuenta.",

                            color = textSoft,

                            style =
                                MaterialTheme.typography.bodyMedium,

                            textAlign = TextAlign.Center
                        )

                        Spacer(
                            modifier = Modifier.height(24.dp)
                        )


                        // Campo de nueva contraseña
                        OutlinedTextField(

                            value = uiState.nuevaPassword,

                            onValueChange =
                                viewModel::onNuevaPasswordChange,

                            label = {
                                Text("Nueva contraseña")
                            },

                            modifier = Modifier.fillMaxWidth(),

                            singleLine = true,

                            enabled = !uiState.isLoading,

                            shape = RoundedCornerShape(18.dp),

                            visualTransformation =
                                if (passwordVisible) {

                                    VisualTransformation.None

                                } else {

                                    PasswordVisualTransformation()
                                },

                            trailingIcon = {

                                IconButton(

                                    onClick = {

                                        passwordVisible =
                                            !passwordVisible
                                    }

                                ) {

                                    Icon(

                                        imageVector =
                                            if (passwordVisible) {

                                                Icons.Default.VisibilityOff

                                            } else {

                                                Icons.Default.Visibility
                                            },

                                        contentDescription =
                                            if (passwordVisible) {

                                                "Ocultar contraseña"

                                            } else {

                                                "Mostrar contraseña"
                                            },

                                        tint = primaryColor
                                    )
                                }
                            },

                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password
                            ),

                            colors = fieldColors
                        )

                        Spacer(
                            modifier = Modifier.height(12.dp)
                        )


                        // Confirmación de contraseña
                        OutlinedTextField(

                            value = uiState.confirmPassword,

                            onValueChange =
                                viewModel::onConfirmPasswordChange,

                            label = {
                                Text("Confirmar contraseña")
                            },

                            modifier = Modifier.fillMaxWidth(),

                            singleLine = true,

                            enabled = !uiState.isLoading,

                            shape = RoundedCornerShape(18.dp),

                            visualTransformation =
                                if (confirmPasswordVisible) {

                                    VisualTransformation.None

                                } else {

                                    PasswordVisualTransformation()
                                },

                            trailingIcon = {

                                IconButton(

                                    onClick = {

                                        confirmPasswordVisible =
                                            !confirmPasswordVisible
                                    }

                                ) {

                                    Icon(

                                        imageVector =
                                            if (confirmPasswordVisible) {

                                                Icons.Default.VisibilityOff

                                            } else {

                                                Icons.Default.Visibility
                                            },

                                        contentDescription =
                                            if (confirmPasswordVisible) {

                                                "Ocultar confirmación"

                                            } else {

                                                "Mostrar confirmación"
                                            },

                                        tint = primaryColor
                                    )
                                }
                            },

                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password
                            ),

                            colors = fieldColors
                        )

                        Spacer(
                            modifier = Modifier.height(8.dp)
                        )


                        // Requisitos de contraseña
                        Text(

                            text = "Mínimo 8 caracteres y " +
                                    "un carácter especial.",

                            style =
                                MaterialTheme.typography.bodySmall,

                            color = textSoft,

                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(
                            modifier = Modifier.height(12.dp)
                        )


                        // Vigencia de la autorización
                        Text(

                            text = if (
                                uiState.autorizacionExpiraEnSegundos > 0
                            ) {

                                "Tiempo restante: " +
                                        formatRecoveryTime(
                                            uiState.autorizacionExpiraEnSegundos
                                        )

                            } else {

                                "La autorización ha expirado."
                            },

                            color = if (
                                uiState.autorizacionExpiraEnSegundos > 0
                            ) {

                                textSoft

                            } else {

                                MaterialTheme.colorScheme.error
                            },

                            style =
                                MaterialTheme.typography.bodySmall
                        )

                        Spacer(
                            modifier = Modifier.height(24.dp)
                        )


                        // Botón para actualizar contraseña
                        Button(

                            onClick = {
                                viewModel.restablecerPassword()
                            },

                            enabled = !uiState.isLoading &&
                                    uiState.autorizacionExpiraEnSegundos > 0,

                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),

                            shape = RoundedCornerShape(18.dp)

                        ) {

                            Text(

                                text = "Cambiar contraseña",

                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(
                            modifier = Modifier.height(12.dp)
                        )

                        TextButton(

                            onClick = {
                                viewModel.volverAlCorreo()
                            },

                            enabled = !uiState.isLoading

                        ) {

                            Text("Solicitar un nuevo código")
                        }
                    }


                    // ==========================
                    // ETAPA 4: COMPLETADO
                    // ==========================

                    ForgotPasswordStep.COMPLETED -> {

                        Text(

                            text = "¡Contraseña actualizada!",

                            style =
                                MaterialTheme.typography.headlineMedium,

                            fontWeight = FontWeight.Bold,

                            color = primaryColor,

                            textAlign = TextAlign.Center
                        )

                        Spacer(
                            modifier = Modifier.height(12.dp)
                        )

                        Text(

                            text = "Tu contraseña se cambió " +
                                    "correctamente. Ahora puedes " +
                                    "iniciar sesión nuevamente.",

                            color = textSoft,

                            textAlign = TextAlign.Center,

                            style =
                                MaterialTheme.typography.bodyMedium
                        )

                        Spacer(
                            modifier = Modifier.height(24.dp)
                        )

                        Button(

                            onClick = onBackToLogin,

                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),

                            shape = RoundedCornerShape(18.dp)

                        ) {

                            Text(

                                text = "Iniciar sesión",

                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                } // Cierre de when


                // ==========================
                // MENSAJES INFORMATIVOS
                // ==========================

                if (
                    uiState.step != ForgotPasswordStep.COMPLETED &&
                    uiState.step != ForgotPasswordStep.VERIFICATION
                ) {

                    uiState.successMessage?.let { message ->

                        Spacer(
                            modifier = Modifier.height(12.dp)
                        )

                        Text(

                            text = message,

                            color = primaryColor,

                            style =
                                MaterialTheme.typography.bodySmall,

                            textAlign = TextAlign.Center
                        )
                    }
                }


                // ==========================
                // MENSAJES DE ERROR
                // ==========================

                uiState.error?.let { error ->

                    Spacer(
                        modifier = Modifier.height(12.dp)
                    )

                    Text(

                        text = error,

                        color = MaterialTheme.colorScheme.error,

                        style =
                            MaterialTheme.typography.bodySmall,

                        textAlign = TextAlign.Center
                    )
                }

            } // Cierre de Column

        } // Cierre de Card


        // ==========================
        // ANIMACIÓN DE CARGA
        // ==========================

        // Reutiliza nuestro componente de carga
        if (uiState.isLoading) {

            PawLoaderOverlay()
        }

    } // Cierre de Box

} // Cierre de ForgotPasswordScreenView


// ==========================
// FORMATEAR TEMPORIZADORES
// ==========================

// Convierte segundos al formato MM:SS.
// Ejemplo: 272 segundos = 04:32.
private fun formatRecoveryTime(
    totalSeconds: Int
): String {

    val safeSeconds = totalSeconds.coerceAtLeast(0)

    val minutes = safeSeconds / 60

    val seconds = safeSeconds % 60

    return "${minutes.toString().padStart(2, '0')}:" +
            seconds.toString().padStart(2, '0')
}
