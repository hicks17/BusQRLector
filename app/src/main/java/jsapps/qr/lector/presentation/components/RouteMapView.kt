package jsapps.qr.lector.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import jsapps.qr.lector.domain.model.Stop
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds

import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
@Composable
fun RouteMapView(
    routePoints: List<LatLng>,
    stops: List<Stop> = emptyList(),
    modifier: Modifier = Modifier
) {
    val mapViewRef = remember { mutableStateOf<MapView?>(null) }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            MapView(context).apply {
                mapViewRef.value = this
                onCreate(null)
                onStart()
                onResume()
                getMapAsync { map ->
                    map.setStyle("https://tiles.openfreemap.org/styles/liberty") {
                        drawPolylineAndFit(map, routePoints)
                        drawStopMarkers(map, stops)
                    }
                }
            }
        },
        update = { view ->
            view.getMapAsync { map ->
                map.getStyle {
                    drawPolylineAndFit(map, routePoints)
                    drawStopMarkers(map, stops)
                }
            }
        }
    )

    DisposableEffect(Unit) {
        onDispose {
            mapViewRef.value?.onPause()
            mapViewRef.value?.onStop()
            mapViewRef.value?.onDestroy()
        }
    }
}

private fun drawPolylineAndFit(map: MapLibreMap, points: List<LatLng>) {
    if (points.isEmpty()) return

    map.style?.let { style ->
        val lineString = LineString.fromLngLats(
            points.map { Point.fromLngLat(it.longitude, it.latitude) }
        )

        val source = style.getSourceAs<GeoJsonSource>("route-source")
            ?: GeoJsonSource("route-source").also { style.addSource(it) }
        source.setGeoJson(Feature.fromGeometry(lineString))

        if (style.getLayer("route-layer") == null) {
            style.addLayer(
                LineLayer("route-layer", "route-source").withProperties(
                    PropertyFactory.lineColor("#2196F3"),
                    PropertyFactory.lineWidth(4f)
                )
            )
        }
    }

    // Centrar cámara en el recorrido
    if (points.size == 1) {
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(points.first(), 15.0))
    } else {
        val bounds = LatLngBounds.Builder().apply {
            points.forEach { include(it) }
        }.build()
        map.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, 80)) // 80 = padding en px
    }
}

private fun drawStopMarkers(map: MapLibreMap, stops: List<Stop>) {
    // Se limpian los pines existentes para no duplicarlos en cada recomposición.
    map.removeAnnotations()
    stops.forEach { stop ->
        map.addMarker(
            MarkerOptions()
                .position(LatLng(stop.lat, stop.lng))
                .title(stop.name)
                .snippet("ETA ${stop.eta}")
        )
    }
}