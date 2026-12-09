
package com.example.pawlyapp.ui.auth.view

// ==========================
// IMPORTACIONES
// ==========================

// Componentes básicos de la interfaz
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable

// Contenedores, tamaños y espacios
import androidx.compose.foundation.layout.*

// Desplazamiento vertical
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

// Esquinas redondeadas
import androidx.compose.foundation.shape.RoundedCornerShape

// Configuración del teclado
import androidx.compose.foundation.text.KeyboardOptions

// Iconos de visibilidad de contraseña
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff

// Componentes de Material Design
import androidx.compose.material3.*

// Estados y recomposición de la interfaz
import androidx.compose.runtime.*

// Alineación y propiedades visuales
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter

// Recursos gráficos
import androidx.compose.ui.res.painterResource

// Estilos de texto
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextAlign

// Tipos de teclado y visibilidad de contraseña
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation

// Unidades de medida
import androidx.compose.ui.unit.dp

// Conexión con el ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

// Recursos y componentes propios de PawlyApp
import com.example.pawlyapp.R
import com.example.pawlyapp.ui.auth.viewmodel.RegisterViewModel
import com.example.pawlyapp.ui.components.PawLoaderOverlay
import com.example.pawlyapp.ui.legal.model.LegalDocumentType

import com.example.pawlyapp.ui.auth.model.RegisterStep
import androidx.activity.compose.BackHandler

// ==========================
// PANTALLA DE REGISTRO
// ==========================

