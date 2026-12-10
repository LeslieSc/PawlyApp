package com.example.pawlyapp.ui.auth.view

import android.content.ContextWrapper
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pawlyapp.ui.auth.viewmodel.LoginViewModel
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.pawlyapp.R
import com.example.pawlyapp.ui.components.PawLoaderOverlay
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Face
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.ColorFilter
import javax.crypto.Cipher
@Composable
fun LoginScreenView(
    onLoginSuccess: () -> Unit,
    onRegisterClick: ()-> Unit,
    // Acción para abrir la recuperación de contraseña
    onForgotPasswordClick: () -> Unit,
    sessionMessage: String? = null,
    viewModel: LoginViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    val isBiometricAvailable = remember(context) {
        val manager = BiometricManager.from(context)
        val result = manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        )
        result == BiometricManager.BIOMETRIC_SUCCESS
    }

    val isBiometricEnabledInApp = remember(uiState) {
        SessionPreferences(context).isBiometricEnabled()
    }

    val showBiometricButton =
        isBiometricAvailable &&
                isBiometricEnabledInApp &&
                viewModel.hasBiometricCredentials()

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isLoggedIn) {
        if (uiState.isLoggedIn) {
            onLoginSuccess()
        }
    }

    val backgroundColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surface
    val primaryBrown = MaterialTheme.colorScheme.primary
    val darkBrown = MaterialTheme.colorScheme.onSurface
    val fieldOutline = MaterialTheme.colorScheme.outlineVariant
    val textSoft = MaterialTheme.colorScheme.onSurfaceVariant

    Box(modifier = Modifier.fillMaxSize()) {

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        focusManager.clearFocus()
                    })
                }
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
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
                            vertical = 32.dp
                        ),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    sessionMessage?.let { message ->
                        Text(message, color = primaryBrown, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(12.dp))
                    }

                    // ==========================
                    // LOGO
                    // ==========================

                    Image(
                        painter = painterResource(id = R.drawable.logo),
                        contentDescription = "PawlyApp Logo",
                        modifier = Modifier.size(150.dp),
                        colorFilter = ColorFilter.tint(
                            MaterialTheme.colorScheme.primary
                        )
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "Bienvenido",
                        style = MaterialTheme.typography.headlineMedium,
                        color = darkBrown,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Ingresa para poder cuidar a tu mascota",
                        style = MaterialTheme.typography.bodyMedium,
                        color = textSoft,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // ==========================
                    // CORREO ELECTRÓNICO
                    // ==========================

                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            username = it.replace(" ", "").lowercase()
                        },
                        label = {
                            Text("Correo electrónico")
                        },
                        placeholder = {
                            Text("Ingresa tu correo electrónico")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryBrown,
                            unfocusedBorderColor = fieldOutline,
                            focusedLabelColor = primaryBrown,
                            unfocusedLabelColor = textSoft,
                            cursorColor = primaryBrown,
                            focusedContainerColor = cardColor,
                            unfocusedContainerColor = cardColor
                        ),
                        enabled = !uiState.isLoading
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // ==========================
                    // CONTRASEÑA
                    // ==========================

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            viewModel.clearError()
                        },
                        label = {
                            Text("Contraseña")
                        },
                        placeholder = {
                            Text("Ingresa tu contraseña")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    passwordVisible = !passwordVisible
                                }
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) {
                                        Icons.Filled.VisibilityOff
                                    } else {
                                        Icons.Filled.Visibility
                                    },
                                    contentDescription = if (passwordVisible) {
                                        "Ocultar contraseña"
                                    } else {
                                        "Mostrar contraseña"
                                    }
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryBrown,
                            unfocusedBorderColor = fieldOutline,
                            focusedLabelColor = primaryBrown,
                            unfocusedLabelColor = textSoft,
                            cursorColor = primaryBrown,
                            focusedContainerColor = cardColor,
                            unfocusedContainerColor = cardColor
                        ),
                        enabled = !uiState.isLoading
                    )

                    // ==========================
                    // RECUPERAR CONTRASEÑA
                    // ==========================

                    TextButton(
                        onClick = {
                            onForgotPasswordClick()
                        },
                        modifier = Modifier.align(Alignment.End),
                        enabled = !uiState.isLoading
                    ) {
                        Text(
                            text = "¿Olvidaste tu contraseña?",
                            color = primaryBrown,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    // ==========================
                    // MENSAJES DE ERROR
                    // ==========================

                    if (uiState.error != null) {

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = uiState.error!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(26.dp))

                    // ==========================
                    // INICIAR SESIÓN CON GRAPHQL
                    // ==========================

                    Button(
                        onClick = {
                            viewModel.loginToPawly(username, password)
                        },
                        enabled = !uiState.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryBrown,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = "Iniciar sesión",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // ==========================
                    // ACCESO BIOMÉTRICO
                    // Pendiente de adaptar a GraphQL
                    // ==========================

                    if (showBiometricButton) {

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedButton(
                            onClick = {
                                val activity = context.findFragmentActivity()

                                if (activity != null) {
                                    try {
                                        authenticateWithBiometrics(
                                            activity = activity,
                                            cipher = viewModel.prepareBiometricLogin(),
                                            onSuccess = { cipher ->
                                                viewModel.loginWithBiometric(cipher)
                                            },
                                            onError = { errorMessage ->
                                                viewModel.setCustomError(errorMessage)
                                            }
                                        )
                                    } catch (_: Exception) {
                                        viewModel.setCustomError(
                                            "No se pudo iniciar el acceso biométrico."
                                        )
                                    }
                                } else {
                                    viewModel.setCustomError(
                                        "No se pudo obtener la actividad para la biometría."
                                    )
                                }
                            },
                            enabled = !uiState.isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.5.dp, primaryBrown),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = primaryBrown,
                                containerColor = Color.Transparent
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = "Huella dactilar",
                                modifier = Modifier.size(22.dp)
                            )

                            Spacer(modifier = Modifier.width(4.dp))

                            Icon(
                                imageVector = Icons.Default.Face,
                                contentDescription = "Reconocimiento facial",
                                modifier = Modifier.size(22.dp)
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(
                                text = "Acceso biométrico",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // ==========================
                    // REGISTRO
                    // ==========================

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "¿No tienes una cuenta?",
                            color = textSoft,
                            style = MaterialTheme.typography.bodySmall
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        Text(
                            text = "Regístrate",
                            color = primaryBrown,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable (
                                enabled = !uiState.isLoading)
                            {
                                onRegisterClick()
                            }
                        )
                    }
                }
            }
        }

        // ==========================
        // PANTALLA DE CARGA
        // ==========================

        if (uiState.isLoading) {
            PawLoaderOverlay()
        }

        // ==========================
        // DIÁLOGO DE BIOMETRÍA
        // ==========================

        if (uiState.showBiometricPromptDialog) {

            AlertDialog(
                onDismissRequest = {
                    viewModel.disableBiometricAndProceed()
                },
                title = {
                    Text(
                        text = "¿Activar acceso biométrico?",
                        color = darkBrown,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column {
                        Text(
                            text = "¿Deseas usar tu huella dactilar o reconocimiento facial para iniciar sesión en tus próximos accesos?",
                            color = textSoft
                        )

                        uiState.error?.let { error ->
                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = error,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val activity = context.findFragmentActivity()

                            if (activity != null) {
                                try {
                                    authenticateWithBiometrics(
                                        activity = activity,
                                        cipher = viewModel.prepareBiometricEnrollment(),
                                        onSuccess = { cipher ->
                                            viewModel.completeBiometricEnrollment(cipher)
                                        },
                                        onError = { errorMessage ->
                                            viewModel.setCustomError(errorMessage)
                                        }
                                    )
                                } catch (_: Exception) {
                                    viewModel.setCustomError(
                                        "No se pudo configurar la biometría."
                                    )
                                }
                            } else {
                                viewModel.setCustomError(
                                    "No se pudo obtener la actividad."
                                )
                            }
                        }
                    ) {
                        Text(
                            text = "Sí, activar",
                            color = primaryBrown,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            viewModel.disableBiometricAndProceed()
                        }
                    ) {
                        Text(
                            text = "No, gracias",
                            color = textSoft
                        )
                    }
                }
            )
        }
    }
}

