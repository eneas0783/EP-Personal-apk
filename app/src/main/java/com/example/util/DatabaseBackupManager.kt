package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.dao.WorkoutDao
import com.example.data.entity.ExerciseEntity
import com.example.data.entity.RoutineEntity
import com.example.data.entity.RoutineExerciseEntity
import com.example.data.entity.RoutineFolderEntity
import com.example.data.entity.WorkoutSessionEntity
import com.example.data.entity.WorkoutSetEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ParsedBackupInfo(
    val appName: String,
    val dateFormatted: String,
    val exercisesCount: Int,
    val routinesCount: Int,
    val sessionsCount: Int,
    val setsCount: Int,
    val exercises: List<ExerciseEntity>,
    val routines: List<RoutineEntity>,
    val routineExercises: List<RoutineExerciseEntity>,
    val sessions: List<WorkoutSessionEntity>,
    val sets: List<WorkoutSetEntity>,
    val routineFolders: List<RoutineFolderEntity> = emptyList()
)

data class SharedWorkoutExercise(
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
    val warmupSets: Int = 0,
    val equipment: String = "Livre / Máquina"
)

data class SharedWorkout(
    val name: String,
    val description: String = "",
    val restTimeSeconds: Int = 90,
    val restBetweenExercisesSeconds: Int = 120,
    val exercises: List<SharedWorkoutExercise>
)

data class SharedRoutineInfo(
    val routineName: String,
    val description: String,
    val dateFormatted: String,
    val workouts: List<SharedWorkout>,
    val totalExercisesCount: Int
)

object DatabaseBackupManager {

    private const val BACKUP_VERSION = 2
    private const val SHARED_ROUTINE_EXPORT_TYPE = "EP_TRAINING_SHARED_ROUTINE"

    suspend fun createBackupJson(dao: WorkoutDao): String {
        val root = JSONObject()
        val timestamp = System.currentTimeMillis()
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR"))

        root.put("appName", "EP Training")
        root.put("backupVersion", BACKUP_VERSION)
        root.put("createdAt", timestamp)
        root.put("dateFormatted", dateFormat.format(Date(timestamp)))

        // 1. Exercises
        val exercises = dao.getAllExercisesSync()
        val exercisesArray = JSONArray()
        exercises.forEach { ex ->
            val obj = JSONObject().apply {
                put("id", ex.id)
                put("name", ex.name)
                put("muscleGroup", ex.muscleGroup)
                put("equipment", ex.equipment)
                put("exerciseType", ex.exerciseType)
                put("notes", ex.notes)
                put("isCustom", ex.isCustom)
                put("synergistMuscleGroups", ex.synergistMuscleGroups)
                put("defaultWarmupSets", ex.defaultWarmupSets)
            }
            exercisesArray.put(obj)
        }
        root.put("exercises", exercisesArray)

        // 1.5 Routine Folders
        val folders = dao.getAllRoutineFoldersSync()
        val foldersArray = JSONArray()
        folders.forEach { f ->
            val obj = JSONObject().apply {
                put("id", f.id)
                put("name", f.name)
                put("description", f.description)
                put("isActive", f.isActive)
                put("createdAt", f.createdAt)
            }
            foldersArray.put(obj)
        }
        root.put("routineFolders", foldersArray)

        // 2. Routines
        val routines = dao.getAllRoutinesSync()
        val routinesArray = JSONArray()
        routines.forEach { r ->
            val obj = JSONObject().apply {
                put("id", r.id)
                put("name", r.name)
                put("description", r.description)
                put("restTimeSeconds", r.restTimeSeconds)
                put("restBetweenExercisesSeconds", r.restBetweenExercisesSeconds)
                if (r.folderId != null) put("folderId", r.folderId)
                put("createdAt", r.createdAt)
            }
            routinesArray.put(obj)
        }
        root.put("routines", routinesArray)

        // 3. Routine Exercises
        val routineExercises = dao.getAllRoutineExercisesSync()
        val routineExArray = JSONArray()
        routineExercises.forEach { re ->
            val obj = JSONObject().apply {
                put("id", re.id)
                put("routineId", re.routineId)
                put("exerciseId", re.exerciseId)
                put("exerciseName", re.exerciseName)
                put("muscleGroup", re.muscleGroup)
                put("exerciseType", re.exerciseType)
                put("orderIndex", re.orderIndex)
                put("targetSets", re.targetSets)
                put("targetReps", re.targetReps)
                put("targetWeightKg", re.targetWeightKg.toDouble())
                put("targetTimeSeconds", re.targetTimeSeconds)
                if (re.targetRpe != null) put("targetRpe", re.targetRpe.toDouble())
                put("restBetweenSetsSeconds", re.restBetweenSetsSeconds)
                put("restAfterExerciseSeconds", re.restAfterExerciseSeconds)
                put("synergistMuscleGroups", re.synergistMuscleGroups)
                put("warmupSets", re.warmupSets)
            }
            routineExArray.put(obj)
        }
        root.put("routineExercises", routineExArray)

        // 4. Workout Sessions
        val sessions = dao.getAllSessionsSync()
        val sessionsArray = JSONArray()
        sessions.forEach { s ->
            val obj = JSONObject().apply {
                put("id", s.id)
                if (s.routineId != null) put("routineId", s.routineId)
                put("routineName", s.routineName)
                put("startTimeMillis", s.startTimeMillis)
                put("endTimeMillis", s.endTimeMillis)
                put("durationSeconds", s.durationSeconds)
                put("totalVolumeKg", s.totalVolumeKg.toDouble())
                put("totalCompletedSets", s.totalCompletedSets)
                put("totalExercises", s.totalExercises)
                put("notes", s.notes)
            }
            sessionsArray.put(obj)
        }
        root.put("workoutSessions", sessionsArray)

        // 5. Workout Sets
        val sets = dao.getAllSetsSync()
        val setsArray = JSONArray()
        sets.forEach { set ->
            val obj = JSONObject().apply {
                put("id", set.id)
                put("sessionId", set.sessionId)
                put("exerciseId", set.exerciseId)
                put("exerciseName", set.exerciseName)
                put("muscleGroup", set.muscleGroup)
                put("setNumber", set.setNumber)
                put("setType", set.setType)
                put("exerciseType", set.exerciseType)
                put("weightKg", set.weightKg.toDouble())
                put("reps", set.reps)
                put("timeSeconds", set.timeSeconds)
                if (set.rpe != null) put("rpe", set.rpe.toDouble())
                put("isCompleted", set.isCompleted)
                put("notes", set.notes)
                put("timestamp", set.timestamp)
            }
            setsArray.put(obj)
        }
        root.put("workoutSets", setsArray)

        return root.toString(2)
    }