@Composable
fun RegisterScreenView(

    // Acción para regresar al login
    onBackToLogin: () -> Unit,

    // Acción que se ejecuta cuando el registro es exitoso
    onRegisterSuccess: () -> Unit,

    // Abre un documento legal; el ViewModel conserva los campos al volver
    onOpenLegal: (LegalDocumentType) -> Unit = {},

    // ViewModel encargado de la lógica del registro
    viewModel: RegisterViewModel = viewModel()

) {

    // ==========================
    // ESTADOS DE LA PANTALLA
    // ==========================

    // Observa los datos del ViewModel.
    // Compose actualiza la interfaz cuando cambian.
    val uiState by viewModel.uiState.collectAsState()

    // ==========================
// NAVEGACIÓN DEL REGISTRO
// ==========================

// Controla el botón de retroceso de Android
// mientras se verifica el correo.
    BackHandler(
        enabled = uiState.step == RegisterStep.VERIFICATION ||
                uiState.isLoading
    ) {

        // Evita regresar mientras hay una solicitud activa
        if (!uiState.isLoading) {

            viewModel.volverAlRegistro()
        }
    }


// ==========================
// REGISTRO EXITOSO
// ==========================

// Detecta cuando el backend confirma
// que la cuenta fue creada correctamente.
    LaunchedEffect(uiState.isRegistered) {

        if (uiState.isRegistered) {

            onRegisterSuccess()
        }
    }


// ==========================
// VERIFICACIÓN DE CORREO
// ==========================

// Si el servidor aceptó la solicitud de registro,
// muestra la pantalla de verificación.
    if (uiState.step == RegisterStep.VERIFICATION) {

        VerifyEmailScreenView(

            // Comparte la misma instancia del ViewModel.
            // Conserva el ticket, correo y temporizadores.
            viewModel = viewModel
        )

        // Evita mostrar el formulario al mismo tiempo.
        return
    }


// ==========================
// REGISTRO COMPLETADO
// ==========================

// Evita volver a mostrar el formulario
// mientras se realiza la navegación al login.
    if (uiState.step == RegisterStep.COMPLETED) {

        return
    }

    // Controla la visibilidad de la contraseña
    var passwordVisible by remember {
        mutableStateOf(false)
    }

    // Controla la visibilidad de la confirmación
    var confirmPasswordVisible by remember {
        mutableStateOf(false)
    }


    // ==========================
    // COLORES DEL TEMA
    // ==========================

    // Fondo general de la pantalla
    val backgroundColor = MaterialTheme.colorScheme.background

    // Fondo de la tarjeta
    val cardColor = MaterialTheme.colorScheme.surface

    // Color principal de PawlyApp
    val primaryBrown = MaterialTheme.colorScheme.primary

    // Color del texto principal
    val darkBrown = MaterialTheme.colorScheme.onSurface

    // Color de los bordes
    val fieldOutline = MaterialTheme.colorScheme.outlineVariant

    // Color de los textos secundarios
    val textSoft = MaterialTheme.colorScheme.onSurfaceVariant


    // ==========================
    // COLORES DE LOS TEXTFIELDS
    // ==========================

    // Configuración reutilizable para todos los campos.
    // Evita repetir los mismos colores.
    val fieldColors = OutlinedTextFieldDefaults.colors(

        // Borde cuando el campo está seleccionado
        focusedBorderColor = primaryBrown,

        // Borde cuando el campo no está seleccionado
        unfocusedBorderColor = fieldOutline,

        // Color de la etiqueta seleccionada
        focusedLabelColor = primaryBrown,

        // Color de la etiqueta sin seleccionar
        unfocusedLabelColor = textSoft,

        // Color del cursor
        cursorColor = primaryBrown,

        // Fondo de los campos
        focusedContainerColor = cardColor,
        unfocusedContainerColor = cardColor
    )


    // ==========================
    // CONTENEDOR PRINCIPAL
    // ==========================

    Box(

        modifier = Modifier

            // Ocupa toda la pantalla
            .fillMaxSize()

            // Aplica el color de fondo
            .background(backgroundColor)

            // Adapta el espacio cuando aparece el teclado
            .imePadding()

            // Espacio interior de la pantalla
            .padding(24.dp),

        // Centra la tarjeta
        contentAlignment = Alignment.Center

    ) {

        // ==========================
        // TARJETA PRINCIPAL
        // ==========================

        Card(

            // Ocupa todo el ancho disponible
            modifier = Modifier.fillMaxWidth(),

            // Esquinas redondeadas
            shape = RoundedCornerShape(28.dp),

            // Color de fondo de la tarjeta
            colors = CardDefaults.cardColors(
                containerColor = cardColor
            ),

            // Sombra de la tarjeta
            elevation = CardDefaults.cardElevation(
                defaultElevation = 8.dp
            )

        ) {

            // ==========================
            // COLUMNA DEL FORMULARIO
            // ==========================

            // Organiza los componentes verticalmente
            Column(

                modifier = Modifier

                    // Ocupa el ancho de la tarjeta
                    .fillMaxWidth()

                    // Permite desplazarse verticalmente
                    .verticalScroll(rememberScrollState())

                    // Espacio interior del formulario
                    .padding(
                        horizontal = 24.dp,
                        vertical = 28.dp
                    ),

                // Centra los componentes horizontalmente
                horizontalAlignment = Alignment.CenterHorizontally

            ) {

                // ==========================
                // LOGO DE PAWLYAPP
                // ==========================

                Image(

                    // Obtiene el logo de res/drawable
                    painter = painterResource(
                        id = R.drawable.logo
                    ),

                    // Descripción para accesibilidad
                    contentDescription = "PawlyApp Logo",

                    // Tamaño de la imagen
                    modifier = Modifier.size(110.dp),

                    // Aplica el color principal al logo
                    colorFilter = ColorFilter.tint(
                        primaryBrown
                    )
                )

                // Separación entre componentes
                Spacer(modifier = Modifier.height(12.dp))


                // ==========================
                // TÍTULO
                // ==========================

                Text(
                    text = "Crear cuenta",
                    style = MaterialTheme.typography.headlineMedium,
                    color = darkBrown,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(6.dp))


                // ==========================
                // SUBTÍTULO
                // ==========================

                Text(
                    text = "Comienza a cuidar de tu mascota",
                    style = MaterialTheme.typography.bodyMedium,
                    color = textSoft,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))


                // ==========================
                // NOMBRE COMPLETO
                // ==========================

                OutlinedTextField(

                    // Obtiene el nombre desde el ViewModel
                    value = uiState.nombre,

                    // Actualiza el nombre cuando el usuario escribe
                    onValueChange = viewModel::onNombreChange,

                    // Etiqueta del campo
                    label = {
                        Text("Nombre completo")
                    },

                    // Texto de ayuda cuando el campo está vacío
                    placeholder = {
                        Text("Ingresa tu nombre")
                    },

                    // Ocupa todo el ancho disponible
                    modifier = Modifier.fillMaxWidth(),

                    // Permite únicamente una línea
                    singleLine = true,

                    // Esquinas redondeadas
                    shape = RoundedCornerShape(18.dp),

                    // Utiliza los colores definidos anteriormente
                    colors = fieldColors,

                    // Deshabilita el campo durante la carga
                    enabled = !uiState.isLoading
                )

                Spacer(modifier = Modifier.height(12.dp))


                // ==========================
                // CORREO ELECTRÓNICO
                // ==========================

                OutlinedTextField(

                    // Obtiene el correo desde el ViewModel
                    value = uiState.correo,

                    // Actualiza el correo electrónico
                    onValueChange = viewModel::onCorreoChange,

                    label = {
                        Text("Correo electrónico")
                    },

                    placeholder = {
                        Text("Ingresa tu correo")
                    },

                    modifier = Modifier.fillMaxWidth(),

                    singleLine = true,

                    shape = RoundedCornerShape(18.dp),

                    // Muestra un teclado apropiado para correos
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email
                    ),

                    colors = fieldColors,

                    enabled = !uiState.isLoading
                )

                Spacer(modifier = Modifier.height(12.dp))


                // ==========================
                // CONTRASEÑA
                // ==========================

                OutlinedTextField(

                    // Obtiene la contraseña del ViewModel
                    value = uiState.password,

                    // Actualiza la contraseña
                    onValueChange = viewModel::onPasswordChange,

                    label = {
                        Text("Contraseña")
                    },

                    placeholder = {
                        Text("Crea una contraseña")
                    },

                    modifier = Modifier.fillMaxWidth(),

                    singleLine = true,

                    shape = RoundedCornerShape(18.dp),

                    // Muestra u oculta los caracteres
                    visualTransformation =
                        if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },

                    // Icono al final del campo
                    trailingIcon = {

                        IconButton(

                            // Invierte la visibilidad al presionar
                            onClick = {
                                passwordVisible = !passwordVisible
                            }

                        ) {

                            Icon(

                                // Cambia el icono según el estado
                                imageVector =
                                    if (passwordVisible) {
                                        Icons.Default.VisibilityOff
                                    } else {
                                        Icons.Default.Visibility
                                    },

                                // Descripción para accesibilidad
                                contentDescription =
                                    if (passwordVisible) {
                                        "Ocultar contraseña"
                                    } else {
                                        "Mostrar contraseña"
                                    },

                                tint = primaryBrown
                            )
                        }
                    },

                    // Teclado especial para contraseñas
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password
                    ),

                    colors = fieldColors,

                    enabled = !uiState.isLoading
                )

                Spacer(modifier = Modifier.height(12.dp))


                // ==========================
                // CONFIRMAR CONTRASEÑA
                // ==========================

                OutlinedTextField(

                    // Obtiene la confirmación del ViewModel
                    value = uiState.confirmPassword,

                    // Actualiza la confirmación
                    onValueChange =
                        viewModel::onConfirmPasswordChange,

                    label = {
                        Text("Confirmar contraseña")
                    },

                    placeholder = {
                        Text("Repite tu contraseña")
                    },

                    modifier = Modifier.fillMaxWidth(),

                    singleLine = true,

                    shape = RoundedCornerShape(18.dp),

                    // Control independiente de visibilidad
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
                                        "Ocultar contraseña"
                                    } else {
                                        "Mostrar contraseña"
                                    },

                                tint = primaryBrown
                            )
                        }
                    },

                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password
                    ),

                    colors = fieldColors,

                    enabled = !uiState.isLoading
                )

                Spacer(modifier = Modifier.height(8.dp))


                // ==========================
                // REQUISITOS DE CONTRASEÑA
                // ==========================

                // Informa al usuario sobre los requisitos
                Text(
                    text = "Mínimo 8 caracteres y un carácter especial.",
                    style = MaterialTheme.typography.bodySmall,
                    color = textSoft,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))


                // ==========================
                // TÉRMINOS Y CONDICIONES
                // ==========================

                // Row coloca la casilla y el texto horizontalmente
                Row(

                    modifier = Modifier.fillMaxWidth(),

                    verticalAlignment = Alignment.CenterVertically

                ) {

                    // Casilla de aceptación
                    Checkbox(

                        // Obtiene el estado desde el ViewModel
                        checked = uiState.acceptedTerms,

                        // Actualiza el estado al presionar
                        onCheckedChange =
                            viewModel::onTermsChange,

                        enabled = !uiState.isLoading,

                        // Color cuando está seleccionada
                        colors = CheckboxDefaults.colors(
                            checkedColor = primaryBrown
                        )
                    )

                    // Texto de los términos y condiciones.
                    // «términos y condiciones» abre el documento; el resto del texto marca la casilla.
                    Text(

                        text = legalLinkText(
                            prefix = "Acepto los ",
                            link = "términos y condiciones",
                            color = primaryBrown,
                            enabled = !uiState.isLoading
                        ) { onOpenLegal(LegalDocumentType.TERMINOS_CONDICIONES) },

                        style = MaterialTheme.typography.bodySmall,

                        color = darkBrown,

                        // Permite seleccionar la casilla
                        // presionando también sobre el texto.
                        modifier = Modifier.clickable(
                            enabled = !uiState.isLoading
                        ) {

                            viewModel.onTermsChange(
                                !uiState.acceptedTerms
                            )
                        }
                    )
                }


                // Aviso de privacidad (solo lectura, no agrega otra aceptación)
                Text(
                    text = legalLinkText(
                        prefix = "Consulta también el ",
                        link = "Aviso de privacidad",
                        color = primaryBrown,
                        enabled = !uiState.isLoading
                    ) { onOpenLegal(LegalDocumentType.AVISO_PRIVACIDAD) },
                    style = MaterialTheme.typography.bodySmall,
                    color = textSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 48.dp)
                )


                // ==========================
                // MENSAJES DE ERROR
                // ==========================

                // Solo muestra el mensaje cuando existe un error
                uiState.error?.let { error ->

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(

                        // Mensaje generado por el ViewModel
                        text = error,

                        // Color de error definido por el tema
                        color = MaterialTheme.colorScheme.error,

                        style = MaterialTheme.typography.bodySmall,

                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))


                // ==========================
                // BOTÓN CREAR CUENTA
                // ==========================

                Button(

                    // Ejecuta la lógica de registro del ViewModel
                    onClick = {
                        viewModel.register()
                    },

                    // Evita presionar repetidamente durante la carga
                    enabled = !uiState.isLoading,

                    modifier = Modifier

                        // Ocupa todo el ancho
                        .fillMaxWidth()

                        // Altura del botón
                        .height(54.dp),

                    // Esquinas redondeadas
                    shape = RoundedCornerShape(18.dp),

                    // Colores del botón
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryBrown,
                        contentColor =
                            MaterialTheme.colorScheme.onPrimary
                    )

                ) {

                    Text(
                        text = "Crear cuenta",
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))


                // ==========================
                // REGRESAR AL LOGIN
                // ==========================

                Row(

                    modifier = Modifier.fillMaxWidth(),

                    // Centra los textos horizontalmente
                    horizontalArrangement = Arrangement.Center,

                    verticalAlignment = Alignment.CenterVertically

                ) {

                    Text(
                        text = "¿Ya tienes una cuenta?",
                        style = MaterialTheme.typography.bodySmall,
                        color = textSoft
                    )

                    // Separación horizontal entre los textos
                    Spacer(modifier = Modifier.width(6.dp))

                    Text(

                        text = "Inicia sesión",

                        color = primaryBrown,

                        style = MaterialTheme.typography.bodySmall,

                        fontWeight = FontWeight.Bold,

                        // Ejecuta la navegación hacia el login
                        modifier = Modifier.clickable(
                            enabled = !uiState.isLoading
                        ) {

                            onBackToLogin()
                        }
                    )
                }

            } // Cierra Column

        } // Cierra Card


        // ==========================
        // PANTALLA DE CARGA
        // ==========================

        // Muestra nuestra animación de carga
        // cuando el ViewModel está procesando una solicitud.
        if (uiState.isLoading) {

            PawLoaderOverlay()
        }

    } // Cierra Box

} // Cierra RegisterScreenView


// Texto con un enlace accesible a un documento legal.
private fun legalLinkText(
    prefix: String,
    link: String,
    color: androidx.compose.ui.graphics.Color,
    enabled: Boolean,
    onClick: () -> Unit
) = buildAnnotatedString {
    append(prefix)
    withLink(
        LinkAnnotation.Clickable(
            tag = link,
            styles = TextLinkStyles(
                style = SpanStyle(
                    color = color,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = TextDecoration.Underline
                )
            ),
            linkInteractionListener = { if (enabled) onClick() }
        )
    ) { append(link) }
}
