package jsapps.qr.lector.presentation.components

import android.annotation.SuppressLint
import android.view.MotionEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import jsapps.qr.lector.BuildConfig
import jsapps.qr.lector.core.common.GeoPoint
import jsapps.qr.lector.presentation.theme.extendedColors
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

@Immutable
data class MapStop(
    val order: Int,
    val location: GeoPoint,
    val registered: Boolean,
)

/**
 * Trazo del viaje y paradas numeradas (gris = pendiente, verde = registrada) con capas GeoJSON: se actualizan
 * los datos de las fuentes en lugar de borrar y volver a crear marcadores en cada recomposición.
 */
@Composable
fun RouteMapView(
    route: List<GeoPoint>,
    stops: List<MapStop>,
    modifier: Modifier = Modifier,
    currentPosition: GeoPoint? = null,
    styleUrl: String = BuildConfig.MAP_STYLE_URL,
) {
    // MapLibre necesita su librería nativa: en previews y pruebas de UI va un recuadro del tamaño del mapa.
    if (LocalInspectionMode.current) {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest))
        return
    }
    // Crear el MapView ocupa el hilo principal: si coincide con la transición de entrada o con la primera carga, las
    // animaciones se congelan. Se crea cuando la pantalla ya terminó de entrar y aparece con un fundido.
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(MAP_START_DELAY_MS)
        ready = true
    }
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
        AnimatedVisibility(visible = ready, enter = fadeIn(tween(MAP_FADE_MS)), modifier = Modifier.matchParentSize()) {
            RouteMap(route, stops, Modifier.fillMaxSize(), currentPosition, styleUrl)
        }
    }
}

/** Un poco más que la transición de navegación (380 ms). */
private const val MAP_START_DELAY_MS = 450L
private const val MAP_FADE_MS = 300

@Composable
private fun RouteMap(
    route: List<GeoPoint>,
    stops: List<MapStop>,
    modifier: Modifier,
    currentPosition: GeoPoint?,
    styleUrl: String,
) {
    val context = LocalContext.current
    val mapView = remember {
        // TextureView en lugar de SurfaceView: la SurfaceView vive en otra capa y no recibe el fade/slide de la
        // transición de NavDisplay, así que al regresar con el botón el mapa se quedaba en pantalla hasta el final.
        val options = MapLibreMapOptions.createFromAttributes(context).textureMode(true)
        MapView(context, options).apply {
            onCreate(null)
            claimGesturesFromScrollingParents()
        }
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }

    MapViewLifecycle(mapView)

    LaunchedEffect(mapView, styleUrl) {
        mapView.getMapAsync { loadedMap ->
            loadedMap.uiSettings.isRotateGesturesEnabled = false
            loadedMap.uiSettings.isTiltGesturesEnabled = false
            loadedMap.setStyle(Style.Builder().fromUri(styleUrl)) { loadedStyle ->
                map = loadedMap
                style = loadedStyle
            }
        }
    }

    val routeColor = MaterialTheme.colorScheme.primary.toArgb()
    val registeredColor = MaterialTheme.extendedColors.success.toArgb()
    val pendingColor = MaterialTheme.colorScheme.outline.toArgb()
    val currentPositionColor = MaterialTheme.extendedColors.currentPosition.toArgb()
    val paddingPx = with(LocalDensity.current) { CameraPadding.roundToPx() }

    LaunchedEffect(map, style, route, stops, routeColor, registeredColor, pendingColor) {
        val loadedMap = map ?: return@LaunchedEffect
        val loadedStyle = style ?: return@LaunchedEffect
        if (!loadedStyle.isFullyLoaded) return@LaunchedEffect
        renderRoute(loadedStyle, route, routeColor)
        renderStops(loadedStyle, stops, registeredColor, pendingColor)
        fitCamera(loadedMap, route + stops.map { it.location }, paddingPx)
    }

    // Aparte del encuadre: la posición se mueve cada pocos segundos y no debe mover la cámara.
    LaunchedEffect(style, currentPosition, currentPositionColor) {
        val loadedStyle = style ?: return@LaunchedEffect
        if (!loadedStyle.isFullyLoaded) return@LaunchedEffect
        renderCurrentPosition(loadedStyle, currentPosition, currentPositionColor)
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

/**
 * Dentro de un `verticalScroll` el padre se quedaba con los arrastres verticales y el pellizco. Pedir que no
 * intercepte llega al `pointerInteropFilter` del AndroidView, que entonces consume el gesto antes que el scroll.
 */
@SuppressLint("ClickableViewAccessibility")
private fun MapView.claimGesturesFromScrollingParents() {
    setOnTouchListener { view, event ->
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> view.parent?.requestDisallowInterceptTouchEvent(true)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> view.parent?.requestDisallowInterceptTouchEvent(false)
        }
        false // El MapView sigue procesando el gesto.
    }
}

@Composable
private fun MapViewLifecycle(mapView: MapView) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            // Bajar el MapView desde el estado en que quedó: llamar onPause/onStop dos veces lo rompe.
            val state = lifecycle.currentState
            if (state.isAtLeast(Lifecycle.State.RESUMED)) mapView.onPause()
            if (state.isAtLeast(Lifecycle.State.STARTED)) mapView.onStop()
            mapView.onDestroy()
        }
    }
}

