package com.emanuel.dorisnooze.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.json.Json

val taskConfigJson = Json {
    classDiscriminator = "type"
    ignoreUnknownKeys = true
}

@Entity(tableName = "alarms")
data class Alarm(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val enabled: Boolean = true,
    val repeatDays: Set<Int> = emptySet(),
    val taskConfigs: List<TaskConfig> = listOf(TaskConfig.Math()),
    val vibrate: Boolean = true,
    val volumeRampSeconds: Int = 20,
    val snoozeMinutes: Int = 10,
    val maxSnoozes: Int = 3,
) {
    val isRepeating: Boolean get() = repeatDays.isNotEmpty()
}
