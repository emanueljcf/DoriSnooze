package com.emanuel.dorisnooze.tasks

import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions

private const val MIN_AREA_RATIO = 0.12f

@androidx.annotation.OptIn(ExperimentalGetImage::class)
private class ObjectHuntAnalyzer(private val onDetected: (Boolean) -> Unit) : ImageAnalysis.Analyzer {
    private val detector = ObjectDetection.getClient(
        ObjectDetectorOptions.Builder()
            .setDetectorMode(ObjectDetectorOptions.STREAM_MODE)
            .enableMultipleObjects()
            .build(),
    )

    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        val frameArea = (imageProxy.width * imageProxy.height).toFloat()
        detector.process(image)
            .addOnSuccessListener { objects ->
                val found = objects.any { obj ->
                    val box = obj.boundingBox
                    (box.width().toFloat() * box.height().toFloat()) / frameArea > MIN_AREA_RATIO
                }
                onDetected(found)
            }
            .addOnCompleteListener { imageProxy.close() }
    }
}

@Composable
fun ObjectHuntTaskScreen(holdSeconds: Int, onCompleted: () -> Unit) {
    var heldMs by remember { mutableFloatStateOf(0f) }
    var lastFrameTime by remember { mutableFloatStateOf(0f) }
    val onCompletedState = rememberUpdatedState(onCompleted)
    val targetMs = (holdSeconds.coerceAtLeast(1) * 1000).toFloat()

    val analyzer = remember {
        ObjectHuntAnalyzer { found ->
            val now = System.currentTimeMillis().toFloat()
            val delta = if (lastFrameTime == 0f) 0f else (now - lastFrameTime).coerceAtMost(500f)
            lastFrameTime = now
            heldMs = if (found) (heldMs + delta).coerceAtMost(targetMs) else 0f
            if (heldMs >= targetMs) onCompletedState.value()
        }
    }

    CameraPermissionGate {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Aponta a câmara a um objeto qualquer perto de ti", style = MaterialTheme.typography.titleMedium)
                LinearProgressIndicator(progress = { heldMs / targetMs }, modifier = Modifier.fillMaxWidth())
            }
            Box(modifier = Modifier.fillMaxSize()) {
                CameraXView(modifier = Modifier.fillMaxSize(), analyzer = analyzer)
            }
        }
    }
}
