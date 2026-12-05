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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions

// Lowered from the generic image-labeling default (0.6) because we now gate matches on a
// foreground object actually being held up to the camera, which already cuts false positives.
private const val LABEL_CONFIDENCE_THRESHOLD = 0.5f

// A match only counts if some detected object's box covers at least this fraction of the frame,
// i.e. something is being held close/centered rather than the label coming from background clutter.
private const val MIN_OBJECT_AREA_FRACTION = 0.12f

// Require the same label on this many consecutive analyzed frames before accepting it, to smooth
// out single-frame misreads.
private const val CONFIRM_FRAMES_REQUIRED = 3

@androidx.annotation.OptIn(ExperimentalGetImage::class)
private class ObjectHuntAnalyzer(private val onCandidate: (String?) -> Unit) : ImageAnalysis.Analyzer {
    private val labeler = ImageLabeling.getClient(
        ImageLabelerOptions.Builder().setConfidenceThreshold(LABEL_CONFIDENCE_THRESHOLD).build(),
    )
    private val objectDetector = ObjectDetection.getClient(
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
        val frameArea = (image.width * image.height).toFloat()

        objectDetector.process(image)
            .addOnSuccessListener { detected ->
                val hasForegroundObject = detected.any { obj ->
                    val box = obj.boundingBox
                    (box.width() * box.height()).toFloat() / frameArea >= MIN_OBJECT_AREA_FRACTION
                }
                if (!hasForegroundObject) {
                    onCandidate(null)
                    imageProxy.close()
                    return@addOnSuccessListener
                }
                labeler.process(image)
                    .addOnSuccessListener { labels -> onCandidate(labels.firstOrNull()?.text) }
                    .addOnFailureListener { onCandidate(null) }
                    .addOnCompleteListener { imageProxy.close() }
            }
            .addOnFailureListener {
                onCandidate(null)
                imageProxy.close()
            }
    }
}

@Composable
fun ObjectHuntTaskScreen(targetLabels: Set<String>, countRequired: Int, onCompleted: () -> Unit) {
    val needed = countRequired.coerceIn(1, targetLabels.size.coerceAtLeast(1))
    val sequence = remember { targetLabels.shuffled().take(needed) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var consecutiveMatches by remember { mutableIntStateOf(0) }
    var currentlySeen by remember { mutableStateOf<String?>(null) }
    val onCompletedState = rememberUpdatedState(onCompleted)

    fun advanceOrFinish() {
        consecutiveMatches = 0
        currentlySeen = null
        if (currentIndex >= sequence.lastIndex) {
            onCompletedState.value()
        } else {
            currentIndex++
        }
    }

    val analyzer = remember {
        ObjectHuntAnalyzer { label ->
            currentlySeen = label
            if (label != null && label == sequence.getOrNull(currentIndex)) {
                consecutiveMatches++
                if (consecutiveMatches >= CONFIRM_FRAMES_REQUIRED) advanceOrFinish()
            } else {
                consecutiveMatches = 0
            }
        }
    }

    CameraPermissionGate {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Mostra à câmara:", style = MaterialTheme.typography.titleMedium)
                Text(
                    labelDisplayName(sequence[currentIndex]),
                    style = MaterialTheme.typography.displaySmall,
                )
                Text("${currentIndex + 1} / ${sequence.size}")
                currentlySeen?.let {
                    Text("A ver: ${labelDisplayName(it)}", style = MaterialTheme.typography.labelSmall)
                }
                LinearProgressIndicator(
                    progress = { currentIndex.toFloat() / sequence.size },
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = { advanceOrFinish() }) {
                    Text("Saltar este objeto")
                }
            }
            Box(modifier = Modifier.fillMaxSize()) {
                CameraXView(modifier = Modifier.fillMaxSize(), analyzer = analyzer)
            }
        }
    }
}
