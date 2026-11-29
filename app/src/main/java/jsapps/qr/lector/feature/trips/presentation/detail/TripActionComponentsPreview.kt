package jsapps.qr.lector.feature.trips.presentation.detail

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import jsapps.qr.lector.feature.location.domain.GpsIndicator
import jsapps.qr.lector.feature.location.presentation.status.GpsStatusHost
import jsapps.qr.lector.presentation.theme.BusQRLectorTheme

@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "Claro", device = "spec:width=411dp,height=320dp")
@Preview(name = "Oscuro", device = "spec:width=411dp,height=320dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun GpsCardAndIncidentButtonPreview() {
    BusQRLectorTheme(dynamicColor = false) {
        Scaffold(topBar = { TopAppBar(title = { Text("Viaje #252") }) }) { padding ->
            GpsStatusHost(indicator = GpsIndicator.Queued(points = 4), onAction = {}, modifier = Modifier.padding(padding)) {
                Row(Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(Modifier.weight(1f))
                    AddNoteButton(onClick = {})
                    ReportIncidentButton(onClick = {})
                }
            }
        }
    }
}
