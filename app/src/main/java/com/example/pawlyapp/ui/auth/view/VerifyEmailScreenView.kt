
package com.example.pawlyapp.ui.auth.view

// ==========================
// IMPORTACIONES
// ==========================

// Componentes visuales
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions

// Material Design 3
import androidx.compose.material3.*

// Estados de Compose
import androidx.compose.runtime.*

// Propiedades de la interfaz
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

// Recursos de PawlyApp
import com.example.pawlyapp.R
import com.example.pawlyapp.ui.auth.viewmodel.RegisterViewModel
import com.example.pawlyapp.ui.components.PawLoaderOverlay


// ==========================
// PANTALLA DE VERIFICACIÓN
// ==========================

@Composable
fun VerifyEmailScreenView(

    // Recibe el mismo ViewModel del registro.
    // No crea una instancia diferente.
    viewModel: RegisterViewModel

) {

    // ==========================
    // ESTADO DE LA INTERFAZ
    // ==========================

    // Observa los datos del registro
    val uiState by viewModel.uiState.collectAsState()


    EmailVerificationContent(
        email = uiState.correo,
        code = uiState.codigo,
        expiresIn = uiState.expiraEnSegundos,
        resendIn = uiState.reenvioEnSegundos,
        busy = uiState.isLoading,
        success = uiState.successMessage,
        error = uiState.error,
        cancelLabel = "Regresar al registro",
        onCodeChange = viewModel::onCodigoChange,
        onConfirm = viewModel::verificarCorreo,
        onResend = viewModel::reenviarCodigo,
        onCancel = viewModel::volverAlRegistro
    )
}

