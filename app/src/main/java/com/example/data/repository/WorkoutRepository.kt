package com.example.data.repository

import com.example.data.dao.WorkoutDao
import com.example.data.entity.ExerciseEntity
import com.example.data.entity.RoutineEntity
import com.example.data.entity.RoutineExerciseEntity
import com.example.data.entity.WorkoutSessionEntity
import com.example.data.entity.WorkoutSetEntity
import com.example.model.ActiveExercise
import com.example.model.ActiveSet
import com.example.model.ActiveWorkout
import com.example.model.ExerciseSummary
import com.example.model.ExerciseType
import com.example.model.MuscleGroup
import com.example.model.PersonalRecord
import com.example.model.SetType
import com.example.model.WorkoutSummary
import com.example.util.OneRepMaxCalculator
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class WorkoutRepository(private val dao: WorkoutDao) {

    val allExercises: Flow<List<ExerciseEntity>> = dao.getAllExercises()
    val allRoutines: Flow<List<RoutineEntity>> = dao.getAllRoutines()
    val allSessions: Flow<List<WorkoutSessionEntity>> = dao.getAllSessions()

    fun getExercisesByMuscleGroup(group: String): Flow<List<ExerciseEntity>> {
        return dao.getExercisesByMuscleGroup(group)
    }

    suspend fun addCustomExercise(
        name: String,
        muscleGroup: String,
        equipment: String,
        notes: String,
        exerciseType: String = "WEIGHT_REPS",
        synergists: String = "",
        defaultWarmupSets: Int = 0
    ): ExerciseEntity {
        val entity = ExerciseEntity(
            name = name.trim().take(37),
            muscleGroup = muscleGroup,
            equipment = equipment.ifBlank {
                when (exerciseType) {
                    "BODYWEIGHT" -> "Peso do Corpo"
                    "TIME_BASED" -> "Cronômetro / Isometria"
                    else -> "Livre / Máquina"
                }
            },
            exerciseType = exerciseType,
            notes = notes,
            isCustom = true,
            synergistMuscleGroups = synergists.trim(),
            defaultWarmupSets = defaultWarmupSets.coerceIn(0, 5)
        )
        val id = dao.insertExercise(entity)
        return entity.copy(id = id)
    }

    fun getRoutineExercises(routineId: Long): Flow<List<RoutineExerciseEntity>> {
        return dao.getRoutineExercises(routineId)
    }

    suspend fun saveRoutine(
        routineId: Long?,
        name: String,
        description: String,
        restTimeSeconds: Int,
        restBetweenExercisesSeconds: Int,
        exercises: List<RoutineExerciseEntity>
    ): Long {
        val targetRoutineId = if (routineId == null || routineId == 0L) {
            dao.insertRoutine(
                RoutineEntity(
                    name = name,
                    description = description,
                    restTimeSeconds = restTimeSeconds,
                    restBetweenExercisesSeconds = restBetweenExercisesSeconds
                )
            )
        } else {
            dao.updateRoutine(
                RoutineEntity(
                    id = routineId,
                    name = name,
                    description = description,
                    restTimeSeconds = restTimeSeconds,
                    restBetweenExercisesSeconds = restBetweenExercisesSeconds
                )
            )
            dao.deleteRoutineExercises(routineId)
            routineId
        }

        val itemsToInsert = exercises.mapIndexed { index, ex ->
            ex.copy(routineId = targetRoutineId, orderIndex = index)
        }
        dao.insertRoutineExercises(itemsToInsert)
        return targetRoutineId
    }

    suspend fun deleteRoutine(routine: RoutineEntity) {
        dao.deleteRoutineExercises(routine.id)
        dao.deleteRoutine(routine)
    }

    suspend fun loadRoutineForWorkout(routineId: Long): ActiveWorkout {
        val routine = dao.getRoutineById(routineId) ?: return ActiveWorkout()
        val routineExercises = dao.getRoutineExercisesSync(routineId)

        val activeExercises = routineExercises.map { re ->
            val exType = ExerciseType.fromString(re.exerciseType)
            val previousSets = dao.getLastSessionSetsForExercise(re.exerciseId).ifEmpty {
                dao.getRecentSetsForExercise(re.exerciseId)
            }
            val rpeList = previousSets.mapNotNull { it.rpe }
            val avgRpe = if (rpeList.isNotEmpty()) rpeList.average().toFloat() else null
            val rpeSummary = if (avgRpe != null) {
                val formattedRpe = if (avgRpe % 1f == 0f) "${avgRpe.toInt()}" else String.format(java.util.Locale.US, "%.1f", avgRpe)
                "RPE Anterior: $formattedRpe"
            } else null

            val targetSetsCount = if (re.targetSets > 0) re.targetSets else 4
            val warmupCount = re.warmupSets.coerceIn(0, 5)
            val warmupList = (1..warmupCount).map { idx ->
                ActiveSet(
                    setNumber = idx,
                    type = SetType.WARMUP,
                    weightKg = 0f,
                    reps = re.targetReps,
                    timeSeconds = re.targetTimeSeconds,
                    rpe = null,
                    isCompleted = false
                )
            }
            val workingList = (1..targetSetsCount).map { setNum ->
                val prevForSet = previousSets.getOrNull(setNum - 1) ?: previousSets.lastOrNull()
                ActiveSet(
                    setNumber = warmupCount + setNum,
                    type = SetType.NORMAL,
                    weightKg = if (exType == ExerciseType.BODYWEIGHT) 0f else (prevForSet?.weightKg ?: re.targetWeightKg),
                    reps = prevForSet?.reps ?: re.targetReps,
                    timeSeconds = prevForSet?.timeSeconds ?: re.targetTimeSeconds,
                    rpe = prevForSet?.rpe ?: re.targetRpe,
                    isCompleted = false,
                    previousWeightKg = prevForSet?.weightKg,
                    previousReps = prevForSet?.reps,
                    previousTimeSeconds = prevForSet?.timeSeconds,
                    previousRpe = prevForSet?.rpe
                )
            }
            val sets = warmupList + workingList

            val exerciseEntity = dao.getExerciseById(re.exerciseId)
            val synergistString = if (re.synergistMuscleGroups.isNotBlank()) {
                re.synergistMuscleGroups
            } else {
                exerciseEntity?.synergistMuscleGroups ?: ""
            }
            val synergistList = if (synergistString.isNotBlank()) {
                synergistString.split(",").map { MuscleGroup.fromString(it.trim()) }
            } else emptyList()

            ActiveExercise(
                exerciseId = re.exerciseId,
                name = re.exerciseName,
                muscleGroup = MuscleGroup.fromString(re.muscleGroup),
                exerciseType = exType,
                sets = sets,
                notes = "",
                previousPerformance = "",
                previousRpeSummary = rpeSummary,
                synergists = synergistList,
                targetTimeSeconds = re.targetTimeSeconds,
                restBetweenSetsSeconds = if (re.restBetweenSetsSeconds > 0) re.restBetweenSetsSeconds else routine.restTimeSeconds,
                restBetweenExercisesSeconds = if (re.restAfterExerciseSeconds > 0) re.restAfterExerciseSeconds else routine.restBetweenExercisesSeconds
            )
        }

        return ActiveWorkout(
            routineId = routine.id,
            routineName = routine.name,
            startTimeMillis = System.currentTimeMillis(),
            exercises = activeExercises,
            defaultRestBetweenSetsSeconds = routine.restTimeSeconds,
            defaultRestBetweenExercisesSeconds = routine.restBetweenExercisesSeconds
        )
    }

    suspend fun buildActiveWorkoutFromPrescribedRoutine(
        prescribed: com.example.data.remote.PrescribedRoutine
    ): ActiveWorkout {
        val localExercises = dao.getAllExercisesSync()
        val activeExercises = prescribed.exercises.sortedBy { it.orderIndex }.map { pe ->
            val matchedLocal = localExercises.firstOrNull {
                it.name.trim().equals(pe.exerciseName.trim(), ignoreCase = true)
            } ?: run {
                val createdId = dao.insertExercise(
                    ExerciseEntity(
                        name = pe.exerciseName.trim().take(37).ifBlank { "Exercício" },
                        muscleGroup = MuscleGroup.fromString(pe.muscleGroup).name,
                        equipment = "Prescrito pelo Personal",
                        exerciseType = ExerciseType.fromString(pe.exerciseType).name,
                        notes = "Prescrito por ${prescribed.trainerName}",
                        isCustom = true,
                        synergistMuscleGroups = pe.synergistMuscleGroups,
                        defaultWarmupSets = pe.warmupSets.coerceIn(0, 5)
                    )
                )
                ExerciseEntity(
                    id = createdId,
                    name = pe.exerciseName.trim().take(37).ifBlank { "Exercício" },
                    muscleGroup = MuscleGroup.fromString(pe.muscleGroup).name,
                    exerciseType = ExerciseType.fromString(pe.exerciseType).name,
                    synergistMuscleGroups = pe.synergistMuscleGroups,
                    defaultWarmupSets = pe.warmupSets.coerceIn(0, 5)
                )
            }

            val exType = ExerciseType.fromString(pe.exerciseType)
            val previousSets = dao.getLastSessionSetsForExercise(matchedLocal.id).ifEmpty {
                dao.getRecentSetsForExercise(matchedLocal.id)
            }
            val rpeList = previousSets.mapNotNull { it.rpe }
            val avgRpe = if (rpeList.isNotEmpty()) rpeList.average().toFloat() else null
            val rpeSummary = if (avgRpe != null) {
                val formattedRpe = if (avgRpe % 1f == 0f) "${avgRpe.toInt()}" else String.format(Locale.US, "%.1f", avgRpe)
                "RPE Anterior: $formattedRpe"
            } else null

            val warmupCount = pe.warmupSets.coerceIn(0, 5)
            val targetSetsCount = pe.targetSets.coerceAtLeast(1)

            val warmupList = (1..warmupCount).map { idx ->
                ActiveSet(
                    setNumber = idx,
                    type = SetType.WARMUP,
                    weightKg = 0f,
                    reps = pe.targetReps,
                    timeSeconds = pe.targetTimeSeconds,
                    rpe = null,
                    isCompleted = false
                )
            }
            val workingList = (1..targetSetsCount).map { setNum ->
                val prevForSet = previousSets.getOrNull(setNum - 1) ?: previousSets.lastOrNull()
                val prescribedWeight = if (pe.targetWeightKg > 0f) pe.targetWeightKg else (prevForSet?.weightKg ?: 0f)
                ActiveSet(
                    setNumber = warmupCount + setNum,
                    type = SetType.NORMAL,
                    weightKg = if (exType == ExerciseType.BODYWEIGHT) 0f else prescribedWeight,
                    reps = if (pe.targetReps > 0) pe.targetReps else (prevForSet?.reps ?: 10),
                    timeSeconds = if (pe.targetTimeSeconds > 0) pe.targetTimeSeconds else (prevForSet?.timeSeconds ?: 0),
                    rpe = pe.targetRpe ?: prevForSet?.rpe,
                    isCompleted = false,
                    previousWeightKg = prevForSet?.weightKg,
                    previousReps = prevForSet?.reps,
                    previousTimeSeconds = prevForSet?.timeSeconds,
                    previousRpe = prevForSet?.rpe
                )
            }

            val synergistString = pe.synergistMuscleGroups.ifBlank { matchedLocal.synergistMuscleGroups }
            val synergistList = if (synergistString.isNotBlank()) {
                synergistString.split(",").mapNotNull {
                    it.trim().takeIf { s -> s.isNotEmpty() }?.let { s -> MuscleGroup.fromString(s) }
                }
            } else emptyList()

            ActiveExercise(
                exerciseId = matchedLocal.id,
                name = pe.exerciseName.ifBlank { matchedLocal.name },
                muscleGroup = MuscleGroup.fromString(pe.muscleGroup),
                exerciseType = exType,
                sets = warmupList + workingList,
                notes = "",
                previousPerformance = "",
                previousRpeSummary = rpeSummary,
                synergists = synergistList,
                targetTimeSeconds = pe.targetTimeSeconds,
                restBetweenSetsSeconds = if (pe.restBetweenSetsSeconds > 0) pe.restBetweenSetsSeconds else prescribed.restTimeSeconds,
                restBetweenExercisesSeconds = if (pe.restAfterExerciseSeconds > 0) pe.restAfterExerciseSeconds else prescribed.restBetweenExercisesSeconds
            )
        }

        return ActiveWorkout(
            routineId = null,
            prescribedRoutineId = prescribed.id,
            routineName = prescribed.name,
            startTimeMillis = System.currentTimeMillis(),
            exercises = activeExercises,
            defaultRestBetweenSetsSeconds = prescribed.restTimeSeconds,
            defaultRestBetweenExercisesSeconds = prescribed.restBetweenExercisesSeconds
        )
    }

    suspend fun getPreviousPerformanceSummary(exerciseId: Long, exerciseType: ExerciseType = ExerciseType.WEIGHT_REPS): String {
        val previousSets = dao.getRecentSetsForExercise(exerciseId)
        return if (previousSets.isNotEmpty()) {
            val best = previousSets.first()
            val rpeInfo = if (best.rpe != null) " @ RPE ${if (best.rpe % 1f == 0f) best.rpe.toInt() else best.rpe}" else ""
            when (exerciseType) {
                ExerciseType.TIME_BASED -> "Anterior: ${best.timeSeconds} seg$rpeInfo"
                ExerciseType.BODYWEIGHT -> "Anterior: ${best.reps} reps$rpeInfo"
                ExerciseType.WEIGHT_REPS -> "Anterior: ${best.weightKg.toInt()} kg × ${best.reps} reps$rpeInfo"
            }
        } else {
            "Primeira vez"
        }
    }

    suspend fun completeWorkout(activeWorkout: ActiveWorkout): WorkoutSummary {
        val endTime = System.currentTimeMillis()
        val durationSeconds = ((endTime - activeWorkout.startTimeMillis) / 1000).coerceAtLeast(1)

        val completedSets = mutableListOf<WorkoutSetEntity>()
        var totalVolumeKg = 0f
        var totalSetsCount = 0
        val exerciseVolumes = mutableMapOf<String, Float>()
        val prList = mutableListOf<PersonalRecord>()
        val exerciseSummaries = mutableListOf<ExerciseSummary>()

        activeWorkout.exercises.forEach { ex ->
            var exVolume = 0f
            val allDoneSets = ex.sets.filter { it.isCompleted }
            val workingDoneSets = allDoneSets.filter { it.type != SetType.WARMUP }

            allDoneSets.forEach { set ->
                completedSets.add(
                    WorkoutSetEntity(
                        sessionId = 0L, // will be replaced
                        exerciseId = ex.exerciseId,
                        exerciseName = ex.name,
                        muscleGroup = ex.muscleGroup.name,
                        setNumber = set.setNumber,
                        setType = set.type.name,
                        exerciseType = ex.exerciseType.name,
                        weightKg = if (ex.exerciseType == ExerciseType.WEIGHT_REPS) set.weightKg else 0f,
                        reps = if (ex.exerciseType == ExerciseType.TIME_BASED) set.timeSeconds else set.reps,
                        timeSeconds = set.timeSeconds,
                        rpe = set.rpe,
                        isCompleted = true,
                        notes = ex.notes,
                        timestamp = endTime
                    )
                )
            }

            // Séries de aquecimento são estritamente excluídas de Tonelagem, Séries Válidas e 1RM
            workingDoneSets.forEach { set ->
                val volume = if (ex.exerciseType == ExerciseType.WEIGHT_REPS) set.weightKg * set.reps else 0f
                totalVolumeKg += volume
                exVolume += volume
                totalSetsCount++

                if (ex.exerciseType == ExerciseType.WEIGHT_REPS && set.weightKg > 0f) {
                    val estimated1rm = OneRepMaxCalculator.calculate1RM(set.weightKg, set.reps, set.rpe)
                    val existingMaxWeight = dao.getMaxWeightForExercise(ex.exerciseId) ?: 0f
                    if (set.weightKg > existingMaxWeight) {
                        prList.add(
                            PersonalRecord(
                                exerciseId = ex.exerciseId,
                                exerciseName = ex.name,
                                maxWeightKg = set.weightKg,
                                repsAtMax = set.reps,
                                estimated1rm = estimated1rm,
                                isNew = true
                            )
                        )
                    }
                }
            }

            if (workingDoneSets.isNotEmpty()) {
                val summaryFormatted = when (ex.exerciseType) {
                    ExerciseType.TIME_BASED -> {
                        val maxTime = workingDoneSets.maxOfOrNull { it.timeSeconds } ?: 0
                        "${workingDoneSets.size} séries × ${maxTime} seg"
                    }
                    ExerciseType.BODYWEIGHT -> {
                        val maxReps = workingDoneSets.maxOfOrNull { it.reps } ?: 0
                        "${workingDoneSets.size} séries × ${maxReps} reps"
                    }
                    ExerciseType.WEIGHT_REPS -> {
                        val maxWeight = workingDoneSets.maxOfOrNull { it.weightKg } ?: 0f
                        val repsAtMax = workingDoneSets.firstOrNull { it.weightKg == maxWeight }?.reps ?: 0
                        if (maxWeight > 0f) {
                            "${workingDoneSets.size} séries × ${maxWeight.toInt()} kg (${repsAtMax} reps)"
                        } else {
                            "${workingDoneSets.size} séries × ${repsAtMax} reps"
                        }
                    }
                }

                val bestMetric = when (ex.exerciseType) {
                    ExerciseType.TIME_BASED -> "${workingDoneSets.maxOfOrNull { it.timeSeconds } ?: 0} seg"
                    ExerciseType.BODYWEIGHT -> "${workingDoneSets.maxOfOrNull { it.reps } ?: 0} reps"
                    ExerciseType.WEIGHT_REPS -> "${workingDoneSets.maxOfOrNull { it.weightKg }?.toInt() ?: 0} kg"
                }

                exerciseSummaries.add(
                    ExerciseSummary(
                        exerciseId = ex.exerciseId,
                        exerciseName = ex.name,
                        exerciseType = ex.exerciseType,
                        completedSetsCount = workingDoneSets.size,
                        summaryText = summaryFormatted,
                        bestMetricText = bestMetric
                    )
                )
            }

            if (exVolume > 0f) {
                exerciseVolumes[ex.name] = exVolume
            }
        }

        val completedExercisesCount = activeWorkout.exercises.count { ex ->
            ex.sets.any { it.isCompleted && it.type != SetType.WARMUP }
        }.let { workingExCount ->
            if (workingExCount > 0) workingExCount else activeWorkout.exercises.count { ex -> ex.sets.any { it.isCompleted } }
        }

        val heaviestExercise = exerciseVolumes.maxByOrNull { it.value }
        val heaviestName = heaviestExercise?.key ?: if (activeWorkout.exercises.isNotEmpty()) activeWorkout.exercises[0].name else "N/A"
        val heaviestVolume = heaviestExercise?.value ?: 0f

        val sessionEntity = WorkoutSessionEntity(
            routineId = activeWorkout.routineId,
            routineName = activeWorkout.routineName,
            startTimeMillis = activeWorkout.startTimeMillis,
            endTimeMillis = endTime,
            durationSeconds = durationSeconds,
            totalVolumeKg = totalVolumeKg,
            totalCompletedSets = totalSetsCount,
            totalExercises = completedExercisesCount,
            notes = ""
        )

        val sessionId = dao.insertSession(sessionEntity)
        val setsWithSessionId = completedSets.map { it.copy(sessionId = sessionId) }
        dao.insertSets(setsWithSessionId)

        val setsWithRpe = completedSets.filter { !it.setType.equals("WARMUP", ignoreCase = true) }.mapNotNull { it.rpe }
        val avgRpe = if (setsWithRpe.isNotEmpty()) {
            val avg = setsWithRpe.sum() / setsWithRpe.size
            (kotlin.math.round(avg * 10f) / 10f)
        } else null

        val dateFormat = SimpleDateFormat("dd 'de' MMMM 'de' yyyy, HH:mm", Locale("pt", "BR"))
        val dateFormatted = dateFormat.format(Date(endTime))

        return WorkoutSummary(
            sessionId = sessionId,
            routineName = activeWorkout.routineName,
            durationSeconds = durationSeconds,
            totalVolumeKg = totalVolumeKg,
            totalCompletedSets = totalSetsCount,
            totalExercises = completedExercisesCount,
            heaviestExerciseName = heaviestName,
            heaviestExerciseVolume = heaviestVolume,
            averageRpe = avgRpe,
            newRecords = prList.distinctBy { it.exerciseId },
            exerciseSummaries = exerciseSummaries,
            dateFormatted = dateFormatted
        )
    }

    suspend fun updateExercise(exercise: ExerciseEntity) {
        dao.updateExercise(exercise)
    }

    suspend fun deleteExercise(exercise: ExerciseEntity) {
        dao.deleteSetsForExercise(exercise.id)
        dao.deleteRoutineExercisesByExerciseId(exercise.id)
        dao.deleteExercise(exercise)
    }

    suspend fun getSetsForSession(sessionId: Long): List<WorkoutSetEntity> {
        return dao.getSetsForSessionSync(sessionId)
    }

    suspend fun deleteSession(sessionId: Long) {
        dao.deleteSetsForSession(sessionId)
        dao.deleteSession(sessionId)
    }

    fun getAllHistoricalSetsForExercise(exerciseId: Long): Flow<List<WorkoutSetEntity>> {
        return dao.getAllHistoricalSetsForExercise(exerciseId)
    }

    fun getAllCompletedSets(): Flow<List<WorkoutSetEntity>> {
        return dao.getAllCompletedSets()
    }

    suspend fun getLastSessionSetsForExercise(exerciseId: Long): List<WorkoutSetEntity> {
        return dao.getLastSessionSetsForExercise(exerciseId).ifEmpty {
            dao.getRecentSetsForExercise(exerciseId)
        }
    }

    suspend fun exportBackupJson(): String {
        return com.example.util.DatabaseBackupManager.createBackupJson(dao)
    }

    suspend fun restoreBackup(backupInfo: com.example.util.ParsedBackupInfo, replaceExisting: Boolean) {
        com.example.util.DatabaseBackupManager.restoreToDatabase(dao, backupInfo, replaceExisting)
    }

    // --- Active Workout Persistence & Auto-Save ---
    suspend fun saveActiveWorkoutState(workout: ActiveWorkout) {
        val json = com.example.util.ActiveWorkoutJsonSerializer.serialize(workout)
        dao.saveActiveWorkoutState(
            com.example.data.entity.ActiveWorkoutStateEntity(
                id = 1,
                workoutJson = json,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun getActiveWorkoutState(): ActiveWorkout? {
        val entity = dao.getActiveWorkoutState() ?: return null
        return com.example.util.ActiveWorkoutJsonSerializer.deserialize(entity.workoutJson)
    }

    suspend fun clearActiveWorkoutState() {
        dao.clearActiveWorkoutState()
    }

    // --- User Profile & Weight History Persistence ---
    val userProfileFlow: Flow<com.example.data.entity.ProfileEntity?> = dao.getUserProfileFlow()
    val allWeightHistory: Flow<List<com.example.data.entity.WeightHistoryEntity>> = dao.getAllWeightHistory()

    suspend fun getUserProfile(): com.example.data.entity.ProfileEntity? {
        return dao.getUserProfile()
    }

    suspend fun saveUserProfile(profile: com.example.data.entity.ProfileEntity) {
        dao.saveUserProfile(profile)
    }

    suspend fun updateUserProfile(profile: com.example.data.entity.ProfileEntity) {
        dao.updateUserProfile(profile)
    }

    suspend fun recordWeightEntry(weightKg: Float, notes: String = "") {
        val entry = com.example.data.entity.WeightHistoryEntity(
            weightKg = weightKg,
            dateMillis = System.currentTimeMillis(),
            notes = notes
        )
        dao.insertWeightHistory(entry)
        val currentProfile = dao.getUserProfile()
        if (currentProfile != null) {
            dao.updateUserProfile(
                currentProfile.copy(
                    currentWeightKg = weightKg,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }
}
