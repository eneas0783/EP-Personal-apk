package com.example.util

import com.example.model.ActiveExercise
import com.example.model.ActiveSet
import com.example.model.ActiveWorkout
import com.example.model.ExerciseType
import com.example.model.MuscleGroup
import com.example.model.SetType
import org.json.JSONArray
import org.json.JSONObject

object ActiveWorkoutJsonSerializer {

    fun serialize(workout: ActiveWorkout): String {
        val root = JSONObject()
        if (workout.routineId != null) {
            root.put("routineId", workout.routineId)
        } else {
            root.put("routineId", JSONObject.NULL)
        }
        if (workout.prescribedRoutineId != null) {
            root.put("prescribedRoutineId", workout.prescribedRoutineId)
        } else {
            root.put("prescribedRoutineId", JSONObject.NULL)
        }
        root.put("routineName", workout.routineName)
        root.put("startTimeMillis", workout.startTimeMillis)
        root.put("defaultRestBetweenSetsSeconds", workout.defaultRestBetweenSetsSeconds)
        root.put("defaultRestBetweenExercisesSeconds", workout.defaultRestBetweenExercisesSeconds)

        val exercisesArray = JSONArray()
        workout.exercises.forEach { ex ->
            val exObj = JSONObject()
            exObj.put("localId", ex.localId)
            exObj.put("exerciseId", ex.exerciseId)
            exObj.put("name", ex.name)
            exObj.put("muscleGroup", ex.muscleGroup.name)
            exObj.put("exerciseType", ex.exerciseType.name)
            exObj.put("notes", ex.notes)
            exObj.put("previousPerformance", ex.previousPerformance)
            exObj.put("targetTimeSeconds", ex.targetTimeSeconds)
            exObj.put("restBetweenSetsSeconds", ex.restBetweenSetsSeconds)
            exObj.put("restBetweenExercisesSeconds", ex.restBetweenExercisesSeconds)
            val synJsonArray = JSONArray()
            ex.synergists.forEach { synJsonArray.put(it.name) }
            exObj.put("synergists", synJsonArray)

            val setsArray = JSONArray()
            ex.sets.forEach { set ->
                val setObj = JSONObject()
                setObj.put("id", set.id)
                setObj.put("setNumber", set.setNumber)
                setObj.put("type", set.type.name)
                setObj.put("weightKg", set.weightKg.toDouble())
                setObj.put("reps", set.reps)
                setObj.put("timeSeconds", set.timeSeconds)
                setObj.put("isCompleted", set.isCompleted)
                if (set.rpe != null) setObj.put("rpe", set.rpe.toDouble()) else setObj.put("rpe", JSONObject.NULL)
                if (set.previousWeightKg != null) setObj.put("previousWeightKg", set.previousWeightKg.toDouble()) else setObj.put("previousWeightKg", JSONObject.NULL)
                if (set.previousReps != null) setObj.put("previousReps", set.previousReps) else setObj.put("previousReps", JSONObject.NULL)
                if (set.previousTimeSeconds != null) setObj.put("previousTimeSeconds", set.previousTimeSeconds) else setObj.put("previousTimeSeconds", JSONObject.NULL)
                if (set.previousRpe != null) setObj.put("previousRpe", set.previousRpe.toDouble()) else setObj.put("previousRpe", JSONObject.NULL)
                setsArray.put(setObj)
            }
            exObj.put("sets", setsArray)
            exercisesArray.put(exObj)
        }
        root.put("exercises", exercisesArray)

        return root.toString()
    }

