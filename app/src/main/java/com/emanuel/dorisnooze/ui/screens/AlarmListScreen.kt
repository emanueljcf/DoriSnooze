package com.emanuel.dorisnooze.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.emanuel.dorisnooze.data.Alarm
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private val DAY_LABELS = mapOf(
    Calendar.MONDAY to "Seg", Calendar.TUESDAY to "Ter", Calendar.WEDNESDAY to "Qua",
    Calendar.THURSDAY to "Qui", Calendar.FRIDAY to "Sex", Calendar.SATURDAY to "Sáb", Calendar.SUNDAY to "Dom",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmListScreen(
    onAddAlarm: () -> Unit,
    onEditAlarm: (Long) -> Unit,
    viewModel: AlarmViewModel = viewModel(),
) {
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text("DoriSnooze") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddAlarm) { Icon(Icons.Filled.Add, contentDescription = "Adicionar") }
        },
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
            item { ClockHeader() }
            item {
                Text(
                    "Alarmes",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            items(alarms, key = { it.id }) { alarm ->
                AlarmRow(alarm, onClick = { onEditAlarm(alarm.id) }, onToggle = { viewModel.toggle(alarm, it) }, onDelete = { viewModel.delete(alarm) })
            }
        }
    }
}

@Composable
private fun ClockHeader() {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1000)
        }
    }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm:ss") }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("pt", "PT")) }
    val timeZoneLabel = remember { TimeZone.getDefault().getDisplayName(false, TimeZone.SHORT) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 32.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(now.format(timeFormatter), style = MaterialTheme.typography.displayLarge)
        Text(
            now.format(dateFormatter).replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.titleMedium,
        )
        Text(timeZoneLabel, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun AlarmRow(alarm: Alarm, onClick: () -> Unit, onToggle: (Boolean) -> Unit, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.fillMaxWidth(0.55f)) {
                Text(
                    String.format("%02d:%02d", alarm.hour, alarm.minute),
                    style = MaterialTheme.typography.headlineMedium,
                )
                val days = if (alarm.repeatDays.isEmpty()) "Uma vez" else
                    alarm.repeatDays.sorted().joinToString(" ") { DAY_LABELS[it] ?: "" }
                Text(days, style = MaterialTheme.typography.bodySmall)
                if (alarm.label.isNotBlank()) Text(alarm.label, style = MaterialTheme.typography.bodyMedium)
                Text(
                    alarm.taskConfigs.joinToString(", ") { it.label },
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = alarm.enabled, onCheckedChange = onToggle)
                IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Apagar") }
            }
        }
    }
}
