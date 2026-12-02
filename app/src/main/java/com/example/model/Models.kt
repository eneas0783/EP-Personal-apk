package com.example.model

enum class MuscleGroup(val displayName: String) {
    PEITO("Peito"),
    COSTAS_DORSAIS("Costas Dorsais"),
    COSTAS_UPPER_BACK("Costas Upper back"),
    PERNAS_QUADRICEPS("Pernas quadriceps"),
    PERNAS_POSTERIOR("Pernas posterior"),
    GLUTEOS("Glúteo"),
    DELTOIDE_ANTERIOR("Deltoide anterior"),
    DELTOIDE_LATERAL("Deltoide lateral"),
    DELTOIDE_POSTERIOR("Deltoide posterior"),
    TRAPEZIO("Trapézio"),
    BICEPS("Bíceps"),
    TRICEPS("Tríceps"),
    ANTEBRACO("Antebraço"),
    PANTURRILHA("Panturrilha"),
    ABDOMEN("Abdômen");

    companion object {
        fun fromString(value: String): MuscleGroup {
            val clean = value.trim()
            return entries.firstOrNull { 
                it.name.equals(clean, ignoreCase = true) || 
                it.displayName.equals(clean, ignoreCase = true)
            } ?: when {
                clean.equals("Costas", ignoreCase = true) || clean.equals("Dorsais", ignoreCase = true) -> COSTAS_DORSAIS
                clean.contains("Upper back", ignoreCase = true) || clean.contains("Upperback", ignoreCase = true) -> COSTAS_UPPER_BACK
                clean.equals("Pernas", ignoreCase = true) || clean.contains("Quadriceps", ignoreCase = true) || clean.contains("Quadríceps", ignoreCase = true) -> PERNAS_QUADRICEPS
                clean.contains("Posterior", ignoreCase = true) && !clean.contains("Deltoide", ignoreCase = true) -> PERNAS_POSTERIOR
                clean.equals("Ombros", ignoreCase = true) || clean.equals("Ombro", ignoreCase = true) -> DELTOIDE_ANTERIOR
                clean.contains("Anterior", ignoreCase = true) -> DELTOIDE_ANTERIOR
                clean.contains("Lateral", ignoreCase = true) -> DELTOIDE_LATERAL
                clean.contains("Deltoide posterior", ignoreCase = true) -> DELTOIDE_POSTERIOR
                clean.equals("Glúteos", ignoreCase = true) || clean.equals("Gluteo", ignoreCase = true) -> GLUTEOS
                clean.equals("Trapezio", ignoreCase = true) -> TRAPEZIO
                clean.equals("Antebraco", ignoreCase = true) -> ANTEBRACO
                clean.equals("Biceps", ignoreCase = true) -> BICEPS
                clean.equals("Triceps", ignoreCase = true) -> TRICEPS
                clean.equals("Abdomen", ignoreCase = true) -> ABDOMEN
                else -> PEITO
            }
        }
    }
}

enum class ExerciseType(
    val label: String,
    val shortLabel: String,
    val description: String
) {
    WEIGHT_REPS("Carga x Repetições", "Carga × Reps", "Padrão / Convencional: exige Carga (kg) e Repetições"),
    BODYWEIGHT("Peso do Corpo", "Bodyweight", "Exige apenas a quantidade de Repetições"),
    TIME_BASED("Tempo de Execução", "Tempo / Isometria", "Cronômetro de execução na linha da série");

    companion object {
        fun fromString(value: String?): ExerciseType {
            return entries.firstOrNull {
                it.name.equals(value, ignoreCase = true) ||
                it.label.equals(value, ignoreCase = true) ||
                it.shortLabel.equals(value, ignoreCase = true)
            } ?: WEIGHT_REPS
        }
    }
}

enum class SetType(val label: String, val shortCode: String) {
    NORMAL("Normal", "N"),
    WARMUP("Aquecimento", "AQ"),
    DROPSET("Drop-set", "D"),
    FAILURE("Até a Falha", "F");

    companion object {
        fun fromString(value: String): SetType {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.label.equals(value, ignoreCase = true) } ?: NORMAL
        }
    }
}

data class ActiveSet(
    val id: String = java.util.UUID.randomUUID().toString(),
    val setNumber: Int,
    val type: SetType = SetType.NORMAL,
    val weightKg: Float = 0f,
    val reps: Int = 0,
    val timeSeconds: Int = 0, // Stopwatch time in seconds for TIME_BASED exercises
    val rpe: Float? = null, // Rate of Perceived Exertion (e.g., 6.0 to 10.0)
    val isCompleted: Boolean = false,
    val previousWeightKg: Float? = null,
    val previousReps: Int? = null,
    val previousTimeSeconds: Int? = null,
    val previousRpe: Float? = null
)

data class ActiveExercise(
    val localId: String = java.util.UUID.randomUUID().toString(),
    val exerciseId: Long,
    val name: String,
    val muscleGroup: MuscleGroup,
    val exerciseType: ExerciseType = ExerciseType.WEIGHT_REPS,
    val sets: List<ActiveSet> = emptyList(),
    val notes: String = "",
    val previousPerformance: String = "",
    val previousRpeSummary: String? = null, // Exclusivamente RPE médio do último treino (Item 11)
    val synergists: List<MuscleGroup> = emptyList(), // Sinergistas (Item 16)
    val targetTimeSeconds: Int = 0,
    val restBetweenSetsSeconds: Int = 90,
    val restBetweenExercisesSeconds: Int = 120
)

data class ActiveWorkout(
    val routineId: Long? = null,
    val prescribedRoutineId: String? = null,
    val routineName: String = "Treino Personalizado",
    val startTimeMillis: Long = System.currentTimeMillis(),
    val exercises: List<ActiveExercise> = emptyList(),
    val defaultRestBetweenSetsSeconds: Int = 90,
    val defaultRestBetweenExercisesSeconds: Int = 120
)

data class PersonalRecord(
    val exerciseId: Long,
    val exerciseName: String,
    val maxWeightKg: Float,
    val repsAtMax: Int,
    val estimated1rm: Float,
    val isNew: Boolean = false
)

data class ExerciseSummary(
    val exerciseId: Long,
    val exerciseName: String,
    val exerciseType: ExerciseType,
    val completedSetsCount: Int,
    val summaryText: String, // e.g. "Prancha: 3 séries × 45 seg" or "Barra Fixa: 3 séries × 12 reps"
    val bestMetricText: String = "" // e.g. "45 seg" or "12 reps" or "80 kg"
)

data class WorkoutSummary(
    val sessionId: Long = 0,
    val routineName: String,
    val durationSeconds: Long,
    val totalVolumeKg: Float,
    val totalCompletedSets: Int,
    val totalExercises: Int,
    val heaviestExerciseName: String,
    val heaviestExerciseVolume: Float,
    val averageRpe: Float? = null,
    val newRecords: List<PersonalRecord> = emptyList(),
    val exerciseSummaries: List<ExerciseSummary> = emptyList(),
    val dateFormatted: String
)

enum class VolumeTrend {
    UP,
    DOWN,
    EQUAL
}

data class MuscleVolumeProgression(
    val muscleGroup: MuscleGroup,
    val currentWeekVolumeKg: Float,
    val previousWeekVolumeKg: Float,
    val targetVolumeKg: Float,
    val trend: VolumeTrend,
    val percentageChange: Float,
    val totalSetsThisWeek: Int
)

data class TimerCompletionAlert(
    val isExerciseTransition: Boolean,
    val currentExerciseName: String = "",
    val nextExerciseName: String = ""
)
