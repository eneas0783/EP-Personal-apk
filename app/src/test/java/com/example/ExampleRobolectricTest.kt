package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.MuscleGroup
import com.example.model.MuscleVolumeProgression
import com.example.model.VolumeTrend
import com.example.util.OneRepMaxCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("EP Training", appName)
    }

    @Test
    fun `calculate 1RM using Epley formula`() {
        // 100 kg for 10 reps -> 100 * (1 + 10/30) = 133.33 kg
        val oneRm = OneRepMaxCalculator.calculate1RM(100f, 10)
        assertEquals(133.33f, oneRm, 0.1f)

        // Load zones should have 7 zones (100% to 70%)
        val zones = OneRepMaxCalculator.getLoadZones(oneRm)
        assertEquals(7, zones.size)
        assertEquals(100, zones[0].percentage)
        assertEquals(70, zones[6].percentage)
        assertTrue(zones[0].weightKg > zones[6].weightKg)
    }

    @Test
    fun `volume progression trend calculations`() {
        // Increasing volume -> UP trend (green)
        val progressing = MuscleVolumeProgression(
            muscleGroup = MuscleGroup.PEITO,
            currentWeekVolumeKg = 5200f,
            previousWeekVolumeKg = 4500f,
            targetVolumeKg = 5000f,
            trend = VolumeTrend.UP,
            percentageChange = 15.5f,
            totalSetsThisWeek = 14
        )
        assertEquals(VolumeTrend.UP, progressing.trend)
        assertTrue(progressing.percentageChange > 0f)

        // Decreasing volume -> DOWN trend (red)
        val regressing = MuscleVolumeProgression(
            muscleGroup = MuscleGroup.COSTAS_DORSAIS,
            currentWeekVolumeKg = 3800f,
            previousWeekVolumeKg = 4200f,
            targetVolumeKg = 4500f,
            trend = VolumeTrend.DOWN,
            percentageChange = -9.5f,
            totalSetsThisWeek = 10
        )
        assertEquals(VolumeTrend.DOWN, regressing.trend)
        assertTrue(regressing.percentageChange < 0f)
    }

    @Test
    fun `notification channels and timer progress builder`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.util.NotificationHelper.createNotificationChannels(context)

        val progressNotif = com.example.util.NotificationHelper.buildProgressNotification(
            context = context,
            remainingSeconds = 45,
            totalSeconds = 90,
            label = "Descanso entre séries",
            isExerciseTransition = false
        )
        org.junit.Assert.assertNotNull(progressNotif)

        val transitionNotif = com.example.util.NotificationHelper.buildProgressNotification(
            context = context,
            remainingSeconds = 60,
            totalSeconds = 120,
            label = "Descanso entre exercícios",
            isExerciseTransition = true
        )
        org.junit.Assert.assertNotNull(transitionNotif)
    }

    @Test
    fun `calculate 1RM with RPE`() {
        // 100 kg for 5 reps @ RPE 8 -> 2 reps in reserve -> effective reps = 7
        // 100 * (1 + 7/30) = 123.33 kg
        val oneRmRpe8 = OneRepMaxCalculator.calculate1RM(100f, 5, 8f)
        assertEquals(123.33f, oneRmRpe8, 0.1f)

        // 100 kg for 5 reps @ RPE 10 -> 0 reps in reserve -> effective reps = 5
        // 100 * (1 + 5/30) = 116.67 kg
        val oneRmRpe10 = OneRepMaxCalculator.calculate1RM(100f, 5, 10f)
        assertEquals(116.67f, oneRmRpe10, 0.1f)

        assertTrue(oneRmRpe8 > oneRmRpe10)
    }

    @Test
    fun `rpe scale options and formatting`() {
        val rpe10 = com.example.model.RpeScale.options.first { it.value == 10f }
        assertEquals("10", rpe10.label)
        assertTrue(rpe10.rirDescription.contains("0 RIR"))

        val col10 = com.example.model.RpeScale.getColorForRpe(10f)
        org.junit.Assert.assertNotNull(col10)

        val formatted = com.example.model.RpeScale.formatRpe(8.5f)
        assertEquals("8.5", formatted)

        val formattedInt = com.example.model.RpeScale.formatRpe(8.0f)
        assertEquals("8", formattedInt)
    }

    @Test
    fun `auto weekly goals calculate working sets with primary and synergist muscles`() {
        val folderActive = com.example.data.entity.RoutineFolderEntity(id = 1L, name = "Hipertrofia", isActive = true)
        val folderPaused = com.example.data.entity.RoutineFolderEntity(id = 2L, name = "Deload", isActive = false)

        val routineA = com.example.data.entity.RoutineEntity(id = 10L, name = "Treino A", folderId = 1L)
        val routinePaused = com.example.data.entity.RoutineEntity(id = 20L, name = "Treino Paused", folderId = 2L)

        val exercises = listOf(
            com.example.data.entity.ExerciseEntity(
                id = 1L,
                name = "Supino Reto",
                muscleGroup = "PEITO",
                synergistMuscleGroups = "TRICEPS,DELTOIDE_ANTERIOR"
            ),
            com.example.data.entity.ExerciseEntity(
                id = 2L,
                name = "Tríceps Corda",
                muscleGroup = "TRICEPS",
                synergistMuscleGroups = ""
            )
        )

        val routineExercises = listOf(
            com.example.data.entity.RoutineExerciseEntity(
                routineId = 10L,
                exerciseId = 1L,
                exerciseName = "Supino Reto",
                muscleGroup = "PEITO",
                targetSets = 4,
                warmupSets = 2,
                synergistMuscleGroups = "TRICEPS,DELTOIDE_ANTERIOR"
            ),
            com.example.data.entity.RoutineExerciseEntity(
                routineId = 10L,
                exerciseId = 2L,
                exerciseName = "Tríceps Corda",
                muscleGroup = "TRICEPS",
                targetSets = 4,
                warmupSets = 0
            ),
            com.example.data.entity.RoutineExerciseEntity(
                routineId = 20L,
                exerciseId = 1L,
                exerciseName = "Supino Reto",
                muscleGroup = "PEITO",
                targetSets = 6,
                warmupSets = 0
            )
        )

        val goals = com.example.viewmodel.WorkoutViewModel.calculateAutoWeeklyGoals(
            folders = listOf(folderActive, folderPaused),
            routines = listOf(routineA, routinePaused),
            routineExercises = routineExercises,
            exercises = exercises
        )

        // Apenas folderActive conta: Peito = 4, Triceps = 4 + 2 (synergist) = 6, Deltoide Anterior = 2
        assertEquals(4, goals[MuscleGroup.PEITO.displayName])
        assertEquals(6, goals[MuscleGroup.TRICEPS.displayName])
        assertEquals(2, goals[MuscleGroup.DELTOIDE_ANTERIOR.displayName])
        assertEquals(0, goals[MuscleGroup.BICEPS.displayName])
    }

    @Test
    fun `shared routine export and room import roundtrip`() = kotlinx.coroutines.test.runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            com.example.data.database.AppDatabase::class.java
        ).allowMainThreadQueries().build()

        try {
            val dao = db.workoutDao()
            val routine = com.example.data.entity.RoutineEntity(
                id = 1L,
                name = "Treino Push",
                description = "Peito e Tríceps",
                restTimeSeconds = 75,
                restBetweenExercisesSeconds = 120
            )
            val routineEx = com.example.data.entity.RoutineExerciseEntity(
                routineId = 1L,
                exerciseId = 99L,
                exerciseName = "Supino Inclinado Máquina",
                muscleGroup = "PEITO",
                targetSets = 4,
                targetReps = 10,
                synergistMuscleGroups = "TRICEPS",
                warmupSets = 1
            )

            val json = com.example.util.DatabaseBackupManager.buildSharedRoutineJsonString(
                routineName = "Rotina Push/Pull",
                description = "Compartilhada",
                workoutsWithExercises = listOf(routine to listOf(routineEx))
            )

            val parsed = com.example.util.DatabaseBackupManager.parseSharedRoutineJson(json)
            assertEquals("Rotina Push/Pull", parsed.routineName)
            assertEquals(1, parsed.workouts.size)
            assertEquals(1, parsed.totalExercisesCount)

            val newFolderId = com.example.util.DatabaseBackupManager.importSharedRoutineToDatabase(dao, parsed)
            val folders = dao.getAllRoutineFoldersSync()
            val importedRoutines = dao.getRoutinesInFolderSync(newFolderId)
            val importedExercises = dao.getAllRoutineExercisesSync()

            assertEquals(1, folders.size)
            assertEquals("Rotina Push/Pull", folders.first().name)
            assertEquals(1, importedRoutines.size)
            assertEquals("Treino Push", importedRoutines.first().name)
            assertEquals(1, importedExercises.size)
            assertEquals("Supino Inclinado Máquina", importedExercises.first().exerciseName)
        } finally {
            db.close()
        }
    }
}