// Comparte el formulario y los avisos del código entre registro y cambio de correo.
@Composable
internal fun EmailVerificationContent(
    email: String,
    code: String,
    expiresIn: Int,
    resendIn: Int,
    busy: Boolean,
    success: String?,
    error: String?,
    cancelLabel: String,
    onCodeChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onResend: () -> Unit,
    onCancel: () -> Unit,
    canConfirm: Boolean = true
) {
    // ==========================
    // COLORES DEL TEMA
    // ==========================

    val backgroundColor =
        MaterialTheme.colorScheme.background

    val cardColor =
        MaterialTheme.colorScheme.surface

    val primaryBrown =
        MaterialTheme.colorScheme.primary

    val darkBrown =
        MaterialTheme.colorScheme.onSurface

    val textSoft =
        MaterialTheme.colorScheme.onSurfaceVariant

    val fieldOutline =
        MaterialTheme.colorScheme.outlineVariant


    // ==========================
    // TEMPORIZADOR DEL CÓDIGO
    // ==========================

    // Convierte los segundos restantes a minutos
    val minutes = expiresIn / 60

    // Obtiene los segundos restantes
    val seconds = expiresIn % 60

    // Formatea el tiempo como MM:SS
    val formattedTime =
        "${minutes.toString().padStart(2, '0')}:" +
                seconds.toString().padStart(2, '0')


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

            // Organiza verticalmente los componentes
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
                        primaryBrown
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))


                // ==========================
                // TÍTULO
                // ==========================

                Text(

                    text = "Verifica tu correo",

                    style =
                        MaterialTheme.typography.headlineMedium,

                    color = darkBrown,

                    fontWeight = FontWeight.Bold,

                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))


                // ==========================
                // INSTRUCCIONES
                // ==========================

                Text(

                    text = "Ingresa el código de seis dígitos " +
                            "que enviamos a tu correo electrónico.",

                    style = MaterialTheme.typography.bodyMedium,

                    color = textSoft,

                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))


                // ==========================
                // CORREO DEL USUARIO
                // ==========================

                Text(

                    // Muestra el destino del código
                    text = email,

                    color = primaryBrown,

                    style = MaterialTheme.typography.bodyMedium,

                    fontWeight = FontWeight.SemiBold,

                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))


                // ==========================
                // CAMPO DEL CÓDIGO
                // ==========================

                OutlinedTextField(

                    // Código introducido por el usuario
                    value = code,

                    // El ViewModel limita la entrada a seis dígitos
                    onValueChange = onCodeChange,

                    label = {
                        Text("Código de verificación")
                    },

                    placeholder = {
                        Text("000000")
                    },

                    modifier = Modifier.fillMaxWidth(),

                    singleLine = true,

                    shape = RoundedCornerShape(18.dp),

                    // Muestra un teclado numérico
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),

                    // Centra y resalta los números
                    textStyle =
                        MaterialTheme.typography.headlineSmall.copy(
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold
                        ),

                    // Deshabilita el campo durante una solicitud
                    enabled = !busy,

                    colors = OutlinedTextFieldDefaults.colors(

                        focusedBorderColor = primaryBrown,

                        unfocusedBorderColor = fieldOutline,

                        focusedLabelColor = primaryBrown,

                        unfocusedLabelColor = textSoft,

                        cursorColor = primaryBrown,

                        focusedContainerColor = cardColor,

                        unfocusedContainerColor = cardColor
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))


                // ==========================
                // VENCIMIENTO DEL CÓDIGO
                // ==========================

                if (expiresIn > 0) {

                    Text(

                        text = "El código vence en $formattedTime",

                        color = textSoft,

                        style =
                            MaterialTheme.typography.bodySmall
                    )

                } else {

                    Text(

                        text = "El código ha expirado.",

                        color = MaterialTheme.colorScheme.error,

                        style =
                            MaterialTheme.typography.bodySmall
                    )
                }


                // ==========================
                // MENSAJES INFORMATIVOS
                // ==========================

                success?.let { message ->

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(

                        text = message,

                        color = primaryBrown,

                        style =
                            MaterialTheme.typography.bodySmall,

                        textAlign = TextAlign.Center
                    )
                }


                // ==========================
                // MENSAJES DE ERROR
                // ==========================

                error?.let { error ->

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(

                        text = error,

                        color = MaterialTheme.colorScheme.error,

                        style =
                            MaterialTheme.typography.bodySmall,

                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))


                // ==========================
                // BOTÓN VERIFICAR CORREO
                // ==========================

                Button(

                    // Ejecuta la mutación de verificación
                    onClick = {
                        onConfirm()
                    },

                    // Solamente permite verificar cuando:
                    // - No hay una solicitud activa.
                    // - El código tiene seis dígitos.
                    // - El código todavía no expira.
                    enabled = !busy &&
                            code.length == 6 &&
                            expiresIn > 0 && canConfirm,

                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),

                    shape = RoundedCornerShape(18.dp),

                    colors = ButtonDefaults.buttonColors(

                        containerColor = primaryBrown,

                        contentColor =
                            MaterialTheme.colorScheme.onPrimary
                    )

                ) {

                    Text(

                        text = "Verificar correo",

                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))


                // ==========================
                // REENVIAR CÓDIGO
                // ==========================

                Text(

                    text = "¿No recibiste el código?",

                    style = MaterialTheme.typography.bodySmall,

                    color = textSoft
                )

                TextButton(

                    // Solicita un nuevo código al servidor
                    onClick = {
                        onResend()
                    },

                    // Solo permite reenviar cuando
                    // termina el tiempo de espera.
                    enabled = !busy &&
                            resendIn == 0

                ) {

                    Text(

                        text = if (
                            resendIn > 0
                        ) {

                            "Reenviar código en " +
                                    "${resendIn} s"

                        } else {

                            "Reenviar código"
                        },

                        fontWeight = FontWeight.SemiBold
                    )
                }


                // ==========================
                // REGRESAR AL REGISTRO
                // ==========================

                TextButton(

                    // Elimina el ticket local y regresa al formulario
                    onClick = {
                        onCancel()
                    },

                    enabled = !busy

                ) {

                    Text(

                        text = cancelLabel,

                        color = if (busy) {
                            textSoft
                        } else {
                            primaryBrown
                        }
                    )
                }

            } // Cierre de Column

        } // Cierre de Card


        // ==========================
        // ANIMACIÓN DE CARGA
        // ==========================

        // Reutiliza el componente existente de PawlyApp
        if (busy) {

            PawLoaderOverlay()
        }

    } // Cierre de Box

} // Cierre de VerifyEmailScreenView
