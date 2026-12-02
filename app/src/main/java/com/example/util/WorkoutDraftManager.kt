package com.example.util

import android.content.Context
import com.example.model.ActiveExercise
import com.example.model.ActiveSet
import com.example.model.ActiveWorkout
import com.example.model.ExerciseType
import com.example.model.MuscleGroup
import com.example.model.SetType
import org.json.JSONArray
import org.json.JSONObject

object WorkoutDraftManager {
    private const val PREFS_NAME = "ep_workout_draft_prefs"
    private const val KEY_DRAFT_JSON = "active_workout_draft_json"

    fun saveDraft(context: Context, workout: ActiveWorkout) {
        try {
            val root = JSONObject().apply {
                if (workout.routineId != null) put("routineId", workout.routineId)
                put("routineName", workout.routineName)
                put("startTimeMillis", workout.startTimeMillis)
                put("defaultRestBetweenSetsSeconds", workout.defaultRestBetweenSetsSeconds)
                put("defaultRestBetweenExercisesSeconds", workout.defaultRestBetweenExercisesSeconds)

                val exercisesArray = JSONArray()
                workout.exercises.forEach { ex ->
                    val exObj = JSONObject().apply {
                        put("localId", ex.localId)
                        put("exerciseId", ex.exerciseId)
                        put("name", ex.name)
                        put("muscleGroup", ex.muscleGroup.name)
                        put("exerciseType", ex.exerciseType.name)
                        put("notes", ex.notes)
                        put("previousPerformance", ex.previousPerformance)
                        put("targetTimeSeconds", ex.targetTimeSeconds)
                        put("restBetweenSetsSeconds", ex.restBetweenSetsSeconds)
                        put("restBetweenExercisesSeconds", ex.restBetweenExercisesSeconds)

                        val setsArray = JSONArray()
                        ex.sets.forEach { set ->
                            val sObj = JSONObject().apply {
                                put("id", set.id)
                                put("setNumber", set.setNumber)
                                put("type", set.type.name)
                                put("weightKg", set.weightKg.toDouble())
                                put("reps", set.reps)
                                put("timeSeconds", set.timeSeconds)
                                if (set.rpe != null) put("rpe", set.rpe.toDouble())
                                put("isCompleted", set.isCompleted)
                                if (set.previousWeightKg != null) put("previousWeightKg", set.previousWeightKg.toDouble())
                                if (set.previousReps != null) put("previousReps", set.previousReps)
                                if (set.previousTimeSeconds != null) put("previousTimeSeconds", set.previousTimeSeconds)
                                if (set.previousRpe != null) put("previousRpe", set.previousRpe.toDouble())
                            }
                            setsArray.put(sObj)
                        }
                        put("sets", setsArray)
                    }
                    exercisesArray.put(exObj)
                }
                put("exercises", exercisesArray)
            }

            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_DRAFT_JSON, root.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun loadDraft(context: Context): ActiveWorkout? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val jsonString = prefs.getString(KEY_DRAFT_JSON, null) ?: return null
        return try {
            val root = JSONObject(jsonString)
            val routineId = if (root.has("routineId")) root.getLong("routineId") else null
            val routineName = root.optString("routineName", "Treino em Andamento")
            val startTimeMillis = root.optLong("startTimeMillis", System.currentTimeMillis())
            val defaultRestSets = root.optInt("defaultRestBetweenSetsSeconds", 90)
            val defaultRestExercises = root.optInt("defaultRestBetweenExercisesSeconds", 120)

            val exercisesList = mutableListOf<ActiveExercise>()
            val exercisesArray = root.optJSONArray("exercises") ?: JSONArray()
            for (i in 0 until exercisesArray.length()) {
                val exObj = exercisesArray.getJSONObject(i)
                val localId = exObj.optString("localId", java.util.UUID.randomUUID().toString())
                val exerciseId = exObj.getLong("exerciseId")
                val name = exObj.getString("name")
                val muscleGroup = MuscleGroup.fromString(exObj.getString("muscleGroup"))
                val exerciseType = ExerciseType.fromString(exObj.optString("exerciseType", "WEIGHT_REPS"))
                val notes = exObj.optString("notes", "")
                val prevPerf = exObj.optString("previousPerformance", "")
                val targetTimeSeconds = exObj.optInt("targetTimeSeconds", 0)
                val restSets = exObj.optInt("restBetweenSetsSeconds", defaultRestSets)
                val restExercises = exObj.optInt("restBetweenExercisesSeconds", defaultRestExercises)

                val setsList = mutableListOf<ActiveSet>()
                val setsArray = exObj.optJSONArray("sets") ?: JSONArray()
                for (j in 0 until setsArray.length()) {
                    val sObj = setsArray.getJSONObject(j)
                    setsList.add(
                        ActiveSet(
                            id = sObj.optString("id", java.util.UUID.randomUUID().toString()),
                            setNumber = sObj.getInt("setNumber"),
                            type = SetType.fromString(sObj.optString("type", "NORMAL")),
                            weightKg = sObj.optDouble("weightKg", 0.0).toFloat(),
                            reps = sObj.optInt("reps", 0),
                            timeSeconds = sObj.optInt("timeSeconds", 0),
                            rpe = if (sObj.has("rpe")) sObj.getDouble("rpe").toFloat() else null,
                            isCompleted = sObj.optBoolean("isCompleted", false),
                            previousWeightKg = if (sObj.has("previousWeightKg")) sObj.getDouble("previousWeightKg").toFloat() else null,
                            previousReps = if (sObj.has("previousReps")) sObj.getInt("previousReps") else null,
                            previousTimeSeconds = if (sObj.has("previousTimeSeconds")) sObj.getInt("previousTimeSeconds") else null,
                            previousRpe = if (sObj.has("previousRpe")) sObj.getDouble("previousRpe").toFloat() else null
                        )
                    )
                }

                exercisesList.add(
                    ActiveExercise(
                        localId = localId,
                        exerciseId = exerciseId,
                        name = name,
                        muscleGroup = muscleGroup,
                        exerciseType = exerciseType,
                        sets = setsList,
                        notes = notes,
                        previousPerformance = prevPerf,
                        targetTimeSeconds = targetTimeSeconds,
                        restBetweenSetsSeconds = restSets,
                        restBetweenExercisesSeconds = restExercises
                    )
                )
            }

            ActiveWorkout(
                routineId = routineId,
                routineName = routineName,
                startTimeMillis = startTimeMillis,
                exercises = exercisesList,
                defaultRestBetweenSetsSeconds = defaultRestSets,
                defaultRestBetweenExercisesSeconds = defaultRestExercises
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun clearDraft(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_DRAFT_JSON).apply()
    }
}
