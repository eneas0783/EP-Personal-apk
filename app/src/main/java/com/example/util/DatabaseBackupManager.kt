package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.dao.WorkoutDao
import com.example.data.entity.ExerciseEntity
import com.example.data.entity.RoutineEntity
import com.example.data.entity.RoutineExerciseEntity
import com.example.data.entity.WorkoutSessionEntity
import com.example.data.entity.WorkoutSetEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStream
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
    val sets: List<WorkoutSetEntity>
)

object DatabaseBackupManager {

    private const val BACKUP_VERSION = 1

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
                    targetRpe = if (obj.has("targetRpe")) obj.getDouble("targetRpe").toFloat() else null,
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
                    routineId = if (obj.has("routineId")) obj.getLong("routineId") else null,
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
            sets = setsList
        )
    }

    suspend fun restoreToDatabase(
        dao: WorkoutDao,
        backupInfo: ParsedBackupInfo,
        replaceExisting: Boolean
    ) {
        dao.restoreBackupData(
            exercises = backupInfo.exercises,
            routines = backupInfo.routines,
            routineExercises = backupInfo.routineExercises,
            sessions = backupInfo.sessions,
            sets = backupInfo.sets,
            replaceExisting = replaceExisting
        )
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
}
