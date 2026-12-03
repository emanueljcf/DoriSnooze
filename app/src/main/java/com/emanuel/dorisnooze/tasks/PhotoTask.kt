package com.emanuel.dorisnooze.tasks

import android.net.Uri
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import java.io.File

@Composable
fun PhotoTaskScreen(instructions: String, referencePhotoPath: String?, onCompleted: () -> Unit) {
    val context = LocalContext.current
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var capturedUri by remember { mutableStateOf<Uri?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    CameraPermissionGate {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Text(instructions, style = MaterialTheme.typography.titleMedium)
            if (referencePhotoPath != null && capturedUri == null) {
                Text("Referência guardada:", style = MaterialTheme.typography.labelMedium)
                AsyncImage(
                    model = File(referencePhotoPath),
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    contentScale = ContentScale.Fit,
                )
            }
            Box(modifier = Modifier.fillMaxSize()) {
                if (capturedUri == null) {
                    CameraXView(modifier = Modifier.fillMaxSize(), onImageCaptureReady = { imageCapture = it })
                } else {
                    AsyncImage(
                        model = capturedUri,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                    )
                }
            }
            if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                if (capturedUri == null) {
                    Button(onClick = {
                        val file = File(context.cacheDir, "proof_${System.currentTimeMillis()}.jpg")
                        val options = ImageCapture.OutputFileOptions.Builder(file).build()
                        imageCapture?.takePicture(
                            options,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                    capturedUri = Uri.fromFile(file)
                                }
                                override fun onError(exception: ImageCaptureException) {
                                    error = "Falha ao tirar foto, tenta de novo"
                                }
                            },
                        )
                    }) { Text("Tirar foto") }
                } else {
                    Row {
                        Button(onClick = { capturedUri = null }) { Text("Tirar outra") }
                        Button(onClick = onCompleted, modifier = Modifier.padding(start = 12.dp)) { Text("Confirmar") }
                    }
                }
            }
        }
    }
}
