
package com.example.pawlyapp.ui.navigation

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.padding

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp

import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel

import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

import com.example.pawlyapp.ui.auth.data.SessionPreferences
import com.example.pawlyapp.ui.dogids.homeDogids.view.HomeDogidsView
import com.example.pawlyapp.ui.dogids.alertas.AlertasExtraviosView
import com.example.pawlyapp.ui.dogids.alertas.AlertasExtravios
import com.example.pawlyapp.ui.dogids.alertas.AlertasExtraviosJob
import com.example.pawlyapp.ui.mascotas.MascotasView

import com.example.pawlyapp.ui.auth.view.LoginScreenView
import com.example.pawlyapp.ui.auth.viewmodel.LogoutViewModel
import com.example.pawlyapp.ui.auth.view.RegisterScreenView
import com.example.pawlyapp.ui.auth.view.ForgotPasswordScreenView

import com.example.pawlyapp.ui.health.homeHealth.view.HomeHealthView
import com.example.pawlyapp.ui.home.view.PetsHomeView

import com.example.pawlyapp.ui.breeds.homeBreeds.view.HomeBreedsView
import com.example.pawlyapp.ui.breeds.view.BreedsView
import com.example.pawlyapp.ui.onboarding.data.OnboardingPreferences
import com.example.pawlyapp.ui.onboarding.view.OnboardingView

import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.view.ChangePasswordScreen
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.view.HomePersonalinformationView
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.viewmodel.HomePersonalinformationViewModel

import com.example.pawlyapp.ui.tracker.homeTracker.view.HomeTrackerView
import com.example.pawlyapp.ui.tracker.reminders.WalkRemindersView

import com.example.pawlyapp.ui.legal.view.LegalDocumentView
import com.example.pawlyapp.ui.legal.viewmodel.LegalDocumentViewModel

// ========================================
// RUTA DE API
// ========================================

private const val FIRST_API_REQUEST_ROUTE =
    "first_api_request"


// ========================================
// RUTAS PRINCIPALES
// ========================================

private const val BREEDS_ROUTE = "breeds"

sealed class AppRoute(
    val route: String,
    val label: String,
    val icon: ImageVector
) {

    object MainMenu : AppRoute(
        route = "main_menu",
        label = "Explorar",
        icon = Icons.Filled.Pets
    )

    object Home : AppRoute(
        route = "home",
        label = "Inicio",
        icon = Icons.Filled.Home
    )

    object Health : AppRoute(
        route = "health",
        label = "Salud",
        icon = Icons.Filled.Favorite
    )

    object Tracker : AppRoute(
        route = "tracker",
        label = "Tracker",
        icon = Icons.Filled.LocationOn
    )

    object PersonalInfo : AppRoute(
        route = "personal_info",
        label = "Perfil",
        icon = Icons.Filled.Person
    )
}


// ========================================
// PESTAÑAS INFERIORES
// ========================================

private val TABS = listOf(
    AppRoute.Home,
    AppRoute.MainMenu,
    AppRoute.Health,
    AppRoute.Tracker,
    AppRoute.PersonalInfo
)


// ========================================
// NAVEGACION PRINCIPAL
// ========================================

