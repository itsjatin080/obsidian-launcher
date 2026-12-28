package com.obsidian.launcher.services

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.common.sdkinternal.MlKitContext
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executors

@Immutable
data class CameraDebugState(
    val isCameraActive: Boolean = false,
    val permissionGranted: Boolean = false,
    val lastError: String? = null,
    val faceCount: Int = 0,
    val maxFaceWidthRatio: Float = 0f,
    val modelLoaded: Boolean = false
)

object ObsidianCameraHub {
    private val _state = MutableStateFlow(CameraDebugState())
    val state: StateFlow<CameraDebugState> = _state.asStateFlow()

    private val executor = Executors.newSingleThreadExecutor()

    @Volatile
    private var detector: FaceDetector? = null

    @Volatile
    private var mlKitUnavailable = false

    private fun getOrInitDetector(context: Context): FaceDetector? {
        detector?.let { return it }
        if (mlKitUnavailable) return null
        return synchronized(this) {
            detector?.let { return@synchronized it }
            if (mlKitUnavailable) return@synchronized null
            runCatching {
                MlKitContext.initializeIfNeeded(context.applicationContext)
                FaceDetection.getClient(
                    FaceDetectorOptions.Builder()
                        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                        .build()
                ).also { detector = it }
            }.onFailure {
                mlKitUnavailable = true
            }.getOrNull()
        }
    }

    private var cameraProvider: ProcessCameraProvider? = null
    private var lastAnalyzedMs = 0L

    fun checkModelAndPermission(context: Context) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        val hasTflite = runCatching {
            context.assets.open("mobilefacenet.tflite").use { true }
        }.getOrDefault(false)
        _state.value = _state.value.copy(permissionGranted = granted, modelLoaded = hasTflite)
    }

    @SuppressLint("UnsafeOptInUsageError")
    fun start(context: Context, lifecycleOwner: LifecycleOwner, onPeekDetected: () -> Unit = {}) {
        checkModelAndPermission(context)
        if (!_state.value.permissionGranted) {
            _state.value = _state.value.copy(isCameraActive = false, lastError = "Camera permission required")
            return
        }
        val safeMode = context.getSharedPreferences("obsidian_crash", Context.MODE_PRIVATE)
            .getBoolean("safe_mode", false)
        if (safeMode || GameModeRepository.isGameActive.value) {
            stop()
            return
        }

        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            val provider = runCatching { future.get() }.getOrNull()
            if (provider == null) {
                _state.value = _state.value.copy(isCameraActive = false, lastError = "CameraProvider unavailable")
                return@addListener
            }
            cameraProvider = provider

            val resSelector = ResolutionSelector.Builder()
                .setResolutionStrategy(
                    ResolutionStrategy(
                        Size(480, 360),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                    )
                )
                .build()

            val analysis = ImageAnalysis.Builder()
                .setResolutionSelector(resSelector)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            analysis.setAnalyzer(executor) { imageProxy ->
                val now = System.currentTimeMillis()
                if (now - lastAnalyzedMs < 900L) {
                    imageProxy.close()
                    return@setAnalyzer
                }
                lastAnalyzedMs = now

                val mediaImage = imageProxy.image
                if (mediaImage == null) {
                    imageProxy.close()
                    return@setAnalyzer
                }

                val activeDetector = getOrInitDetector(context)
                if (activeDetector == null) {
                    imageProxy.close()
                    return@setAnalyzer
                }
                val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                activeDetector.process(inputImage)
                    .addOnSuccessListener { faces ->
                        val frameDim = minOf(inputImage.width, inputImage.height).toFloat().coerceAtLeast(1f)
                        val maxRatio = faces.maxOfOrNull {
                            it.boundingBox.width().toFloat() / frameDim
                        } ?: 0f
                        _state.value = _state.value.copy(
                            isCameraActive = true,
                            lastError = null,
                            faceCount = faces.size,
                            maxFaceWidthRatio = maxRatio
                        )
                        EyeDistanceGuard.evaluateFaceWidthRatio(maxRatio)
                        if (faces.size >= 2) onPeekDetected()
                    }
                    .addOnFailureListener { e ->
                        _state.value = _state.value.copy(lastError = e.message)
                    }
                    .addOnCompleteListener {
                        imageProxy.close()
                    }
            }

            runCatching {
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, analysis)
                _state.value = _state.value.copy(isCameraActive = true, lastError = null)
            }.onFailure { e ->
                _state.value = _state.value.copy(isCameraActive = false, lastError = e.message)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun stop() {
        runCatching { cameraProvider?.unbindAll() }
        _state.value = _state.value.copy(isCameraActive = false, faceCount = 0, maxFaceWidthRatio = 0f)
    }
}
