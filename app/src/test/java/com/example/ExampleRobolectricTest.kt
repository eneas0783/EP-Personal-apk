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

    @Test
    fun `deleting routine folder cascades to routines and routine exercises`() = kotlinx.coroutines.test.runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            com.example.data.database.AppDatabase::class.java
        ).allowMainThreadQueries().build()

        try {
            val dao = db.workoutDao()
            val folderId = dao.insertRoutineFolder(
                com.example.data.entity.RoutineFolderEntity(name = "Rotina ABC", isActive = true)
            )
            val routineInFolderId = dao.insertRoutine(
                com.example.data.entity.RoutineEntity(name = "Treino A", folderId = folderId)
            )
            val ungroupedRoutineId = dao.insertRoutine(
                com.example.data.entity.RoutineEntity(name = "Treino Avulso", folderId = null)
            )

            dao.insertRoutineExercises(
                listOf(
                    com.example.data.entity.RoutineExerciseEntity(
                        routineId = routineInFolderId,
                        exerciseId = 1L,
                        exerciseName = "Supino",
                        muscleGroup = "PEITO",
                        targetSets = 4
                    ),
                    com.example.data.entity.RoutineExerciseEntity(
                        routineId = ungroupedRoutineId,
                        exerciseId = 2L,
                        exerciseName = "Agachamento",
                        muscleGroup = "PERNAS_QUADRICEPS",
                        targetSets = 3
                    )
                )
            )

            dao.deleteFolderWithRoutines(folderId)

            assertTrue(dao.getAllRoutineFoldersSync().isEmpty())
            val remainingRoutines = dao.getAllRoutinesSync()
            assertEquals(1, remainingRoutines.size)
            assertEquals(ungroupedRoutineId, remainingRoutines.first().id)

            val remainingRoutineExercises = dao.getAllRoutineExercisesSync()
            assertEquals(1, remainingRoutineExercises.size)
            assertEquals(ungroupedRoutineId, remainingRoutineExercises.first().routineId)

            val recalculatedGoals = com.example.viewmodel.WorkoutViewModel.calculateAutoWeeklyGoals(
                folders = emptyList(),
                routines = listOf(remainingRoutines.first().let { it }),
                routineExercises = remainingRoutineExercises,
                exercises = emptyList()
            )
            assertEquals(0, recalculatedGoals[MuscleGroup.PEITO.displayName])
            assertEquals(3, recalculatedGoals[MuscleGroup.PERNAS_QUADRICEPS.displayName])
        } finally {
            db.close()
        }
    }

    @Test
    fun `fresh database starts completely empty without pre-created exercises or routines`() = kotlinx.coroutines.test.runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_empty_db_${System.nanoTime()}"
        val db = androidx.room.Room.databaseBuilder(
            context,
            com.example.data.database.AppDatabase::class.java,
            dbName
        ).allowMainThreadQueries().build()

        try {
            val dao = db.workoutDao()
            assertTrue(dao.getAllExercisesSync().isEmpty())
            assertTrue(dao.getAllRoutineFoldersSync().isEmpty())
            assertTrue(dao.getAllRoutinesSync().isEmpty())
            assertTrue(dao.getAllRoutineExercisesSync().isEmpty())
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `migration 10 to 11 clears pre-created exercises and validates cascade schema`() = kotlinx.coroutines.test.runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_10_11_${System.nanoTime()}"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Cria banco v10 manualmente com exercícios pré-criados (isCustom=0) e 1 customizado (isCustom=1)
        val rawDb = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        rawDb.execSQL("PRAGMA user_version = 10")
        rawDb.execSQL("CREATE TABLE IF NOT EXISTS exercises (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, muscleGroup TEXT NOT NULL, equipment TEXT NOT NULL, exerciseType TEXT NOT NULL, notes TEXT NOT NULL, isCustom INTEGER NOT NULL, synergistMuscleGroups TEXT NOT NULL, defaultWarmupSets INTEGER NOT NULL)")
        rawDb.execSQL("CREATE TABLE IF NOT EXISTS routine_folders (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, description TEXT NOT NULL, isActive INTEGER NOT NULL, createdAt INTEGER NOT NULL)")
        rawDb.execSQL("CREATE TABLE IF NOT EXISTS routines (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, description TEXT NOT NULL, restTimeSeconds INTEGER NOT NULL, restBetweenExercisesSeconds INTEGER NOT NULL, createdAt INTEGER NOT NULL, folderId INTEGER DEFAULT NULL)")
        rawDb.execSQL("CREATE TABLE IF NOT EXISTS routine_exercises (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, routineId INTEGER NOT NULL, exerciseId INTEGER NOT NULL, exerciseName TEXT NOT NULL, muscleGroup TEXT NOT NULL, exerciseType TEXT NOT NULL, orderIndex INTEGER NOT NULL, targetSets INTEGER NOT NULL, targetReps INTEGER NOT NULL, targetWeightKg REAL NOT NULL, targetTimeSeconds INTEGER NOT NULL, targetRpe REAL, restBetweenSetsSeconds INTEGER NOT NULL, restAfterExerciseSeconds INTEGER NOT NULL, synergistMuscleGroups TEXT NOT NULL, warmupSets INTEGER NOT NULL)")
        rawDb.execSQL("CREATE TABLE IF NOT EXISTS workout_sessions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, routineId INTEGER, routineName TEXT NOT NULL, startTimeMillis INTEGER NOT NULL, endTimeMillis INTEGER NOT NULL, durationSeconds INTEGER NOT NULL, totalVolumeKg REAL NOT NULL, totalCompletedSets INTEGER NOT NULL, totalExercises INTEGER NOT NULL, notes TEXT NOT NULL)")
        rawDb.execSQL("CREATE TABLE IF NOT EXISTS workout_sets (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, sessionId INTEGER NOT NULL, exerciseId INTEGER NOT NULL, exerciseName TEXT NOT NULL, muscleGroup TEXT NOT NULL, setNumber INTEGER NOT NULL, setType TEXT NOT NULL, exerciseType TEXT NOT NULL, weightKg REAL NOT NULL, reps INTEGER NOT NULL, timeSeconds INTEGER NOT NULL, rpe REAL, isCompleted INTEGER NOT NULL, notes TEXT NOT NULL, timestamp INTEGER NOT NULL)")
        rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_workout_sets_sessionId ON workout_sets (sessionId)")
        rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_workout_sets_exerciseId ON workout_sets (exerciseId)")
        rawDb.execSQL("CREATE TABLE IF NOT EXISTS active_workout_state (id INTEGER PRIMARY KEY NOT NULL, workoutJson TEXT NOT NULL, updatedAtMillis INTEGER NOT NULL)")
        rawDb.execSQL("CREATE TABLE IF NOT EXISTS user_profile (id INTEGER PRIMARY KEY NOT NULL, name TEXT NOT NULL, photoUri TEXT, birthDateMillis INTEGER NOT NULL, currentWeightKg REAL NOT NULL, initialWeightKg REAL NOT NULL, weeklyGoalsJson TEXT NOT NULL, updatedAtMillis INTEGER NOT NULL)")
        rawDb.execSQL("CREATE TABLE IF NOT EXISTS weight_history (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, weightKg REAL NOT NULL, dateMillis INTEGER NOT NULL, notes TEXT NOT NULL)")

        rawDb.execSQL("INSERT INTO exercises (id, name, muscleGroup, equipment, exerciseType, notes, isCustom, synergistMuscleGroups, defaultWarmupSets) VALUES (1, 'Supino Reto com Barra', 'PEITO', 'Barra', 'WEIGHT_REPS', '', 0, '', 0)")
        rawDb.execSQL("INSERT INTO exercises (id, name, muscleGroup, equipment, exerciseType, notes, isCustom, synergistMuscleGroups, defaultWarmupSets) VALUES (2, 'Meu Exercício Custom', 'PEITO', 'Halter', 'WEIGHT_REPS', '', 1, '', 0)")
        rawDb.execSQL("INSERT INTO routine_folders (id, name, description, isActive, createdAt) VALUES (1, 'Minha Rotina', '', 1, 1000)")
        rawDb.execSQL("INSERT INTO routines (id, name, description, restTimeSeconds, restBetweenExercisesSeconds, createdAt, folderId) VALUES (1, 'Treino A - Peito, Deltoides e Tríceps', '', 60, 120, 1000, NULL)")
        rawDb.execSQL("INSERT INTO routines (id, name, description, restTimeSeconds, restBetweenExercisesSeconds, createdAt, folderId) VALUES (2, 'Minha Ficha Custom', '', 60, 120, 1000, 1)")
        rawDb.execSQL("INSERT INTO routine_exercises (id, routineId, exerciseId, exerciseName, muscleGroup, exerciseType, orderIndex, targetSets, targetReps, targetWeightKg, targetTimeSeconds, targetRpe, restBetweenSetsSeconds, restAfterExerciseSeconds, synergistMuscleGroups, warmupSets) VALUES (1, 1, 1, 'Supino Reto com Barra', 'PEITO', 'WEIGHT_REPS', 0, 4, 10, 60.0, 0, NULL, 60, 120, '', 0)")
        rawDb.execSQL("INSERT INTO routine_exercises (id, routineId, exerciseId, exerciseName, muscleGroup, exerciseType, orderIndex, targetSets, targetReps, targetWeightKg, targetTimeSeconds, targetRpe, restBetweenSetsSeconds, restAfterExerciseSeconds, synergistMuscleGroups, warmupSets) VALUES (2, 2, 2, 'Meu Exercício Custom', 'PEITO', 'WEIGHT_REPS', 0, 4, 10, 20.0, 0, NULL, 60, 120, '', 0)")
        rawDb.close()

        val roomDb = androidx.room.Room.databaseBuilder(
            context,
            com.example.data.database.AppDatabase::class.java,
            dbName
        )
            .addMigrations(com.example.data.database.AppDatabase.MIGRATION_10_11)
            .allowMainThreadQueries()
            .build()

        try {
            val dao = roomDb.workoutDao()
            val exercisesAfter = dao.getAllExercisesSync()
            assertEquals(1, exercisesAfter.size)
            assertEquals("Meu Exercício Custom", exercisesAfter.first().name)
            assertEquals(1, dao.getAllRoutinesSync().size)
            assertEquals("Minha Ficha Custom", dao.getAllRoutinesSync().first().name)
            assertEquals(1, dao.getAllRoutineExercisesSync().size)

            // Verifica exclusão em cascata via Room/SQLite ForeignKey CASCADE
            dao.deleteRoutineFolderById(1L)
            assertTrue(dao.getAllRoutineFoldersSync().isEmpty())
            assertTrue(dao.getAllRoutinesSync().isEmpty())
            assertTrue(dao.getAllRoutineExercisesSync().isEmpty())
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
