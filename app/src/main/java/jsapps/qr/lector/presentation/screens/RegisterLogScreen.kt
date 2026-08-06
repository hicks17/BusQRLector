package jsapps.qr.lector.presentation.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.Timestamp

import jsapps.qr.lector.domain.model.Registers
import jsapps.qr.lector.domain.model.SyncStatus
import jsapps.qr.lector.presentation.components.RegisterCard
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Date


@Composable
fun RegisterLogScreen(){
    val registerList = listOf(
        Registers(
            id = "1",
            passengerName = "José Hernandez",
            date = Timestamp(Date()),
            unit = "12",
            operator = "Juan Perez",
            route = "A",
            latitude = 0.0,
            longitude = 0.0,
            syncStatus = SyncStatus.PENDING
        ),
        Registers(
            id = "2",
            passengerName = "Luis García",
            date = Timestamp(Date.from(Instant.now().minus(7, ChronoUnit.DAYS))),
            unit = "32",
            operator = "Juan Perez",
            route = "B",
            latitude = 0.0,
            longitude = 0.0,
            syncStatus = SyncStatus.FAILED
        ),

    )

    LazyColumn(modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()){

        item {
            Text("Historial de registros",
                style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                modifier = Modifier.padding(16.dp))
        }

        items(registerList){
            RegisterCard(
                register = it, onLocationClick = { lat, long -> },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }


}