    fun parseBackupJson(jsonString: String): ParsedBackupInfo {
        val root = JSONObject(jsonString)
        if (root.optString("exportType") == SHARED_ROUTINE_EXPORT_TYPE) {
            throw IllegalArgumentException("Arquivo é uma rotina compartilhada, não um backup completo.")
        }
        val appName = root.optString("appName", "EP Training")
        val dateFormatted = root.optString("dateFormatted", "Data desconhecida")

        // Parse Exercises
        val exercisesList = mutableListOf<ExerciseEntity>()
        val exercisesArray = root.optJSONArray("exercises") ?: JSONArray()
        for (i in 0 until exercisesArray.length()) {
            val obj = exercisesArray.getJSONObject(i)
            exercisesList.add(
                ExerciseEntity(
                    id = obj.optLong("id", 0L),
                    name = obj.getString("name"),
                    muscleGroup = obj.getString("muscleGroup"),
                    equipment = obj.optString("equipment", "Barra / Halter"),
                    exerciseType = obj.optString("exerciseType", "WEIGHT_REPS"),
                    notes = obj.optString("notes", ""),
                    isCustom = obj.optBoolean("isCustom", false),
                    synergistMuscleGroups = obj.optString("synergistMuscleGroups", ""),
                    defaultWarmupSets = obj.optInt("defaultWarmupSets", 0)
                )
            )
        }

        // Parse Routine Folders
        val foldersList = mutableListOf<RoutineFolderEntity>()
        val foldersArray = root.optJSONArray("routineFolders") ?: JSONArray()
        for (i in 0 until foldersArray.length()) {
            val obj = foldersArray.getJSONObject(i)
            foldersList.add(
                RoutineFolderEntity(
                    id = obj.optLong("id", 0L),
                    name = obj.getString("name"),
                    description = obj.optString("description", ""),
                    isActive = obj.optBoolean("isActive", true),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        // Parse Routines
        val routinesList = mutableListOf<RoutineEntity>()
        val routinesArray = root.optJSONArray("routines") ?: JSONArray()
        for (i in 0 until routinesArray.length()) {
            val obj = routinesArray.getJSONObject(i)
            routinesList.add(
                RoutineEntity(
                    id = obj.optLong("id", 0L),
                    name = obj.getString("name"),
                    description = obj.optString("description", ""),
                    restTimeSeconds = obj.optInt("restTimeSeconds", 90),
                    restBetweenExercisesSeconds = obj.optInt("restBetweenExercisesSeconds", 120),
                    folderId = if (obj.has("folderId") && !obj.isNull("folderId")) obj.getLong("folderId") else null,
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        // Parse Routine Exercises
        val routineExList = mutableListOf<RoutineExerciseEntity>()
        val routineExArray = root.optJSONArray("routineExercises") ?: JSONArray()
        for (i in 0 until routineExArray.length()) {
            val obj = routineExArray.getJSONObject(i)
            routineExList.add(
                RoutineExerciseEntity(
                    id = obj.optLong("id", 0L),
                    routineId = obj.getLong("routineId"),
                    exerciseId = obj.getLong("exerciseId"),
                    exerciseName = obj.getString("exerciseName"),
                    muscleGroup = obj.getString("muscleGroup"),
                    exerciseType = obj.optString("exerciseType", "WEIGHT_REPS"),
                    orderIndex = obj.optInt("orderIndex", i),
                    targetSets = obj.optInt("targetSets", 4),
                    targetReps = obj.optInt("targetReps", 10),
                    targetWeightKg = obj.optDouble("targetWeightKg", 0.0).toFloat(),
                    targetTimeSeconds = obj.optInt("targetTimeSeconds", 0),
                    targetRpe = if (obj.has("targetRpe") && !obj.isNull("targetRpe")) obj.getDouble("targetRpe").toFloat() else null,
                    restBetweenSetsSeconds = obj.optInt("restBetweenSetsSeconds", 60),
                    restAfterExerciseSeconds = obj.optInt("restAfterExerciseSeconds", 120),
                    synergistMuscleGroups = obj.optString("synergistMuscleGroups", ""),
                    warmupSets = obj.optInt("warmupSets", 0)
                )
            )
        }

        // Parse Workout Sessions
        val sessionsList = mutableListOf<WorkoutSessionEntity>()
        val sessionsArray = root.optJSONArray("workoutSessions") ?: JSONArray()
        for (i in 0 until sessionsArray.length()) {
            val obj = sessionsArray.getJSONObject(i)
            sessionsList.add(
                WorkoutSessionEntity(
                    id = obj.optLong("id", 0L),
                    routineId = if (obj.has("routineId") && !obj.isNull("routineId")) obj.getLong("routineId") else null,
                    routineName = obj.getString("routineName"),
                    startTimeMillis = obj.getLong("startTimeMillis"),
                    endTimeMillis = obj.optLong("endTimeMillis", obj.getLong("startTimeMillis")),
                    durationSeconds = obj.optLong("durationSeconds", 0L),
                    totalVolumeKg = obj.optDouble("totalVolumeKg", 0.0).toFloat(),
                    totalCompletedSets = obj.optInt("totalCompletedSets", 0),
                    totalExercises = obj.optInt("totalExercises", 0),
                    notes = obj.optString("notes", "")
                )
            )
        }

        // Parse Workout Sets
        val setsList = mutableListOf<WorkoutSetEntity>()
        val setsArray = root.optJSONArray("workoutSets") ?: JSONArray()
        for (i in 0 until setsArray.length()) {
            val obj = setsArray.getJSONObject(i)
            setsList.add(
                WorkoutSetEntity(
                    id = obj.optLong("id", 0L),
                    sessionId = obj.getLong("sessionId"),
                    exerciseId = obj.getLong("exerciseId"),
                    exerciseName = obj.getString("exerciseName"),
                    muscleGroup = obj.getString("muscleGroup"),
                    setNumber = obj.getInt("setNumber"),
                    setType = obj.optString("setType", "NORMAL"),
                    exerciseType = obj.optString("exerciseType", "WEIGHT_REPS"),
                    weightKg = obj.getDouble("weightKg").toFloat(),
                    reps = obj.getInt("reps"),
                    timeSeconds = obj.optInt("timeSeconds", 0),
                    rpe = if (obj.has("rpe") && !obj.isNull("rpe")) obj.getDouble("rpe").toFloat() else null,
                    isCompleted = obj.optBoolean("isCompleted", true),
                    notes = obj.optString("notes", ""),
                    timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                )
            )
        }

        return ParsedBackupInfo(
            appName = appName,
            dateFormatted = dateFormatted,
            exercisesCount = exercisesList.size,
            routinesCount = routinesList.size,
            sessionsCount = sessionsList.size,
            setsCount = setsList.size,
            exercises = exercisesList,
            routines = routinesList,
            routineExercises = routineExList,
            sessions = sessionsList,
            sets = setsList,
            routineFolders = foldersList
        )
    }

    suspend fun restoreToDatabase(
        dao: WorkoutDao,
        backupInfo: ParsedBackupInfo,
        replaceExisting: Boolean
    ) {
        val existingFolderIds = if (replaceExisting) emptySet() else dao.getAllRoutineFoldersSync().map { it.id }.toSet()
        val validFolderIds = existingFolderIds + backupInfo.routineFolders.map { it.id }.toSet()

        val sanitizedRoutines = backupInfo.routines.map { routine ->
            if (routine.folderId != null && routine.folderId !in validFolderIds) {
                routine.copy(folderId = null)
            } else {
                routine
            }
        }

        val existingRoutineIds = if (replaceExisting) emptySet() else dao.getAllRoutinesSync().map { it.id }.toSet()
        val validRoutineIds = existingRoutineIds + sanitizedRoutines.map { it.id }.toSet()
        val sanitizedRoutineExercises = backupInfo.routineExercises.filter { it.routineId in validRoutineIds }

        dao.restoreBackupData(
            exercises = backupInfo.exercises,
            routineFolders = backupInfo.routineFolders,
            routines = sanitizedRoutines,
            routineExercises = sanitizedRoutineExercises,
            sessions = backupInfo.sessions,
            sets = backupInfo.sets,
            replaceExisting = replaceExisting
        )
    }

    // --- Exportar / Importar Rotina Compartilhável (JSON Legível) ---

    suspend fun createSharedRoutineJson(dao: WorkoutDao, folderId: Long?): String {
        val folder = if (folderId != null) dao.getRoutineFolderById(folderId) else null
        val routines = if (folderId != null) {
            dao.getRoutinesInFolderSync(folderId)
        } else {
            dao.getUngroupedRoutinesSync().ifEmpty { dao.getAllRoutinesSync() }
        }
        val exercisesById = dao.getAllExercisesSync().associateBy { it.id }

        val workoutsWithExercises = routines.map { routine ->
            routine to dao.getRoutineExercisesSync(routine.id)
        }

        return buildSharedRoutineJsonString(
            routineName = folder?.name ?: "Minhas Fichas EP Training",
            description = folder?.description ?: "",
            workoutsWithExercises = workoutsWithExercises,
            exercisesById = exercisesById
        )
    }

    fun buildSharedRoutineJsonString(
        routineName: String,
        description: String,
        workoutsWithExercises: List<Pair<RoutineEntity, List<RoutineExerciseEntity>>>,
        exercisesById: Map<Long, ExerciseEntity> = emptyMap()
    ): String {
        val timestamp = System.currentTimeMillis()
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR"))

        val root = JSONObject().apply {
            put("appName", "EP Training")
            put("exportType", SHARED_ROUTINE_EXPORT_TYPE)
            put("schemaVersion", 1)
            put("createdAt", timestamp)
            put("dateFormatted", dateFormat.format(Date(timestamp)))
            put("routineName", routineName)
            put("description", description)
        }

        val workoutsArray = JSONArray()
        workoutsWithExercises.forEach { (routine, exercises) ->
            val exercisesArray = JSONArray()
            exercises.sortedBy { it.orderIndex }.forEachIndexed { idx, re ->
                val libEx = exercisesById[re.exerciseId]
                val exObj = JSONObject().apply {
                    put("exerciseName", re.exerciseName)
                    put("muscleGroup", re.muscleGroup)
                    put("exerciseType", re.exerciseType)
                    put("equipment", libEx?.equipment ?: "Livre / Máquina")
                    put("orderIndex", idx)
                    put("targetSets", re.targetSets)
                    put("targetReps", re.targetReps)
                    put("targetWeightKg", re.targetWeightKg.toDouble())
                    put("targetTimeSeconds", re.targetTimeSeconds)
                    if (re.targetRpe != null) put("targetRpe", re.targetRpe.toDouble())
                    put("restBetweenSetsSeconds", re.restBetweenSetsSeconds)
                    put("restAfterExerciseSeconds", re.restAfterExerciseSeconds)
                    put("synergistMuscleGroups", re.synergistMuscleGroups.ifBlank { libEx?.synergistMuscleGroups ?: "" })
                    put("warmupSets", re.warmupSets)
                }
                exercisesArray.put(exObj)
            }

            val workoutObj = JSONObject().apply {
                put("name", routine.name)
                put("description", routine.description)
                put("restTimeSeconds", routine.restTimeSeconds)
                put("restBetweenExercisesSeconds", routine.restBetweenExercisesSeconds)
                put("exercises", exercisesArray)
            }
            workoutsArray.put(workoutObj)
        }

        root.put("workouts", workoutsArray)
        return root.toString(2)
    }

    fun parseSharedRoutineJson(jsonString: String): SharedRoutineInfo {
        val root = JSONObject(jsonString)
        val workoutsArray = root.optJSONArray("workouts")
            ?: throw IllegalArgumentException("Formato de rotina inválido: campo 'workouts' ausente.")

        val routineName = root.optString("routineName", "").ifBlank { "Rotina Importada" }
        val description = root.optString("description", "")
        val dateFormatted = root.optString("dateFormatted", "Arquivo compartilhado")

        val workouts = mutableListOf<SharedWorkout>()
        var totalExercises = 0

        for (i in 0 until workoutsArray.length()) {
            val wObj = workoutsArray.getJSONObject(i)
            val exArray = wObj.optJSONArray("exercises") ?: JSONArray()
            val exList = mutableListOf<SharedWorkoutExercise>()
            for (j in 0 until exArray.length()) {
                val eObj = exArray.getJSONObject(j)
                exList.add(
                    SharedWorkoutExercise(
                        exerciseName = eObj.getString("exerciseName"),
                        muscleGroup = eObj.optString("muscleGroup", "PEITO"),
                        exerciseType = eObj.optString("exerciseType", "WEIGHT_REPS"),
                        orderIndex = eObj.optInt("orderIndex", j),
                        targetSets = eObj.optInt("targetSets", 4),
                        targetReps = eObj.optInt("targetReps", 10),
                        targetWeightKg = eObj.optDouble("targetWeightKg", 0.0).toFloat(),
                        targetTimeSeconds = eObj.optInt("targetTimeSeconds", 0),
                        targetRpe = if (eObj.has("targetRpe") && !eObj.isNull("targetRpe")) eObj.getDouble("targetRpe").toFloat() else null,
                        restBetweenSetsSeconds = eObj.optInt("restBetweenSetsSeconds", 60),
                        restAfterExerciseSeconds = eObj.optInt("restAfterExerciseSeconds", 120),
                        synergistMuscleGroups = eObj.optString("synergistMuscleGroups", ""),
                        warmupSets = eObj.optInt("warmupSets", 0),
                        equipment = eObj.optString("equipment", "Livre / Máquina")
                    )
                )
            }
            totalExercises += exList.size
            workouts.add(
                SharedWorkout(
                    name = wObj.getString("name"),
                    description = wObj.optString("description", ""),
                    restTimeSeconds = wObj.optInt("restTimeSeconds", 90),
                    restBetweenExercisesSeconds = wObj.optInt("restBetweenExercisesSeconds", 120),
                    exercises = exList
                )
            )
        }

        if (workouts.isEmpty()) {
            throw IllegalArgumentException("A rotina compartilhada não possui nenhuma ficha.")
        }

        return SharedRoutineInfo(
            routineName = routineName,
            description = description,
            dateFormatted = dateFormatted,
            workouts = workouts,
            totalExercisesCount = totalExercises
        )
    }

    suspend fun importSharedRoutineToDatabase(
        dao: WorkoutDao,
        sharedInfo: SharedRoutineInfo
    ): Long {
        val folderId = dao.insertRoutineFolder(
            RoutineFolderEntity(
                name = sharedInfo.routineName.trim(),
                description = sharedInfo.description.trim(),
                isActive = true,
                createdAt = System.currentTimeMillis()
            )
        )

        val existingExercises = dao.getAllExercisesSync()
            .associateBy { it.name.trim().lowercase(Locale.getDefault()) }
            .toMutableMap()

        sharedInfo.workouts.forEach { workout ->
            val routineId = dao.insertRoutine(
                RoutineEntity(
                    name = workout.name.trim(),
                    description = workout.description.trim(),
                    restTimeSeconds = workout.restTimeSeconds,
                    restBetweenExercisesSeconds = workout.restBetweenExercisesSeconds,
                    folderId = folderId,
                    createdAt = System.currentTimeMillis()
                )
            )

            val routineExercisesToInsert = workout.exercises.mapIndexed { idx, ex ->
                val normalizedKey = ex.exerciseName.trim().lowercase(Locale.getDefault())
                val resolvedExercise = existingExercises[normalizedKey] ?: run {
                    val created = ExerciseEntity(
                        name = ex.exerciseName.trim().take(37),
                        muscleGroup = ex.muscleGroup,
                        equipment = ex.equipment.ifBlank { "Livre / Máquina" },
                        exerciseType = ex.exerciseType,
                        isCustom = true,
                        synergistMuscleGroups = ex.synergistMuscleGroups,
                        defaultWarmupSets = ex.warmupSets.coerceIn(0, 5)
                    )
                    val newId = dao.insertExercise(created)
                    val inserted = created.copy(id = newId)
                    existingExercises[normalizedKey] = inserted
                    inserted
                }

                RoutineExerciseEntity(
                    routineId = routineId,
                    exerciseId = resolvedExercise.id,
                    exerciseName = resolvedExercise.name,
                    muscleGroup = resolvedExercise.muscleGroup,
                    exerciseType = resolvedExercise.exerciseType,
                    orderIndex = idx,
                    targetSets = ex.targetSets.coerceAtLeast(1),
                    targetReps = ex.targetReps.coerceAtLeast(1),
                    targetWeightKg = ex.targetWeightKg,
                    targetTimeSeconds = ex.targetTimeSeconds,
                    targetRpe = ex.targetRpe,
                    restBetweenSetsSeconds = ex.restBetweenSetsSeconds,
                    restAfterExerciseSeconds = ex.restAfterExerciseSeconds,
                    synergistMuscleGroups = ex.synergistMuscleGroups.ifBlank { resolvedExercise.synergistMuscleGroups },
                    warmupSets = ex.warmupSets.coerceIn(0, 5)
                )
            }

            if (routineExercisesToInsert.isNotEmpty()) {
                dao.insertRoutineExercises(routineExercisesToInsert)
            }
        }

        return folderId
    }

    fun writeBackupToUri(context: Context, uri: Uri, jsonString: String): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(jsonString.toByteArray(Charsets.UTF_8))
                outputStream.flush()
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun readBackupFromUri(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun shareBackupFile(context: Context, jsonString: String) {
        try {
            val cachePath = File(context.cacheDir, "backups")
            cachePath.mkdirs()
            val fileName = "EP_Training_Backup_${System.currentTimeMillis()}.json"
            val file = File(cachePath, fileName)
            FileOutputStream(file).use { out ->
                out.write(jsonString.toByteArray(Charsets.UTF_8))
            }
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "Backup EP Training")
                putExtra(Intent.EXTRA_TEXT, "Arquivo de backup do banco de dados do EP Training.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Salvar / Compartilhar Backup"))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun shareRoutineFile(context: Context, routineName: String, jsonString: String) {
        try {
            val cachePath = File(context.cacheDir, "backups")
            cachePath.mkdirs()
            val safeName = routineName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "Rotina" }
            val fileName = "EP_Rotina_${safeName}_${System.currentTimeMillis()}.json"
            val file = File(cachePath, fileName)
            FileOutputStream(file).use { out ->
                out.write(jsonString.toByteArray(Charsets.UTF_8))
            }
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "Rotina EP Training: $routineName")
                putExtra(Intent.EXTRA_TEXT, "Confira minha rotina de treinos '$routineName' no EP Training! Importe este arquivo JSON no app.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Compartilhar Rotina"))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
