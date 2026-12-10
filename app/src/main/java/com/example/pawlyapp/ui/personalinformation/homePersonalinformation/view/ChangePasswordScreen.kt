package com.example.pawlyapp.ui.personalinformation.homePersonalinformation.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pawlyapp.ui.auth.model.PasswordRules
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.ChangePasswordState
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.PasswordField
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.viewmodel.ChangePasswordViewModel
import com.example.pawlyapp.ui.theme.PawlyPurple

@Composable
internal fun ChangePasswordScreen(
    onBack: () -> Unit,
    onLoginRequired: (String) -> Unit,
    viewModel: ChangePasswordViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(state.loginMessage) {
        state.loginMessage?.let(onLoginRequired)
    }

    ChangePasswordForm(state, onBack, viewModel::setPassword, viewModel::submit)
}

@Composable
internal fun ChangePasswordForm(
    state: ChangePasswordState,
    onBack: () -> Unit,
    onPasswordChange: (PasswordField, String) -> Unit,
    onSubmit: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    ProfileFormScreen("Cambiar contraseña", state.busy, onBack) {
        val editable = !state.busy && state.loginMessage == null
        PasswordInput(
            "Contraseña actual", state.current, state.fieldError(PasswordField.CURRENT),
            editable, ImeAction.Next, { onPasswordChange(PasswordField.CURRENT, it) }
        )
        PasswordInput(
            "Nueva contraseña", state.newPassword, state.fieldError(PasswordField.NEW),
            editable, ImeAction.Next, { onPasswordChange(PasswordField.NEW, it) }
        )
        PasswordInput(
            "Confirmar nueva contraseña", state.confirmation, state.fieldError(PasswordField.CONFIRMATION),
            editable, ImeAction.Done, { onPasswordChange(PasswordField.CONFIRMATION, it) }
        )
        Text(
            "Usa al menos ${PasswordRules.MIN_LENGTH} caracteres y hasta ${PasswordRules.MAX_BYTES} bytes en UTF-8. Incluye al menos uno de estos símbolos:\n${PasswordRules.SPECIAL_CHARACTERS}",
            style = MaterialTheme.typography.bodySmall
        )
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(
            onClick = {
                focusManager.clearFocus()
                onSubmit()
            },
            enabled = state.canSubmit,
            colors = ButtonDefaults.buttonColors(containerColor = PawlyPurple, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Cambiar contraseña")
        }
    }
}

@Composable
private fun PasswordInput(
    label: String,
    value: String,
    error: String?,
    enabled: Boolean,
    imeAction: ImeAction,
    onChange: (String) -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { message -> { Text(message) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(enabled = enabled, onClick = { visible = !visible }) {
                Icon(
                    if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (visible) "Ocultar $label" else "Mostrar $label"
                )
            }
        }
    )
}