@Composable
fun AppNavigation(
    abrirAlertas: Boolean = false,
    alAbrirAlertas: () -> Unit = {}
) {

    val rootNavController = rememberNavController()
    var loginMessage by rememberSaveable { mutableStateOf<String?>(null) }
    val returnToLogin: (String) -> Unit = { message ->
        // El JWT ya se revocó o expiró. Elimina las rutas autenticadas.
        loginMessage = message
        rootNavController.navigate("login") {
            popUpTo("tabs") { inclusive = true }
            launchSingleTop = true
        }
    }

    val context = LocalContext.current

    // Decidir si mostrar onboarding, login o inicio
    val startDestination = remember {

        if (
            !OnboardingPreferences(context)
                .hasCompletedOnboarding()
        ) {

            "onboarding"

        } else if (
            SessionPreferences(context).isLoggedIn()
        ) {

            "tabs"

        } else {

            "login"
        }
    }

    NavHost(
        navController = rootNavController,
        startDestination = startDestination
    ) {

        // ====================================
        // ONBOARDING
        // ====================================

        composable("onboarding") {

            OnboardingView(
                onFinishOnboarding = {

                    OnboardingPreferences(context)
                        .setOnboardingCompleted()

                    rootNavController.navigate("login") {

                        popUpTo("onboarding") {
                            inclusive = true
                        }
                    }
                }
            )
        }


        // ====================================
        // LOGIN
        // ====================================

        composable("login") {

            LoginScreenView(
                sessionMessage = loginMessage,
                onLoginSuccess = {
                    loginMessage = null

                    rootNavController.navigate("tabs") {

                        popUpTo("login") {
                            inclusive = true
                        }
                    }
                },

                // Abre la pantalla de registro
                onRegisterClick = {

                    rootNavController.navigate("register") {

                        launchSingleTop = true
                    }
                },

                // Abre la pantalla de recuperación
                // cuando el usuario olvidó su contraseña.
                onForgotPasswordClick = {

                    rootNavController.navigate("forgot_password") {

                        launchSingleTop = true
                    }
                }
            )
        }


        // ====================================
        // REGISTRO
        // ====================================

        composable("register") {

            RegisterScreenView(

                // Regresa al inicio de sesión
                onBackToLogin = {

                    rootNavController.popBackStack()
                },

                // Regresa al login después de completar
                // correctamente el registro.
                onRegisterSuccess = {

                    rootNavController.popBackStack()
                },
                // El registro queda en la pila con su ViewModel, así que los campos se conservan.
                onOpenLegal = { type ->
                    rootNavController.navigate(LegalDocumentViewModel.route(type)) {
                        launchSingleTop = true
                    }
                }
            )
        }

        // ====================================
        // DOCUMENTOS LEGALES (sin sesión)
        // ====================================
        composable(LegalDocumentViewModel.ROUTE) {
            LegalDocumentView(
                onBack = { rootNavController.popBackStack(LegalDocumentViewModel.ROUTE, inclusive = true) }
            )
        }


        // ====================================
        // RECUPERACIÓN DE CONTRASEÑA
        // ====================================

        composable("forgot_password") {

            ForgotPasswordScreenView(

                // Regresa al inicio de sesión cuando
                // el usuario cancela o completa
                // la recuperación de contraseña.
                onBackToLogin = {

                    rootNavController.popBackStack()
                }
            )
        }


        // ====================================
        // PANTALLAS CON BARRA INFERIOR
        // ====================================

        composable("change-password") {
            val profileViewModel: HomePersonalinformationViewModel = viewModel(
                viewModelStoreOwner = LocalActivity.current as FragmentActivity
            )
            ChangePasswordScreen(
                onBack = { rootNavController.popBackStack() },
                onLoginRequired = { message ->
                    profileViewModel.resetProfile()
                    returnToLogin(message)
                }
            )
        }

        composable("tabs") {

            val logoutViewModel: LogoutViewModel =
                viewModel()

            TabsScaffold(
                abrirAlertas = abrirAlertas,
                alAbrirAlertas = alAbrirAlertas,
                onLoginRequired = returnToLogin,
                onChangePassword = {
                    rootNavController.navigate("change-password") { launchSingleTop = true }
                },
                onLogout = {

                    logoutViewModel.logout {

                        rootNavController.navigate("login") {

                            popUpTo("tabs") {
                                inclusive = true
                            }
                        }
                    }
                }
            )
        }
    }
}


// ========================================
// BARRA INFERIOR Y NAVEGACION DE TABS
// ========================================

