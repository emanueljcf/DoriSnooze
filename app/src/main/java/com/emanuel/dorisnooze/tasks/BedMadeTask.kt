package com.emanuel.dorisnooze.tasks

import androidx.compose.runtime.Composable

@Composable
fun BedMadeTaskScreen(referencePhotoPath: String?, onCompleted: () -> Unit) {
    PhotoTaskScreen(
        instructions = "Tira uma foto da cama feita",
        referencePhotoPath = referencePhotoPath,
        onCompleted = onCompleted,
    )
}
