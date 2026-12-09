
package com.example.pawlyapp.ui.personalinformation.homePersonalinformation.view

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pawlyapp.ui.legal.model.LegalDocumentType
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.viewmodel.HomePersonalinformationViewModel
import com.example.pawlyapp.ui.components.ProfileOption
import com.example.pawlyapp.ui.components.ProfileSwitch
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.LocalActivity
import com.example.pawlyapp.ui.theme.ThemeMode
import com.example.pawlyapp.common.notifications.NotificationHelper
import androidx.compose.material.icons.filled.Face

@Composable
fun HomePersonalinformationView(
    onLogout: () -> Unit,
    onDogId: (() -> Unit)? = null,
    onMascotas: (() -> Unit)? = null,
    onAlertas: (() -> Unit)? = null,
    onLegal: (LegalDocumentType) -> Unit = {},
    homeViewModel: HomePersonalinformationViewModel = viewModel(
        viewModelStoreOwner = LocalActivity.current as FragmentActivity
    )
) {
    val context = LocalContext.current
    val profile = homeViewModel.readProfile()

    val isBiometricEnabled by
    homeViewModel.isBiometricEnabled.collectAsState()

    LaunchedEffect(Unit) {
        homeViewModel.refreshBiometricState()
    }

    val isBiometricAvailable = remember(context) {
        BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    val primaryBrown = MaterialTheme.colorScheme.primary
    val darkBrown = MaterialTheme.colorScheme.onSurface

    val notificationManager = remember(context) {
        NotificationManagerCompat.from(context)
    }

    var systemNotificationsEnabled by remember {
        mutableStateOf(notificationManager.areNotificationsEnabled())
    }

    val notificationsEnabled by
    homeViewModel.isNotificationsEnabled.collectAsState()

    val notificationSettings = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        systemNotificationsEnabled =
            notificationManager.areNotificationsEnabled()
    }

    val setGeneralNotifications: (Boolean) -> Unit = { enabled ->

        systemNotificationsEnabled =
            notificationManager.areNotificationsEnabled()

        val active = enabled && systemNotificationsEnabled

        homeViewModel.toggleNotifications(active)

        if (active) {
            NotificationHelper.showNotification(
                context,
                "¡Notificaciones activadas!",
                "Ahora recibirás avisos generales de PawlyApp."
            )
        }
    }

    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
            setGeneralNotifications
        )

    val themeMode by homeViewModel.themeMode.collectAsState()

    var showThemeDialog by remember {
        mutableStateOf(false)
    }

    // ==========================
    // DIÁLOGO DE APARIENCIA
    // ==========================

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = {
                showThemeDialog = false
            },
            title = {
                Text("Apariencia")
            },
            text = {
                Column {
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = themeMode == mode,
                                onClick = {
                                    homeViewModel.setThemeMode(mode)
                                    showThemeDialog = false
                                }
                            )

                            Text(
                                text = when (mode) {
                                    ThemeMode.LIGHT -> "Modo claro"
                                    ThemeMode.DARK -> "Modo oscuro"
                                    ThemeMode.SYSTEM -> "Predeterminado del sistema"
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showThemeDialog = false
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {

        // ==========================
        // TÍTULO
        // ==========================

        Text(
            text = "Mi Perfil",
            style = MaterialTheme.typography.headlineMedium,
            color = darkBrown,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        // ==========================
        // PERFIL DEL USUARIO
        // ==========================

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(
                        color = primaryBrown.copy(alpha = 0.12f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Foto de perfil",
                    tint = primaryBrown,
                    modifier = Modifier.size(40.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {

                Text(
                    text = profile.name?.takeIf {
                        it.isNotBlank()
                    } ?: if (profile.isPawlyAccount) {
                        "Cuenta Pawly"
                    } else {
                        "Acceso anterior"
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = darkBrown
                )

                profile.email?.takeIf {
                    it.isNotBlank()
                }?.let { email ->

                    Text(
                        text = email,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(
                    onClick = {
                        // TODO: Editar perfil
                    },
                    border = BorderStroke(
                        1.dp,
                        primaryBrown
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = primaryBrown
                    )
                ) {
                    Text("Editar mi perfil")
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ==========================
        // MI CUENTA
        // ==========================

        Text(
            text = "Mi cuenta",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = darkBrown,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 2.dp
            )
        ) {
            Column {

                ProfileOption(
                    icon = Icons.Default.Pets,
                    title = "Mis mascotas",
                    subtitle = if (onMascotas != null) {
                        "Consulta y registra tus mascotas."
                    } else {
                        "Disponible con Cuenta Pawly"
                    },
                    onClick = {
                        onMascotas?.invoke()
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                onDogId?.let { openDogId ->

                    ProfileOption(
                        icon = Icons.Default.QrCode,
                        title = "Placa QR",
                        subtitle = "Administra la identificación de tus mascotas.",
                        onClick = openDogId
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }

                ProfileOption(
                    icon = Icons.Default.Lock,
                    title = "Cambiar contraseña",
                    subtitle = "Actualiza tu contraseña.",
                    onClick = {
                        // TODO: Cambiar contraseña
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ==========================
        // CONFIGURACIÓN
        // ==========================

        Text(
            text = "Configuración",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = darkBrown,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 2.dp
            )
        ) {
            Column {

                // ==========================
                // ACCESO BIOMÉTRICO
                // ==========================

                if (
                    profile.isPawlyAccount &&
                    (isBiometricAvailable || isBiometricEnabled)
                ) {

                    ProfileSwitch(
                        icon = Icons.Default.Fingerprint,
                        secondaryIcon = Icons.Default.Face,
                        title = "Acceso biométrico",
                        subtitle = when {

                            isBiometricEnabled &&
                                    !homeViewModel.isBiometricConfigured() ->
                                "Completa la activación en tu próximo inicio de sesión"

                            else ->
                                "Usa tus biométricos para iniciar sesión"
                        },
                        checked = isBiometricEnabled,
                        onCheckedChange = { newValue ->

                            if (!newValue || isBiometricAvailable) {
                                homeViewModel.toggleBiometric(newValue)
                            }
                        }
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }

                // ==========================
                // NOTIFICACIONES
                // ==========================

                ProfileSwitch(
                    icon = Icons.Default.Notifications,
                    title = "Notificaciones",
                    subtitle = "Recibe avisos generales de PawlyApp",
                    checked = notificationsEnabled &&
                            systemNotificationsEnabled,
                    onCheckedChange = { enabled ->

                        if (
                            enabled &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {

                            notificationPermissionLauncher.launch(
                                Manifest.permission.POST_NOTIFICATIONS
                            )

                        } else {

                            setGeneralNotifications(enabled)
                        }
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                ProfileOption(
                    icon = Icons.Default.Notifications,
                    title = "Ajustes de notificaciones",
                    subtitle = "Gestiona los permisos y canales en Android",
                    onClick = {

                        notificationSettings.launch(
                            Intent(
                                Settings.ACTION_APP_NOTIFICATION_SETTINGS
                            ).putExtra(
                                Settings.EXTRA_APP_PACKAGE,
                                context.packageName
                            )
                        )
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                onAlertas?.let { abrir ->

                    ProfileOption(
                        icon = Icons.Default.Notifications,
                        title = "Alertas de extravío",
                        subtitle = "Consulta avisos y configura tu suscripción",
                        onClick = abrir
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }

                // ==========================
                // APARIENCIA
                // ==========================

                ProfileOption(
                    icon = Icons.Default.DarkMode,
                    title = "Apariencia",
                    subtitle = when (themeMode) {
                        ThemeMode.LIGHT -> "Modo claro"
                        ThemeMode.DARK -> "Modo oscuro"
                        ThemeMode.SYSTEM -> "Predeterminado del sistema"
                    },
                    onClick = {
                        showThemeDialog = true
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ==========================
        // INFORMACIÓN
        // ==========================

        Text(
            text = "Información",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = darkBrown,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 2.dp
            )
        ) {
            Column {

                // TÉRMINOS Y CONDICIONES

                ProfileOption(
                    icon = Icons.Default.Description,
                    title = "Términos y condiciones",
                    subtitle = "Consulta las condiciones de uso",
                    onClick = { onLegal(LegalDocumentType.TERMINOS_CONDICIONES) }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                // AVISO DE PRIVACIDAD

                ProfileOption(
                    icon = Icons.Default.Security,
                    title = "Aviso de privacidad",
                    subtitle = "Conoce cómo protegemos tus datos",
                    onClick = { onLegal(LegalDocumentType.AVISO_PRIVACIDAD) }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                // AYUDA Y SOPORTE

                ProfileOption(
                    icon = Icons.Default.Help,
                    title = "Ayuda y soporte",
                    subtitle = "¿Necesitas ayuda?",
                    onClick = {
                        // TODO: Ayuda y soporte
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                // ACERCA DE PAWLYAPP

                ProfileOption(
                    icon = Icons.Default.Info,
                    title = "Acerca de PawlyApp",
                    subtitle = "Conoce nuestra aplicación",
                    onClick = {
                        // TODO: Acerca de PawlyApp
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // ==========================
        // CERRAR SESIÓN
        // ==========================

        Button(
            onClick = onLogout,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            )
        ) {
            Text(
                text = "Cerrar Sesión",
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
