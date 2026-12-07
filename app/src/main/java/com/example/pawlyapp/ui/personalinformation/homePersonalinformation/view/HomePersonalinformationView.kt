package com.example.pawlyapp.ui.personalinformation.homePersonalinformation.view

import androidx.biometric.BiometricManager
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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.viewmodel.HomePersonalinformationViewModel
import com.example.pawlyapp.ui.theme.PawlyDarkGreen
import com.example.pawlyapp.ui.theme.PawlyPurple
import com.example.pawlyapp.ui.components.ProfileOption

@Composable
fun HomePersonalinformationView(
    onLogout: () -> Unit,
    homeViewModel: HomePersonalinformationViewModel = viewModel()
) {
    val context = LocalContext.current

    val isBiometricEnabled by
    homeViewModel.isBiometricEnabled.collectAsState()

    val isBiometricAvailable = remember(context) {
        BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    val primaryBrown = PawlyPurple
    val darkBrown = PawlyDarkGreen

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

        Spacer(modifier = Modifier.height(24.dp))

        // ==========================
        // PERFIL DEL USUARIO
        // ==========================

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Box(
                modifier = Modifier
                    .size(90.dp)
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
                    modifier = Modifier.size(48.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = "Nombre de usuario",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = darkBrown
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "usuario@correo.com",
                    fontSize = 13.sp,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        // TODO: Editar perfil
                    },
                    border = BorderStroke(1.dp, primaryBrown),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = primaryBrown
                    )
                ) {
                    Text("Editar mi perfil")
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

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
                containerColor = Color.White
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 2.dp
            )
        ) {
            Column {

                ProfileOption(
                    icon = Icons.Default.Pets,
                    title = "Mis mascotas",
                    subtitle = "Administra tus mascotas",
                    onClick = {
                        // TODO: Mis mascotas
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 1.dp,
                    color = Color(0xFFEAEAEA)
                )

                ProfileOption(
                    icon = Icons.Default.Lock,
                    title = "Cambiar contraseña",
                    subtitle = "Actualiza tu contraseña",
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
                containerColor = Color.White
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 2.dp
            )
        ) {
            Column {

                // ACCESO BIOMÉTRICO

                if (isBiometricAvailable) {

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = "Biometría",
                            tint = primaryBrown,
                            modifier = Modifier.size(24.dp)
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {

                            Text(
                                text = "Acceso biométrico",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = darkBrown
                            )

                            Text(
                                text = "Usar huella para ingresar",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }

                        Switch(
                            checked = isBiometricEnabled,
                            onCheckedChange = { newValue ->
                                homeViewModel.toggleBiometric(newValue)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = primaryBrown
                            )
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = Color(0xFFEAEAEA)
                    )
                }

                // NOTIFICACIONES

                ProfileOption(
                    icon = Icons.Default.Notifications,
                    title = "Notificaciones",
                    subtitle = "Administra tus notificaciones",
                    onClick = {
                        // TODO: Notificaciones
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = Color(0xFFEAEAEA)
                )

                // MODO OSCURO

                ProfileOption(
                    icon = Icons.Default.DarkMode,
                    title = "Modo oscuro",
                    subtitle = "Personaliza la apariencia",
                    onClick = {
                        // TODO: Modo oscuro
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
                containerColor = Color.White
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
                    onClick = {
                        // TODO: Términos y condiciones
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = Color(0xFFEAEAEA)
                )

                // AVISO DE PRIVACIDAD

                ProfileOption(
                    icon = Icons.Default.Security,
                    title = "Aviso de privacidad",
                    subtitle = "Conoce cómo protegemos tus datos",
                    onClick = {
                        // TODO: Aviso de privacidad
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = Color(0xFFEAEAEA)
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
                    color = Color(0xFFEAEAEA)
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
                containerColor = Color(0xFFE57373),
                contentColor = Color.White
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