// ==========================
// AUTENTICACIÓN BIOMÉTRICA
// Pendiente de integrar con GraphQL
// ==========================

private fun authenticateWithBiometrics(
    activity: FragmentActivity,
    cipher: Cipher,
    onSuccess: (Cipher) -> Unit,
    onError: (String) -> Unit
) {
    val biometricManager = BiometricManager.from(activity)

    if (biometricManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        ) != BiometricManager.BIOMETRIC_SUCCESS
    ) {
        onError("No hay biométricos compatibles configurados.")
        return
    }

    val executor = ContextCompat.getMainExecutor(activity)

    val biometricPrompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {

            override fun onAuthenticationSucceeded(
                result: BiometricPrompt.AuthenticationResult
            ) {
                super.onAuthenticationSucceeded(result)

                val authenticatedCipher = result.cryptoObject?.cipher

                if (authenticatedCipher != null) {
                    onSuccess(authenticatedCipher)
                } else {
                    onError("No se pudo validar la credencial biométrica.")
                }
            }

            override fun onAuthenticationError(
                errorCode: Int,
                errString: CharSequence
            ) {
                super.onAuthenticationError(errorCode, errString)
                onError(errString.toString())
            }
        }
    )

    val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Iniciar sesión con Biometría")
        .setSubtitle("Usa tu huella o reconocimiento facial")
        .setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        )
        .setNegativeButtonText("Cancelar")
        .build()

    biometricPrompt.authenticate(
        promptInfo,
        BiometricPrompt.CryptoObject(cipher)
    )
}
private fun android.content.Context.findFragmentActivity(): FragmentActivity? {

    var current: android.content.Context? = this

    while (current != null) {

        if (current is FragmentActivity) return current

        current = if (current is ContextWrapper) {
            current.baseContext
        } else {
            null
        }
    }

    return null
}