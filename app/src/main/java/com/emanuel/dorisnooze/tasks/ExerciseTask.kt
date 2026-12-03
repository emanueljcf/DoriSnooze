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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.emanuel.dorisnooze.data.ExerciseType
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import kotlin.math.abs
import kotlin.math.atan2

private const val CONTRACTED_ANGLE = 100f
private const val EXTENDED_ANGLE = 155f

private fun angleAt(a: PoseLandmark?, b: PoseLandmark?, c: PoseLandmark?): Float? {
    if (a == null || b == null || c == null) return null
    val angle1 = atan2(a.position.y - b.position.y, a.position.x - b.position.x)
    val angle2 = atan2(c.position.y - b.position.y, c.position.x - b.position.x)
    var degrees = Math.toDegrees((angle1 - angle2).toDouble()).toFloat()
    degrees = abs(degrees)
    if (degrees > 180f) degrees = 360f - degrees
    return degrees
}

private fun jointTriple(pose: Pose, type: ExerciseType): Triple<PoseLandmark?, PoseLandmark?, PoseLandmark?> =
    when (type) {
        ExerciseType.SQUAT -> Triple(
            pose.getPoseLandmark(PoseLandmark.LEFT_HIP),
            pose.getPoseLandmark(PoseLandmark.LEFT_KNEE),
            pose.getPoseLandmark(PoseLandmark.LEFT_ANKLE),
        )
        ExerciseType.PUSHUP -> Triple(
            pose.getPoseLandmark(PoseLandmark.LEFT_SHOULDER),
            pose.getPoseLandmark(PoseLandmark.LEFT_ELBOW),
            pose.getPoseLandmark(PoseLandmark.LEFT_WRIST),
        )
        ExerciseType.SITUP -> Triple(
            pose.getPoseLandmark(PoseLandmark.LEFT_SHOULDER),
            pose.getPoseLandmark(PoseLandmark.LEFT_HIP),
            pose.getPoseLandmark(PoseLandmark.LEFT_KNEE),
        )
    }

@androidx.annotation.OptIn(ExperimentalGetImage::class)
private class ExerciseAnalyzer(
    private val exerciseType: ExerciseType,
    private val onAngle: (Float?) -> Unit,
) : ImageAnalysis.Analyzer {
    private val detector = PoseDetection.getClient(
        PoseDetectorOptions.Builder().setDetectorMode(PoseDetectorOptions.STREAM_MODE).build(),
    )

    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        detector.process(image)
            .addOnSuccessListener { pose ->
                val (a, b, c) = jointTriple(pose, exerciseType)
                onAngle(angleAt(a, b, c))
            }
            .addOnCompleteListener { imageProxy.close() }
    }
}

@Composable
fun ExerciseTaskScreen(exerciseType: ExerciseType, reps: Int, onCompleted: () -> Unit) {
    var count by remember { mutableIntStateOf(0) }
    var contracted by remember { mutableStateOf(false) }
    val onCompletedState = rememberUpdatedState(onCompleted)

    val analyzer = remember {
        ExerciseAnalyzer(exerciseType) { angle ->
            if (angle != null) {
                if (!contracted && angle < CONTRACTED_ANGLE) {
                    contracted = true
                } else if (contracted && angle > EXTENDED_ANGLE) {
                    contracted = false
                    count++
                    if (count >= reps) onCompletedState.value()
                }
            }
        }
    }

    val label = when (exerciseType) {
        ExerciseType.SQUAT -> "Agachamentos"
        ExerciseType.PUSHUP -> "Flexões"
        ExerciseType.SITUP -> "Abdominais"
    }

    CameraPermissionGate {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Afasta o telemóvel para o corpo inteiro aparecer", style = MaterialTheme.typography.bodyMedium)
                Text("$label: $count / $reps", style = MaterialTheme.typography.titleLarge)
                LinearProgressIndicator(progress = { (count.toFloat() / reps).coerceIn(0f, 1f) })
            }
            Box(modifier = Modifier.fillMaxSize()) {
                CameraXView(modifier = Modifier.fillMaxSize(), useFrontCamera = true, analyzer = analyzer)
            }
        }
    }
}
