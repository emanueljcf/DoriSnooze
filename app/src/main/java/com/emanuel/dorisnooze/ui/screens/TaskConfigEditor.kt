package com.emanuel.dorisnooze.ui.screens

import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.emanuel.dorisnooze.data.ExerciseType
import com.emanuel.dorisnooze.data.OBJECT_HUNT_CATALOG
import com.emanuel.dorisnooze.data.TaskConfig
import com.emanuel.dorisnooze.tasks.CameraPermissionGate
import com.emanuel.dorisnooze.tasks.CameraXView
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.io.File

private fun defaultConfigFor(label: String): TaskConfig = when (label) {
    "math" -> TaskConfig.Math()
    "memory" -> TaskConfig.Memory()
    "shake" -> TaskConfig.Shake()
    "type" -> TaskConfig.TypeSentence()
    "qr" -> TaskConfig.QrScan(targetCode = "")
    "photo" -> TaskConfig.Photo()
    "exercise" -> TaskConfig.Exercise(ExerciseType.SQUAT)
    "bed" -> TaskConfig.BedMade()
    else -> TaskConfig.ObjectHunt()
}

@Composable
fun TaskConfigEditor(tasks: List<TaskConfig>, onChange: (List<TaskConfig>) -> Unit) {
    var showAddMenu by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Tarefas para desligar", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp))

        tasks.forEachIndexed { index, task ->
            TaskConfigCard(
                task = task,
                onChange = { updated -> onChange(tasks.toMutableList().also { it[index] = updated }) },
                onRemove = { onChange(tasks.toMutableList().also { it.removeAt(index) }) },
            )
        }

        Box {
            OutlinedButton(onClick = { showAddMenu = true }) { Text("+ Adicionar tarefa") }
            DropdownMenu(expanded = showAddMenu, onDismissRequest = { showAddMenu = false }) {
                val options = listOf(
                    "math" to "Matemática", "memory" to "Jogo da memória", "shake" to "Abanar",
                    "type" to "Escrever frase", "qr" to "Scan de código", "photo" to "Foto de um local",
                    "exercise" to "Exercício físico", "bed" to "Fazer a cama", "objecthunt" to "Caça aos objetos",
                )
                options.forEach { (key, display) ->
                    DropdownMenuItem(text = { Text(display) }, onClick = {
                        onChange(tasks + defaultConfigFor(key))
                        showAddMenu = false
                    })
                }
            }
        }
    }
}

@Composable
private fun TaskConfigCard(task: TaskConfig, onChange: (TaskConfig) -> Unit, onRemove: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(task.label, style = MaterialTheme.typography.titleSmall)
                IconButton(onClick = onRemove) { Icon(Icons.Filled.Delete, contentDescription = "Remover") }
            }

            when (task) {
                is TaskConfig.Math -> DifficultySlider(task.difficulty, 1, 5) { onChange(task.copy(difficulty = it)) }
                is TaskConfig.Memory -> DifficultySlider(task.sequenceLength, 3, 8) { onChange(task.copy(sequenceLength = it)) }
                is TaskConfig.Shake -> DifficultySlider(task.shakesRequired, 5, 60, step = 5) { onChange(task.copy(shakesRequired = it)) }
                is TaskConfig.TypeSentence -> DifficultySlider(task.difficulty, 1, 2) { onChange(task.copy(difficulty = it)) }
                is TaskConfig.QrScan -> QrScanConfigEditor(task, onChange)
                is TaskConfig.Photo -> ReferencePhotoConfigEditor(task.referencePhotoPath) { onChange(task.copy(referencePhotoPath = it)) }
                is TaskConfig.BedMade -> ReferencePhotoConfigEditor(task.referencePhotoPath) { onChange(task.copy(referencePhotoPath = it)) }
                is TaskConfig.Exercise -> {
                    ExerciseTypePicker(task.exerciseType) { onChange(task.copy(exerciseType = it)) }
                    DifficultySlider(task.reps, 5, 40, step = 5, label = "Repetições") { onChange(task.copy(reps = it)) }
                }
                is TaskConfig.ObjectHunt -> ObjectHuntConfigEditor(task, onChange)
            }
        }
    }
}

@Composable
private fun DifficultySlider(value: Int, min: Int, max: Int, step: Int = 1, label: String = "Dificuldade", onChange: (Int) -> Unit) {
    Column {
        Text("$label: $value")
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange((it.toInt() / step) * step) },
            valueRange = min.toFloat()..max.toFloat(),
            steps = ((max - min) / step - 1).coerceAtLeast(0),
        )
    }
}