    fun deserialize(jsonString: String): ActiveWorkout? {
        return try {
            val root = JSONObject(jsonString)
            val routineId = if (root.isNull("routineId")) null else root.getLong("routineId")
            val prescribedRoutineId = if (!root.has("prescribedRoutineId") || root.isNull("prescribedRoutineId")) {
                null
            } else {
                root.optString("prescribedRoutineId").ifBlank { null }
            }
            val routineName = root.optString("routineName", "Treino em Andamento")
            val startTimeMillis = root.optLong("startTimeMillis", System.currentTimeMillis())
            val defaultRestSets = root.optInt("defaultRestBetweenSetsSeconds", 90)
            val defaultRestExercises = root.optInt("defaultRestBetweenExercisesSeconds", 120)

            val exercisesArray = root.optJSONArray("exercises") ?: JSONArray()
            val exercisesList = mutableListOf<ActiveExercise>()

            for (i in 0 until exercisesArray.length()) {
                val exObj = exercisesArray.getJSONObject(i)
                val localId = exObj.optString("localId", java.util.UUID.randomUUID().toString())
                val exerciseId = exObj.optLong("exerciseId", 0L)
                val name = exObj.optString("name", "Exercício")
                val muscleGroupStr = exObj.optString("muscleGroup", "PEITO")
                val exerciseTypeStr = exObj.optString("exerciseType", "WEIGHT_REPS")
                val notes = exObj.optString("notes", "")
                val previousPerformance = exObj.optString("previousPerformance", "")
                val targetTimeSeconds = exObj.optInt("targetTimeSeconds", 0)
                val restBetweenSetsSeconds = exObj.optInt("restBetweenSetsSeconds", defaultRestSets)
                val restBetweenExercisesSeconds = exObj.optInt("restBetweenExercisesSeconds", defaultRestExercises)

                val setsArray = exObj.optJSONArray("sets") ?: JSONArray()
                val setsList = mutableListOf<ActiveSet>()

                for (j in 0 until setsArray.length()) {
                    val setObj = setsArray.getJSONObject(j)
                    val setId = setObj.optString("id", java.util.UUID.randomUUID().toString())
                    val setNumber = setObj.optInt("setNumber", j + 1)
                    val setTypeStr = setObj.optString("type", "NORMAL")
                    val weightKg = setObj.optDouble("weightKg", 0.0).toFloat()
                    val reps = setObj.optInt("reps", 0)
                    val timeSeconds = setObj.optInt("timeSeconds", 0)
                    val isCompleted = setObj.optBoolean("isCompleted", false)
                    val rpe = if (setObj.isNull("rpe")) null else setObj.optDouble("rpe").toFloat()
                    val prevWeight = if (setObj.isNull("previousWeightKg")) null else setObj.optDouble("previousWeightKg").toFloat()
                    val prevReps = if (setObj.isNull("previousReps")) null else setObj.optInt("previousReps")
                    val prevTime = if (setObj.isNull("previousTimeSeconds")) null else setObj.optInt("previousTimeSeconds")
                    val prevRpe = if (setObj.isNull("previousRpe")) null else setObj.optDouble("previousRpe").toFloat()

                    setsList.add(
                        ActiveSet(
                            id = setId,
                            setNumber = setNumber,
                            type = SetType.fromString(setTypeStr),
                            weightKg = weightKg,
                            reps = reps,
                            timeSeconds = timeSeconds,
                            rpe = rpe,
                            isCompleted = isCompleted,
                            previousWeightKg = prevWeight,
                            previousReps = prevReps,
                            previousTimeSeconds = prevTime,
                            previousRpe = prevRpe
                        )
                    )
                }

                exercisesList.add(
                    ActiveExercise(
                        localId = localId,
                        exerciseId = exerciseId,
                        name = name,
                        muscleGroup = MuscleGroup.fromString(muscleGroupStr),
                        exerciseType = ExerciseType.fromString(exerciseTypeStr),
                        sets = setsList,
                        notes = notes,
                        previousPerformance = previousPerformance,
                        targetTimeSeconds = targetTimeSeconds,
                        restBetweenSetsSeconds = restBetweenSetsSeconds,
                        restBetweenExercisesSeconds = restBetweenExercisesSeconds,
                        synergists = run {
                            val synArray = exObj.optJSONArray("synergists") ?: JSONArray()
                            (0 until synArray.length()).mapNotNull { sIdx ->
                                try { MuscleGroup.fromString(synArray.getString(sIdx)) } catch (e: Exception) { null }
                            }
                        }
                    )
                )
            }

            ActiveWorkout(
                routineId = routineId,
                prescribedRoutineId = prescribedRoutineId,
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
}