private fun renderRoute(style: Style, route: List<GeoPoint>, color: Int) {
    val collection = if (route.size >= 2) {
        FeatureCollection.fromFeature(
            Feature.fromGeometry(LineString.fromLngLats(route.map { Point.fromLngLat(it.lng, it.lat) }))
        )
    } else {
        FeatureCollection.fromFeatures(emptyList())
    }
    val source = style.getSourceAs<GeoJsonSource>(ROUTE_SOURCE)
    if (source == null) {
        style.addSource(GeoJsonSource(ROUTE_SOURCE, collection))
        style.addLayer(
            LineLayer(ROUTE_LAYER, ROUTE_SOURCE).withProperties(
                PropertyFactory.lineColor(color),
                PropertyFactory.lineWidth(5f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            )
        )
    } else {
        source.setGeoJson(collection)
        style.getLayerAs<LineLayer>(ROUTE_LAYER)?.setProperties(PropertyFactory.lineColor(color))
    }
}

private fun renderStops(style: Style, stops: List<MapStop>, registeredColor: Int, pendingColor: Int) {
    val collection = FeatureCollection.fromFeatures(
        stops.map { stop ->
            Feature.fromGeometry(Point.fromLngLat(stop.location.lng, stop.location.lat)).apply {
                addStringProperty(PROP_ORDER, stop.order.toString())
                addBooleanProperty(PROP_REGISTERED, stop.registered)
            }
        }
    )
    val circleColor = Expression.switchCase(
        Expression.eq(Expression.get(PROP_REGISTERED), Expression.literal(true)),
        Expression.color(registeredColor),
        Expression.color(pendingColor),
    )
    val source = style.getSourceAs<GeoJsonSource>(STOPS_SOURCE)
    if (source == null) {
        style.addSource(GeoJsonSource(STOPS_SOURCE, collection))
        style.addLayer(
            CircleLayer(STOPS_CIRCLE_LAYER, STOPS_SOURCE).withProperties(
                PropertyFactory.circleRadius(11f),
                PropertyFactory.circleColor(circleColor),
                PropertyFactory.circleStrokeColor(android.graphics.Color.WHITE),
                PropertyFactory.circleStrokeWidth(2f),
            )
        )
        style.addLayer(
            SymbolLayer(STOPS_LABEL_LAYER, STOPS_SOURCE).withProperties(
                PropertyFactory.textField(Expression.get(PROP_ORDER)),
                // Fuente de los glifos de OpenFreeMap; con otro estilo sin ella se ven solo los círculos.
                PropertyFactory.textFont(arrayOf("Noto Sans Bold")),
                PropertyFactory.textSize(12f),
                PropertyFactory.textColor(android.graphics.Color.WHITE),
                PropertyFactory.textAllowOverlap(true),
                PropertyFactory.textIgnorePlacement(true),
            )
        )
    } else {
        source.setGeoJson(collection)
        style.getLayerAs<CircleLayer>(STOPS_CIRCLE_LAYER)?.setProperties(PropertyFactory.circleColor(circleColor))
    }
}

private fun renderCurrentPosition(style: Style, position: GeoPoint?, color: Int) {
    val collection = position?.let {
        FeatureCollection.fromFeature(Feature.fromGeometry(Point.fromLngLat(it.lng, it.lat)))
    } ?: FeatureCollection.fromFeatures(emptyList())
    val source = style.getSourceAs<GeoJsonSource>(ME_SOURCE)
    if (source == null) {
        style.addSource(GeoJsonSource(ME_SOURCE, collection))
        style.addLayer(
            CircleLayer(ME_LAYER, ME_SOURCE).withProperties(
                PropertyFactory.circleRadius(8f),
                PropertyFactory.circleColor(color),
                PropertyFactory.circleStrokeColor(android.graphics.Color.WHITE),
                PropertyFactory.circleStrokeWidth(3f),
            )
        )
    } else {
        source.setGeoJson(collection)
        style.getLayerAs<CircleLayer>(ME_LAYER)?.setProperties(PropertyFactory.circleColor(color))
    }
}

private fun fitCamera(map: MapLibreMap, points: List<GeoPoint>, paddingPx: Int) {
    val distinct = points.distinct()
    when {
        distinct.isEmpty() -> Unit
        distinct.size == 1 -> map.moveCamera(
            CameraUpdateFactory.newLatLngZoom(LatLng(distinct[0].lat, distinct[0].lng), SINGLE_POINT_ZOOM)
        )
        else -> {
            val bounds = LatLngBounds.Builder().apply { distinct.forEach { include(LatLng(it.lat, it.lng)) } }.build()
            map.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, paddingPx))
        }
    }
}

private val CameraPadding = 40.dp
private const val SINGLE_POINT_ZOOM = 15.0
private const val ROUTE_SOURCE = "route-source"
private const val ROUTE_LAYER = "route-layer"
private const val STOPS_SOURCE = "stops-source"
private const val STOPS_CIRCLE_LAYER = "stops-circle-layer"
private const val STOPS_LABEL_LAYER = "stops-label-layer"
private const val ME_SOURCE = "me-source"
private const val ME_LAYER = "me-layer"
private const val PROP_ORDER = "order"
private const val PROP_REGISTERED = "registered"