@Composable
private fun ObjectHuntConfigEditor(task: TaskConfig.ObjectHunt, onChange: (TaskConfig) -> Unit) {
    Column {
        DifficultySlider(task.countRequired, 1, 10, label = "Quantos objetos encontrar") { onChange(task.copy(countRequired = it)) }
        Text(
            "Objetos à escolha (${task.targetLabels.size} selecionados)",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
        )
        OBJECT_HUNT_CATALOG.forEach { (englishLabel, displayName) ->
            val selected = englishLabel in task.targetLabels
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = selected,
                    onCheckedChange = {
                        val updated = task.targetLabels.toMutableSet()
                        if (selected) updated.remove(englishLabel) else updated.add(englishLabel)
                        onChange(task.copy(targetLabels = updated))
                    },
                )
                Text(displayName)
            }
        }
    }
}

@Composable
private fun ExerciseTypePicker(selected: ExerciseType, onSelect: (ExerciseType) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ExerciseType.entries.forEach { type ->
            val label = when (type) {
                ExerciseType.SQUAT -> "Agachamentos"
                ExerciseType.PUSHUP -> "Flexões"
                ExerciseType.SITUP -> "Abdominais"
            }
            if (type == selected) {
                Button(onClick = { onSelect(type) }) { Text(label) }
            } else {
                OutlinedButton(onClick = { onSelect(type) }) { Text(label) }
            }
        }
    }
}

@Composable
private fun QrScanConfigEditor(task: TaskConfig.QrScan, onChange: (TaskConfig) -> Unit) {
    var scanning by remember { mutableStateOf(false) }

    Column {
        Text(if (task.targetCode.isBlank()) "Nenhum código guardado" else "Código guardado ✓")
        OutlinedButton(onClick = { scanning = true }) { Text("Scanear código de referência") }
    }

    if (scanning) {
        AlertDialog(
            onDismissRequest = { scanning = false },
            title = { Text("Aponta à câmara o código que vais usar") },
            text = {
                CameraPermissionGate {
                    Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                        val analyzer = remember {
                            SingleShotBarcodeAnalyzer { code ->
                                onChange(task.copy(targetCode = code))
                                scanning = false
                            }
                        }
                        CameraXView(modifier = Modifier.fillMaxSize(), analyzer = analyzer)
                    }
                }
            },
            confirmButton = {
                IconButton(onClick = { scanning = false }) { Icon(Icons.Filled.Close, contentDescription = "Fechar") }
            },
        )
    }
}

private class SingleShotBarcodeAnalyzer(private val onDecoded: (String) -> Unit) : androidx.camera.core.ImageAnalysis.Analyzer {
    private val scanner = BarcodeScanning.getClient(BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS).build())
    private var done = false

    @androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
    override fun analyze(imageProxy: androidx.camera.core.ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null || done) {
            imageProxy.close()
            return
        }
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                barcodes.firstOrNull()?.rawValue?.let {
                    if (!done) {
                        done = true
                        onDecoded(it)
                    }
                }
            }
            .addOnCompleteListener { imageProxy.close() }
    }
}

@Composable
private fun ReferencePhotoConfigEditor(referencePhotoPath: String?, onChange: (String?) -> Unit) {
    val context = LocalContext.current
    var capturing by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    Column {
        Text(if (referencePhotoPath == null) "Sem foto de referência" else "Foto de referência guardada ✓")
        OutlinedButton(onClick = { capturing = true }) { Text("Tirar foto de referência") }
    }

    if (capturing) {
        AlertDialog(
            onDismissRequest = { capturing = false },
            title = { Text("Foto de referência") },
            text = {
                CameraPermissionGate {
                    Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                        CameraXView(modifier = Modifier.fillMaxSize(), onImageCaptureReady = { imageCapture = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val file = File(context.filesDir, "ref_${System.currentTimeMillis()}.jpg")
                    val options = ImageCapture.OutputFileOptions.Builder(file).build()
                    imageCapture?.takePicture(
                        options,
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                onChange(file.absolutePath)
                                capturing = false
                            }
                            override fun onError(exception: ImageCaptureException) {
                                capturing = false
                            }
                        },
                    )
                }) { Text("Capturar") }
            },
            dismissButton = {
                IconButton(onClick = { capturing = false }) { Icon(Icons.Filled.Close, contentDescription = "Fechar") }
            },
        )
    }
}
