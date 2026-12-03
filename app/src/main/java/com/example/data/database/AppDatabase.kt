package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.WorkoutDao
import com.example.data.entity.ExerciseEntity
import com.example.data.entity.RoutineEntity
import com.example.data.entity.RoutineExerciseEntity
import com.example.data.entity.WorkoutSessionEntity
import com.example.data.entity.WorkoutSetEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ExerciseEntity::class,
        com.example.data.entity.RoutineFolderEntity::class,
        RoutineEntity::class,
        RoutineExerciseEntity::class,
        WorkoutSessionEntity::class,
        WorkoutSetEntity::class,
        com.example.data.entity.ActiveWorkoutStateEntity::class,
        com.example.data.entity.ProfileEntity::class,
        com.example.data.entity.WeightHistoryEntity::class
    ],
    version = 10,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun workoutDao(): WorkoutDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workout_sets ADD COLUMN rpe REAL DEFAULT NULL")
                db.execSQL("ALTER TABLE routine_exercises ADD COLUMN targetRpe REAL DEFAULT NULL")
            }
        }

        val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN exerciseType TEXT NOT NULL DEFAULT 'WEIGHT_REPS'")
                db.execSQL("ALTER TABLE routine_exercises ADD COLUMN exerciseType TEXT NOT NULL DEFAULT 'WEIGHT_REPS'")
                db.execSQL("ALTER TABLE routine_exercises ADD COLUMN targetTimeSeconds INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE workout_sets ADD COLUMN exerciseType TEXT NOT NULL DEFAULT 'WEIGHT_REPS'")
                db.execSQL("ALTER TABLE workout_sets ADD COLUMN timeSeconds INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS active_workout_state (
                        id INTEGER PRIMARY KEY NOT NULL,
                        workoutJson TEXT NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS user_profile (
                        id INTEGER PRIMARY KEY NOT NULL,
                        name TEXT NOT NULL,
                        photoUri TEXT,
                        birthDateMillis INTEGER NOT NULL,
                        currentWeightKg REAL NOT NULL,
                        initialWeightKg REAL NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS weight_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        weightKg REAL NOT NULL,
                        dateMillis INTEGER NOT NULL,
                        notes TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN synergistMuscleGroups TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE routine_exercises ADD COLUMN synergistMuscleGroups TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN weeklyGoalsJson TEXT NOT NULL DEFAULT '{}'")
            }
        }

        val MIGRATION_7_8 = object : androidx.room.migration.Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN defaultWarmupSets INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE routine_exercises ADD COLUMN warmupSets INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN role TEXT NOT NULL DEFAULT 'STUDENT'")
            }
        }

        val MIGRATION_8_9 = object : androidx.room.migration.Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS user_profile_new (
                        id INTEGER PRIMARY KEY NOT NULL,
                        name TEXT NOT NULL,
                        photoUri TEXT,
                        birthDateMillis INTEGER NOT NULL,
                        currentWeightKg REAL NOT NULL,
                        initialWeightKg REAL NOT NULL,
                        weeklyGoalsJson TEXT NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO user_profile_new (id, name, photoUri, birthDateMillis, currentWeightKg, initialWeightKg, weeklyGoalsJson, updatedAtMillis)
                    SELECT id, name, photoUri, birthDateMillis, currentWeightKg, initialWeightKg, weeklyGoalsJson, updatedAtMillis FROM user_profile
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE user_profile")
                db.execSQL("ALTER TABLE user_profile_new RENAME TO user_profile")
            }
        }

        val MIGRATION_9_10 = object : androidx.room.migration.Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS routine_folders (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        description TEXT NOT NULL,
                        isActive INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("ALTER TABLE routines ADD COLUMN folderId INTEGER DEFAULT NULL")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ep_training_database"
                )
                    .addMigrations(
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10
                    )
                    .fallbackToDestructiveMigration()
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        seedDatabase(database.workoutDao())
                    }
                }
            }
        }

        private suspend fun seedDatabase(dao: WorkoutDao) {
            val defaultExercises = listOf(
                // PEITO
                ExerciseEntity(name = "Supino Reto com Barra", muscleGroup = "PEITO", equipment = "Barra Olímpica e Banco", synergistMuscleGroups = "TRICEPS,DELTOIDE_ANTERIOR"),
                ExerciseEntity(name = "Supino Inclinado com Halteres", muscleGroup = "PEITO", equipment = "Halteres e Banco Inclinado", synergistMuscleGroups = "TRICEPS,DELTOIDE_ANTERIOR"),
                ExerciseEntity(name = "Crucifixo Reto com Halteres", muscleGroup = "PEITO", equipment = "Halteres", synergistMuscleGroups = "DELTOIDE_ANTERIOR"),
                ExerciseEntity(name = "Crossover na Polia Média", muscleGroup = "PEITO", equipment = "Polia Dupla", synergistMuscleGroups = "DELTOIDE_ANTERIOR"),
                ExerciseEntity(name = "Peck Deck (Voador)", muscleGroup = "PEITO", equipment = "Máquina", synergistMuscleGroups = "DELTOIDE_ANTERIOR"),

                // COSTAS DORSAIS & UPPER BACK
                ExerciseEntity(name = "Puxada Alta Frontal", muscleGroup = "COSTAS_DORSAIS", equipment = "Polia Alta", synergistMuscleGroups = "BICEPS,ANTEBRACO"),
                ExerciseEntity(name = "Pulldown na Polia", muscleGroup = "COSTAS_DORSAIS", equipment = "Polia Alta", synergistMuscleGroups = "TRICEPS"),
                ExerciseEntity(name = "Remada Baixa no Triângulo", muscleGroup = "COSTAS_DORSAIS", equipment = "Polia Baixa", synergistMuscleGroups = "BICEPS,TRAPEZIO"),
                ExerciseEntity(name = "Remada Curvada com Barra", muscleGroup = "COSTAS_UPPER_BACK", equipment = "Barra", synergistMuscleGroups = "BICEPS,TRAPEZIO,DELTOIDE_POSTERIOR"),
                ExerciseEntity(name = "Levantamento Terra", muscleGroup = "COSTAS_UPPER_BACK", equipment = "Barra Olímpica", synergistMuscleGroups = "PERNAS_POSTERIOR,GLUTEOS,TRAPEZIO"),

                // PERNAS QUADRICEPS & POSTERIOR
                ExerciseEntity(name = "Agachamento Livre", muscleGroup = "PERNAS_QUADRICEPS", equipment = "Barra e Gaiola", synergistMuscleGroups = "GLUTEOS,PERNAS_POSTERIOR"),
                ExerciseEntity(name = "Leg Press 45º", muscleGroup = "PERNAS_QUADRICEPS", equipment = "Aparelho Leg Press", synergistMuscleGroups = "GLUTEOS"),
                ExerciseEntity(name = "Cadeira Extensora", muscleGroup = "PERNAS_QUADRICEPS", equipment = "Máquina Extensora", synergistMuscleGroups = ""),
                ExerciseEntity(name = "Mesa Flexora", muscleGroup = "PERNAS_POSTERIOR", equipment = "Máquina Flexora", synergistMuscleGroups = "PANTURRILHA"),
                ExerciseEntity(name = "Elevação Pélvica", muscleGroup = "GLUTEOS", equipment = "Barra / Halter", synergistMuscleGroups = "PERNAS_POSTERIOR"),
                ExerciseEntity(name = "Panturrilha em Pé", muscleGroup = "PANTURRILHA", equipment = "Máquina / Smith", synergistMuscleGroups = ""),

                // DELTOIDES (ANTERIOR, LATERAL, POSTERIOR)
                ExerciseEntity(name = "Desenvolvimento com Halteres", muscleGroup = "DELTOIDE_ANTERIOR", equipment = "Halteres e Banco", synergistMuscleGroups = "TRICEPS,DELTOIDE_LATERAL"),
                ExerciseEntity(name = "Elevação Lateral com Halteres", muscleGroup = "DELTOIDE_LATERAL", equipment = "Halteres", synergistMuscleGroups = "TRAPEZIO"),
                ExerciseEntity(name = "Elevação Frontal", muscleGroup = "DELTOIDE_ANTERIOR", equipment = "Halteres ou Polia", synergistMuscleGroups = "PEITO"),
                ExerciseEntity(name = "Crucifixo Invertido na Máquina", muscleGroup = "DELTOIDE_POSTERIOR", equipment = "Máquina", synergistMuscleGroups = "TRAPEZIO"),
                ExerciseEntity(name = "Encolhimento com Halteres", muscleGroup = "TRAPEZIO", equipment = "Halteres", synergistMuscleGroups = "ANTEBRACO"),

                // BÍCEPS & ANTEBRAÇO
                ExerciseEntity(name = "Rosca Direta com Barra W", muscleGroup = "BICEPS", equipment = "Barra W", synergistMuscleGroups = "ANTEBRACO"),
                ExerciseEntity(name = "Rosca Alternada com Halteres", muscleGroup = "BICEPS", equipment = "Halteres", synergistMuscleGroups = "ANTEBRACO"),
                ExerciseEntity(name = "Rosca Martelo", muscleGroup = "BICEPS", equipment = "Halteres", synergistMuscleGroups = "ANTEBRACO"),
                ExerciseEntity(name = "Rosca Scott", muscleGroup = "BICEPS", equipment = "Banco Scott e Barra W", synergistMuscleGroups = "ANTEBRACO"),

                // TRÍCEPS
                ExerciseEntity(name = "Tríceps Corda na Polia", muscleGroup = "TRICEPS", equipment = "Polia Alta com Corda", synergistMuscleGroups = ""),
                ExerciseEntity(name = "Tríceps Testa com Barra W", muscleGroup = "TRICEPS", equipment = "Barra W e Banco", synergistMuscleGroups = ""),
                ExerciseEntity(name = "Tríceps Francês com Halter", muscleGroup = "TRICEPS", equipment = "Halter", synergistMuscleGroups = ""),
                ExerciseEntity(name = "Mergulho em Paralelas", muscleGroup = "TRICEPS", equipment = "Barras Paralelas", exerciseType = "BODYWEIGHT", synergistMuscleGroups = "PEITO,DELTOIDE_ANTERIOR"),

                // ABDÔMEN
                ExerciseEntity(name = "Abdominal Supra no Solo", muscleGroup = "ABDOMEN", equipment = "Colchonete", exerciseType = "BODYWEIGHT"),
                ExerciseEntity(name = "Elevação de Pernas na Barra", muscleGroup = "ABDOMEN", equipment = "Barra Fixa", exerciseType = "BODYWEIGHT"),
                ExerciseEntity(name = "Prancha Isométrica", muscleGroup = "ABDOMEN", equipment = "Colchonete", exerciseType = "TIME_BASED"),
                ExerciseEntity(name = "Abdominal Infra no Banco", muscleGroup = "ABDOMEN", equipment = "Banco Declinado")
            )
            dao.insertExercises(defaultExercises)

            // Seed default routines
            val routineAId = dao.insertRoutine(
                RoutineEntity(
                    name = "Treino A - Peito, Deltoides e Tríceps",
                    description = "Foco em empurrar (Push) com ênfase em hipertrofia.",
                    restTimeSeconds = 60,
                    restBetweenExercisesSeconds = 120
                )
            )
            val routineBId = dao.insertRoutine(
                RoutineEntity(
                    name = "Treino B - Dorsais, Upper Back e Bíceps",
                    description = "Foco em puxar (Pull) e costas espessas.",
                    restTimeSeconds = 60,
                    restBetweenExercisesSeconds = 120
                )
            )
            val routineCId = dao.insertRoutine(
                RoutineEntity(
                    name = "Treino C - Quadríceps, Posterior e Abdômen",
                    description = "Foco em membros inferiores e core.",
                    restTimeSeconds = 90,
                    restBetweenExercisesSeconds = 120
                )
            )

            // Attach exercises to Routine A
            dao.insertRoutineExercises(
                listOf(
                    RoutineExerciseEntity(routineId = routineAId, exerciseId = 1, exerciseName = "Supino Reto com Barra", muscleGroup = "PEITO", orderIndex = 0, targetSets = 4, targetReps = 10, targetWeightKg = 60f, synergistMuscleGroups = "TRICEPS,DELTOIDE_ANTERIOR"),
                    RoutineExerciseEntity(routineId = routineAId, exerciseId = 2, exerciseName = "Supino Inclinado com Halteres", muscleGroup = "PEITO", orderIndex = 1, targetSets = 4, targetReps = 12, targetWeightKg = 24f, synergistMuscleGroups = "TRICEPS,DELTOIDE_ANTERIOR"),
                    RoutineExerciseEntity(routineId = routineAId, exerciseId = 17, exerciseName = "Desenvolvimento com Halteres", muscleGroup = "DELTOIDE_ANTERIOR", orderIndex = 2, targetSets = 4, targetReps = 10, targetWeightKg = 18f, synergistMuscleGroups = "TRICEPS,DELTOIDE_LATERAL"),
                    RoutineExerciseEntity(routineId = routineAId, exerciseId = 18, exerciseName = "Elevação Lateral com Halteres", muscleGroup = "DELTOIDE_LATERAL", orderIndex = 3, targetSets = 4, targetReps = 15, targetWeightKg = 10f, synergistMuscleGroups = "TRAPEZIO"),
                    RoutineExerciseEntity(routineId = routineAId, exerciseId = 26, exerciseName = "Tríceps Corda na Polia", muscleGroup = "TRICEPS", orderIndex = 4, targetSets = 4, targetReps = 12, targetWeightKg = 35f)
                )
            )

            // Attach exercises to Routine B
            dao.insertRoutineExercises(
                listOf(
                    RoutineExerciseEntity(routineId = routineBId, exerciseId = 6, exerciseName = "Puxada Alta Frontal", muscleGroup = "COSTAS_DORSAIS", orderIndex = 0, targetSets = 4, targetReps = 10, targetWeightKg = 55f, synergistMuscleGroups = "BICEPS,ANTEBRACO"),
                    RoutineExerciseEntity(routineId = routineBId, exerciseId = 9, exerciseName = "Remada Curvada com Barra", muscleGroup = "COSTAS_UPPER_BACK", orderIndex = 1, targetSets = 4, targetReps = 10, targetWeightKg = 50f, synergistMuscleGroups = "BICEPS,TRAPEZIO,DELTOIDE_POSTERIOR"),
                    RoutineExerciseEntity(routineId = routineBId, exerciseId = 8, exerciseName = "Remada Baixa no Triângulo", muscleGroup = "COSTAS_DORSAIS", orderIndex = 2, targetSets = 3, targetReps = 12, targetWeightKg = 45f, synergistMuscleGroups = "BICEPS,TRAPEZIO"),
                    RoutineExerciseEntity(routineId = routineBId, exerciseId = 22, exerciseName = "Rosca Direta com Barra W", muscleGroup = "BICEPS", orderIndex = 3, targetSets = 4, targetReps = 10, targetWeightKg = 26f, synergistMuscleGroups = "ANTEBRACO"),
                    RoutineExerciseEntity(routineId = routineBId, exerciseId = 24, exerciseName = "Rosca Martelo", muscleGroup = "BICEPS", orderIndex = 4, targetSets = 3, targetReps = 12, targetWeightKg = 14f, synergistMuscleGroups = "ANTEBRACO")
                )
            )

            // Attach exercises to Routine C
            dao.insertRoutineExercises(
                listOf(
                    RoutineExerciseEntity(routineId = routineCId, exerciseId = 11, exerciseName = "Agachamento Livre", muscleGroup = "PERNAS_QUADRICEPS", orderIndex = 0, targetSets = 4, targetReps = 10, targetWeightKg = 70f, synergistMuscleGroups = "GLUTEOS,PERNAS_POSTERIOR"),
                    RoutineExerciseEntity(routineId = routineCId, exerciseId = 12, exerciseName = "Leg Press 45º", muscleGroup = "PERNAS_QUADRICEPS", orderIndex = 1, targetSets = 4, targetReps = 12, targetWeightKg = 180f, synergistMuscleGroups = "GLUTEOS"),
                    RoutineExerciseEntity(routineId = routineCId, exerciseId = 13, exerciseName = "Cadeira Extensora", muscleGroup = "PERNAS_QUADRICEPS", orderIndex = 2, targetSets = 4, targetReps = 15, targetWeightKg = 40f),
                    RoutineExerciseEntity(routineId = routineCId, exerciseId = 14, exerciseName = "Mesa Flexora", muscleGroup = "PERNAS_POSTERIOR", orderIndex = 3, targetSets = 4, targetReps = 12, targetWeightKg = 35f, synergistMuscleGroups = "PANTURRILHA"),
                    RoutineExerciseEntity(routineId = routineCId, exerciseId = 30, exerciseName = "Abdominal Supra no Solo", muscleGroup = "ABDOMEN", orderIndex = 4, targetSets = 4, targetReps = 20, targetWeightKg = 0f)
                )
            )
        }
    }
}
