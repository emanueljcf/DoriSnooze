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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.emanuel.dorisnooze.data.labelDisplayName
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions

private const val CONFIDENCE_THRESHOLD = 0.6f

@androidx.annotation.OptIn(ExperimentalGetImage::class)
private class ObjectLabelAnalyzer(private val onLabels: (List<String>) -> Unit) : ImageAnalysis.Analyzer {
    private val labeler = ImageLabeling.getClient(
        ImageLabelerOptions.Builder().setConfidenceThreshold(CONFIDENCE_THRESHOLD).build(),
    )

    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        labeler.process(image)
            .addOnSuccessListener { labels -> onLabels(labels.map { it.text }) }
            .addOnCompleteListener { imageProxy.close() }
    }
}

@Composable
fun ObjectHuntTaskScreen(targetLabels: Set<String>, countRequired: Int, onCompleted: () -> Unit) {
    var found by remember { mutableStateOf(setOf<String>()) }
    var currentlySeen by remember { mutableStateOf<String?>(null) }
    val onCompletedState = rememberUpdatedState(onCompleted)
    val needed = countRequired.coerceIn(1, targetLabels.size.coerceAtLeast(1))

    val analyzer = remember {
        ObjectLabelAnalyzer { labels ->
            currentlySeen = labels.firstOrNull()
            val match = labels.firstOrNull { it in targetLabels && it !in found }
            if (match != null) {
                found = found + match
                if (found.size >= needed) onCompletedState.value()
            }
        }
    }

    CameraPermissionGate {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Encontra $needed objetos diferentes", style = MaterialTheme.typography.titleMedium)
                Text("${found.size} / $needed encontrados")
                if (found.isNotEmpty()) {
                    Text(
                        "Já encontrados: " + found.joinToString(", ") { labelDisplayName(it) },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                currentlySeen?.let { Text("A ver: ${labelDisplayName(it)}", style = MaterialTheme.typography.labelSmall) }
                LinearProgressIndicator(progress = { found.size.toFloat() / needed }, modifier = Modifier.fillMaxWidth())
            }
            Box(modifier = Modifier.fillMaxSize()) {
                CameraXView(modifier = Modifier.fillMaxSize(), analyzer = analyzer)
            }
        }
    }
}
