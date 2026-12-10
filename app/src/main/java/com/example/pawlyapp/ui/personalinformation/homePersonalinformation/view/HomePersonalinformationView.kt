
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
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.pawlyapp.ui.auth.view.EmailVerificationContent
import com.example.pawlyapp.ui.components.PawLoaderOverlay
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.PersonalProfileDraft
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.PersonalProfileState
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
import androidx.compose.runtime.saveable.rememberSaveable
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
    onLoginRequired: (String) -> Unit,
    onDogId: (() -> Unit)? = null,
    onMascotas: (() -> Unit)? = null,
    onAlertas: (() -> Unit)? = null,
    onLegal: (LegalDocumentType) -> Unit = {},
    onChangePassword: (() -> Unit)? = null,
    homeViewModel: HomePersonalinformationViewModel = viewModel(
        viewModelStoreOwner = LocalActivity.current as FragmentActivity
    )
) {
    val context = LocalContext.current
    val profileState by homeViewModel.profileState.collectAsState()
    val profile = profileState.profile
    var changeEmail by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(profileState.loginMessage) {
        profileState.loginMessage?.let { message ->
            homeViewModel.resetProfile()
            onLoginRequired(message)
        }
    }

    val isBiometricEnabled by
    homeViewModel.isBiometricEnabled.collectAsState()

    LaunchedEffect(Unit) {
        homeViewModel.refreshBiometricState()
        homeViewModel.loadProfile()
    }

    profileState.draft?.let { draft ->
        EditProfileScreen(
            state = profileState,
            draft = draft,
            onDraftChange = homeViewModel::updateProfileDraft,
            onSave = homeViewModel::saveProfile,
            onCancel = homeViewModel::cancelProfileEdit
        )
        return
    }
    if (changeEmail) {
        ChangeEmailScreen(
            state = profileState,
            viewModel = homeViewModel,
            onCancel = {
                homeViewModel.cancelEmailChange()
                changeEmail = false
            }
        )
        return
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
            verticalAlignment = Alignment.Top,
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
                    contentDescription = "Avatar predeterminado",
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

                if (profile.isPawlyAccount) {
                    Text("Teléfono: ${profile.phone?.takeIf { it.isNotBlank() } ?: "Sin registrar"}")
                    Text("Ciudad: ${profile.city?.takeIf { it.isNotBlank() } ?: "Sin registrar"}")
                }
            }
        }

        if (profile.isPawlyAccount) {
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = homeViewModel::startProfileEdit,
                enabled = profileState.loaded && !profileState.busy,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF633659),
                    contentColor = Color.White
                )
            ) {
                Text("Editar mi perfil")
            }
        }
        if (profileState.busy) {
            Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) {
                PawLoaderOverlay()
            }
        }
        ProfileFeedback(profileState.error, profileState.success)
        if (profile.isPawlyAccount && !profileState.loaded && profileState.error != null) {
            TextButton(onClick = homeViewModel::loadProfile) { Text("Reintentar") }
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

                if (profileState.loaded && !profileState.busy) {
                    ProfileOption(
                        icon = Icons.Default.Email,
                        title = "Cambiar correo electrónico",
                        subtitle = "Verifica una nueva dirección de correo.",
                        onClick = {
                            homeViewModel.clearProfileFeedback()
                            changeEmail = true
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }

                onChangePassword?.takeIf { profile.isPawlyAccount && !profileState.busy }?.let { openForm ->
                    ProfileOption(
                        icon = Icons.Default.Lock,
                        title = "Cambiar contraseña",
                        subtitle = "Actualiza tu contraseña.",
                        onClick = openForm
                    )
                }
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
            onClick = {
                homeViewModel.resetProfile()
                onLogout()
            },
            enabled = !profileState.busy,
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

@Composable
private fun ProfileFeedback(error: String?, success: String? = null) {
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    success?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
}

@Composable
private fun ProfileField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType)
    )
}

