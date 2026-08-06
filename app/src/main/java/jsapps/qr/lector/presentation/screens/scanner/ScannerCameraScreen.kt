package jsapps.qr.lector.presentation.screens.scanner

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Size
import android.widget.Toast
// Reemplaza el import de ui.geometry.Size por este:
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import jsapps.qr.lector.presentation.screens.scanner.ScannerState
import jsapps.qr.lector.presentation.screens.scanner.ScanViewModel


@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ScannerCameraScreen(viewModel: ScanViewModel, serviceId: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val uiState by viewModel.state.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val coarse = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        val fine = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        if (!coarse && !fine) {
            // Manejar caso donde el usuario denegó la ubicación
            Toast.makeText(context, "Se requiere ubicación para validar el QR", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    var flashEncendido by remember { mutableStateOf(false) }


    // 2. Launcher para solicitar el permiso nativo
    val solicitarPermisoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        hasCameraPermission = concedido
    }

    // Al entrar a la pantalla, si no tiene el permiso, lo pide automáticamente en ráfaga
    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            solicitarPermisoLauncher.launch(Manifest.permission.CAMERA)
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {

        if (hasCameraPermission) {
        // 1. La cámara siempre corre en el fondo
        CameraPreview(
            flashEnabled = flashEncendido,
            // Solo le pasamos datos al ViewModel si el estado es 'BuscandoQr'
            onBarcodeDetected = { codigo ->
                if (uiState is ScannerState.SearchingQR) {
                    viewModel.processQrCode(codigo, serviceId.toString())
                }
            }
        )

            ScannerOverlay(modifier = Modifier.fillMaxSize())

            IconButton(
            onClick = {
                if (uiState is ScannerState.ValidatingQR){

                }else{
                    onBack()
                }
            },
            modifier = Modifier
                .statusBarsPadding() // Evita que se encime con la barra de notificaciones
                .padding(16.dp)
                .align(Alignment.TopStart) // Lo alinea arriba a la izquierda
                .background(
                    color = Color.Black.copy(alpha = 0.5f), // Fondo semitransparente para que se vea sobre la cámara
                    shape = CircleShape
                )
        ) {
            Icon(
                imageVector = Icons.Default.Close, // Necesitas importar androidx.compose.material.icons.filled.Close
                contentDescription = "Salir del escáner",
                tint = Color.White
            )
        }

            IconButton(
                onClick = { flashEncendido = !flashEncendido },
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(16.dp)
                    .align(Alignment.TopEnd) // Arriba a la derecha
                    .background(
                        color = if (flashEncendido) Color.Yellow.copy(alpha = 0.8f)
                        else Color.Black.copy(alpha = 0.5f),
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = if (flashEncendido) Icons.Filled.FlashOff
                    else Icons.Default.FlashOff,
                    contentDescription = "Linterna",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

        // 2. Capa de Bloqueo y Loading (Servidor procesando)
        if (uiState is ScannerState.ValidatingQR) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f)), // Oscurece la cámara
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularWavyProgressIndicator(
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Validando con el servidor...", color = Color.White)
                }
            }
        }

        // 3. Capa de Resultado (Éxito o Error/BD Local)
            if (uiState is ScannerState.ScanResult) {
                val resultado = uiState as ScannerState.ScanResult

                // Definimos colores "Tonal" amigables
                val (containerColor, contentColor) = if (resultado.isValid) {
                    Color(0xFFEAF3DE) to Color(0xFF27500A) // Verde pastel / Verde oscuro
                } else {
                    Color(0xFFFCEBEB) to Color(0xFF791F1F) // Rojo pastel / Rojo oscuro
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.6f)), // Fondo oscurecido para resaltar la tarjeta
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier.padding(32.dp),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(horizontal = 40.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, // Centra horizontalmente
                            verticalArrangement = Arrangement.Center           // Centra verticalmente
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .background(contentColor.copy(alpha = 0.1f), CircleShape),
                                      contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (resultado.isValid) Icons.Default.Done
                                    else Icons.Default.Close,
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(40.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            Text(
                                text = if (resultado.isValid) resultado.message ?: "Válido" else "Error al registrar",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )

                            if (!resultado.isValid) {
                                Text(
                                    text = "El pasajero no pertenece a este servicio.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
    } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "No se puede escanear",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "La aplicación no puede ver nada porque no tiene acceso a la cámara. Es obligatorio concederlo para continuar.",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        // Si ya lo bloqueó del todo, este botón lo manda directo a Ajustes de la App
                        abrirAjustesDeLaApp(context)
                    }
                ) {
                    Text("Otorgar permiso desde Ajustes")
                }
            }
        }
        }
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
fun CameraPreview(modifier: Modifier = Modifier,
                  flashEnabled: Boolean,
                  onBarcodeDetected: (String) -> Unit) {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current

        // Configurar el escáner de ML Kit específicamente para códigos QR
        val options = remember {
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
        }
        val scanner = remember { BarcodeScanning.getClient(options) }

        // El puente entre las Views clásicas de Android y Jetpack Compose
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            },
            modifier = modifier.fillMaxSize(),
            update = { previewView ->
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()

                    // 1. Configurar la vista previa de la cámara
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }

                    // 2. Configurar el Analizador de imágenes (ML Kit)
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setTargetResolution(Size(1280, 720))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    imageAnalysis.setAnalyzer(ContextCompat.getMainExecutor(context)) { imageProxy ->
                        val mediaImage = imageProxy.image
                        if (mediaImage != null) {
                            val image = InputImage.fromMediaImage(
                                mediaImage,
                                imageProxy.imageInfo.rotationDegrees
                            )

                            scanner.process(image)
                                .addOnSuccessListener { barcodes ->
                                    // Si encuentra códigos, agarramos el primero que tenga texto
                                    barcodes.firstOrNull()?.rawValue?.let { qrTexto ->
                                        onBarcodeDetected(qrTexto)
                                    }
                                }
                                .addOnCompleteListener {
                                    // CRUCIAL: Siempre cerrar el frame para que CameraX mande el siguiente
                                    imageProxy.close()
                                }
                        } else {
                            imageProxy.close()
                        }
                    }

                    // Selector de cámara trasera
                    val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                    try {
                        // Desvincular cualquier uso previo antes de volver a vincular
                        cameraProvider.unbindAll()

                        val camera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            imageAnalysis
                        )
                        // Ligar la cámara al ciclo de vida de Compose

                        if (camera.cameraInfo.hasFlashUnit()) {
                            camera.cameraControl.enableTorch(flashEnabled)
                        }
                    } catch (exc: Exception) {
                        exc.printStackTrace()
                    }

                }, ContextCompat.getMainExecutor(context))
            }
        )

}

@Composable
fun ScannerOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val boxSize = width * 0.7f // El recuadro ocupará el 70% del ancho
        val left = (width - boxSize) / 2
        val top = (height - boxSize) / 2
        val cornerRadius = 24.dp.toPx()

        // 1. Dibujar el fondo oscuro en toda la pantalla
        drawRect(color = Color.Black.copy(alpha = 0.6f))

        // 2. "Cortar" el agujero central (Efecto mirilla)
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(left, top),
            size = ComposeSize(boxSize, boxSize),
            cornerRadius = CornerRadius(cornerRadius),
            blendMode = BlendMode.Clear
        )

        // 3. Dibujar el borde blanco redondeado
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(left, top),
            size = ComposeSize(boxSize, boxSize),
            cornerRadius = CornerRadius(cornerRadius),
            style = Stroke(width = 3.dp.toPx()) // Grosor de la línea
        )
    }
}
private fun abrirAjustesDeLaApp(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}