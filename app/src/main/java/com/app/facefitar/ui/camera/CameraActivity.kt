package com.app.facefitar.ui.camera

import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.OrientationEventListener
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.app.facefitar.data.model.Filter
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraActivity : ComponentActivity() {
    private lateinit var cameraExecutor: ExecutorService
    private var previewView: PreviewView? = null
    private var overlayView: FaceOverlayView? = null
    private val viewModel: CameraViewModel by viewModels()
    private var orientationState = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val orientationListener = object : OrientationEventListener(this) {
            override fun onOrientationChanged(orientation: Int) {
                if (orientation == ORIENTATION_UNKNOWN) return
                val newOrientation = when (orientation) {
                    in 45..134 -> 270
                    in 135..224 -> 180
                    in 225..314 -> 90
                    else -> 0
                }
                if (newOrientation != orientationState.intValue) {
                    orientationState.intValue = newOrientation
                }
            }
        }
        orientationListener.enable()

        val requiredPermissions = mutableListOf(Manifest.permission.CAMERA).apply {
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }.toTypedArray()

        if (allPermissionsGranted(requiredPermissions)) startCamera()
        else requestPermissionLauncher.launch(requiredPermissions)

        cameraExecutor = Executors.newSingleThreadExecutor()
    }

    private val requestPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
        if (permissions.all { it.value }) startCamera()
        else { Toast.makeText(this, "Permissions required", Toast.LENGTH_SHORT).show(); finish() }
    }

    private fun allPermissionsGranted(permissions: Array<String>) = permissions.all {
        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
    }

    private fun startCamera() {
        setContent { MaterialTheme { CameraPreviewScreen(viewModel) } }
    }

    private fun captureWithFilter() {
        val preview = previewView ?: return
        val overlay = overlayView ?: return
        val bitmap = preview.bitmap ?: return
        val mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutableBitmap)
        overlay.drawFilters(canvas, mutableBitmap.width.toFloat(), mutableBitmap.height.toFloat())
        
        viewModel.onCaptureStarted()
        saveBitmapToGallery(mutableBitmap)
    }

    private fun saveBitmapToGallery(bitmap: Bitmap) {
        val name = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(System.currentTimeMillis())
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FaceFitAR")
        }
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        if (uri != null) {
            contentResolver.openOutputStream(uri).use { out ->
                if (out != null) {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out)
                    runOnUiThread {
                        Toast.makeText(this, "Photo saved!", Toast.LENGTH_SHORT).show()
                        viewModel.onCaptureFinished(uri)
                    }
                } else {
                    runOnUiThread { viewModel.onCaptureFinished(null) }
                }
            }
        } else {
            runOnUiThread { viewModel.onCaptureFinished(null) }
        }
    }

    @Composable
    fun CameraPreviewScreen(viewModel: CameraViewModel) {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        
        val filters by viewModel.filters.collectAsState()
        val selectedFilter by viewModel.selectedFilter.collectAsState()
        val detectedFaces by viewModel.detectedFaces.collectAsState()
        val imageRotation by viewModel.imageRotation.collectAsState()
        val imageDimensions by viewModel.imageDimensions.collectAsState()
        val lastCapturedUri by viewModel.lastCapturedUri.collectAsState()
        
        var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_FRONT) }
        val uiRotation by animateFloatAsState(targetValue = orientationState.intValue.toFloat())

        Box(modifier = Modifier.fillMaxSize()) {
            // Camera Preview Layer - Recreates on lens switch
            key(lensFacing) {
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).also { view ->
                            previewView = view
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                            cameraProviderFuture.addListener({
                                try {
                                    val cameraProvider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = view.surfaceProvider
                                    }
                                    val imageAnalyzer = ImageAnalysis.Builder()
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build().also {
                                            it.setAnalyzer(cameraExecutor, FaceAnalyzer { faces, rotation, width, height ->
                                                viewModel.onFacesDetected(faces, rotation, width, height)
                                            })
                                        }
                                    val cameraSelector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                                    cameraProvider.unbindAll()
                                    cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageAnalyzer)
                                    Log.d("CameraActivity", "Successfully bound lens: $lensFacing")
                                } catch (e: Exception) {
                                    Log.e("CameraActivity", "Camera binding failed", e)
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // AR Overlay Layer
            AndroidView(
                factory = { ctx ->
                    FaceOverlayView(ctx).also { overlayView = it }
                },
                modifier = Modifier.fillMaxSize(),
                update = { view ->
                    view.updateFaces(
                        detectedFaces, 
                        imageDimensions.first, 
                        imageDimensions.second, 
                        selectedFilter.id, 
                        imageRotation,
                        lensFacing == CameraSelector.LENS_FACING_FRONT
                    )
                }
            )

            // UI Layer
            Box(modifier = Modifier.fillMaxSize()) {
                
                // Top Right: Settings Button
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 48.dp, end = 24.dp)
                ) {
                    IconButton(
                        onClick = {
                            context.startActivity(Intent(context, SettingsActivity::class.java))
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp).rotate(uiRotation)
                        )
                    }
                }

                // Bottom Center: Capture & Filters
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LazyRow(
                        modifier = Modifier.padding(bottom = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        items(filters) { filter ->
                            FilterCircle(
                                filter = filter, 
                                isSelected = filter == selectedFilter, 
                                rotation = uiRotation, 
                                onClick = { viewModel.onFilterSelected(filter) }
                            )
                        }
                    }
                    IconButton(
                        onClick = { captureWithFilter() },
                        modifier = Modifier
                            .size(80.dp)
                            .rotate(uiRotation)
                            .background(Color.White.copy(alpha = 0.5f), CircleShape)
                            .border(4.dp, Color.White, CircleShape)
                    ) {
                        Icon(imageVector = Icons.Default.CameraAlt, contentDescription = "Capture", modifier = Modifier.size(40.dp), tint = Color.Black)
                    }
                }

                // Bottom Left: Gallery Thumbnail
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 24.dp, bottom = 48.dp)
                ) {
                    IconButton(
                        onClick = {
                            lastCapturedUri?.let { uri ->
                                val intent = Intent(context, PreviewActivity::class.java).apply {
                                    putExtra("image_uri", uri.toString())
                                }
                                context.startActivity(intent)
                            }
                        },
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                            .border(2.dp, Color.White, CircleShape)
                    ) {
                        if (lastCapturedUri != null) {
                            AsyncImage(
                                model = lastCapturedUri,
                                contentDescription = "Recent photo",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery", tint = Color.White)
                        }
                    }
                }

                // Bottom Right: Camera Switch Button
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 24.dp, bottom = 48.dp)
                ) {
                    IconButton(
                        onClick = {
                            Log.d("CameraActivity", "Switch button clicked")
                            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                                CameraSelector.LENS_FACING_BACK
                            } else {
                                CameraSelector.LENS_FACING_FRONT
                            }
                            Toast.makeText(context, "Switching camera...", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .size(64.dp)
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                            .border(2.dp, Color.White, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FlipCameraAndroid,
                            contentDescription = "Switch Camera",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp).rotate(uiRotation)
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun FilterCircle(filter: Filter, isSelected: Boolean, rotation: Float, onClick: () -> Unit) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally, 
            modifier = Modifier.padding(horizontal = 8.dp).rotate(rotation).clickable { onClick() }
        ) {
            Box(modifier = Modifier.size(60.dp).clip(CircleShape).background(if (isSelected) filter.tint.copy(alpha = 0.2f) else Color.Transparent).border(width = if (isSelected) 3.dp else 1.dp, color = if (isSelected) Color.White else Color.White.copy(alpha = 0.5f), shape = CircleShape), contentAlignment = Alignment.Center) {
                Icon(imageVector = filter.icon, contentDescription = filter.name, tint = if (isSelected) filter.tint else Color.White, modifier = Modifier.size(32.dp))
            }
            Text(text = filter.name, style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(top = 4.dp))
        }
    }
}