@Composable
internal fun EditProfileScreen(
    state: PersonalProfileState,
    draft: PersonalProfileDraft,
    onDraftChange: (PersonalProfileDraft) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    ProfileFormScreen("Editar información personal", state.busy, onCancel) {
        ProfileField(draft.name, { onDraftChange(draft.copy(name = it)) }, "Nombre", !state.busy)
        ProfileField(draft.phone, { onDraftChange(draft.copy(phone = it)) }, "Teléfono", !state.busy, KeyboardType.Phone)
        ProfileField(draft.city, { onDraftChange(draft.copy(city = it)) }, "Ciudad", !state.busy)
        ProfileFeedback(state.error)
        Button(onClick = onSave, enabled = state.canSaveChanges, modifier = Modifier.fillMaxWidth()) {
            Text("Guardar cambios")
        }
        OutlinedButton(onClick = onCancel, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
            Text("Cancelar")
        }
    }
}

@Composable
private fun ChangeEmailScreen(
    state: PersonalProfileState,
    viewModel: HomePersonalinformationViewModel,
    onCancel: () -> Unit
) {
    val target = state.newEmail
    var askPasswordForResend by remember { mutableStateOf(false) }
    if (target != null && !askPasswordForResend) {
        BackHandler { if (!state.busy) onCancel() }
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            ProfileFormBack(state.busy, onCancel)
            Box(Modifier.weight(1f)) {
                EmailVerificationContent(
                    email = target,
                    code = state.code,
                    expiresIn = state.expiresIn,
                    resendIn = state.resendIn,
                    busy = state.busy,
                    success = state.success,
                    error = state.error ?: if (state.confirmIn > 0) {
                        "Podrás verificar en ${state.confirmIn} s."
                    } else null,
                    cancelLabel = "Cancelar",
                    onCodeChange = viewModel::setCode,
                    onConfirm = viewModel::confirmEmail,
                    onResend = { askPasswordForResend = true },
                    onCancel = onCancel,
                    canConfirm = state.confirmIn == 0
                )
            }
        }
    } else {
        EmailPasswordScreen(
            state = state,
            resend = target != null,
            onCancel = { if (target == null) onCancel() else askPasswordForResend = false },
            onSubmit = { email, password ->
                askPasswordForResend = false
                viewModel.sendEmailCode(email, password)
            }
        )
    }
}

@Composable
private fun ProfileFormBack(busy: Boolean, onBack: () -> Unit) {
    IconButton(onClick = onBack, enabled = !busy, modifier = Modifier.padding(start = 12.dp)) {
        Icon(
            Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Regresar",
            tint = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
internal fun ProfileFormScreen(
    title: String,
    busy: Boolean,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    BackHandler { if (!busy) onBack() }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        Column(Modifier.fillMaxSize()) {
            ProfileFormBack(busy, onBack)
            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(24.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        content()
                    }
                }
            }
        }
        if (busy) PawLoaderOverlay()
    }
}

@Composable
internal fun EmailPasswordScreen(
    state: PersonalProfileState,
    resend: Boolean,
    onCancel: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    // La contraseña se conserva solo en memoria mientras se completa el formulario.
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    ProfileFormScreen(
        if (resend) "Reenviar código" else "Cambiar correo electrónico",
        state.busy,
        onCancel
    ) {
        if (!resend) {
            Text("Correo actual: ${state.profile.email.orEmpty()}")
            ProfileField(email, { email = it }, "Nuevo correo", !state.busy, KeyboardType.Email)
        }
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Contraseña actual") },
            enabled = !state.busy,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { visible = !visible }, enabled = !state.busy) {
                    Icon(
                        if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (visible) "Ocultar contraseña" else "Mostrar contraseña"
                    )
                }
            }
        )
        if (!resend) ProfileFeedback(state.error)
        if (state.resendIn > 0) Text("Podrás solicitar otro código en ${state.resendIn} s.")
        Button(
            onClick = {
                val currentPassword = password
                password = ""
                visible = false
                onSubmit(email, currentPassword)
            },
            enabled = !state.busy && state.resendIn == 0 && password.isNotEmpty() &&
                (resend || email.isNotBlank()),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Enviar código de verificación") }
        OutlinedButton(onClick = onCancel, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
            Text("Cancelar")
        }
    }
}
