package com.example.data.remote

import android.content.Context
import com.example.R
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.tasks.await
import java.util.Locale
import java.util.UUID

class TrainerFirestoreRepository(context: Context) {

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    )

    companion object {
        const val COLLECTION_USERS = "users"
        const val COLLECTION_PRESCRIBED_ROUTINES = "prescribed_routines"
        const val COLLECTION_CLOUD_WORKOUT_LOGS = "cloud_workout_logs"
    }

    private fun extractFirestoreException(throwable: Throwable): FirebaseFirestoreException? {
        if (throwable is FirebaseFirestoreException) return throwable
        var cause = throwable.cause
        while (cause != null) {
            if (cause is FirebaseFirestoreException) return cause
            cause = cause.cause
        }
        return null
    }

    suspend fun ensureUserRegistered(
        uid: String,
        displayName: String,
        email: String
    ): Result<UserCloudProfile> {
        if (uid.isBlank()) {
            return Result.failure(IllegalArgumentException("Usuário não autenticado."))
        }
        val cleanEmail = email.trim().lowercase(Locale.ROOT)
        val enforcedRole = AppRole.resolveRoleForEmail(cleanEmail)
        val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@").ifBlank { "Atleta EP" } }.take(80)

        return try {
            val userRef = db.collection(COLLECTION_USERS).document(uid)
            val existingUserSnap = userRef.get().await()

            if (!existingUserSnap.exists()) {
                val userMap = buildMap<String, Any> {
                    put("uid", uid)
                    put("displayName", cleanName)
                    put("email", cleanEmail)
                    put("role", enforcedRole)
                    put("inviteCode", "")
                    put("active", true)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                userRef.set(userMap).await()
            } else {
                val currentStoredName = existingUserSnap.getString("displayName").orEmpty()
                val updateName = if (currentStoredName.isNotBlank()) currentStoredName else cleanName
                userRef.update(
                    mapOf(
                        "displayName" to updateName,
                        "email" to cleanEmail,
                        "role" to enforcedRole,
                        "inviteCode" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val freshSnap = userRef.get().await()
            val profile = freshSnap.toUserCloudProfile() ?: UserCloudProfile(
                id = uid,
                uid = uid,
                displayName = cleanName,
                email = cleanEmail,
                role = enforcedRole
            )
            Result.success(profile)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(Exception(FirestoreErrorHandler.userFacingMessage(e, OperationType.WRITE, "$COLLECTION_USERS/$uid"), e))
        }
    }

    suspend fun updateCloudDisplayName(
        uid: String,
        displayName: String,
        email: String
    ): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalArgumentException("Usuário não autenticado."))
        val cleanEmail = email.trim().lowercase(Locale.ROOT)
        val enforcedRole = AppRole.resolveRoleForEmail(cleanEmail)
        val cleanName = displayName.trim().ifBlank { "Atleta EP" }.take(80)

        return try {
            val userRef = db.collection(COLLECTION_USERS).document(uid)
            val snap = userRef.get().await()
            if (!snap.exists()) {
                userRef.set(
                    mapOf(
                        "uid" to uid,
                        "displayName" to cleanName,
                        "email" to cleanEmail,
                        "role" to enforcedRole,
                        "inviteCode" to "",
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                userRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "email" to cleanEmail,
                        "role" to enforcedRole,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(Exception(FirestoreErrorHandler.userFacingMessage(e, OperationType.UPDATE, "$COLLECTION_USERS/$uid"), e))
        }
    }

    fun observeUserProfile(uid: String): Flow<UiState<UserCloudProfile?>> = callbackFlow<UiState<UserCloudProfile?>> {
        if (uid.isBlank()) {
            trySend(UiState.Success(null))
            close()
            return@callbackFlow
        }
        val registration = db.collection(COLLECTION_USERS).document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val profile = snapshot?.takeIf { it.exists() }?.toUserCloudProfile()
                trySend(UiState.Success(profile))
            }
        awaitClose { registration.remove() }
    }.catch { throwable ->
        val firestoreEx = extractFirestoreException(throwable)
        if (firestoreEx != null) {
            val msg = FirestoreErrorHandler.userFacingMessage(firestoreEx, OperationType.GET, "$COLLECTION_USERS/$uid")
            emit(UiState.Error(msg, FirestoreErrorHandler.isRetryable(firestoreEx)))
        } else if (throwable is CancellationException) {
            throw throwable
        } else {
            emit(UiState.Error(throwable.localizedMessage ?: "Erro desconhecido"))
        }
    }

    /**
     * Lista global de todos os alunos cadastrados para o Administrador Único.
     */
    fun observeAllStudents(): Flow<UiState<List<UserCloudProfile>>> = callbackFlow<UiState<List<UserCloudProfile>>> {
        val registration = db.collection(COLLECTION_USERS)
            .whereEqualTo("role", AppRole.STUDENT)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val students = snapshot?.documents.orEmpty()
                    .mapNotNull { it.toUserCloudProfile() }
                    .filter { it.role != AppRole.ADMIN && !AppRole.isAdminEmail(it.email) }
                    .sortedBy { it.displayName.lowercase(Locale.ROOT) }
                trySend(UiState.Success(students))
            }
        awaitClose { registration.remove() }
    }.catch { throwable ->
        val firestoreEx = extractFirestoreException(throwable)
        if (firestoreEx != null) {
            val msg = FirestoreErrorHandler.userFacingMessage(firestoreEx, OperationType.LIST, COLLECTION_USERS)
            emit(UiState.Error(msg, FirestoreErrorHandler.isRetryable(firestoreEx)))
        } else if (throwable is CancellationException) {
            throw throwable
        } else {
            emit(UiState.Error(throwable.localizedMessage ?: "Erro desconhecido"))
        }
    }

    fun observeAllPrescribedRoutinesForAdmin(): Flow<UiState<List<PrescribedRoutine>>> = callbackFlow<UiState<List<PrescribedRoutine>>> {
        val registration = db.collection(COLLECTION_PRESCRIBED_ROUTINES)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents.orEmpty()
                    .mapNotNull { it.toPrescribedRoutine() }
                    .filter { it.active }
                    .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                trySend(UiState.Success(items))
            }
        awaitClose { registration.remove() }
    }.catch { throwable ->
        val firestoreEx = extractFirestoreException(throwable)
        if (firestoreEx != null) {
            val msg = FirestoreErrorHandler.userFacingMessage(firestoreEx, OperationType.LIST, COLLECTION_PRESCRIBED_ROUTINES)
            emit(UiState.Error(msg, FirestoreErrorHandler.isRetryable(firestoreEx)))
        } else if (throwable is CancellationException) {
            throw throwable
        } else {
            emit(UiState.Error(throwable.localizedMessage ?: "Erro desconhecido"))
        }
    }

    fun observePrescribedRoutinesForStudent(studentUid: String): Flow<UiState<List<PrescribedRoutine>>> = callbackFlow<UiState<List<PrescribedRoutine>>> {
        if (studentUid.isBlank()) {
            trySend(UiState.Success(emptyList()))
            close()
            return@callbackFlow
        }
        val registration = db.collection(COLLECTION_PRESCRIBED_ROUTINES)
            .whereEqualTo("studentId", studentUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents.orEmpty()
                    .mapNotNull { it.toPrescribedRoutine() }
                    .filter { it.active }
                    .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                trySend(UiState.Success(items))
            }
        awaitClose { registration.remove() }
    }.catch { throwable ->
        val firestoreEx = extractFirestoreException(throwable)
        if (firestoreEx != null) {
            val msg = FirestoreErrorHandler.userFacingMessage(firestoreEx, OperationType.LIST, COLLECTION_PRESCRIBED_ROUTINES)
            emit(UiState.Error(msg, FirestoreErrorHandler.isRetryable(firestoreEx)))
        } else if (throwable is CancellationException) {
            throw throwable
        } else {
            emit(UiState.Error(throwable.localizedMessage ?: "Erro desconhecido"))
        }
    }

    suspend fun fetchPrescribedRoutinesForStudentOnce(studentUid: String): Result<List<PrescribedRoutine>> {
        if (studentUid.isBlank()) return Result.success(emptyList())
        return try {
            val snapshot = db.collection(COLLECTION_PRESCRIBED_ROUTINES)
                .whereEqualTo("studentId", studentUid)
                .get()
                .await()
            val items = snapshot.documents
                .mapNotNull { it.toPrescribedRoutine() }
                .filter { it.active }
                .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
            Result.success(items)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(Exception(FirestoreErrorHandler.userFacingMessage(e, OperationType.LIST, COLLECTION_PRESCRIBED_ROUTINES), e))
        }
    }

    suspend fun savePrescribedRoutine(routine: PrescribedRoutine): Result<String> {
        if (routine.trainerId.isBlank() || routine.studentId.isBlank()) {
            return Result.failure(IllegalArgumentException("Administrador e aluno são obrigatórios."))
        }
        if (routine.name.isBlank()) {
            return Result.failure(IllegalArgumentException("Informe o nome da ficha."))
        }
        if (routine.exercises.isEmpty()) {
            return Result.failure(IllegalArgumentException("Adicione ao menos um exercício na ficha."))
        }
        val targetId = routine.id.ifBlank { UUID.randomUUID().toString() }
        val docRef = db.collection(COLLECTION_PRESCRIBED_ROUTINES).document(targetId)

        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(routine.toUpdateMap()).await()
            } else {
                docRef.set(routine.toCreateMap()).await()
            }
            Result.success(targetId)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(Exception(FirestoreErrorHandler.userFacingMessage(e, OperationType.WRITE, "$COLLECTION_PRESCRIBED_ROUTINES/$targetId"), e))
        }
    }

    suspend fun deletePrescribedRoutine(routineId: String): Result<Unit> {
        if (routineId.isBlank()) return Result.success(Unit)
        return try {
            db.collection(COLLECTION_PRESCRIBED_ROUTINES).document(routineId).delete().await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(Exception(FirestoreErrorHandler.userFacingMessage(e, OperationType.DELETE, "$COLLECTION_PRESCRIBED_ROUTINES/$routineId"), e))
        }
    }

    suspend fun uploadWorkoutLog(log: CloudWorkoutLog): Result<String> {
        if (log.studentId.isBlank()) {
            return Result.failure(IllegalArgumentException("Usuário não autenticado."))
        }
        val logId = log.id.ifBlank { "${log.studentId}_${log.startTimeMillis}_${UUID.randomUUID().toString().take(6)}" }
        return try {
            db.collection(COLLECTION_CLOUD_WORKOUT_LOGS)
                .document(logId)
                .set(log.toCreateMap())
                .await()
            Result.success(logId)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(Exception(FirestoreErrorHandler.userFacingMessage(e, OperationType.CREATE, "$COLLECTION_CLOUD_WORKOUT_LOGS/$logId"), e))
        }
    }

    fun observeAllCloudLogsForAdmin(): Flow<UiState<List<CloudWorkoutLog>>> = callbackFlow<UiState<List<CloudWorkoutLog>>> {
        val registration = db.collection(COLLECTION_CLOUD_WORKOUT_LOGS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val logs = snapshot?.documents.orEmpty()
                    .mapNotNull { it.toCloudWorkoutLog() }
                    .sortedByDescending { it.endTimeMillis }
                trySend(UiState.Success(logs))
            }
        awaitClose { registration.remove() }
    }.catch { throwable ->
        val firestoreEx = extractFirestoreException(throwable)
        if (firestoreEx != null) {
            val msg = FirestoreErrorHandler.userFacingMessage(firestoreEx, OperationType.LIST, COLLECTION_CLOUD_WORKOUT_LOGS)
            emit(UiState.Error(msg, FirestoreErrorHandler.isRetryable(firestoreEx)))
        } else if (throwable is CancellationException) {
            throw throwable
        } else {
            emit(UiState.Error(throwable.localizedMessage ?: "Erro desconhecido"))
        }
    }

    fun observeCloudLogsForStudent(studentUid: String): Flow<UiState<List<CloudWorkoutLog>>> = callbackFlow<UiState<List<CloudWorkoutLog>>> {
        if (studentUid.isBlank()) {
            trySend(UiState.Success(emptyList()))
            close()
            return@callbackFlow
        }
        val registration = db.collection(COLLECTION_CLOUD_WORKOUT_LOGS)
            .whereEqualTo("studentId", studentUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val logs = snapshot?.documents.orEmpty()
                    .mapNotNull { it.toCloudWorkoutLog() }
                    .sortedByDescending { it.endTimeMillis }
                trySend(UiState.Success(logs))
            }
        awaitClose { registration.remove() }
    }.catch { throwable ->
        val firestoreEx = extractFirestoreException(throwable)
        if (firestoreEx != null) {
            val msg = FirestoreErrorHandler.userFacingMessage(firestoreEx, OperationType.LIST, COLLECTION_CLOUD_WORKOUT_LOGS)
            emit(UiState.Error(msg, FirestoreErrorHandler.isRetryable(firestoreEx)))
        } else if (throwable is CancellationException) {
            throw throwable
        } else {
            emit(UiState.Error(throwable.localizedMessage ?: "Erro desconhecido"))
        }
    }

    private fun DocumentSnapshot.toUserCloudProfile(): UserCloudProfile? {
        val data = data ?: return null
        return UserCloudProfile(
            id = id,
            uid = (data["uid"] as? String).orEmpty().ifBlank { id },
            displayName = (data["displayName"] as? String).orEmpty(),
            email = (data["email"] as? String).orEmpty(),
            role = (data["role"] as? String).orEmpty().ifBlank { AppRole.STUDENT },
            inviteCode = (data["inviteCode"] as? String).orEmpty(),
            active = (data["active"] as? Boolean) ?: true,
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun DocumentSnapshot.toPrescribedRoutine(): PrescribedRoutine? {
        val data = data ?: return null
        @Suppress("UNCHECKED_CAST")
        val rawExercises = (data["exercises"] as? List<Map<String, Any?>>).orEmpty()
        val parsedExercises = rawExercises.map { PrescribedExercise.fromMap(it) }.sortedBy { it.orderIndex }

        return PrescribedRoutine(
            id = id,
            trainerId = (data["trainerId"] as? String).orEmpty(),
            trainerName = (data["trainerName"] as? String).orEmpty(),
            studentId = (data["studentId"] as? String).orEmpty(),
            studentName = (data["studentName"] as? String).orEmpty(),
            name = (data["name"] as? String).orEmpty(),
            description = (data["description"] as? String).orEmpty(),
            restTimeSeconds = (data["restTimeSeconds"] as? Number)?.toInt() ?: 60,
            restBetweenExercisesSeconds = (data["restBetweenExercisesSeconds"] as? Number)?.toInt() ?: 120,
            exercises = parsedExercises,
            active = (data["active"] as? Boolean) ?: true,
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun DocumentSnapshot.toCloudWorkoutLog(): CloudWorkoutLog? {
        val data = data ?: return null
        @Suppress("UNCHECKED_CAST")
        val rawExercises = (data["exercises"] as? List<Map<String, Any?>>).orEmpty()
        val parsedExercises = rawExercises.map { exMap ->
            @Suppress("UNCHECKED_CAST")
            val rawSets = (exMap["sets"] as? List<Map<String, Any?>>).orEmpty()
            val parsedSets = rawSets.map { sMap ->
                CloudSetLog(
                    setNumber = (sMap["setNumber"] as? Number)?.toInt() ?: 1,
                    setType = (sMap["setType"] as? String).orEmpty().ifBlank { "NORMAL" },
                    weightKg = (sMap["weightKg"] as? Number)?.toFloat() ?: 0f,
                    reps = (sMap["reps"] as? Number)?.toInt() ?: 0,
                    timeSeconds = (sMap["timeSeconds"] as? Number)?.toInt() ?: 0,
                    rpe = (sMap["rpe"] as? Number)?.toFloat(),
                    completed = (sMap["completed"] as? Boolean) ?: true
                )
            }
            CloudExerciseLog(
                exerciseName = (exMap["exerciseName"] as? String).orEmpty(),
                muscleGroup = (exMap["muscleGroup"] as? String).orEmpty().ifBlank { "PEITO" },
                exerciseType = (exMap["exerciseType"] as? String).orEmpty().ifBlank { "WEIGHT_REPS" },
                notes = (exMap["notes"] as? String).orEmpty(),
                sets = parsedSets
            )
        }

        return CloudWorkoutLog(
            id = id,
            studentId = (data["studentId"] as? String).orEmpty(),
            studentName = (data["studentName"] as? String).orEmpty(),
            trainerId = (data["trainerId"] as? String).orEmpty(),
            routineName = (data["routineName"] as? String).orEmpty(),
            prescribedRoutineId = (data["prescribedRoutineId"] as? String).orEmpty(),
            startTimeMillis = (data["startTimeMillis"] as? Number)?.toLong() ?: 0L,
            endTimeMillis = (data["endTimeMillis"] as? Number)?.toLong() ?: 0L,
            durationSeconds = (data["durationSeconds"] as? Number)?.toLong() ?: 0L,
            totalVolumeKg = (data["totalVolumeKg"] as? Number)?.toFloat() ?: 0f,
            totalCompletedSets = (data["totalCompletedSets"] as? Number)?.toInt() ?: 0,
            totalExercises = (data["totalExercises"] as? Number)?.toInt() ?: 0,
            averageRpe = (data["averageRpe"] as? Number)?.toFloat(),
            exercises = parsedExercises,
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }
}
