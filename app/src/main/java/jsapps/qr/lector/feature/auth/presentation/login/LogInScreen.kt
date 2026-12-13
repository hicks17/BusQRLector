package jsapps.qr.lector.feature.auth.presentation.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jsapps.qr.lector.R
import jsapps.qr.lector.core.utils.showToast
import jsapps.qr.lector.presentation.components.ErrorDialog

@Composable
fun LogInScreen(
    viewModel: LogInScreenVM,
    onCreatePassword: () -> Unit
) {
    val screenState by viewModel.uiState.collectAsStateWithLifecycle()
    LogInContent(state = screenState, actions = viewModel, onCreatePassword = onCreatePassword)
}

@Composable
fun LogInContent(
    state: LogInScreenState,
    actions: LogInActions,
    onCreatePassword: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val infoMessage = state.infoMessage?.asString()
    LaunchedEffect(infoMessage) {
        if (infoMessage != null) {
            context.showToast(infoMessage)
            actions.consumeInfoMessage()
        }
    }

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Image(
            painter = painterResource(R.drawable.login_background),
            contentDescription = null,
            contentScale = ContentScale.FillHeight,
            modifier = Modifier.fillMaxSize(),
        )

        // Marca arriba y formulario abajo; con el teclado o letra grande, todo se desplaza junto.
        BoxWithConstraints(modifier = Modifier.fillMaxSize().imePadding()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                LoginBrand()
                LoginPanel { LoginForm(state = state, actions = actions, onCreatePassword = onCreatePassword) }
            }
        }

        if (state.canChangeServerUrl) {
            IconButton(
                onClick = actions::openServerUrlDialog,
                enabled = !state.isLoading,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .safeDrawingPadding()
                    .padding(4.dp)
            ) {
                Icon(
                    Icons.Outlined.Dns,
                    contentDescription = stringResource(R.string.login_server_settings),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }

    state.error?.let { error ->
        if (state.loginStep == LoginStep.LOGIN) {
            ErrorDialog(
                title = stringResource(R.string.error_dialog_title),
                message = error.asString(),
                onDismiss = actions::consumeError,
                confirmButtonText = stringResource(R.string.action_understood)
            )
        }
    }

    state.serverUrlDraft?.let { draft ->
        ServerUrlDialog(
            draft = draft,
            isInvalid = state.serverUrlInvalid,
            onDraftChange = actions::onServerUrlDraftChange,
            onSave = actions::onSaveServerUrl,
            onReset = actions::onResetServerUrl,
            onDismiss = actions::dismissServerUrlDialog
        )
    }

    if (state.loginStep == LoginStep.RECOVERY_SEND_OTP) {
        SendOtpDialog(
            phone = state.phone,
            isLoading = state.isLoading,
            enableSend = state.enableOtpRequest,
            error = state.error?.asString(),
            onPhoneChange = actions::onPhoneChange,
            onSend = actions::onSendOtp,
            onCancel = actions::dismissRecoveryDialog
        )
    }

    if (state.loginStep == LoginStep.RECOVERY_VERIFY_OTP) {
        VerifyOtpDialog(
            otpCode = state.otpCode,
            isLoading = state.isLoading,
            enableVerify = state.enableVerifyOtp,
            error = state.error?.asString(),
            onOtpCodeChange = actions::onOtpCodeChange,
            onVerify = actions::onValidateOtp,
            onCancel = actions::dismissRecoveryDialog
        )
    }
}

/** Marca y eslogan sobre un velo del color de fondo, para que se lean con cualquier imagen. */
@Composable
private fun LoginBrand() {
    val surface = MaterialTheme.colorScheme.surface
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(surface.copy(alpha = 0.8f), surface.copy(alpha = 0.5f), surface.copy(alpha = 0f))))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(start = 24.dp, top = 40.dp, end = 24.dp, bottom = 48.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.login_brand),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.login_slogan),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * Panel inferior: un velo suave del color de fondo que nunca llega a opaco, para que la imagen se siga viendo detrás del
 * formulario. Como no se sabe qué imagen habrá, los textos sueltos van en `onSurface`, que es el que más contrasta.
 */
