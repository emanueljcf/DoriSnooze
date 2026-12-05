package com.emanuel.dorisnooze.tasks

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.emanuel.dorisnooze.data.ExerciseType
import com.emanuel.dorisnooze.data.TaskConfig
import kotlinx.coroutines.delay

private const val SWAP_UNLOCK_DELAY_MS = 30_000L

private val SWAPPABLE_DEFAULTS: List<TaskConfig> = listOf(
    TaskConfig.Math(),
    TaskConfig.Memory(),
    TaskConfig.Shake(),
    TaskConfig.TypeSentence(),
    TaskConfig.Exercise(ExerciseType.SQUAT),
    TaskConfig.Exercise(ExerciseType.PUSHUP),
    TaskConfig.Exercise(ExerciseType.SITUP),
    TaskConfig.ObjectHunt(),
)

@Composable
fun TaskFlow(tasks: List<TaskConfig>, onAllCompleted: () -> Unit) {
    var index by remember { mutableIntStateOf(0) }
    var currentTasks by remember { mutableStateOf(tasks) }
    var canSwap by remember { mutableStateOf(false) }
    var showSwapDialog by remember { mutableStateOf(false) }
    val currentTask = currentTasks[index]

    LaunchedEffect(index, currentTask) {
        canSwap = false
        delay(SWAP_UNLOCK_DELAY_MS)
        canSwap = true
    }

    Column {
        if (tasks.size > 1) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                Text("Tarefa ${index + 1} de ${tasks.size}: ${currentTask.label}")
                LinearProgressIndicator(progress = { index.toFloat() / tasks.size }, modifier = Modifier.fillMaxWidth())
            }
        }

        if (canSwap) {
            TextButton(onClick = { showSwapDialog = true }) {
                Text("Já passaram 30s, trocar este jogo?")
            }
        }

        val advance: () -> Unit = {
            if (index < currentTasks.lastIndex) index++ else onAllCompleted()
        }

        key(index, currentTask) {
            when (val task = currentTask) {
                is TaskConfig.Math -> MathTaskScreen(task.difficulty, advance)
                is TaskConfig.Memory -> MemoryTaskScreen(task.sequenceLength, advance)
                is TaskConfig.Shake -> ShakeTaskScreen(task.shakesRequired, advance)
                is TaskConfig.TypeSentence -> TypeSentenceTaskScreen(task.difficulty, advance)
                is TaskConfig.QrScan -> QrScanTaskScreen(task.targetCode, advance)
                is TaskConfig.Photo -> PhotoTaskScreen("Tira uma foto do mesmo local", task.referencePhotoPath, advance)
                is TaskConfig.Exercise -> ExerciseTaskScreen(task.exerciseType, task.reps, advance)
                is TaskConfig.ObjectHunt -> ObjectHuntTaskScreen(task.targetLabels, task.countRequired, advance)
            }
        }
    }

    if (showSwapDialog) {
        AlertDialog(
            onDismissRequest = { showSwapDialog = false },
            title = { Text("Trocar por outro jogo") },
            text = {
                Column {
                    SWAPPABLE_DEFAULTS.filter { it != currentTask }.forEach { option ->
                        TextButton(onClick = {
                            currentTasks = currentTasks.toMutableList().also { it[index] = option }
                            showSwapDialog = false
                        }) {
                            Text(option.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSwapDialog = false }) { Text("Cancelar") }
            },
        )
    }
}
