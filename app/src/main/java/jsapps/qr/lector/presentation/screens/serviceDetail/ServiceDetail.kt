package jsapps.qr.lector.presentation.screens.serviceDetail

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.PersonRemoveAlt1
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jsapps.qr.lector.presentation.components.RouteMapView
import jsapps.qr.lector.domain.model.Service
import jsapps.qr.lector.presentation.components.ActionLoadingDialog
import jsapps.qr.lector.presentation.components.ErrorDialog
import jsapps.qr.lector.presentation.components.SuccessDialog
import jsapps.qr.lector.presentation.screens.scanner.ScannerCameraScreen
import jsapps.qr.lector.presentation.screens.scanner.ScanViewModel
import jsapps.qr.lector.presentation.screens.services.ServicesUiEvent
import org.maplibre.android.geometry.LatLng


@Composable
fun ServiceDetail(serviceId: Int, serviceDetailVM: ServiceDetailVM) {
    // 1. Recolección de estado
    val screenState by serviceDetailVM.uiState.collectAsStateWithLifecycle()
    val routePoints by serviceDetailVM.routePoints.collectAsStateWithLifecycle()
    var isScanning by rememberSaveable { mutableStateOf(false) }

    // 2. Efecto de carga inicial (onInit)
    LaunchedEffect(serviceId) {
        serviceDetailVM.loadService(serviceId)
    }

    var activeEvent by remember { mutableStateOf<ServicesUiEvent?>(null) }

// 2. Escuchar los eventos del ViewModel y pasarlos al estado local
    LaunchedEffect(Unit) {
        serviceDetailVM.events.collect { event ->
            activeEvent = event
        }
    }

    activeEvent?.let { event ->
        when (event) {
            is ServicesUiEvent.ShowError -> {
                ErrorDialog(
                    title = "Error de servicio", // Título personalizado
                    message = event.message,     // Mensaje que viene del error (ej. "Error 500")
                    onDismiss = { activeEvent = null } // Importante: limpiar el estado para cerrar
                )
            }
            is ServicesUiEvent.ShowSuccess -> {
                SuccessDialog(
                    title = "Operación exitosa",
                    message = event.message,
                    onDismiss = { activeEvent = null },
                    confirmButtonText = null,
                    autoDismissMillis = 1500
                )
            }
        }
    }

    if (screenState.actionLoadingMessage != null) {
        ActionLoadingDialog(text = screenState.actionLoadingMessage!!)
    }
    // 3. UI Dinámica según el estado
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        when {
            screenState.isLoading -> {
                LoadingView()
            }
            screenState.error != null -> {
                ErrorView(message = screenState.error!!)
            }
            screenState.service != null -> {
                // Smart Cast: a partir de aquí 'service' no es nulo

                ServiceContent(
                    service = screenState.service!!,
                    routePoints = routePoints,
                    openScanner = { isScanning = true },
                    onAddPassenger = { serviceDetailVM.addPassengerWithoutQr() },
                    onRemovePassenger = { serviceDetailVM.removePassenger() },
                    onChangeStatus = { serviceDetailVM.changeStatus() }
                )
                if (isScanning) {

                    val scanViewModel = hiltViewModel<ScanViewModel>()

                    ScannerCameraScreen(
                        viewModel = scanViewModel,
                        serviceId = serviceId,
                        onPassengerRegistered = { newCount -> serviceDetailVM.updatePassengersCount(newCount) },
                        onBack = { isScanning = false } // Solo cierra la cámara, no la pantalla
                    )
                }
            }


        }
    }
}

@Composable
private fun ServiceContent(
    service: Service,
    routePoints: List<LatLng>,
    openScanner: () -> Unit,
    onAddPassenger: () -> Unit,
    onRemovePassenger: () -> Unit,
    onChangeStatus: () -> Unit
) {


    val (buttonText, showScanButton, statusLabel) = remember(service) {
        when {
            service.appConfirmTime == null -> Triple("Confirmar servicio", false, "Servicio programado")
            service.appOpenTime == null -> Triple("Abrir viaje", false, "Servicio confirmado")
            service.appStartTime == null -> Triple("Iniciar ruta", false, "Viaje abierto")
            service.appEndTime == null -> Triple("Finalizar ruta", true, "Ruta en curso")
            service.appFinishTime == null -> Triple("Finalizar servicio", false, "Ruta terminada")
            else -> Triple("Finalizado", false, "Servicio finalizado")
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Título con estilo M3
        Text(
            text = service.routeName,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )

        // Fila de información horaria
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.AccessTime,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${service.startTime} - ${service.endTime}",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(start = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Text(text = statusLabel,
            color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(vertical = 2.dp, horizontal = 6.dp)

        )

        AnimatedVisibility(visible = service.appEndTime != null) {
            ServiceSummaryCard(service = service)
        }

        RouteMapView(
            routePoints = routePoints,
            stops = service.stops,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(12.dp))
        )



        // Aquí podrías añadir un StatusBadge como el que hicimos antes
        //StatusBadge(status = service.status)
        Spacer(modifier = Modifier.height(4.dp))

        AnimatedVisibility(visible = showScanButton) {
            Column(modifier = Modifier.fillMaxWidth()) {
                PassengersBoardedCard(count = service.passengersCount)

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FilledTonalButton(
                        onClick = openScanner,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Lector"
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Escanear QR")
                    }


                    OutlinedButton(onClick =  onAddPassenger) {
                        Icon(
                            imageVector = Icons.Filled.PersonAddAlt1,
                            contentDescription = "Lector"
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Registro sin QR")
                    }
                    AnimatedVisibility(visible = service.passengersCount >= 1) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = onRemovePassenger,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PersonRemoveAlt1,
                                    contentDescription = "Descenso"
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Registrar descenso")
                            }
                        }
                    }
                }


            }
        }
        Button(onClick = {if(service.appFinishTime == null) onChangeStatus() }, modifier = Modifier.fillMaxWidth()) {
            Text(text = buttonText)
        }
    }
}

@Composable
private fun ServiceSummaryCard(service: Service, modifier: Modifier = Modifier) {
    ElevatedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Resumen del recorrido",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            SummaryRow(
                icon = Icons.Default.Schedule,
                label = "Horario programado",
                value = "${service.startTime} - ${service.endTime}"
            )
            SummaryRow(
                icon = Icons.Default.PlayArrow,
                label = "Hora inicio de ruta",
                value = service.appStartTime ?: "--:--"
            )
            SummaryRow(
                icon = Icons.Default.Flag,
                label = "Hora final de ruta",
                value = service.appEndTime ?: "--:--"
            )
            SummaryRow(
                icon = Icons.Default.Groups,
                label = "Pasajeros que abordaron",
                value = service.passengersCount.toString()
            )
            SummaryRow(
                icon = Icons.Default.LocationOn,
                label = "Paradas realizadas",
                value = service.stops.size.toString()
            )
        }
    }
}

@Composable
private fun SummaryRow(icon: ImageVector, label: String, value: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(start = 10.dp)
                .weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun LoadingView() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = "Cargando servicio...", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ErrorView(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = message, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun PassengersBoardedCard(count: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(vertical = 12.dp, horizontal = 16.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Groups,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer
        )
        Text(
            text = "Pasajeros abordo",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier
                .padding(start = 8.dp)
                .weight(1f)
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

