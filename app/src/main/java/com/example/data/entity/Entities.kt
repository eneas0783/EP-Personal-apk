package com.example.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val muscleGroup: String, // e.g. "PEITO", "COSTAS_DORSAIS"
    val equipment: String = "Barra / Halter",
    val exerciseType: String = "WEIGHT_REPS", // "WEIGHT_REPS", "BODYWEIGHT", "TIME_BASED"
    val notes: String = "",
    val isCustom: Boolean = false,
    val synergistMuscleGroups: String = "", // Sinergistas separados por vírgula (Item 16)
    val defaultWarmupSets: Int = 0 // Séries de aquecimento padrão (v1.04)
) {
    // Helper / Alias para acesso à lista de sinergistas
    val sinergistas: List<String>
        get() = if (synergistMuscleGroups.isBlank()) emptyList() else synergistMuscleGroups.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(tableName = "routine_folders")
data class RoutineFolderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val description: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "routines",
    foreignKeys = [
        ForeignKey(
            entity = RoutineFolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["folderId"])]
)
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val description: String = "",
    val restTimeSeconds: Int = 90,
    val restBetweenExercisesSeconds: Int = 120,
    val folderId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "routine_exercises",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["routineId"]), Index(value = ["exerciseId"])]
)
data class RoutineExerciseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val routineId: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val muscleGroup: String,
    val exerciseType: String = "WEIGHT_REPS",
    val orderIndex: Int = 0,
    val targetSets: Int = 4,
    val targetReps: Int = 10,
    val targetWeightKg: Float = 0f,
    val targetTimeSeconds: Int = 0,
    val targetRpe: Float? = null,
    val restBetweenSetsSeconds: Int = 60,
    val restAfterExerciseSeconds: Int = 120,
    val synergistMuscleGroups: String = "",
    val warmupSets: Int = 0
)

@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val routineId: Long? = null,
    val routineName: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationSeconds: Long,
    val totalVolumeKg: Float,
    val totalCompletedSets: Int,
    val totalExercises: Int,
    val notes: String = ""
)

@Entity(
    tableName = "workout_sets",
    indices = [Index(value = ["sessionId"]), Index(value = ["exerciseId"])]
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sessionId: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val muscleGroup: String,
    val setNumber: Int,
    val setType: String = "NORMAL",
    val exerciseType: String = "WEIGHT_REPS",
    val weightKg: Float,
    val reps: Int,
    val timeSeconds: Int = 0,
    val rpe: Float? = null,
    val isCompleted: Boolean = true,
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "active_workout_state")
data class ActiveWorkoutStateEntity(
    @PrimaryKey
    val id: Int = 1,
    val workoutJson: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_profile")
data class ProfileEntity(
    @PrimaryKey
    val id: Int = 1,
    val name: String,
    val photoUri: String? = null,
    val birthDateMillis: Long,
    val currentWeightKg: Float,
    val initialWeightKg: Float,
    val weeklyGoalsJson: String = "{}", // Metas semanais por grupo muscular (Item 17)
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "weight_history")
data class WeightHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val weightKg: Float,
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = ""
)

// Aliases arquiteturais para conformidade com a especificação Room (Item 9)
typealias PerfilEntity = ProfileEntity
typealias HistoricoPesoEntity = WeightHistoryEntity
typealias ExercicioEntity = ExerciseEntity
typealias SessaoTreinoEntity = WorkoutSessionEntity
typealias SerieEntity = WorkoutSetEntity
typealias TreinoAtivoStateEntity = ActiveWorkoutStateEntity

