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
    version = 11,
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

        val MIGRATION_10_11 = object : androidx.room.migration.Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Limpeza dos exercícios pré-cadastrados (isCustom = 0) e vínculos órfãos
                db.execSQL("DELETE FROM exercises WHERE isCustom = 0")
                db.execSQL("DELETE FROM routine_exercises WHERE exerciseId NOT IN (SELECT id FROM exercises)")
                db.execSQL(
                    """
                    DELETE FROM routines
                    WHERE name IN (
                        'Treino A - Peito, Deltoides e Tríceps',
                        'Treino B - Dorsais, Upper Back e Bíceps',
                        'Treino C - Quadríceps, Posterior e Abdômen'
                    )
                    AND id NOT IN (SELECT DISTINCT routineId FROM routine_exercises)
                    """.trimIndent()
                )
                db.execSQL("UPDATE routines SET folderId = NULL WHERE folderId IS NOT NULL AND folderId NOT IN (SELECT id FROM routine_folders)")

                // 2. Recria tabela routines com ForeignKey CASCADE para routine_folders
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS routines_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        description TEXT NOT NULL,
                        restTimeSeconds INTEGER NOT NULL,
                        restBetweenExercisesSeconds INTEGER NOT NULL,
                        folderId INTEGER,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(folderId) REFERENCES routine_folders(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO routines_new (id, name, description, restTimeSeconds, restBetweenExercisesSeconds, folderId, createdAt)
                    SELECT id, name, description, restTimeSeconds, restBetweenExercisesSeconds, folderId, createdAt FROM routines
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE routines")
                db.execSQL("ALTER TABLE routines_new RENAME TO routines")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_routines_folderId ON routines (folderId)")

                // 3. Recria tabela routine_exercises com ForeignKey CASCADE para routines
                db.execSQL("DELETE FROM routine_exercises WHERE routineId NOT IN (SELECT id FROM routines)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS routine_exercises_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        routineId INTEGER NOT NULL,
                        exerciseId INTEGER NOT NULL,
                        exerciseName TEXT NOT NULL,
                        muscleGroup TEXT NOT NULL,
                        exerciseType TEXT NOT NULL,
                        orderIndex INTEGER NOT NULL,
                        targetSets INTEGER NOT NULL,
                        targetReps INTEGER NOT NULL,
                        targetWeightKg REAL NOT NULL,
                        targetTimeSeconds INTEGER NOT NULL,
                        targetRpe REAL,
                        restBetweenSetsSeconds INTEGER NOT NULL,
                        restAfterExerciseSeconds INTEGER NOT NULL,
                        synergistMuscleGroups TEXT NOT NULL,
                        warmupSets INTEGER NOT NULL,
                        FOREIGN KEY(routineId) REFERENCES routines(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO routine_exercises_new (
                        id, routineId, exerciseId, exerciseName, muscleGroup, exerciseType,
                        orderIndex, targetSets, targetReps, targetWeightKg, targetTimeSeconds,
                        targetRpe, restBetweenSetsSeconds, restAfterExerciseSeconds,
                        synergistMuscleGroups, warmupSets
                    )
                    SELECT
                        id, routineId, exerciseId, exerciseName, muscleGroup, exerciseType,
                        orderIndex, targetSets, targetReps, targetWeightKg, targetTimeSeconds,
                        targetRpe, restBetweenSetsSeconds, restAfterExerciseSeconds,
                        synergistMuscleGroups, warmupSets
                    FROM routine_exercises
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE routine_exercises")
                db.execSQL("ALTER TABLE routine_exercises_new RENAME TO routine_exercises")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_routine_exercises_routineId ON routine_exercises (routineId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_routine_exercises_exerciseId ON routine_exercises (exerciseId)")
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
                        MIGRATION_9_10,
                        MIGRATION_10_11
                    )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
