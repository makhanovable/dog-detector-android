//package kz.sdu.dogdetector
//
//import android.Manifest
//import android.content.Context
//import android.content.pm.PackageManager
//import android.graphics.Paint
//import android.os.Bundle
//import androidx.activity.ComponentActivity
//import androidx.activity.compose.setContent
//import androidx.activity.enableEdgeToEdge
//import androidx.activity.compose.rememberLauncherForActivityResult
//import androidx.activity.result.contract.ActivityResultContracts
//import androidx.annotation.OptIn
//import androidx.camera.core.CameraSelector
//import androidx.camera.core.ExperimentalGetImage
//import androidx.camera.core.ImageAnalysis
//import androidx.camera.core.ImageProxy
//import androidx.camera.core.Preview as CameraPreview
//import androidx.camera.lifecycle.ProcessCameraProvider
//import androidx.camera.view.PreviewView
//import androidx.compose.foundation.Canvas
//import androidx.compose.foundation.background
//import androidx.compose.foundation.layout.*
//import androidx.compose.material3.MaterialTheme
//import androidx.compose.material3.Scaffold
//import androidx.compose.material3.Surface
//import androidx.compose.material3.Text
//import androidx.compose.runtime.*
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.geometry.Rect
//import androidx.compose.ui.geometry.Offset
//import androidx.compose.ui.geometry.Size
//import androidx.compose.ui.graphics.Color
//import androidx.compose.ui.graphics.drawscope.Stroke
//import androidx.compose.ui.graphics.nativeCanvas
//import androidx.compose.ui.platform.LocalContext
//import androidx.compose.ui.platform.LocalLifecycleOwner
//import androidx.compose.ui.tooling.preview.Preview
//import androidx.compose.ui.unit.dp
//import androidx.compose.ui.viewinterop.AndroidView
//import androidx.core.content.ContextCompat
//import androidx.lifecycle.LifecycleOwner
//import com.google.mlkit.vision.common.InputImage
//import com.google.mlkit.vision.objects.DetectedObject
//import com.google.mlkit.vision.objects.ObjectDetection
//import com.google.mlkit.vision.objects.ObjectDetector
//import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
//import kz.sdu.dogdetector.ui.theme.DogDetectorTheme
//import java.util.concurrent.ExecutorService
//import java.util.concurrent.Executors
//
//data class DetectedItem(
//    val rect: Rect,
//    val label: String
//)
//
//class MainActivity : ComponentActivity() {
//
//    private lateinit var cameraExecutor: ExecutorService
//
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//        enableEdgeToEdge()
//
//        cameraExecutor = Executors.newSingleThreadExecutor()
//
//        setContent {
//            DogDetectorTheme {
//                Surface(
//                    modifier = Modifier.fillMaxSize(),
//                    color = MaterialTheme.colorScheme.background
//                ) {
//                    DogDetectorApp(cameraExecutor = cameraExecutor)
//                }
//            }
//        }
//    }
//
//    override fun onDestroy() {
//        super.onDestroy()
//        if (::cameraExecutor.isInitialized) {
//            cameraExecutor.shutdown()
//        }
//    }
//}
//
//@Composable
//fun DogDetectorApp(cameraExecutor: ExecutorService) {
//    val context = LocalContext.current
//
//    var hasCameraPermission by remember {
//        mutableStateOf(
//            ContextCompat.checkSelfPermission(
//                context,
//                Manifest.permission.CAMERA
//            ) == PackageManager.PERMISSION_GRANTED
//        )
//    }
//
//    // Правильный способ запросить разрешение в Compose
//    val permissionLauncher = rememberLauncherForActivityResult(
//        contract = ActivityResultContracts.RequestPermission()
//    ) { granted ->
//        hasCameraPermission = granted
//    }
//
//    LaunchedEffect(Unit) {
//        if (!hasCameraPermission) {
//            permissionLauncher.launch(Manifest.permission.CAMERA)
//        }
//    }
//
//    Scaffold { innerPadding ->
//        Box(
//            modifier = Modifier
//                .fillMaxSize()
//                .padding(innerPadding)
//        ) {
//            if (hasCameraPermission) {
//                DogCameraScreen(
//                    modifier = Modifier.fillMaxSize(),
//                    cameraExecutor = cameraExecutor
//                )
//            } else {
//                Box(
//                    modifier = Modifier.fillMaxSize(),
//                    contentAlignment = Alignment.Center
//                ) {
//                    Text("Нет доступа к камере")
//                }
//            }
//        }
//    }
//}
//
//@Composable
//fun DogCameraScreen(
//    modifier: Modifier = Modifier,
//    cameraExecutor: ExecutorService
//) {
//    val context = LocalContext.current
//    val lifecycleOwner = LocalLifecycleOwner.current as LifecycleOwner
//
//    var detectedItems by remember { mutableStateOf<List<DetectedItem>>(emptyList()) }
//
//    val objectDetector = remember {
//        val options = ObjectDetectorOptions.Builder()
//            .setDetectorMode(ObjectDetectorOptions.STREAM_MODE)
//            .enableMultipleObjects()
//            .enableClassification()
//            .build()
//        ObjectDetection.getClient(options)
//    }
//
//    Box(modifier = modifier) {
//        AndroidView(
//            modifier = Modifier.fillMaxSize(),
//            factory = { androidContext ->
//                val previewView = PreviewView(androidContext)
//                startCamera(
//                    context = androidContext,
//                    lifecycleOwner = lifecycleOwner,
//                    previewView = previewView,
//                    cameraExecutor = cameraExecutor,
//                    objectDetector = objectDetector,
//                    onObjectsDetected = { items ->
//                        detectedItems = items
//                    }
//                )
//                previewView
//            }
//        )
//
//        // Оверлей с рамками и подписями
//        Canvas(
//            modifier = Modifier.fillMaxSize()
//        ) {
//            detectedItems.forEach { item ->
//                val rect = item.rect
//
//                // Рамка
//                drawRect(
//                    color = Color.Green,
//                    topLeft = Offset(rect.left, rect.top),
//                    size = Size(rect.width, rect.height),
//                    style = Stroke(width = 4f)
//                )
//
//                // Текст (лейбл) — через nativeCanvas, чтобы не мудрить с TextMeasurer
//                drawContext.canvas.nativeCanvas.apply {
//                    val paint = Paint().apply {
//                        color = android.graphics.Color.GREEN
//                        textSize = 40f
//                        isAntiAlias = true
//                    }
//                    drawText(
//                        item.label,
//                        rect.left,
//                        rect.top - 10f,
//                        paint
//                    )
//                }
//            }
//        }
//
//        // Просто инфо по количеству объектов (можно убрать)
//        Box(
//            modifier = Modifier
//                .fillMaxWidth()
//                .padding(16.dp),
//            contentAlignment = Alignment.TopCenter
//        ) {
//            Text(
//                text = "Найдено объектов: ${detectedItems.size}",
//                color = Color.White,
//                style = MaterialTheme.typography.titleMedium,
//                modifier = Modifier
//                    .background(Color.Black.copy(alpha = 0.5f))
//                    .padding(horizontal = 16.dp, vertical = 8.dp)
//            )
//        }
//    }
//}
//
//@OptIn(ExperimentalGetImage::class)
//private fun startCamera(
//    context: Context,
//    lifecycleOwner: LifecycleOwner,
//    previewView: PreviewView,
//    cameraExecutor: ExecutorService,
//    objectDetector: ObjectDetector,
//    onObjectsDetected: (List<DetectedItem>) -> Unit
//) {
//    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
//
//    cameraProviderFuture.addListener({
//        val cameraProvider = cameraProviderFuture.get()
//
//        val preview = CameraPreview.Builder()
//            .build()
//            .also {
//                it.setSurfaceProvider(previewView.surfaceProvider)
//            }
//
//        val analysis = ImageAnalysis.Builder()
//            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
//            .build()
//
//        analysis.setAnalyzer(cameraExecutor) { imageProxy: ImageProxy ->
//            val mediaImage = imageProxy.image
//            if (mediaImage != null) {
//                val inputImage = InputImage.fromMediaImage(
//                    mediaImage,
//                    imageProxy.imageInfo.rotationDegrees
//                )
//
//                objectDetector.process(inputImage)
//                    .addOnSuccessListener { objects: List<DetectedObject> ->
//                        val viewWidth = previewView.width.toFloat()
//                        val viewHeight = previewView.height.toFloat()
//
//                        if (viewWidth == 0f || viewHeight == 0f) {
//                            onObjectsDetected(emptyList())
//                            return@addOnSuccessListener
//                        }
//
//                        val imageWidth = inputImage.width.toFloat()
//                        val imageHeight = inputImage.height.toFloat()
//
//                        val scaleX = viewWidth / imageWidth
//                        val scaleY = viewHeight / imageHeight
//
//                        val items = objects.map { obj ->
//                            val box = obj.boundingBox
//
//                            val left = box.left * scaleX
//                            val top = box.top * scaleY
//                            val right = box.right * scaleX
//                            val bottom = box.bottom * scaleY
//
//                            val rect = Rect(
//                                left = left,
//                                top = top,
//                                right = right,
//                                bottom = bottom
//                            )
//
//                            val label = obj.labels.firstOrNull()?.text ?: "Unknown"
//
//                            DetectedItem(rect = rect, label = label)
//                        }
//
//                        onObjectsDetected(items)
//                    }
//                    .addOnFailureListener {
//                        onObjectsDetected(emptyList())
//                    }
//                    .addOnCompleteListener {
//                        imageProxy.close()
//                    }
//            } else {
//                imageProxy.close()
//            }
//        }
//
//        try {
//            cameraProvider.unbindAll()
//            cameraProvider.bindToLifecycle(
//                lifecycleOwner,
//                CameraSelector.DEFAULT_BACK_CAMERA,
//                preview,
//                analysis
//            )
//        } catch (e: Exception) {
//            e.printStackTrace()
//        }
//    }, ContextCompat.getMainExecutor(context))
//}
//
//@Preview(showBackground = true)
//@Composable
//fun DogDetectorPreview() {
//    DogDetectorTheme {
//        Box(Modifier.fillMaxSize()) {
//            Text(
//                text = "Превью без камеры\n(в рантайме будет камера и рамки)",
//                modifier = Modifier.align(Alignment.Center)
//            )
//        }
//    }
//}
