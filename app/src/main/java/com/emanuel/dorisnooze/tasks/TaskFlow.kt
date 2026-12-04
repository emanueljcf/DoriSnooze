package com.emanuel.dorisnooze.tasks

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.emanuel.dorisnooze.data.TaskConfig

@Composable
fun TaskFlow(tasks: List<TaskConfig>, onAllCompleted: () -> Unit) {
    var index by remember { mutableIntStateOf(0) }

    Column {
        if (tasks.size > 1) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                Text("Tarefa ${index + 1} de ${tasks.size}: ${tasks[index].label}")
                LinearProgressIndicator(progress = { index.toFloat() / tasks.size }, modifier = Modifier.fillMaxWidth())
            }
        }

        val advance: () -> Unit = {
            if (index < tasks.lastIndex) index++ else onAllCompleted()
        }

        key(index) {
            when (val task = tasks[index]) {
                is TaskConfig.Math -> MathTaskScreen(task.difficulty, advance)
                is TaskConfig.Memory -> MemoryTaskScreen(task.sequenceLength, advance)
                is TaskConfig.Shake -> ShakeTaskScreen(task.shakesRequired, advance)
                is TaskConfig.TypeSentence -> TypeSentenceTaskScreen(task.difficulty, advance)
                is TaskConfig.QrScan -> QrScanTaskScreen(task.targetCode, advance)
                is TaskConfig.Photo -> PhotoTaskScreen("Tira uma foto do mesmo local", task.referencePhotoPath, advance)
                is TaskConfig.Exercise -> ExerciseTaskScreen(task.exerciseType, task.reps, advance)
                is TaskConfig.BedMade -> BedMadeTaskScreen(task.referencePhotoPath, advance)
                is TaskConfig.ObjectHunt -> ObjectHuntTaskScreen(task.targetLabels, task.countRequired, advance)
            }
        }
    }
}
