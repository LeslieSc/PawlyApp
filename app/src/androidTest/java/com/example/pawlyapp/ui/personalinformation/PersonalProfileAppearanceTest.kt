package com.example.pawlyapp.ui.personalinformation

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import java.io.File
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pawlyapp.BuildConfig
import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.auth.network.PawlyGraphQlError
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.PersonalProfileDraft
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.ChangePasswordState
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.PersonalProfileState
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.view.EditProfileScreen
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.view.ChangePasswordForm
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.view.EmailPasswordScreen
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.view.HomePersonalinformationView
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.viewmodel.HomePersonalinformationViewModel
import com.example.pawlyapp.ui.theme.PawlyAppTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PersonalProfileAppearanceTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun muestraAvatarPredeterminadoEnModoClaro() = verifyAvatar(darkTheme = false)

    @Test
    fun muestraAvatarPredeterminadoEnModoOscuro() = verifyAvatar(darkTheme = true)

    @Test
    fun guardarReflejaElEstadoDeCambiosYCarga() {
        val draft = PersonalProfileDraft("Nombre", "", "")
        val state = mutableStateOf(PersonalProfileState(loaded = true, draft = draft))
        compose.setContent {
            PawlyAppTheme {
                EditProfileScreen(
                    state = state.value,
                    draft = draft,
                    onDraftChange = {},
                    onSave = {},
                    onCancel = {}
                )
            }
        }

        compose.onNodeWithText("Editar información personal").assertIsDisplayed()
        compose.onNodeWithText("Teléfono").assertIsDisplayed()
        compose.onNodeWithContentDescription("Regresar").assertIsDisplayed()
        saveVisualSnapshot("edicion")
        val save = compose.onNodeWithText("Guardar cambios")
        save.assertIsNotEnabled()
        compose.runOnIdle { state.value = state.value.copy(hasPendingChanges = true) }
        save.assertIsEnabled()
        compose.runOnIdle { state.value = state.value.copy(busy = true) }
        save.assertIsNotEnabled()
        compose.runOnIdle { state.value = state.value.copy(busy = false) }
        save.assertIsEnabled()
        compose.runOnIdle { state.value = state.value.copy(hasPendingChanges = false) }
        save.assertIsNotEnabled()
    }

    @Test
    fun muestraElFormularioDeCorreoEnModoClaro() = verifyEmailForm(darkTheme = false)

    @Test
    fun muestraElFormularioDeCorreoEnModoOscuro() = verifyEmailForm(darkTheme = true)

    @Test
    fun muestraElFormularioDeContrasenaEnModoClaro() = verifyPasswordForm(darkTheme = false)

    @Test
    fun muestraElFormularioDeContrasenaEnModoOscuro() = verifyPasswordForm(darkTheme = true)

    @Test
    fun documentosDePerfilLleganAlControlDeAutenticacionEnProduccion() = runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("verifyPawlyProfileGraphQl") == "true")
        assumeTrue(BuildConfig.PAWLY_GRAPHQL_URL == "https://bdpawlyapp.onrender.com/")
        // Un Bearer deliberadamente inválido permite validar el documento sin escribir datos.
        val token = "qa-documento-sin-sesion"
        val requests: List<suspend () -> Any> = listOf(
            { PawlyGraphQl.actualizarPerfil(token, mapOf("ciudad" to "")) },
            { PawlyGraphQl.solicitarCambioCorreo(token, "qa@example.invalid", "marcador") },
            { PawlyGraphQl.confirmarCambioCorreo(token, "qa@example.invalid", "000000") },
            { PawlyGraphQl.cambiarPassword(token, "marcador", "Ejemplo!2") }
        )
        requests.forEach { request ->
            val error = runCatching { request() }.exceptionOrNull() as? PawlyGraphQlError
            assertEquals("UNAUTHENTICATED", error?.code)
        }
    }

    private fun verifyPasswordForm(darkTheme: Boolean) {
        val state = mutableStateOf(ChangePasswordState())
        compose.setContent {
            PawlyAppTheme(darkTheme = darkTheme) {
                ChangePasswordForm(state.value, onBack = {}, onPasswordChange = { _, _ -> }, onSubmit = {})
            }
        }

        compose.onNodeWithContentDescription("Regresar").assertIsDisplayed()
        saveVisualSnapshot(if (darkTheme) "contrasena-oscuro" else "contrasena-claro")
        for (label in listOf("Contraseña actual", "Nueva contraseña", "Confirmar nueva contraseña")) {
            val show = compose.onNodeWithContentDescription("Mostrar $label")
            val hide = compose.onNodeWithContentDescription("Ocultar $label")
            show.performScrollTo().performClick()
            hide.assertIsDisplayed().performClick()
            show.assertIsDisplayed()
        }

        val submit = compose.onNode(hasText("Cambiar contraseña") and hasClickAction())
        submit.performScrollTo().assertIsNotEnabled()
        compose.runOnIdle {
            state.value = ChangePasswordState("Anterior!", "Ejemplo!2", "Ejemplo!2")
        }
        submit.assertIsEnabled()
        compose.runOnIdle { state.value = state.value.copy(busy = true) }
        submit.assertIsNotEnabled()
    }

    private fun verifyEmailForm(darkTheme: Boolean) {
        compose.setContent {
            PawlyAppTheme(darkTheme = darkTheme) {
                EmailPasswordScreen(
                    state = PersonalProfileState(loaded = true),
                    resend = false,
                    onCancel = {},
                    onSubmit = { _, _ -> }
                )
            }
        }
        compose.onNodeWithText("Cambiar correo electrónico").assertIsDisplayed()
        compose.onNodeWithContentDescription("Regresar").assertIsDisplayed()
        saveVisualSnapshot(if (darkTheme) "correo-oscuro" else "correo-claro")
        val email = compose.onNodeWithText("Nuevo correo")
        email.performClick()
        email.performTextInput("qa@example.invalid")
        val password = compose.onNodeWithText("Contraseña actual")
        password.performScrollTo().performClick()
        password.performTextInput("marcador")
        compose.onNodeWithText("Enviar código de verificación").performScrollTo().assertIsEnabled()
        compose.onNodeWithText("Cancelar").performScrollTo().assertIsDisplayed()
    }

    private fun saveVisualSnapshot(name: String) {
        if (InstrumentationRegistry.getArguments().getString("capturePawlyProfile") != "true") return
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        File(context.cacheDir, "pawly-qa-$name.png").outputStream().use {
            check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }

    private fun verifyAvatar(darkTheme: Boolean) {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val viewModel = HomePersonalinformationViewModel(app)
        compose.setContent {
            PawlyAppTheme(darkTheme = darkTheme) {
                HomePersonalinformationView(
                    onLogout = {},
                    onLoginRequired = {},
                    homeViewModel = viewModel
                )
            }
        }

        compose.onNodeWithText("Mi Perfil").assertIsDisplayed()
        compose.onNodeWithContentDescription("Avatar predeterminado")
            .assertIsDisplayed()
            .assertHasNoClickAction()
    }
}
