package jsapps.qr.lector.presentation.screens.services

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jsapps.qr.lector.core.utils.formatLocalDateToSpanish
import jsapps.qr.lector.presentation.components.ActionLoadingDialog

import java.time.LocalDate


@Composable
fun ServicesScreen(servicesVM: ServicesViewModel, goToDetail: (Int) -> Unit){

    val state by servicesVM.uiState.collectAsStateWithLifecycle()

            if (state.isLoadingServices) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Text("Cargando servicios...")
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                ) {

                    Row(modifier = Modifier.padding(start = 16.dp, bottom = 16.dp, top = 16.dp)) {
                        Text(
                            text = "Servicios de hoy " + formatLocalDateToSpanish(state.selectedDate),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(32.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )

                    }


                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp, horizontal = 16.dp)
                    ) {
                        items(state.services) { service ->
                            ServiceCard(service) {
                                goToDetail(service.id)
                            }
                        }
                    }
                }
            }
        }




@Composable
fun ServiceCard(service: ServiceCardModel, goToDetail: (Int) -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable { goToDetail(service.id) },
        shape = RoundedCornerShape(16.dp), // Bordes más redondeados estilo M3
        colors = CardDefaults.outlinedCardColors(
            containerColor = colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cabecera: ID y Estatus
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ID: ${service.id}",
                    style = typography.labelMedium,
                    color = colorScheme.onSurfaceVariant
                )
                StatusBadge(status = service.status)
            }

            // Título del Servicio
            Text(
                text = service.serviceTitle,
                style = typography.titleLarge,
                color = colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )

            // Fila de Horario
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${service.startTime} - ${service.endTime}",
                    style = typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun StatusBadge(status: Int) {
    val colorScheme = MaterialTheme.colorScheme

    // Definición de colores basada en el esquema de M3
    val (label, containerColor, contentColor) = when (status) {
        1 -> Triple("Pendiente", colorScheme.tertiaryContainer, colorScheme.onTertiaryContainer)
        2 -> Triple("En curso", Color(0xFFEAF3DE), Color(0xFF27500A)) // Verde "Success" suave
        3 -> Triple("Finalizado", colorScheme.secondaryContainer, colorScheme.onSecondaryContainer)
        else -> Triple("Desconocido", colorScheme.surfaceVariant, colorScheme.onSurfaceVariant)
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = contentColor
        )
    }
}
