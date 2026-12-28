package com.obsidian.launcher.services

import android.annotation.SuppressLint
import android.content.Context
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.common.MlKitException
import com.google.mlkit.common.sdkinternal.MlKitContext
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.Executors

enum class AntiPeekMode {
    OLED_SHIELD,
    LOCK_SCREEN
}

class AntiPeekAnalyzer(
    private val context: Context,
    private val onPeekDetected: () -> Unit
) {
    private val appContext = context.applicationContext
    private val executor = Executors.newSingleThreadExecutor()

    @Volatile
    private var detector: FaceDetector? = null

    @Volatile
    private var mlKitUnavailable = false

    private var cameraProvider: ProcessCameraProvider? = null
    private var lastAnalyzedMs = 0L

    private fun getOrInitDetector(): FaceDetector? {
        detector?.let { return it }
        if (mlKitUnavailable) return null
        return synchronized(this) {
            detector?.let { return@synchronized it }
            if (mlKitUnavailable) return@synchronized null
            runCatching {
                MlKitContext.initializeIfNeeded(appContext)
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

    @SuppressLint("UnsafeOptInUsageError")
    fun start(lifecycleOwner: LifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            val provider = runCatching { future.get() }.getOrNull() ?: return@addListener
            cameraProvider = provider

            val resolutionSelector = ResolutionSelector.Builder()
                .setResolutionStrategy(
                    ResolutionStrategy(
                        Size(480, 360),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                    )
                )
                .build()

            val analysis = ImageAnalysis.Builder()
                .setResolutionSelector(resolutionSelector)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            analysis.setAnalyzer(executor) { imageProxy ->
                val now = System.currentTimeMillis()
                if (now - lastAnalyzedMs < 1200L) {
                    imageProxy.close()
                    return@setAnalyzer
                }
                lastAnalyzedMs = now

                val mediaImage = imageProxy.image
                if (mediaImage == null) {
                    imageProxy.close()
                    return@setAnalyzer
                }

                val activeDetector = getOrInitDetector()
                if (activeDetector == null) {
                    imageProxy.close()
                    return@setAnalyzer
                }

                val inputImage = InputImage.fromMediaImage(
                    mediaImage,
                    imageProxy.imageInfo.rotationDegrees
                )
                activeDetector.process(inputImage)
                    .addOnSuccessListener { faces ->
                        val maxRatio = faces.maxOfOrNull {
                            it.boundingBox.width().toFloat() / inputImage.width.toFloat().coerceAtLeast(1f)
                        } ?: 0f
                        EyeDistanceGuard.evaluateFaceWidthRatio(maxRatio)
                        if (faces.size >= 2) {
                            onPeekDetected()
                        }
                    }
                    .addOnCompleteListener {
                        imageProxy.close()
                    }
            }

            runCatching {
                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    analysis
                )
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun stop() {
        runCatching { cameraProvider?.unbindAll() }
    }

    fun release() {
        stop()
        runCatching { detector?.close() }
        detector = null
        executor.shutdown()
    }
}
