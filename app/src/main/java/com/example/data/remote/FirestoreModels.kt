package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object AppRole {
    const val ADMIN_EMAIL = "eneaspit@gmail.com"
    const val ADMIN = "ADMIN"
    const val STUDENT = "STUDENT"

    fun isAdminEmail(email: String?): Boolean {
        return email?.trim()?.equals(ADMIN_EMAIL, ignoreCase = true) == true
    }

    fun resolveRoleForEmail(email: String?): String {
        return if (isAdminEmail(email)) ADMIN else STUDENT
    }
}

@Keep
@IgnoreExtraProperties
data class UserCloudProfile(
    @DocumentId
    val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = AppRole.STUDENT, // "ADMIN" (exclusivo) ou "STUDENT"
    val inviteCode: String = "",
    val active: Boolean = true,
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InviteDirectoryEntry(
    @DocumentId
    val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = "STUDENT",
    val inviteCode: String = "",
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TrainerLink(
    @DocumentId
    val id: String = "",
    val trainerId: String = "",
    val studentId: String = "",
    val trainerName: String = "",
    val trainerEmail: String = "",
    val studentName: String = "",
    val studentEmail: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrescribedExercise(
    val exerciseName: String = "",
    val muscleGroup: String = "PEITO",
    val exerciseType: String = "WEIGHT_REPS",
    val orderIndex: Int = 0,
    val warmupSets: Int = 0,
    val targetSets: Int = 4,
    val targetReps: Int = 10,
    val targetWeightKg: Float = 0f,
    val targetTimeSeconds: Int = 0,
    val targetRpe: Float? = null,
    val restBetweenSetsSeconds: Int = 60,
    val restAfterExerciseSeconds: Int = 120,
    val synergistMuscleGroups: String = ""
) {
    fun toFirestoreMap(): Map<String, Any> = buildMap {
        put("exerciseName", exerciseName.trim().take(60))
        put("muscleGroup", muscleGroup)
        put("exerciseType", exerciseType)
        put("orderIndex", orderIndex)
        put("warmupSets", warmupSets.coerceIn(0, 10))
        put("targetSets", targetSets.coerceIn(1, 20))
        put("targetReps", targetReps.coerceIn(0, 500))
        put("targetWeightKg", targetWeightKg.toDouble())
        put("targetTimeSeconds", targetTimeSeconds.coerceAtLeast(0))
        if (targetRpe != null) {
            put("targetRpe", targetRpe.toDouble())
        }
        put("restBetweenSetsSeconds", restBetweenSetsSeconds.coerceIn(0, 600))
        put("restAfterExerciseSeconds", restAfterExerciseSeconds.coerceIn(0, 900))
        put("synergistMuscleGroups", synergistMuscleGroups.take(250))
    }

    companion object {
        fun fromMap(map: Map<String, Any?>): PrescribedExercise {
            return PrescribedExercise(
                exerciseName = (map["exerciseName"] as? String).orEmpty(),
                muscleGroup = (map["muscleGroup"] as? String).orEmpty().ifBlank { "PEITO" },
                exerciseType = (map["exerciseType"] as? String).orEmpty().ifBlank { "WEIGHT_REPS" },
                orderIndex = (map["orderIndex"] as? Number)?.toInt() ?: 0,
                warmupSets = (map["warmupSets"] as? Number)?.toInt() ?: 0,
                targetSets = (map["targetSets"] as? Number)?.toInt() ?: 4,
                targetReps = (map["targetReps"] as? Number)?.toInt() ?: 10,
                targetWeightKg = (map["targetWeightKg"] as? Number)?.toFloat() ?: 0f,
                targetTimeSeconds = (map["targetTimeSeconds"] as? Number)?.toInt() ?: 0,
                targetRpe = (map["targetRpe"] as? Number)?.toFloat(),
                restBetweenSetsSeconds = (map["restBetweenSetsSeconds"] as? Number)?.toInt() ?: 60,
                restAfterExerciseSeconds = (map["restAfterExerciseSeconds"] as? Number)?.toInt() ?: 120,
                synergistMuscleGroups = (map["synergistMuscleGroups"] as? String).orEmpty()
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class PrescribedRoutine(
    @DocumentId
    val id: String = "",
    val trainerId: String = "",
    val trainerName: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val name: String = "",
    val description: String = "",
    val restTimeSeconds: Int = 60,
    val restBetweenExercisesSeconds: Int = 120,
    val exercises: List<PrescribedExercise> = emptyList(),
    val active: Boolean = true,
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("trainerId", trainerId)
        put("trainerName", trainerName.trim().take(80))
        put("studentId", studentId)
        put("studentName", studentName.trim().take(80))
        put("name", name.trim().take(80))
        put("description", description.trim().take(250))
        put("restTimeSeconds", restTimeSeconds.coerceIn(0, 600))
        put("restBetweenExercisesSeconds", restBetweenExercisesSeconds.coerceIn(0, 900))
        put("exercises", exercises.mapIndexed { index, ex -> ex.copy(orderIndex = index).toFirestoreMap() })
        put("active", active)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = buildMap {
        put("trainerName", trainerName.trim().take(80))
        put("studentName", studentName.trim().take(80))
        put("name", name.trim().take(80))
        put("description", description.trim().take(250))
        put("restTimeSeconds", restTimeSeconds.coerceIn(0, 600))
        put("restBetweenExercisesSeconds", restBetweenExercisesSeconds.coerceIn(0, 900))
        put("exercises", exercises.mapIndexed { index, ex -> ex.copy(orderIndex = index).toFirestoreMap() })
        put("active", active)
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class CloudSetLog(
    val setNumber: Int = 1,
    val setType: String = "NORMAL",
    val weightKg: Float = 0f,
    val reps: Int = 0,
    val timeSeconds: Int = 0,
    val rpe: Float? = null,
    val completed: Boolean = true
) {
    fun toFirestoreMap(): Map<String, Any> = buildMap {
        put("setNumber", setNumber)
        put("setType", setType)
        put("weightKg", weightKg.toDouble())
        put("reps", reps)
        put("timeSeconds", timeSeconds)
        if (rpe != null) {
            put("rpe", rpe.toDouble())
        }
        put("completed", completed)
    }
}

@Keep
@IgnoreExtraProperties
data class CloudExerciseLog(
    val exerciseName: String = "",
    val muscleGroup: String = "PEITO",
    val exerciseType: String = "WEIGHT_REPS",
    val notes: String = "",
    val sets: List<CloudSetLog> = emptyList()
) {
    fun toFirestoreMap(): Map<String, Any> = buildMap {
        put("exerciseName", exerciseName.trim().take(60))
        put("muscleGroup", muscleGroup)
        put("exerciseType", exerciseType)
        put("notes", notes.trim().take(300))
        put("sets", sets.map { it.toFirestoreMap() })
    }
}

@Keep
@IgnoreExtraProperties
data class CloudWorkoutLog(
    @DocumentId
    val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val trainerId: String = "",
    val routineName: String = "",
    val prescribedRoutineId: String = "",
    val startTimeMillis: Long = 0L,
    val endTimeMillis: Long = 0L,
    val durationSeconds: Long = 0L,
    val totalVolumeKg: Float = 0f,
    val totalCompletedSets: Int = 0,
    val totalExercises: Int = 0,
    val averageRpe: Float? = null,
    val exercises: List<CloudExerciseLog> = emptyList(),
    @ServerTimestamp
    val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("studentId", studentId)
        put("studentName", studentName.trim().take(80))
        put("trainerId", trainerId)
        put("routineName", routineName.trim().take(80))
        put("prescribedRoutineId", prescribedRoutineId.take(80))
        put("startTimeMillis", startTimeMillis)
        put("endTimeMillis", endTimeMillis)
        put("durationSeconds", durationSeconds)
        put("totalVolumeKg", totalVolumeKg.toDouble())
        put("totalCompletedSets", totalCompletedSets)
        put("totalExercises", totalExercises)
        if (averageRpe != null) {
            put("averageRpe", averageRpe.toDouble())
        }
        put("exercises", exercises.map { it.toFirestoreMap() })
        put("createdAt", FieldValue.serverTimestamp())
    }
}
