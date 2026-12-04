package com.emanuel.dorisnooze.data

import kotlinx.serialization.Serializable

enum class ExerciseType { SQUAT, PUSHUP, SITUP }

@Serializable
sealed interface TaskConfig {
    val label: String

    @Serializable
    data class Math(val difficulty: Int = 1) : TaskConfig {
        override val label get() = "Matemática"
    }

    @Serializable
    data class Memory(val sequenceLength: Int = 4) : TaskConfig {
        override val label get() = "Jogo da memória"
    }

    @Serializable
    data class Shake(val shakesRequired: Int = 20) : TaskConfig {
        override val label get() = "Abanar o telemóvel"
    }

    @Serializable
    data class TypeSentence(val difficulty: Int = 1) : TaskConfig {
        override val label get() = "Escrever frase"
    }

    @Serializable
    data class QrScan(val targetCode: String) : TaskConfig {
        override val label get() = "Scan de código"
    }

    @Serializable
    data class Photo(val referencePhotoPath: String? = null) : TaskConfig {
        override val label get() = "Foto de um local"
    }

    @Serializable
    data class Exercise(val exerciseType: ExerciseType, val reps: Int = 10) : TaskConfig {
        override val label get() = when (exerciseType) {
            ExerciseType.SQUAT -> "Agachamentos"
            ExerciseType.PUSHUP -> "Flexões"
            ExerciseType.SITUP -> "Abdominais"
        }
    }

    @Serializable
    data class BedMade(val referencePhotoPath: String? = null) : TaskConfig {
        override val label get() = "Fazer a cama"
    }

    @Serializable
    data class ObjectHunt(
        val targetLabels: Set<String> = DEFAULT_OBJECT_HUNT_LABELS,
        val countRequired: Int = 3,
    ) : TaskConfig {
        override val label get() = "Caça aos objetos"
    }
}