@Composable
private fun TabsScaffold(
    abrirAlertas: Boolean,
    alAbrirAlertas: () -> Unit,
    onLogout: () -> Unit,
    onLoginRequired: (String) -> Unit,
    onChangePassword: () -> Unit
) {

    val navController = rememberNavController()

    val context = LocalContext.current

    val cuentaPawly = remember {
        SessionPreferences(context).pawlySession() != null
    }

    LaunchedEffect(cuentaPawly) {

        val preferences = SessionPreferences(context)

        val session = preferences.pawlySession()
            ?: return@LaunchedEffect

        val habilitadas = runCatching {
            AlertasExtravios.cargar(session).habilitadas
        }.getOrDefault(false)

        if (
            habilitadas &&
            preferences.pawlySession()?.token == session.token
        ) {

            AlertasExtraviosJob.programar(context)
        }
    }

    LaunchedEffect(abrirAlertas) {

        if (abrirAlertas) {

            if (cuentaPawly) {

                navController.navigate("alertas-extravios") {

                    launchSingleTop = true
                }
            }

            alAbrirAlertas()
        }
    }

    val navBackStackEntry by
    navController.currentBackStackEntryAsState()

    val currentRoute =
        navBackStackEntry?.destination?.route

    Scaffold(

        // ====================================
        // BARRA DE NAVEGACION
        // ====================================

        bottomBar = {

            NavigationBar {

                TABS.forEach { tab ->

                    NavigationBarItem(

                        colors = NavigationBarItemDefaults.colors(
                            selectedTextColor =
                                MaterialTheme.colorScheme.onSecondaryContainer
                        ),

                        selected =
                            currentRoute == tab.route,

                        onClick = {

                            navController.navigate(tab.route) {

                                popUpTo(
                                    navController.graph.startDestinationId
                                ) {

                                    saveState = true
                                }

                                launchSingleTop = true

                                restoreState = true
                            }
                        },

                        icon = {

                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label
                            )
                        },

                        label = {

                            Text(
                                text = tab.label,
                                fontSize = 10.sp
                            )
                        }
                    )
                }
            }
        }

    ) { innerPadding ->

        // ====================================
        // RUTAS DE LAS PANTALLAS
        // ====================================

        NavHost(
            navController = navController,
            startDestination = AppRoute.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {

            // ====================================
            // MENU EXPLORAR
            // ====================================

            composable(
                AppRoute.MainMenu.route
            ) {

                HomeBreedsView()
            }


            // ====================================
            // HOME - F11 EMPTY STATE
            // ====================================

            composable(
                AppRoute.Home.route
            ) {

                // Inicio presenta la actividad y
                // el registro sigue en la pestaña de Tracker.
                PetsHomeView()
            }


            // ====================================
            // PRIMERA API
            // ====================================

            composable(
                BREEDS_ROUTE
            ) {

                BreedsView(

                    onBack = {

                        navController.popBackStack()
                    }
                )
            }


            // ====================================
            // SALUD
            // ====================================

            composable(
                AppRoute.Health.route
            ) {

                HomeHealthView()
            }


            // ====================================
            // TRACKER - F04
            // ====================================

            composable(
                AppRoute.Tracker.route
            ) {

                HomeTrackerView(

                    onOpenReminders = {

                        navController.navigate("walk_reminders")
                    }
                )
            }

            composable("walk_reminders") {

                WalkRemindersView(

                    onBack = {

                        navController.popBackStack()
                    }
                )
            }


            // ====================================
            // PERFIL
            // ====================================

            composable(
                AppRoute.PersonalInfo.route
            ) {

                HomePersonalinformationView(

                    onLogout = onLogout,
                    onLoginRequired = onLoginRequired,
                    onChangePassword = onChangePassword.takeIf { cuentaPawly },

                    onDogId = {

                        navController.navigate("dog-id") {

                            launchSingleTop = true
                        }
                    },

                    onMascotas = if (cuentaPawly) ({

                        navController.navigate("mis-mascotas") {

                            launchSingleTop = true
                        }

                    }) else null,

                    onAlertas = if (cuentaPawly) ({

                        navController.navigate("alertas-extravios") {

                            launchSingleTop = true
                        }

                    }) else null,

                    // Términos y condiciones / Aviso de privacidad
                    onLegal = { type ->

                        navController.navigate(LegalDocumentViewModel.route(type)) {

                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(LegalDocumentViewModel.ROUTE) {

                LegalDocumentView(
                    onBack = { navController.popBackStack(LegalDocumentViewModel.ROUTE, inclusive = true) },
                    padStatusBar = false
                )
            }


            // ====================================
            // MIS MASCOTAS
            // ====================================

            composable("mis-mascotas") {

                MascotasView(

                    onBack = {

                        navController.popBackStack()
                    }
                )
            }


            // ====================================
            // ALERTAS DE EXTRAVÍOS
            // ====================================

            composable("alertas-extravios") {

                AlertasExtraviosView(

                    onBack = {

                        navController.popBackStack()
                    }
                )
            }


            // ====================================
            // PLACAS DE IDENTIFICACIÓN
            // ====================================

            composable("dog-id") {

                HomeDogidsView(

                    onBack = {

                        navController.popBackStack()
                    }
                )
            }
        }
    }
}
