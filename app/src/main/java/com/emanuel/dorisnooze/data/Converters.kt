package com.emanuel.dorisnooze.data

import androidx.room.TypeConverter
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

class Converters {
    @TypeConverter
    fun fromDaySet(days: Set<Int>): String = days.joinToString(",")

    @TypeConverter
    fun toDaySet(raw: String): Set<Int> =
        if (raw.isBlank()) emptySet() else raw.split(",").map { it.toInt() }.toSet()

    @TypeConverter
    fun fromTaskConfigs(configs: List<TaskConfig>): String = taskConfigJson.encodeToString(configs)

    @TypeConverter
    fun toTaskConfigs(raw: String): List<TaskConfig> = taskConfigJson.decodeFromString(raw)
}
