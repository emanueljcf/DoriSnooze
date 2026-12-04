package com.emanuel.dorisnooze.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.emanuel.dorisnooze.data.Alarm
import com.emanuel.dorisnooze.data.TaskConfig
import java.util.Calendar

private val DAY_OPTIONS = listOf(
    Calendar.MONDAY to "Seg", Calendar.TUESDAY to "Ter", Calendar.WEDNESDAY to "Qua",
    Calendar.THURSDAY to "Qui", Calendar.FRIDAY to "Sex", Calendar.SATURDAY to "Sáb", Calendar.SUNDAY to "Dom",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditAlarmScreen(alarmId: Long, onDone: () -> Unit, viewModel: AlarmViewModel = viewModel()) {
    var alarm by remember { mutableStateOf<Alarm?>(null) }
    var showTimePicker by remember { mutableStateOf(false) }

    LaunchedEffect(alarmId) {
        alarm = if (alarmId == 0L) {
            val now = Calendar.getInstance()
            Alarm(hour = now.get(Calendar.HOUR_OF_DAY), minute = now.get(Calendar.MINUTE))
        } else {
            viewModel.getById(alarmId)
        }
    }

    val current = alarm ?: return

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (alarmId == 0L) "Novo alarme" else "Editar alarme") },
                actions = {
                    Button(onClick = {
                        viewModel.save(current)
                        onDone()
                    }) { Text("Guardar") }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            Button(onClick = { showTimePicker = true }) {
                Text(String.format("%02d:%02d", current.hour, current.minute), style = MaterialTheme.typography.headlineSmall)
            }

            OutlinedTextField(
                value = current.label,
                onValueChange = { alarm = current.copy(label = it) },
                label = { Text("Nome (opcional)") },
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            )

            Text("Repetir", style = MaterialTheme.typography.titleSmall)
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DAY_OPTIONS.forEach { (day, label) ->
                    FilterChip(
                        selected = day in current.repeatDays,
                        onClick = {
                            val days = current.repeatDays.toMutableSet()
                            if (day in days) days.remove(day) else days.add(day)
                            alarm = current.copy(repeatDays = days)
                        },
                        label = { Text(label) },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Vibrar")
                Switch(checked = current.vibrate, onCheckedChange = { alarm = current.copy(vibrate = it) })
            }

            Text("Tempo até o som ficar no máximo: ${current.volumeRampSeconds}s")
            Slider(
                value = current.volumeRampSeconds.toFloat(),
                onValueChange = { alarm = current.copy(volumeRampSeconds = it.toInt()) },
                valueRange = 0f..60f,
            )

            Text(
                if (current.snoozeMinutes == 0 || current.maxSnoozes == 0) "Soneca: desativado"
                else "Soneca: ${current.snoozeMinutes} min",
            )
            Slider(
                value = current.snoozeMinutes.toFloat(),
                onValueChange = { alarm = current.copy(snoozeMinutes = it.toInt()) },
                valueRange = 0f..20f,
                steps = 19,
            )

            Text(
                if (current.snoozeMinutes == 0) "Nº de sonecas permitidas: —" else "Nº de sonecas permitidas: ${current.maxSnoozes}",
            )
            Slider(
                value = current.maxSnoozes.toFloat(),
                onValueChange = { alarm = current.copy(maxSnoozes = it.toInt()) },
                valueRange = 0f..3f,
                steps = 2,
                enabled = current.snoozeMinutes > 0,
            )

            TaskConfigEditor(
                tasks = current.taskConfigs,
                onChange = { alarm = current.copy(taskConfigs = it.ifEmpty { listOf(TaskConfig.Math()) }) },
            )
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(initialHour = current.hour, initialMinute = current.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                Button(onClick = {
                    alarm = current.copy(hour = timeState.hour, minute = timeState.minute)
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                Button(onClick = { showTimePicker = false }) { Text("Cancelar") }
            },
        )
    }
}