@Composable
private fun LoginPanel(content: @Composable ColumnScope.() -> Unit) {
    val surface = MaterialTheme.colorScheme.surface
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawWithCache {
                val formStart = (PanelFade.toPx() / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                val scrim = Brush.verticalGradient(
                    0f to surface.copy(alpha = 0f),
                    formStart to surface.copy(alpha = 0.5f),
                    1f to surface.copy(alpha = 0.68f),
                )
                onDrawBehind { drawRect(scrim) }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(start = 24.dp, top = PanelFade, end = 24.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

private val PanelFade = 96.dp

@Composable
private fun LoginForm(
    state: LogInScreenState,
    actions: LogInActions,
    onCreatePassword: () -> Unit,
) {
    val fieldModifier = Modifier
        .widthIn(max = 420.dp)
        .fillMaxWidth()

    Text(
        text = stringResource(R.string.login_title),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = fieldModifier.semantics { heading() },
    )

    state.sessionNotice?.let { notice ->
        SessionClosedCard(notice = notice, modifier = fieldModifier)
    }

    TextField(
        value = state.employeeNumber,
        onValueChange = actions::onEmployeeNumberChange,
        enabled = !state.isLoading,
        label = { Text(stringResource(R.string.login_employee_number)) },
        placeholder = { Text(stringResource(R.string.login_employee_number_placeholder)) },
        leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Next
        ),
        singleLine = true,
        modifier = fieldModifier
    )

    TextField(
        value = state.pin,
        onValueChange = actions::onPinChange,
        enabled = !state.isLoading,
        label = { Text(stringResource(R.string.login_pin)) },
        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
        trailingIcon = {
            IconButton(onClick = actions::onShowPinChange) {
                Icon(
                    imageVector = if (state.showPin) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = stringResource(if (state.showPin) R.string.login_hide_pin else R.string.login_show_pin)
                )
            }
        },
        visualTransformation = if (state.showPin) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = if (state.isCompanyRequired) ImeAction.Next else ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { actions.onLogIn() }),
        singleLine = true,
        modifier = fieldModifier
    )

    AnimatedVisibility(visible = state.isCompanyRequired) {
        Column(modifier = fieldModifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.companyRequiredMessage?.takeIf { it.isNotBlank() }?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            TextField(
                value = state.companyNumber,
                onValueChange = actions::onCompanyNumberChange,
                enabled = !state.isLoading,
                label = { Text(stringResource(R.string.login_company_number)) },
                leadingIcon = { Icon(Icons.Outlined.Business, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { actions.onLogIn() }),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    TextButton(
        onClick = actions::openRecoveryDialog,
        enabled = !state.isLoading,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
    ) {
        Text(stringResource(R.string.login_forgot_password))
    }

    Button(
        onClick = actions::onLogIn,
        enabled = state.canLogIn,
        modifier = fieldModifier.heightIn(min = 48.dp),
        // El deshabilitado de M3 es casi transparente y se perdería sobre la imagen.
        colors = ButtonDefaults.buttonColors(
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    ) {
        if (state.isLoading) {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 3.dp)
            }
        } else {
            Text(stringResource(R.string.login_submit))
        }
    }


    /*HorizontalDivider(modifier = fieldModifier.padding(vertical = 4.dp))
    Text(stringResource(R.string.login_no_password), color = MaterialTheme.colorScheme.onSurface)
    Button(
        onClick = onCreatePassword,
        enabled = !state.isLoading,
        modifier = fieldModifier.heightIn(min = 48.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Text(stringResource(R.string.login_create_password))
    }

    if (state.canChangeServerUrl) {
        Text(
            text = stringResource(R.string.login_server_label, state.serverUrl),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }*/
}

@Composable
private fun SessionClosedCard(notice: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.Info, contentDescription = null)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(stringResource(R.string.login_session_closed_title), style = MaterialTheme.typography.titleSmall)
                Text(
                    text = notice.ifBlank { stringResource(R.string.login_session_closed_default) },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun ServerUrlDialog(
    draft: String,
    isInvalid: Boolean,
    onDraftChange: (String) -> Unit,
    onSave: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Dns, contentDescription = null) },
        title = { Text(stringResource(R.string.server_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.server_dialog_body), style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    label = { Text(stringResource(R.string.server_dialog_field)) },
                    isError = isInvalid,
                    supportingText = if (isInvalid) {
                        { Text(stringResource(R.string.server_dialog_invalid)) }
                    } else null,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSave() }),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = onReset) { Text(stringResource(R.string.server_dialog_reset)) }
            }
        },
        confirmButton = {
            Button(onClick = onSave) { Text(stringResource(R.string.server_dialog_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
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
        title = { Text(stringResource(R.string.otp_send_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.otp_send_body),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = onPhoneChange,
                    enabled = !isLoading,
                    label = { Text(stringResource(R.string.otp_phone)) },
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
                    Text(stringResource(R.string.otp_send))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel, enabled = !isLoading) {
                Text(stringResource(R.string.action_cancel))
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
        title = { Text(stringResource(R.string.otp_verify_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.otp_verify_body),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = otpCode,
                    onValueChange = onOtpCodeChange,
                    enabled = !isLoading,
                    label = { Text(stringResource(R.string.otp_code)) },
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
                    Text(stringResource(R.string.otp_verify))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel, enabled = !isLoading) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
