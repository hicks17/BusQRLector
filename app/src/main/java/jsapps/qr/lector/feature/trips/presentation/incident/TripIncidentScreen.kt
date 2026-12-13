package jsapps.qr.lector.feature.trips.presentation.incident

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jsapps.qr.lector.R
import jsapps.qr.lector.feature.catalogs.domain.CatalogItem
import jsapps.qr.lector.feature.catalogs.domain.Catalogs
import jsapps.qr.lector.presentation.theme.BusQRLectorTheme

@Composable
fun TripIncidentScreen(viewModel: TripIncidentViewModel, onClose: () -> Unit, onSent: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.sent.collect { onSent() } }
    TripIncidentContent(tripId = viewModel.tripId, state = state, actions = viewModel, onClose = onClose)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripIncidentContent(
    tripId: Long,
    state: IncidentFormState,
    actions: IncidentActions,
    onClose: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.incident_title, tripId)) },
                navigationIcon = {
                    IconButton(onClick = onClose, enabled = !state.isSubmitting) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close))
                    }
                },
                actions = {
                    IconButton(onClick = actions::onSubmit, enabled = state.canSubmit) {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(32.dp))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            if (state.catalogsLoading || state.isSubmitting) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (state.catalogs.isEmpty && !state.catalogsLoading) {
                    MissingCatalogsCard(onRetry = actions::onRetryCatalogs)
                }

                CatalogDropdown(
                    label = stringResource(R.string.incident_type_label),
                    items = state.catalogs.incidentTypes,
                    selected = state.selectedType,
                    onSelected = { actions.onTypeSelected(it) },
                    // Con incidente formal el tipo es opcional: se puede quitar.
                    noneLabel = if (state.typeRequired) null else stringResource(R.string.incident_type_none),
                    supportingText = stringResource(
                        if (state.typeRequired) R.string.field_required else R.string.incident_type_optional
                    ),
                    enabled = !state.isSubmitting,
                )

                FormalSwitch(checked = state.formal, enabled = !state.isSubmitting, onCheckedChange = actions::onFormalChange)

                if (state.formal) {
                    CatalogDropdown(
                        label = stringResource(R.string.incident_cause_label),
                        items = state.catalogs.incidentCauses,
                        selected = state.selectedCause,
                        onSelected = { id -> id?.let(actions::onCauseSelected) },
                        supportingText = stringResource(R.string.field_required),
                        enabled = !state.isSubmitting,
                    )
                    CatalogDropdown(
                        label = stringResource(R.string.incident_effect_label),
                        items = state.catalogs.incidentEffects,
                        selected = state.selectedEffect,
                        onSelected = { id -> id?.let(actions::onEffectSelected) },
                        supportingText = stringResource(R.string.field_required),
                        enabled = !state.isSubmitting,
                    )
                }

                OutlinedTextField(
                    value = state.comment,
                    onValueChange = actions::onCommentChange,
                    label = { Text(stringResource(R.string.incident_comment_label)) },
                    supportingText = {
                        Text(stringResource(R.string.text_counter, state.comment.length, state.commentMaxLength))
                    },
                    enabled = !state.isSubmitting,
                    minLines = 3,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )

                state.error?.let {
                    Text(it.asString(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    text = stringResource(R.string.incident_auto_data) + " " + stringResource(R.string.trip_form_offline_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogDropdown(
    label: String,
    items: List<CatalogItem>,
    selected: CatalogItem?,
    onSelected: (Long?) -> Unit,
    supportingText: String,
    enabled: Boolean,
    noneLabel: String? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded && enabled, onExpandedChange = { if (enabled) expanded = it }) {
        OutlinedTextField(
            value = selected?.name.orEmpty(),
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            supportingText = { Text(supportingText) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (noneLabel != null) {
                DropdownMenuItem(
                    text = { Text(noneLabel) },
                    onClick = {
                        onSelected(null)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item.name) },
                    onClick = {
                        onSelected(item.id)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@Composable
private fun FormalSwitch(checked: Boolean, enabled: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.incident_formal_label), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(R.string.incident_formal_supporting),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // El Row ya es el control (toggleable): el Switch solo muestra el estado.
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun MissingCatalogsCard(onRetry: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.incident_catalogs_empty), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TripIncidentContentPreview() {
    BusQRLectorTheme {
        TripIncidentContent(
            tripId = 252,
            state = IncidentFormState(
                catalogs = Catalogs(
                    incidentTypes = listOf(CatalogItem(1, "trafico", "Tráfico pesado")),
                    incidentCauses = listOf(CatalogItem(4, "falla_unidad", "Falla de la unidad")),
                    incidentEffects = listOf(CatalogItem(2, "retraso", "Retraso")),
                ),
                typeId = 1,
                formal = true,
                causeId = 4,
                comment = "Ponchadura",
            ),
            actions = object : IncidentActions {
                override fun onTypeSelected(id: Long?) = Unit
                override fun onFormalChange(formal: Boolean) = Unit
                override fun onCauseSelected(id: Long) = Unit
                override fun onEffectSelected(id: Long) = Unit
                override fun onCommentChange(value: String) = Unit
                override fun onRetryCatalogs() = Unit
                override fun onSubmit() = Unit
            },
            onClose = {},
        )
    }
}
