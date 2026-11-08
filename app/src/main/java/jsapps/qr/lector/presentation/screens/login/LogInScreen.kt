package jsapps.qr.lector.presentation.screens.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jsapps.qr.lector.core.utils.showToast
import jsapps.qr.lector.presentation.components.ErrorDialog

@Composable
fun LogInScreen(
    viewModel: LogInScreenVM,
    onLoginSuccess: () -> Unit,
    onCreatePassword: () -> Unit
) {
    val screenState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(screenState.isLoggedIn) {
        if (screenState.isLoggedIn) {
            onLoginSuccess()
            viewModel.consumeLoginSuccess()
        }
    }

    LaunchedEffect(screenState.infoMessage) {
        screenState.infoMessage?.let { message ->
            context.showToast(message)
            viewModel.consumeInfoMessage()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                MaterialTheme.colorScheme.surfaceContainer
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Text("QRide", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)

        Text("Inicia Sesión", color = MaterialTheme.colorScheme.onSurface)

        TextField(
            value = screenState.username,
            onValueChange = viewModel::onUsernameChange,
            enabled = !screenState.isLoading,
            label = { Text("Celular") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = "Celular"
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )

        TextField(
            value = screenState.password,
            onValueChange = viewModel::onPasswordChange,
            enabled = !screenState.isLoading,
            label = { Text("Contraseña") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Contraseña"
                )
            },
            trailingIcon = {
                IconButton(onClick = viewModel::onShowPasswordChange) {
                    Icon(
                        imageVector = if (screenState.showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (screenState.showPassword) "Ocultar contraseña" else "Mostrar contraseña"
                    )
                }
            },
            visualTransformation = if (screenState.showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            // ✅ ESTO OPTIMIZA EL TECLADO (Pone el botón de 'Enter' y evita sugerencias)
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true
        )

        TextButton(onClick = viewModel::openRecoveryDialog, enabled = !screenState.isLoading) {
            Text("¿Olvidaste tu contraseña?")
        }

        Button(
            onClick = viewModel::onLogIn,
            enabled = screenState.enableLogIn && !screenState.isLoading,
            modifier = Modifier.widthIn(min = 180.dp)
        ) {
            if (screenState.isLoading) {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 3.dp)
                }
            } else {
                Text("Iniciar sesión")
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(modifier = Modifier.padding(horizontal = 22.dp), thickness = 1.dp)
        Text("¿No tienes una contraseña?", color = MaterialTheme.colorScheme.onSurface)
        Button(onClick = { onCreatePassword() }, enabled = !screenState.isLoading, colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )) {
            Text("Crear contraseña")
        }
    }

    if (screenState.loginStep == LoginStep.LOGIN && screenState.error != null) {
        ErrorDialog(
            message = screenState.error!!,
            onDismiss = viewModel::consumeError
        )
    }

    if (screenState.loginStep == LoginStep.RECOVERY_SEND_OTP) {
        SendOtpDialog(
            phone = screenState.phone,
            isLoading = screenState.isLoading,
            enableSend = screenState.enableOtpRequest,
            error = screenState.error,
            onPhoneChange = viewModel::onPhoneChange,
            onSend = viewModel::onSendOtp,
            onCancel = viewModel::dismissRecoveryDialog
        )
    }

    if (screenState.loginStep == LoginStep.RECOVERY_VERIFY_OTP) {
        VerifyOtpDialog(
            otpCode = screenState.otpCode,
            isLoading = screenState.isLoading,
            enableVerify = screenState.enableVerifyOtp,
            error = screenState.error,
            onOtpCodeChange = viewModel::onOtpCodeChange,
            onVerify = viewModel::onValidateOtp,
            onCancel = viewModel::dismissRecoveryDialog
        )
    }
}

@Composable
private fun SendOtpDialog(
    phone: String,
    isLoading: Boolean,
    enableSend: Boolean,
    error: String?,
    onPhoneChange: (String) -> Unit,
    onSend: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isLoading) onCancel() },
        title = { Text("Recuperar contraseña") },
        text = {
            Column {
                Text(
                    text = "Ingresa tu número de celular y te enviaremos un código de verificación por WhatsApp.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = onPhoneChange,
                    enabled = !isLoading,
                    label = { Text("Número de celular") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Phone, contentDescription = null)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = onSend, enabled = enableSend && !isLoading) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                } else {
                    Text("Enviar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel, enabled = !isLoading) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun VerifyOtpDialog(
    otpCode: String,
    isLoading: Boolean,
    enableVerify: Boolean,
    error: String?,
    onOtpCodeChange: (String) -> Unit,
    onVerify: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isLoading) onCancel() },
        title = { Text("Verifica tu código") },
        text = {
            Column {
                Text(
                    text = "Ingresa el código de 4 dígitos que enviamos a tu WhatsApp.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = otpCode,
                    onValueChange = onOtpCodeChange,
                    enabled = !isLoading,
                    label = { Text("Código de verificación") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = onVerify, enabled = enableVerify && !isLoading) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                } else {
                    Text("Validar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel, enabled = !isLoading) {
                Text("Cancelar")
            }
        }
    )
}
