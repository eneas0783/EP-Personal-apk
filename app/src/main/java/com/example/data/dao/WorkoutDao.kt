package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.entity.ExerciseEntity
import com.example.data.entity.RoutineEntity
import com.example.data.entity.RoutineExerciseEntity
import com.example.data.entity.RoutineFolderEntity
import com.example.data.entity.WorkoutSessionEntity
import com.example.data.entity.WorkoutSetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    // --- Exercises ---
    @Query("SELECT * FROM exercises ORDER BY muscleGroup ASC, name ASC")
    fun getAllExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE muscleGroup = :group ORDER BY name ASC")
    fun getExercisesByMuscleGroup(group: String): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun getExerciseById(id: Long): ExerciseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: ExerciseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<ExerciseEntity>)

    @Update
    suspend fun updateExercise(exercise: ExerciseEntity)

    @Delete
    suspend fun deleteExercise(exercise: ExerciseEntity)

    // --- Routine Folders (Rotinas) ---
    @Query("SELECT * FROM routine_folders ORDER BY isActive DESC, createdAt DESC")
    fun getAllRoutineFolders(): Flow<List<RoutineFolderEntity>>

    @Query("SELECT * FROM routine_folders")
    suspend fun getAllRoutineFoldersSync(): List<RoutineFolderEntity>

    @Query("SELECT * FROM routine_folders WHERE id = :id")
    suspend fun getRoutineFolderById(id: Long): RoutineFolderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineFolder(folder: RoutineFolderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineFolders(folders: List<RoutineFolderEntity>)

    @Update
    suspend fun updateRoutineFolder(folder: RoutineFolderEntity)

    @Query("DELETE FROM routine_folders WHERE id = :folderId")
    suspend fun deleteRoutineFolderById(folderId: Long)

    @Query("DELETE FROM routine_folders")
    suspend fun clearRoutineFolders()

    @Query("DELETE FROM routine_exercises WHERE routineId IN (SELECT id FROM routines WHERE folderId = :folderId)")
    suspend fun deleteRoutineExercisesInFolder(folderId: Long)

    @Query("DELETE FROM routines WHERE folderId = :folderId")
    suspend fun deleteRoutinesInFolder(folderId: Long)

    @Query("UPDATE routines SET folderId = :folderId WHERE id = :routineId")
    suspend fun moveRoutineToFolder(routineId: Long, folderId: Long?)

    @Transaction
    suspend fun deleteFolderWithRoutines(folderId: Long) {
        deleteRoutineExercisesInFolder(folderId)
        deleteRoutinesInFolder(folderId)
        deleteRoutineFolderById(folderId)
    }

    // --- Routines ---
    @Query("SELECT * FROM routines ORDER BY createdAt DESC")
    fun getAllRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routines WHERE folderId = :folderId ORDER BY createdAt DESC")
    suspend fun getRoutinesInFolderSync(folderId: Long): List<RoutineEntity>

    @Query("SELECT * FROM routines WHERE folderId IS NULL ORDER BY createdAt DESC")
    suspend fun getUngroupedRoutinesSync(): List<RoutineEntity>

    @Query("SELECT * FROM routines WHERE id = :id")
    suspend fun getRoutineById(id: Long): RoutineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: RoutineEntity): Long

    @Update
    suspend fun updateRoutine(routine: RoutineEntity)

    @Delete
    suspend fun deleteRoutine(routine: RoutineEntity)

    @Query("DELETE FROM routine_exercises WHERE routineId = :routineId")
    suspend fun deleteRoutineExercises(routineId: Long)

    @Query("SELECT * FROM routine_exercises ORDER BY orderIndex ASC")
    fun getAllRoutineExercises(): Flow<List<RoutineExerciseEntity>>

    @Query("SELECT * FROM routine_exercises WHERE routineId = :routineId ORDER BY orderIndex ASC")
    fun getRoutineExercises(routineId: Long): Flow<List<RoutineExerciseEntity>>

    @Query("SELECT * FROM routine_exercises WHERE routineId = :routineId ORDER BY orderIndex ASC")
    suspend fun getRoutineExercisesSync(routineId: Long): List<RoutineExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineExercises(exercises: List<RoutineExerciseEntity>)

    // --- Workout Sessions ---
    @Query("SELECT * FROM workout_sessions ORDER BY startTimeMillis DESC")
    fun getAllSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions WHERE id = :id")
    suspend fun getSessionById(id: Long): WorkoutSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Query("DELETE FROM workout_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    @Query("DELETE FROM workout_sets WHERE sessionId = :sessionId")
    suspend fun deleteSetsForSession(sessionId: Long)

    // --- Workout Sets ---
    @Query("""
        SELECT ws.* FROM workout_sets ws
        INNER JOIN exercises e ON ws.exerciseId = e.id
        WHERE ws.sessionId = :sessionId
        ORDER BY ws.id ASC
    """)
    fun getSetsForSession(sessionId: Long): Flow<List<WorkoutSetEntity>>

    @Query("""
        SELECT ws.* FROM workout_sets ws
        INNER JOIN exercises e ON ws.exerciseId = e.id
        WHERE ws.sessionId = :sessionId
        ORDER BY ws.id ASC
    """)
    suspend fun getSetsForSessionSync(sessionId: Long): List<WorkoutSetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<WorkoutSetEntity>)

    // Get the most recent completed working sets for a specific exercise (excludes WARMUP)
    @Query("""
        SELECT ws.* FROM workout_sets ws
        INNER JOIN exercises e ON ws.exerciseId = e.id
        JOIN workout_sessions s ON ws.sessionId = s.id
        WHERE ws.exerciseId = :exerciseId AND ws.isCompleted = 1 AND ws.setType != 'WARMUP'
        ORDER BY s.startTimeMillis DESC, ws.setNumber ASC
        LIMIT 10
    """)
    suspend fun getRecentSetsForExercise(exerciseId: Long): List<WorkoutSetEntity>

    // Get working sets exclusively from the single most recent session for this exercise (excludes WARMUP)
    @Query("""
        SELECT ws.* FROM workout_sets ws
        INNER JOIN exercises e ON ws.exerciseId = e.id
        WHERE ws.exerciseId = :exerciseId 
          AND ws.isCompleted = 1
          AND ws.setType != 'WARMUP'
          AND ws.sessionId = (
              SELECT s.id FROM workout_sessions s
              JOIN workout_sets s_ws ON s_ws.sessionId = s.id
              WHERE s_ws.exerciseId = :exerciseId AND s_ws.isCompleted = 1 AND s_ws.setType != 'WARMUP'
              ORDER BY s.startTimeMillis DESC
              LIMIT 1
          )
        ORDER BY ws.setNumber ASC
    """)
    suspend fun getLastSessionSetsForExercise(exerciseId: Long): List<WorkoutSetEntity>

    // Get historical maximum weight for an exercise (excludes WARMUP)
    @Query("""
        SELECT MAX(ws.weightKg) FROM workout_sets ws
        INNER JOIN exercises e ON ws.exerciseId = e.id
        WHERE ws.exerciseId = :exerciseId AND ws.isCompleted = 1 AND ws.setType != 'WARMUP'
    """)
    suspend fun getMaxWeightForExercise(exerciseId: Long): Float?

    // Get all completed working sets for an exercise to graph load evolution over time (excludes WARMUP)
    @Query("""
        SELECT ws.* FROM workout_sets ws
        INNER JOIN exercises e ON ws.exerciseId = e.id
        JOIN workout_sessions s ON ws.sessionId = s.id
        WHERE ws.exerciseId = :exerciseId AND ws.isCompleted = 1 AND ws.setType != 'WARMUP'
        ORDER BY s.startTimeMillis ASC
    """)
    fun getAllHistoricalSetsForExercise(exerciseId: Long): Flow<List<WorkoutSetEntity>>

    @Query("""
        SELECT ws.* FROM workout_sets ws
        INNER JOIN exercises e ON ws.exerciseId = e.id
        WHERE ws.isCompleted = 1 AND ws.setType != 'WARMUP'
    """)
    fun getAllCompletedSets(): Flow<List<WorkoutSetEntity>>

    @Query("DELETE FROM workout_sets WHERE exerciseId = :exerciseId")
    suspend fun deleteSetsForExercise(exerciseId: Long)

    @Query("DELETE FROM routine_exercises WHERE exerciseId = :exerciseId")
    suspend fun deleteRoutineExercisesByExerciseId(exerciseId: Long)

    // --- Backup & Restore ---
    @Query("SELECT * FROM exercises")
    suspend fun getAllExercisesSync(): List<ExerciseEntity>

    @Query("SELECT * FROM routines")
    suspend fun getAllRoutinesSync(): List<RoutineEntity>

    @Query("SELECT * FROM routine_exercises")
    suspend fun getAllRoutineExercisesSync(): List<RoutineExerciseEntity>

    @Query("SELECT * FROM workout_sessions")
    suspend fun getAllSessionsSync(): List<WorkoutSessionEntity>

    @Query("SELECT * FROM workout_sets")
    suspend fun getAllSetsSync(): List<WorkoutSetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutines(routines: List<RoutineEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<WorkoutSessionEntity>)

    @Query("DELETE FROM exercises")
    suspend fun clearExercises()

    @Query("DELETE FROM routines")
    suspend fun clearRoutines()

    @Query("DELETE FROM routine_exercises")
    suspend fun clearRoutineExercises()

    @Query("DELETE FROM workout_sessions")
    suspend fun clearSessions()

    @Query("DELETE FROM workout_sets")
    suspend fun clearSets()

    @Transaction
    suspend fun restoreBackupData(
        exercises: List<ExerciseEntity>,
        routineFolders: List<RoutineFolderEntity>,
        routines: List<RoutineEntity>,
        routineExercises: List<RoutineExerciseEntity>,
        sessions: List<WorkoutSessionEntity>,
        sets: List<WorkoutSetEntity>,
        replaceExisting: Boolean
    ) {
        if (replaceExisting) {
            clearRoutineExercises()
            clearRoutines()
            clearRoutineFolders()
            clearSets()
            clearSessions()
            clearExercises()
        }
        if (exercises.isNotEmpty()) insertExercises(exercises)
        if (routineFolders.isNotEmpty()) insertRoutineFolders(routineFolders)
        if (routines.isNotEmpty()) insertRoutines(routines)
        if (routineExercises.isNotEmpty()) insertRoutineExercises(routineExercises)
        if (sessions.isNotEmpty()) insertSessions(sessions)
        if (sets.isNotEmpty()) insertSets(sets)
    }

    // --- Active Workout State Recovery (Item 13) ---
    @Query("SELECT * FROM active_workout_state WHERE id = 1 LIMIT 1")
    suspend fun getActiveWorkoutState(): com.example.data.entity.ActiveWorkoutStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveActiveWorkoutState(state: com.example.data.entity.ActiveWorkoutStateEntity)

    @Query("DELETE FROM active_workout_state WHERE id = 1")
    suspend fun clearActiveWorkoutState()

    // --- User Profile & Weight History (Versão 1.02 - Itens 2, 5 e 9) ---
    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    fun getUserProfileFlow(): Flow<com.example.data.entity.ProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    suspend fun getUserProfile(): com.example.data.entity.ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveUserProfile(profile: com.example.data.entity.ProfileEntity)

    @Update
    suspend fun updateUserProfile(profile: com.example.data.entity.ProfileEntity)

    @Query("SELECT * FROM weight_history ORDER BY dateMillis ASC")
    fun getAllWeightHistory(): Flow<List<com.example.data.entity.WeightHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeightHistory(weight: com.example.data.entity.WeightHistoryEntity): Long
}
