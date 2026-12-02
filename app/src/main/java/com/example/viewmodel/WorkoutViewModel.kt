package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.entity.ExerciseEntity
import com.example.data.entity.RoutineEntity
import com.example.data.entity.RoutineExerciseEntity
import com.example.data.entity.WorkoutSessionEntity
import com.example.data.entity.WorkoutSetEntity
import com.example.data.repository.WorkoutRepository
import com.example.model.ActiveExercise
import com.example.model.ActiveSet
import com.example.model.ActiveWorkout
import com.example.model.ExerciseType
import com.example.model.MuscleGroup
import com.example.model.MuscleVolumeProgression
import com.example.model.SetType
import com.example.model.TimerCompletionAlert
import com.example.model.VolumeTrend
import com.example.model.WorkoutSummary
import com.example.service.WorkoutTimerService
import com.example.util.OneRepMaxCalculator
import com.example.util.SocialCardGenerator
import com.example.util.SoundVibrationHelper
import com.example.util.ZoneDetail
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

import com.example.data.remote.AppRole
import com.example.data.remote.CloudExerciseLog
import com.example.data.remote.CloudSetLog
import com.example.data.remote.CloudWorkoutLog
import com.example.data.remote.PrescribedRoutine
import com.example.data.remote.TrainerFirestoreRepository
import com.example.data.remote.UiState
import com.example.data.remote.UserCloudProfile
import com.example.util.NotificationHelper
import kotlinx.coroutines.flow.flowOf

class WorkoutViewModel(
    private val repository: WorkoutRepository,
    private val trainerRepository: TrainerFirestoreRepository? = null,
    val currentUserId: String = "",
    val currentUserEmail: String = "",
    val currentUserDisplayName: String = ""
) : ViewModel() {

    // --- Routines & Exercises ---
    val allRoutines: StateFlow<List<RoutineEntity>> = repository.allRoutines
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allExercises: StateFlow<List<ExerciseEntity>> = repository.allExercises
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSessions: StateFlow<List<WorkoutSessionEntity>> = repository.allSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Active Workout State ---
    private val _activeWorkout = MutableStateFlow<ActiveWorkout?>(null)
    val activeWorkout: StateFlow<ActiveWorkout?> = _activeWorkout.asStateFlow()

    val isWorkoutActive: StateFlow<Boolean> = _activeWorkout
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // All completed sets for analytics & PRs
    val allCompletedSets: StateFlow<List<WorkoutSetEntity>> = repository.getAllCompletedSets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Pending Workout Recovery (Item 13)
    private val _pendingWorkoutRecovery = MutableStateFlow<ActiveWorkout?>(null)
    val pendingWorkoutRecovery: StateFlow<ActiveWorkout?> = _pendingWorkoutRecovery.asStateFlow()

    // Workout duration ticker (Item 6: based on System Timestamps)
    private var workoutStartTimeMillis: Long = 0L
    private val _workoutElapsedTimeSeconds = MutableStateFlow(0L)
    val workoutElapsedTimeSeconds: StateFlow<Long> = _workoutElapsedTimeSeconds.asStateFlow()
    private var workoutTickerJob: Job? = null

    // Time-based exercise live stopwatch (Item 14)
    private val _runningStopwatchSetId = MutableStateFlow<String?>(null)
    val runningStopwatchSetId: StateFlow<String?> = _runningStopwatchSetId.asStateFlow()
    private var setStopwatchJob: Job? = null

    // --- Rest Timer State ---
    private val _restTimerVisible = MutableStateFlow(false)
    val restTimerVisible: StateFlow<Boolean> = _restTimerVisible.asStateFlow()

    private val _restTimerRemaining = MutableStateFlow(0)
    val restTimerRemaining: StateFlow<Int> = _restTimerRemaining.asStateFlow()

    private val _restTimerTotal = MutableStateFlow(0)
    val restTimerTotal: StateFlow<Int> = _restTimerTotal.asStateFlow()

    private val _restTimerIsRunning = MutableStateFlow(false)
    val restTimerIsRunning: StateFlow<Boolean> = _restTimerIsRunning.asStateFlow()

    private val _restTimerLabel = MutableStateFlow("Descanso entre séries")
    val restTimerLabel: StateFlow<String> = _restTimerLabel.asStateFlow()

    // In-app Pop-up Alert when Rest Timer finishes
    private val _restTimerCompletedAlert = MutableStateFlow<TimerCompletionAlert?>(null)
    val restTimerCompletedAlert: StateFlow<TimerCompletionAlert?> = _restTimerCompletedAlert.asStateFlow()

    fun dismissCompletionAlert() {
        _restTimerCompletedAlert.value = null
    }

    private var restTimerJob: Job? = null
    private var appContext: Context? = null
    private var restTimerExerciseLocalId: String? = null

    // --- Cloud Single-Admin & Student States ---
    val isAdmin: Boolean = AppRole.isAdminEmail(currentUserEmail)

    val cloudUserProfile: StateFlow<UiState<UserCloudProfile?>> =
        (trainerRepository?.observeUserProfile(currentUserId) ?: flowOf(UiState.Success(null)))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    val allRegisteredStudents: StateFlow<UiState<List<UserCloudProfile>>> =
        (if (isAdmin) trainerRepository?.observeAllStudents() else null ?: flowOf(UiState.Success(emptyList())))
            ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), if (isAdmin) UiState.Loading else UiState.Success(emptyList()))
            ?: MutableStateFlow(UiState.Success(emptyList()))

    val prescribedRoutinesForAdmin: StateFlow<UiState<List<PrescribedRoutine>>> =
        (if (isAdmin) trainerRepository?.observeAllPrescribedRoutinesForAdmin() else null)
            ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), if (isAdmin) UiState.Loading else UiState.Success(emptyList()))
            ?: MutableStateFlow(UiState.Success(emptyList()))

    val prescribedRoutinesForStudent: StateFlow<UiState<List<PrescribedRoutine>>> =
        (trainerRepository?.observePrescribedRoutinesForStudent(currentUserId) ?: flowOf(UiState.Success(emptyList())))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    val cloudLogsForAdmin: StateFlow<UiState<List<CloudWorkoutLog>>> =
        (if (isAdmin) trainerRepository?.observeAllCloudLogsForAdmin() else null)
            ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), if (isAdmin) UiState.Loading else UiState.Success(emptyList()))
            ?: MutableStateFlow(UiState.Success(emptyList()))

    val cloudLogsForStudent: StateFlow<UiState<List<CloudWorkoutLog>>> =
        (trainerRepository?.observeCloudLogsForStudent(currentUserId) ?: flowOf(UiState.Success(emptyList())))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Success(emptyList()))

    private val _cloudActionMessage = MutableStateFlow<String?>(null)
    val cloudActionMessage: StateFlow<String?> = _cloudActionMessage.asStateFlow()

    private val _cloudOperationBusy = MutableStateFlow(false)
    val cloudOperationBusy: StateFlow<Boolean> = _cloudOperationBusy.asStateFlow()

    fun clearCloudActionMessage() {
        _cloudActionMessage.value = null
    }

    fun refreshStudentPrescribedRoutines() {
        val repo = trainerRepository ?: return
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            repo.fetchPrescribedRoutinesForStudentOnce(currentUserId)
                .onFailure { err ->
                    _cloudActionMessage.value = err.message
                }
        }
    }

    init {
        // Sincroniza estado contínuo do serviço de timer em segundo plano com a UI
        viewModelScope.launch {
            WorkoutTimerService.remainingSeconds.collect { sec ->
                if (WorkoutTimerService.isServiceActive.value) {
                    _restTimerRemaining.value = sec
                }
            }
        }
        viewModelScope.launch {
            WorkoutTimerService.totalSeconds.collect { total ->
                if (WorkoutTimerService.isServiceActive.value) {
                    _restTimerTotal.value = total
                }
            }
        }
        viewModelScope.launch {
            WorkoutTimerService.isRunning.collect { running ->
                if (WorkoutTimerService.isServiceActive.value) {
                    _restTimerIsRunning.value = running
                }
            }
        }
        viewModelScope.launch {
            WorkoutTimerService.timerLabel.collect { label ->
                if (WorkoutTimerService.isServiceActive.value) {
                    _restTimerLabel.value = label
                }
            }
        }
        viewModelScope.launch {
            WorkoutTimerService.isServiceActive.collect { active ->
                _restTimerVisible.value = active
            }
        }
        viewModelScope.launch {
            WorkoutTimerService.completionEvent.collect { event ->
                _restTimerCompletedAlert.value = TimerCompletionAlert(
                    isExerciseTransition = event.isExerciseTransition,
                    currentExerciseName = event.currentExerciseName,
                    nextExerciseName = event.nextExerciseName
                )
            }
        }
        checkPendingWorkoutRecovery()
        if (trainerRepository != null && currentUserId.isNotBlank()) {
            viewModelScope.launch {
                val enforcedRole = AppRole.resolveRoleForEmail(currentUserEmail)
                val localProfile = repository.getUserProfile()
                if (localProfile != null && localProfile.role != enforcedRole) {
                    repository.updateUserProfile(
                        localProfile.copy(role = enforcedRole, updatedAtMillis = System.currentTimeMillis())
                    )
                }
                trainerRepository.ensureUserRegistered(
                    uid = currentUserId,
                    displayName = localProfile?.name?.ifBlank { currentUserDisplayName } ?: currentUserDisplayName,
                    email = currentUserEmail
                ).onFailure { err ->
                    _cloudActionMessage.value = err.message
                }
            }
        }
    }

    // --- Post Workout & Social Share ---
    private val _lastSummary = MutableStateFlow<WorkoutSummary?>(null)
    val lastSummary: StateFlow<WorkoutSummary?> = _lastSummary.asStateFlow()

    private val _userStoryPhoto = MutableStateFlow<Bitmap?>(null)
    val userStoryPhoto: StateFlow<Bitmap?> = _userStoryPhoto.asStateFlow()

    // --- Analytics & 1RM ---
    private val _selectedAnalyticsExercise = MutableStateFlow<ExerciseEntity?>(null)
    val selectedAnalyticsExercise: StateFlow<ExerciseEntity?> = _selectedAnalyticsExercise.asStateFlow()

    private val _historicalSetsForSelected = MutableStateFlow<List<WorkoutSetEntity>>(emptyList())
    val historicalSetsForSelected: StateFlow<List<WorkoutSetEntity>> = _historicalSetsForSelected.asStateFlow()

    // 1RM calculator state
    private val _calcWeightKg = MutableStateFlow(80f)
    val calcWeightKg: StateFlow<Float> = _calcWeightKg.asStateFlow()

    private val _calcReps = MutableStateFlow(10)
    val calcReps: StateFlow<Int> = _calcReps.asStateFlow()

    private val _calcRpe = MutableStateFlow<Float?>(null)
    val calcRpe: StateFlow<Float?> = _calcRpe.asStateFlow()

    val calculated1RM: StateFlow<Float> = combine(_calcWeightKg, _calcReps, _calcRpe) { weight, reps, rpe ->
        OneRepMaxCalculator.calculate1RM(weight, reps, rpe)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 106.7f)

    val loadZones: StateFlow<List<ZoneDetail>> = calculated1RM.map {
        OneRepMaxCalculator.getLoadZones(it)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Frequency Metrics ---
    val monthlyWorkoutsCount: StateFlow<Int> = allSessions.map { sessions ->
        val cal = Calendar.getInstance()
        val currentMonth = cal.get(Calendar.MONTH)
        val currentYear = cal.get(Calendar.YEAR)
        sessions.count {
            cal.timeInMillis = it.startTimeMillis
            cal.get(Calendar.MONTH) == currentMonth && cal.get(Calendar.YEAR) == currentYear
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val yearlyWorkoutsCount: StateFlow<Int> = allSessions.map { sessions ->
        val cal = Calendar.getInstance()
        val currentYear = cal.get(Calendar.YEAR)
        sessions.count {
            cal.timeInMillis = it.startTimeMillis
            cal.get(Calendar.YEAR) == currentYear
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalLifetimeVolumeKg: StateFlow<Float> = allCompletedSets.map { sets ->
        sets.filter {
            it.isCompleted &&
                !it.setType.equals("WARMUP", ignoreCase = true) &&
                (it.exerciseType == "WEIGHT_REPS" || it.exerciseType.isBlank())
        }.sumOf { (it.weightKg * it.reps).toDouble() }.toFloat()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0f)

    // Soma da carga levantada em todas as sessões do mês vigente (exclui WARMUP)
    val monthlyVolumeAccumulatedKg: StateFlow<Float> = allCompletedSets.map { sets ->
        val cal = Calendar.getInstance()
        val currentMonth = cal.get(Calendar.MONTH)
        val currentYear = cal.get(Calendar.YEAR)
        sets.filter { set ->
            set.isCompleted &&
                !set.setType.equals("WARMUP", ignoreCase = true) &&
                (set.exerciseType == "WEIGHT_REPS" || set.exerciseType.isBlank()) &&
                run {
                    cal.timeInMillis = set.timestamp
                    cal.get(Calendar.MONTH) == currentMonth && cal.get(Calendar.YEAR) == currentYear
                }
        }.sumOf { (it.weightKg * it.reps).toDouble() }.toFloat()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0f)

    // --- User Profile & Weight Management (Versão 1.02 - Itens 2, 5 e 9 + Role v1.04) ---
    val userProfile: StateFlow<com.example.data.entity.ProfileEntity?> = repository.userProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val effectiveRole: StateFlow<String> = cloudUserProfile.map { cloudState ->
        val cloudRole = (cloudState as? UiState.Success)?.data?.role
        if (isAdmin && (cloudRole == null || cloudRole == AppRole.ADMIN)) AppRole.ADMIN else AppRole.STUDENT
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppRole.resolveRoleForEmail(currentUserEmail))

    val weightHistory: StateFlow<List<com.example.data.entity.WeightHistoryEntity>> = repository.allWeightHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Volume de séries por grupo muscular (Semanal e Mensal com contagem fracionada 0.5 para sinergistas - exclui WARMUP)
    val weeklySetsPerMuscleGroup: StateFlow<Map<String, Float>> = kotlinx.coroutines.flow.combine(
        allCompletedSets,
        allExercises
    ) { completedSets, exercises ->
        val exerciseMap = exercises.associateBy { it.id }
        val nowCal = Calendar.getInstance().apply { firstDayOfWeek = Calendar.MONDAY }
        val currentWeek = nowCal.get(Calendar.WEEK_OF_YEAR)
        val currentYear = nowCal.get(Calendar.YEAR)
        val setCal = Calendar.getInstance().apply { firstDayOfWeek = Calendar.MONDAY }

        val weekSets = completedSets.filter { set ->
            set.isCompleted &&
                !set.setType.equals("WARMUP", ignoreCase = true) &&
                run {
                    setCal.timeInMillis = set.timestamp
                    setCal.get(Calendar.WEEK_OF_YEAR) == currentWeek && setCal.get(Calendar.YEAR) == currentYear
                }
        }

        val countMap = mutableMapOf<String, Float>()
        MuscleGroup.entries.forEach { group ->
            countMap[group.displayName] = 0f
        }

        weekSets.forEach { set ->
            val ex = exerciseMap[set.exerciseId]
            val mainGroup = if (ex != null) MuscleGroup.fromString(ex.muscleGroup) else MuscleGroup.fromString(set.muscleGroup)
            countMap[mainGroup.displayName] = (countMap[mainGroup.displayName] ?: 0f) + 1.0f

            val synergistList = ex?.sinergistas ?: emptyList()
            synergistList.forEach { synName ->
                val synGroup = MuscleGroup.fromString(synName)
                if (synGroup != mainGroup) {
                    countMap[synGroup.displayName] = (countMap[synGroup.displayName] ?: 0f) + 0.5f
                }
            }
        }
        countMap
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val monthlySetsPerMuscleGroup: StateFlow<Map<String, Float>> = kotlinx.coroutines.flow.combine(
        allCompletedSets,
        allExercises
    ) { completedSets, exercises ->
        val exerciseMap = exercises.associateBy { it.id }
        val nowCal = Calendar.getInstance()
        val currentMonth = nowCal.get(Calendar.MONTH)
        val currentYear = nowCal.get(Calendar.YEAR)
        val setCal = Calendar.getInstance()

        val monthSets = completedSets.filter { set ->
            set.isCompleted &&
                !set.setType.equals("WARMUP", ignoreCase = true) &&
                run {
                    setCal.timeInMillis = set.timestamp
                    setCal.get(Calendar.MONTH) == currentMonth && setCal.get(Calendar.YEAR) == currentYear
                }
        }

        val countMap = mutableMapOf<String, Float>()
        MuscleGroup.entries.forEach { group ->
            countMap[group.displayName] = 0f
        }

        monthSets.forEach { set ->
            val ex = exerciseMap[set.exerciseId]
            val mainGroup = if (ex != null) MuscleGroup.fromString(ex.muscleGroup) else MuscleGroup.fromString(set.muscleGroup)
            countMap[mainGroup.displayName] = (countMap[mainGroup.displayName] ?: 0f) + 1.0f

            val synergistList = ex?.sinergistas ?: emptyList()
            synergistList.forEach { synName ->
                val synGroup = MuscleGroup.fromString(synName)
                if (synGroup != mainGroup) {
                    countMap[synGroup.displayName] = (countMap[synGroup.displayName] ?: 0f) + 0.5f
                }
            }
        }
        countMap
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Metas semanais de séries por grupo muscular (Item 17)
    val weeklyGoals: StateFlow<Map<String, Int>> = userProfile.map { profile ->
        parseWeeklyGoals(profile?.weeklyGoalsJson)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MuscleGroup.entries.associate { it.displayName to 16 })

    fun updateWeeklyGoals(goals: Map<String, Int>) {
        viewModelScope.launch {
            val current = repository.getUserProfile() ?: return@launch
            val jsonObj = org.json.JSONObject()
            goals.forEach { (group, target) ->
                jsonObj.put(group, target)
            }
            val updated = current.copy(weeklyGoalsJson = jsonObj.toString())
            repository.updateUserProfile(updated)
        }
    }

    private fun parseWeeklyGoals(json: String?): Map<String, Int> {
        val defaultGoals = MuscleGroup.entries.associate { it.displayName to 16 }.toMutableMap()
        if (json.isNullOrBlank() || json == "{}") return defaultGoals
        try {
            val jsonObj = org.json.JSONObject(json)
            val keys = jsonObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                defaultGoals[key] = jsonObj.optInt(key, 16)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return defaultGoals
    }

    fun saveInitialProfile(
        name: String,
        birthDateMillis: Long,
        initialWeightKg: Float,
        photoUri: String?,
        onComplete: () -> Unit
    ) {
        val enforcedRole = AppRole.resolveRoleForEmail(currentUserEmail)
        viewModelScope.launch {
            val profile = com.example.data.entity.ProfileEntity(
                id = 1,
                name = name.trim(),
                photoUri = photoUri,
                birthDateMillis = birthDateMillis,
                currentWeightKg = initialWeightKg,
                initialWeightKg = initialWeightKg,
                role = enforcedRole,
                updatedAtMillis = System.currentTimeMillis()
            )
            repository.saveUserProfile(profile)
            repository.recordWeightEntry(initialWeightKg, "Peso Inicial de Cadastro")
            if (trainerRepository != null && currentUserId.isNotBlank()) {
                trainerRepository.updateCloudDisplayName(
                    uid = currentUserId,
                    displayName = name.trim(),
                    email = currentUserEmail
                )
            }
            onComplete()
        }
    }

    fun updateProfile(
        name: String,
        photoUri: String?,
        weightKg: Float,
        onComplete: () -> Unit
    ) {
        val enforcedRole = AppRole.resolveRoleForEmail(currentUserEmail)
        viewModelScope.launch {
            val current = repository.getUserProfile()
            if (current != null) {
                val weightChanged = current.currentWeightKg != weightKg
                val updated = current.copy(
                    name = name.trim(),
                    photoUri = photoUri ?: current.photoUri,
                    currentWeightKg = weightKg,
                    role = enforcedRole,
                    updatedAtMillis = System.currentTimeMillis()
                )
                repository.updateUserProfile(updated)
                if (weightChanged) {
                    repository.recordWeightEntry(weightKg, "Atualização de Peso")
                }
                if (trainerRepository != null && currentUserId.isNotBlank()) {
                    trainerRepository.updateCloudDisplayName(
                        uid = currentUserId,
                        displayName = name.trim(),
                        email = currentUserEmail
                    )
                }
            }
            onComplete()
        }
    }

    fun savePrescribedRoutine(routine: PrescribedRoutine, onSuccess: () -> Unit = {}) {
        if (!isAdmin) {
            _cloudActionMessage.value = "Apenas o Administrador pode gerenciar fichas prescritas."
            return
        }
        val repo = trainerRepository ?: return
        viewModelScope.launch {
            _cloudOperationBusy.value = true
            val result = repo.savePrescribedRoutine(routine)
            _cloudOperationBusy.value = false
            result.onSuccess {
                _cloudActionMessage.value = "Ficha atribuída para ${routine.studentName}!"
                onSuccess()
            }.onFailure {
                _cloudActionMessage.value = it.message ?: "Erro ao enviar ficha."
            }
        }
    }

    fun assignPrescribedRoutineToStudent(
        sourceRoutine: PrescribedRoutine,
        targetStudent: UserCloudProfile,
        onSuccess: () -> Unit = {}
    ) {
        if (!isAdmin) {
            _cloudActionMessage.value = "Apenas o Administrador pode atribuir fichas."
            return
        }
        val repo = trainerRepository ?: return
        val adminName = userProfile.value?.name?.ifBlank { currentUserDisplayName }
            ?: currentUserDisplayName.ifBlank { "Personal Trainer" }
        viewModelScope.launch {
            _cloudOperationBusy.value = true
            val cloned = sourceRoutine.copy(
                id = "",
                trainerId = currentUserId,
                trainerName = adminName,
                studentId = targetStudent.uid,
                studentName = targetStudent.displayName.ifBlank { targetStudent.email.substringBefore("@") }
            )
            val result = repo.savePrescribedRoutine(cloned)
            _cloudOperationBusy.value = false
            result.onSuccess {
                _cloudActionMessage.value = "Ficha atribuída para ${cloned.studentName}!"
                onSuccess()
            }.onFailure {
                _cloudActionMessage.value = it.message ?: "Erro ao atribuir ficha."
            }
        }
    }

    fun deletePrescribedRoutine(routineId: String) {
        if (!isAdmin) {
            _cloudActionMessage.value = "Apenas o Administrador pode excluir fichas prescritas."
            return
        }
        val repo = trainerRepository ?: return
        viewModelScope.launch {
            _cloudOperationBusy.value = true
            val result = repo.deletePrescribedRoutine(routineId)
            _cloudOperationBusy.value = false
            result.onSuccess {
                _cloudActionMessage.value = "Ficha prescrita removida."
            }.onFailure {
                _cloudActionMessage.value = it.message ?: "Erro ao remover ficha."
            }
        }
    }

    // --- Weekly Volume Progression per Muscle Group ---
    private val _customMuscleTargets = MutableStateFlow<Map<MuscleGroup, Float>>(emptyMap())
    val customMuscleTargets: StateFlow<Map<MuscleGroup, Float>> = _customMuscleTargets.asStateFlow()

    fun setCustomMuscleTarget(muscleGroup: MuscleGroup, targetKg: Float) {
        _customMuscleTargets.value = _customMuscleTargets.value + (muscleGroup to targetKg)
    }

    val weeklyVolumeProgression: StateFlow<List<MuscleVolumeProgression>> = combine(
        repository.getAllCompletedSets(),
        _customMuscleTargets
    ) { completedSets, customTargets ->
        val currentWeekStart = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val previousWeekStart = currentWeekStart - (7L * 24 * 60 * 60 * 1000)

        val workingSets = completedSets.filter {
            it.isCompleted && !it.setType.equals("WARMUP", ignoreCase = true)
        }
        val currentWeekSets = workingSets.filter { it.timestamp >= currentWeekStart }
        val previousWeekSets = workingSets.filter { it.timestamp in previousWeekStart until currentWeekStart }

        val defaultBaseTargets = mapOf(
            MuscleGroup.PEITO to 4000f,
            MuscleGroup.COSTAS_DORSAIS to 2500f,
            MuscleGroup.COSTAS_UPPER_BACK to 2000f,
            MuscleGroup.PERNAS_QUADRICEPS to 3000f,
            MuscleGroup.PERNAS_POSTERIOR to 2500f,
            MuscleGroup.DELTOIDE_ANTERIOR to 1500f,
            MuscleGroup.DELTOIDE_LATERAL to 1000f,
            MuscleGroup.DELTOIDE_POSTERIOR to 1000f,
            MuscleGroup.BICEPS to 2200f,
            MuscleGroup.TRICEPS to 2400f,
            MuscleGroup.ABDOMEN to 1500f
        )

        MuscleGroup.entries.map { group ->
            val currentGroupSets = currentWeekSets.filter {
                it.muscleGroup.equals(group.name, ignoreCase = true) ||
                it.muscleGroup.equals(group.displayName, ignoreCase = true)
            }
            val currentVol = currentGroupSets.sumOf { (it.weightKg * it.reps).toDouble() }.toFloat()

            val previousGroupSets = previousWeekSets.filter {
                it.muscleGroup.equals(group.name, ignoreCase = true) ||
                it.muscleGroup.equals(group.displayName, ignoreCase = true)
            }
            val prevVol = previousGroupSets.sumOf { (it.weightKg * it.reps).toDouble() }.toFloat()

            val target = customTargets[group] ?: if (prevVol > 0f) {
                maxOf(defaultBaseTargets[group] ?: 3000f, prevVol * 1.05f)
            } else {
                defaultBaseTargets[group] ?: 3000f
            }

            val (trend, pctChange) = when {
                prevVol > 0f && currentVol > prevVol -> {
                    val diff = ((currentVol - prevVol) / prevVol) * 100f
                    Pair(VolumeTrend.UP, diff)
                }
                prevVol > 0f && currentVol < prevVol -> {
                    val diff = ((prevVol - currentVol) / prevVol) * 100f
                    Pair(VolumeTrend.DOWN, -diff)
                }
                currentVol > 0f && prevVol == 0f -> {
                    Pair(VolumeTrend.UP, 100f)
                }
                else -> {
                    Pair(VolumeTrend.EQUAL, 0f)
                }
            }

            MuscleVolumeProgression(
                muscleGroup = group,
                currentWeekVolumeKg = currentVol,
                previousWeekVolumeKg = prevVol,
                targetVolumeKg = target,
                trend = trend,
                percentageChange = pctChange,
                totalSetsThisWeek = currentGroupSets.size
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setApplicationContext(context: Context) {
        this.appContext = context.applicationContext
    }

    // --- Active Workout Persistence & Recovery (Item 13) ---
    private fun checkPendingWorkoutRecovery() {
        viewModelScope.launch {
            val saved = repository.getActiveWorkoutState()
            if (saved != null && _activeWorkout.value == null) {
                _pendingWorkoutRecovery.value = saved
            }
        }
    }

    fun resumePendingWorkout() {
        val pending = _pendingWorkoutRecovery.value ?: return
        _activeWorkout.value = pending
        _pendingWorkoutRecovery.value = null
        startWorkoutTicker(pending.startTimeMillis)
    }

    fun discardPendingWorkout() {
        _pendingWorkoutRecovery.value = null
        viewModelScope.launch {
            repository.clearActiveWorkoutState()
        }
    }

    private fun autoSaveActiveWorkout(workout: ActiveWorkout?) {
        viewModelScope.launch {
            if (workout != null) {
                repository.saveActiveWorkoutState(workout)
            } else {
                repository.clearActiveWorkoutState()
            }
        }
    }

    // --- Workout Starting & Control ---
    fun startWorkoutFromRoutine(routineId: Long) {
        viewModelScope.launch {
            val workout = repository.loadRoutineForWorkout(routineId)
            _activeWorkout.value = workout
            startWorkoutTicker(workout.startTimeMillis)
            autoSaveActiveWorkout(workout)
        }
    }

    fun startWorkoutFromPrescribedRoutine(prescribed: PrescribedRoutine) {
        viewModelScope.launch {
            val workout = repository.buildActiveWorkoutFromPrescribedRoutine(prescribed)
            _activeWorkout.value = workout
            startWorkoutTicker(workout.startTimeMillis)
            autoSaveActiveWorkout(workout)
        }
    }

    fun startEmptyWorkout(name: String = "Treino Avulso") {
        val now = System.currentTimeMillis()
        val emptyWorkout = ActiveWorkout(
            routineId = null,
            routineName = name,
            startTimeMillis = now,
            exercises = emptyList()
        )
        _activeWorkout.value = emptyWorkout
        startWorkoutTicker(now)
        autoSaveActiveWorkout(emptyWorkout)
    }

    private fun startWorkoutTicker(startTime: Long = System.currentTimeMillis()) {
        workoutTickerJob?.cancel()
        workoutStartTimeMillis = startTime
        _workoutElapsedTimeSeconds.value = ((System.currentTimeMillis() - workoutStartTimeMillis) / 1000L).coerceAtLeast(0L)
        workoutTickerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                _workoutElapsedTimeSeconds.value = ((System.currentTimeMillis() - workoutStartTimeMillis) / 1000L).coerceAtLeast(0L)
            }
        }
    }

    fun cancelRestTimerAndClearNotifications() {
        restTimerJob?.cancel()
        restTimerJob = null
        restTimerExerciseLocalId = null
        _restTimerVisible.value = false
        _restTimerIsRunning.value = false
        _restTimerRemaining.value = 0
        _restTimerTotal.value = 0
        _restTimerCompletedAlert.value = null
        appContext?.let { ctx ->
            WorkoutTimerService.stopAll(ctx)
            NotificationHelper.cancelAllNotifications(ctx)
        }
    }

    fun cancelWorkout() {
        workoutTickerJob?.cancel()
        workoutTickerJob = null
        setStopwatchJob?.cancel()
        setStopwatchJob = null
        _runningStopwatchSetId.value = null
        cancelRestTimerAndClearNotifications()
        _activeWorkout.value = null
        autoSaveActiveWorkout(null)
    }

    // --- Live Stopwatch for Time-Based Sets (Item 14) ---
    fun startSetStopwatch(exerciseLocalId: String, setId: String) {
        if (_runningStopwatchSetId.value == setId) return
        setStopwatchJob?.cancel()
        _runningStopwatchSetId.value = setId
        setStopwatchJob = viewModelScope.launch {
            while (_runningStopwatchSetId.value == setId) {
                delay(1000)
                val current = _activeWorkout.value ?: break
                val updatedExercises = current.exercises.map { ex ->
                    if (ex.localId == exerciseLocalId) {
                        val updatedSets = ex.sets.map { s ->
                            if (s.id == setId) {
                                s.copy(timeSeconds = s.timeSeconds + 1)
                            } else s
                        }
                        ex.copy(sets = updatedSets)
                    } else ex
                }
                val updated = current.copy(exercises = updatedExercises)
                _activeWorkout.value = updated
                autoSaveActiveWorkout(updated)
            }
        }
    }

    fun pauseSetStopwatch(exerciseLocalId: String, setId: String) {
        if (_runningStopwatchSetId.value == setId) {
            setStopwatchJob?.cancel()
            setStopwatchJob = null
            _runningStopwatchSetId.value = null
            autoSaveActiveWorkout(_activeWorkout.value)
        }
    }

    fun updateSetTime(exerciseLocalId: String, setId: String, timeSeconds: Int) {
        val current = _activeWorkout.value ?: return
        val updatedExercises = current.exercises.map { ex ->
            if (ex.localId == exerciseLocalId) {
                val updatedSets = ex.sets.map { s ->
                    if (s.id == setId) s.copy(timeSeconds = timeSeconds) else s
                }
                ex.copy(sets = updatedSets)
            } else ex
        }
        val updated = current.copy(exercises = updatedExercises)
        _activeWorkout.value = updated
        autoSaveActiveWorkout(updated)
    }

    private fun normalizeSetsOrder(sets: List<ActiveSet>): List<ActiveSet> {
        val warmupSets = sets.filter { it.type == SetType.WARMUP }
        val workingSets = sets.filter { it.type != SetType.WARMUP }
        return (warmupSets + workingSets).mapIndexed { index, s ->
            s.copy(setNumber = index + 1)
        }
    }

    // Dynamic modifications during live workout
    fun addExerciseToWorkout(exercise: ExerciseEntity) {
        val current = _activeWorkout.value ?: return
        viewModelScope.launch {
            val previousSets = repository.getLastSessionSetsForExercise(exercise.id)
            val rpeList = previousSets.mapNotNull { it.rpe }
            val avgRpe = if (rpeList.isNotEmpty()) rpeList.average().toFloat() else null
            val rpeSummary = if (avgRpe != null) {
                val formattedRpe = if (avgRpe % 1f == 0f) "${avgRpe.toInt()}" else String.format(java.util.Locale.US, "%.1f", avgRpe)
                "RPE Anterior: $formattedRpe"
            } else null

            val exType = com.example.model.ExerciseType.fromString(exercise.exerciseType)
            val warmupCount = exercise.defaultWarmupSets.coerceIn(0, 5)
            val warmupSets = (1..warmupCount).map { idx ->
                ActiveSet(
                    setNumber = idx,
                    type = SetType.WARMUP,
                    weightKg = 0f,
                    reps = 10,
                    timeSeconds = 0,
                    rpe = null,
                    isCompleted = false
                )
            }
            val workingSets = (1..3).map { setNum ->
                val prevForSet = previousSets.getOrNull(setNum - 1) ?: previousSets.lastOrNull()
                ActiveSet(
                    setNumber = warmupCount + setNum,
                    type = SetType.NORMAL,
                    weightKg = if (exType == ExerciseType.BODYWEIGHT) 0f else (prevForSet?.weightKg ?: 0f),
                    reps = prevForSet?.reps ?: 10,
                    timeSeconds = prevForSet?.timeSeconds ?: 0,
                    rpe = prevForSet?.rpe,
                    isCompleted = false,
                    previousWeightKg = prevForSet?.weightKg,
                    previousReps = prevForSet?.reps,
                    previousTimeSeconds = prevForSet?.timeSeconds,
                    previousRpe = prevForSet?.rpe
                )
            }
            val defaultSets = warmupSets + workingSets
            val synergistList = if (exercise.synergistMuscleGroups.isNotBlank()) {
                exercise.synergistMuscleGroups.split(",").map { MuscleGroup.fromString(it.trim()) }
            } else emptyList()

            val newActiveEx = ActiveExercise(
                exerciseId = exercise.id,
                name = exercise.name,
                muscleGroup = MuscleGroup.fromString(exercise.muscleGroup),
                exerciseType = exType,
                sets = defaultSets,
                notes = "",
                previousPerformance = "",
                previousRpeSummary = rpeSummary,
                synergists = synergistList,
                restBetweenSetsSeconds = current.defaultRestBetweenSetsSeconds,
                restBetweenExercisesSeconds = current.defaultRestBetweenExercisesSeconds
            )
            val updated = current.copy(
                exercises = current.exercises + newActiveEx
            )
            _activeWorkout.value = updated
            autoSaveActiveWorkout(updated)
        }
    }

    fun removeExerciseFromWorkout(exerciseLocalId: String) {
        val current = _activeWorkout.value ?: return
        val removedExercise = current.exercises.firstOrNull { it.localId == exerciseLocalId }
        val runningSetId = _runningStopwatchSetId.value
        if (runningSetId != null && removedExercise?.sets?.any { it.id == runningSetId } == true) {
            setStopwatchJob?.cancel()
            setStopwatchJob = null
            _runningStopwatchSetId.value = null
        }

        val remainingExercises = current.exercises.filterNot { it.localId == exerciseLocalId }
        if (restTimerExerciseLocalId == exerciseLocalId || remainingExercises.isEmpty()) {
            cancelRestTimerAndClearNotifications()
        }

        val updated = current.copy(exercises = remainingExercises)
        _activeWorkout.value = updated
        autoSaveActiveWorkout(updated)
    }

    fun addSetToExercise(exerciseLocalId: String, setType: SetType = SetType.NORMAL) {
        val current = _activeWorkout.value ?: return
        val updatedExercises = current.exercises.map { ex ->
            if (ex.localId == exerciseLocalId) {
                val lastWorking = ex.sets.lastOrNull { it.type != SetType.WARMUP } ?: ex.sets.lastOrNull()
                val newSet = ActiveSet(
                    setNumber = ex.sets.size + 1,
                    type = setType,
                    weightKg = 0f,
                    reps = 0,
                    timeSeconds = 0,
                    isCompleted = false,
                    previousWeightKg = if (setType == SetType.WARMUP) null else lastWorking?.previousWeightKg,
                    previousReps = if (setType == SetType.WARMUP) null else lastWorking?.previousReps,
                    previousTimeSeconds = if (setType == SetType.WARMUP) null else lastWorking?.previousTimeSeconds,
                    previousRpe = if (setType == SetType.WARMUP) null else lastWorking?.previousRpe
                )
                ex.copy(sets = normalizeSetsOrder(ex.sets + newSet))
            } else ex
        }
        val updated = current.copy(exercises = updatedExercises)
        _activeWorkout.value = updated
        autoSaveActiveWorkout(updated)
    }

    fun toggleWarmupSetType(exerciseLocalId: String, setId: String) {
        val current = _activeWorkout.value ?: return
        val updatedExercises = current.exercises.map { ex ->
            if (ex.localId == exerciseLocalId) {
                val modified = ex.sets.map { s ->
                    if (s.id == setId) {
                        val nextType = if (s.type == SetType.WARMUP) SetType.NORMAL else SetType.WARMUP
                        s.copy(type = nextType)
                    } else s
                }
                ex.copy(sets = normalizeSetsOrder(modified))
            } else ex
        }
        val updated = current.copy(exercises = updatedExercises)
        _activeWorkout.value = updated
        autoSaveActiveWorkout(updated)
    }

    fun removeSetFromExercise(exerciseLocalId: String, setId: String) {
        val current = _activeWorkout.value ?: return
        if (_runningStopwatchSetId.value == setId) {
            setStopwatchJob?.cancel()
            _runningStopwatchSetId.value = null
        }
        val updatedExercises = current.exercises.map { ex ->
            if (ex.localId == exerciseLocalId) {
                val filtered = ex.sets.filterNot { it.id == setId }
                ex.copy(sets = normalizeSetsOrder(filtered))
            } else ex
        }
        val updated = current.copy(exercises = updatedExercises)
        _activeWorkout.value = updated
        autoSaveActiveWorkout(updated)
    }

    fun updateSet(
        exerciseLocalId: String,
        setId: String,
        weightKg: Float,
        reps: Int,
        type: SetType,
        rpe: Float? = null
    ) {
        val current = _activeWorkout.value ?: return
        val updatedExercises = current.exercises.map { ex ->
            if (ex.localId == exerciseLocalId) {
                var orderChanged = false
                val updatedSets = ex.sets.map { s ->
                    if (s.id == setId) {
                        if (s.type != type) orderChanged = true
                        s.copy(weightKg = weightKg, reps = reps, type = type, rpe = rpe ?: s.rpe)
                    } else s
                }
                ex.copy(sets = if (orderChanged) normalizeSetsOrder(updatedSets) else updatedSets)
            } else ex
        }
        val updated = current.copy(exercises = updatedExercises)
        _activeWorkout.value = updated
        autoSaveActiveWorkout(updated)
    }

    fun updateSetRpe(
        exerciseLocalId: String,
        setId: String,
        rpe: Float?
    ) {
        val current = _activeWorkout.value ?: return
        val updatedExercises = current.exercises.map { ex ->
            if (ex.localId == exerciseLocalId) {
                val updatedSets = ex.sets.map { s ->
                    if (s.id == setId) {
                        s.copy(rpe = rpe)
                    } else s
                }
                ex.copy(sets = updatedSets)
            } else ex
        }
        val updated = current.copy(exercises = updatedExercises)
        _activeWorkout.value = updated
        autoSaveActiveWorkout(updated)
    }

    fun toggleSetCompleted(
        exerciseLocalId: String,
        setId: String,
        context: Context? = null
    ) {
        val current = _activeWorkout.value ?: return
        var newlyCompleted = false
        var completedSetWasWarmup = false
        var isLastSetOfExercise = false
        var restDuration = current.defaultRestBetweenSetsSeconds
        var label = "Descanso entre séries"
        var currentExName = ""
        var nextExName = ""

        if (_runningStopwatchSetId.value == setId) {
            setStopwatchJob?.cancel()
            _runningStopwatchSetId.value = null
        }

        val currentIndex = current.exercises.indexOfFirst { it.localId == exerciseLocalId }
        val currentExercise = if (currentIndex != -1) current.exercises[currentIndex] else null
        currentExName = currentExercise?.name ?: ""

        val updatedExercises = current.exercises.mapIndexed { index, ex ->
            if (ex.localId == exerciseLocalId) {
                val updatedSets = ex.sets.map { s ->
                    if (s.id == setId) {
                        val willComplete = !s.isCompleted
                        if (willComplete) {
                            newlyCompleted = true
                            completedSetWasWarmup = (s.type == SetType.WARMUP)
                        }
                        s.copy(isCompleted = willComplete)
                    } else s
                }
                // Verifica se todas as séries VÁLIDAS (de trabalho) deste exercício foram concluídas
                val workingSets = updatedSets.filter { it.type != SetType.WARMUP }
                if (newlyCompleted && !completedSetWasWarmup && workingSets.isNotEmpty() && workingSets.all { it.isCompleted }) {
                    isLastSetOfExercise = true
                    restDuration = ex.restBetweenExercisesSeconds
                    label = "Descanso entre exercícios"
                    val nextEx = current.exercises.getOrNull(index + 1)
                    nextExName = nextEx?.name ?: ""
                } else {
                    restDuration = ex.restBetweenSetsSeconds
                }
                ex.copy(sets = updatedSets)
            } else ex
        }

        val updated = current.copy(exercises = updatedExercises)
        _activeWorkout.value = updated
        autoSaveActiveWorkout(updated)

        // Regra 4b: Séries de aquecimento NÃO acionam o temporizador de descanso automático
        if (newlyCompleted && !completedSetWasWarmup) {
            restTimerExerciseLocalId = exerciseLocalId
            startRestTimer(
                seconds = restDuration,
                label = label,
                isExerciseTransition = isLastSetOfExercise,
                currentExerciseName = currentExName,
                nextExerciseName = nextExName,
                context = context
            )
        }
    }

    fun updateExerciseNotes(exerciseLocalId: String, notes: String) {
        val current = _activeWorkout.value ?: return
        val updatedExercises = current.exercises.map { ex ->
            if (ex.localId == exerciseLocalId) {
                ex.copy(notes = notes)
            } else ex
        }
        val updated = current.copy(exercises = updatedExercises)
        _activeWorkout.value = updated
        autoSaveActiveWorkout(updated)
    }

    fun updateRestTimes(exerciseLocalId: String?, restBetweenSets: Int, restBetweenExercises: Int) {
        val current = _activeWorkout.value ?: return
        val updated = if (exerciseLocalId != null) {
            val updatedEx = current.exercises.map {
                if (it.localId == exerciseLocalId) {
                    it.copy(
                        restBetweenSetsSeconds = restBetweenSets,
                        restBetweenExercisesSeconds = restBetweenExercises
                    )
                } else it
            }
            current.copy(exercises = updatedEx)
        } else {
            // Update global defaults for this workout
            val updatedEx = current.exercises.map {
                it.copy(
                    restBetweenSetsSeconds = restBetweenSets,
                    restBetweenExercisesSeconds = restBetweenExercises
                )
            }
            current.copy(
                defaultRestBetweenSetsSeconds = restBetweenSets,
                defaultRestBetweenExercisesSeconds = restBetweenExercises,
                exercises = updatedEx
            )
        }
        _activeWorkout.value = updated
        autoSaveActiveWorkout(updated)
    }

    // --- Rest Timer Control com Execução em Segundo Plano via WorkoutTimerService ---
    fun startRestTimer(
        seconds: Int,
        label: String,
        isExerciseTransition: Boolean = false,
        currentExerciseName: String = "",
        nextExerciseName: String = "",
        context: Context? = null
    ) {
        _restTimerTotal.value = seconds
        _restTimerRemaining.value = seconds
        _restTimerLabel.value = label
        _restTimerVisible.value = true
        _restTimerIsRunning.value = true

        val ctx = context ?: appContext
        if (ctx != null) {
            try {
                WorkoutTimerService.startTimer(
                    context = ctx,
                    durationSeconds = seconds,
                    label = label,
                    isExerciseTransition = isExerciseTransition,
                    currentExerciseName = currentExerciseName,
                    nextExerciseName = nextExerciseName
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else {
            // Fallback caso o contexto ainda não tenha sido anexado
            restTimerJob?.cancel()
            restTimerJob = viewModelScope.launch {
                while (_restTimerRemaining.value > 0) {
                    delay(1000)
                    if (_restTimerIsRunning.value) {
                        _restTimerRemaining.value -= 1
                    }
                }
                _restTimerIsRunning.value = false
                _restTimerCompletedAlert.value = TimerCompletionAlert(
                    isExerciseTransition = isExerciseTransition,
                    currentExerciseName = currentExerciseName,
                    nextExerciseName = nextExerciseName
                )
                delay(1500)
                _restTimerVisible.value = false
            }
        }
    }

    fun addTimerSeconds(secondsToAdd: Int) {
        val updated = (_restTimerRemaining.value + secondsToAdd).coerceAtLeast(0)
        _restTimerRemaining.value = updated
        _restTimerTotal.value = maxOf(_restTimerTotal.value, updated)

        appContext?.let { WorkoutTimerService.addSeconds(it, secondsToAdd) }

        if (updated == 0) {
            skipTimer()
        }
    }

    fun togglePauseTimer() {
        _restTimerIsRunning.value = !_restTimerIsRunning.value
        appContext?.let { WorkoutTimerService.togglePause(it) }
    }

    fun skipTimer() {
        cancelRestTimerAndClearNotifications()
    }

    // --- Finish Workout ---
    fun finishWorkout(onFinished: (WorkoutSummary) -> Unit) {
        val current = _activeWorkout.value ?: return
        // Limpa imediatamente timers, notificações e serviço de descanso ao encerrar o treino
        workoutTickerJob?.cancel()
        workoutTickerJob = null
        setStopwatchJob?.cancel()
        setStopwatchJob = null
        _runningStopwatchSetId.value = null
        cancelRestTimerAndClearNotifications()

        viewModelScope.launch {
            val endTime = System.currentTimeMillis()
            val summary = repository.completeWorkout(current)
            _lastSummary.value = summary
            _activeWorkout.value = null
            autoSaveActiveWorkout(null)

            // Sincroniza execução do treino na nuvem automaticamente para consulta do Administrador
            if (trainerRepository != null && currentUserId.isNotBlank()) {
                val studentName = userProfile.value?.name?.ifBlank { currentUserDisplayName }
                    ?: currentUserDisplayName.ifBlank { currentUserEmail.substringBefore("@").ifBlank { "Aluno EP" } }
                val cloudExercises = current.exercises.mapNotNull { ex ->
                    val doneSets = ex.sets.filter { it.isCompleted }
                    if (doneSets.isEmpty()) null else CloudExerciseLog(
                        exerciseName = ex.name,
                        muscleGroup = ex.muscleGroup.name,
                        exerciseType = ex.exerciseType.name,
                        notes = ex.notes,
                        sets = doneSets.map { s ->
                            CloudSetLog(
                                setNumber = s.setNumber,
                                setType = s.type.name,
                                weightKg = if (ex.exerciseType == ExerciseType.WEIGHT_REPS) s.weightKg else 0f,
                                reps = if (ex.exerciseType == ExerciseType.TIME_BASED) s.timeSeconds else s.reps,
                                timeSeconds = s.timeSeconds,
                                rpe = s.rpe,
                                completed = true
                            )
                        }
                    )
                }
                if (cloudExercises.isNotEmpty()) {
                    trainerRepository.uploadWorkoutLog(
                        CloudWorkoutLog(
                            studentId = currentUserId,
                            studentName = studentName,
                            trainerId = "",
                            routineName = current.routineName,
                            prescribedRoutineId = current.prescribedRoutineId.orEmpty(),
                            startTimeMillis = current.startTimeMillis,
                            endTimeMillis = endTime,
                            durationSeconds = summary.durationSeconds,
                            totalVolumeKg = summary.totalVolumeKg,
                            totalCompletedSets = summary.totalCompletedSets,
                            totalExercises = summary.totalExercises,
                            averageRpe = summary.averageRpe,
                            exercises = cloudExercises
                        )
                    ).onFailure { err ->
                        _cloudActionMessage.value = err.message
                    }
                }
            }

            onFinished(summary)
        }
    }

    // --- Social Photo Card ---
    fun setUserPhoto(bitmap: Bitmap?) {
        _userStoryPhoto.value = bitmap
    }

    fun saveSocialCard(context: Context, onResult: (Boolean, Uri?) -> Unit) {
        val summary = _lastSummary.value ?: return
        viewModelScope.launch {
            val bitmap = SocialCardGenerator.generateStoryBitmap(_userStoryPhoto.value, summary)
            val uri = SocialCardGenerator.saveToGallery(context, bitmap)
            onResult(uri != null, uri)
        }
    }

    fun shareSocialCard(context: Context) {
        val summary = _lastSummary.value ?: return
        viewModelScope.launch {
            val bitmap = SocialCardGenerator.generateStoryBitmap(_userStoryPhoto.value, summary)
            SocialCardGenerator.shareImage(context, bitmap)
        }
    }

    // --- Routines CRUD ---
    fun createOrEditRoutine(
        routineId: Long?,
        name: String,
        description: String,
        restSets: Int,
        restExercises: Int,
        exercises: List<RoutineExerciseEntity>,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            repository.saveRoutine(
                routineId,
                name,
                description,
                restSets,
                restExercises,
                exercises
            )
            onDone()
        }
    }

    fun deleteRoutine(routine: RoutineEntity) {
        viewModelScope.launch {
            repository.deleteRoutine(routine)
        }
    }

    // --- Exercises CRUD (Items 4, 8, 16 + Warmup v1.04) ---
    fun addCustomExercise(
        name: String,
        muscleGroup: String,
        equipment: String,
        notes: String,
        exerciseType: String = "WEIGHT_REPS",
        synergists: String = "",
        defaultWarmupSets: Int = 0,
        onCreated: (ExerciseEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            val created = repository.addCustomExercise(
                name = name,
                muscleGroup = muscleGroup,
                equipment = equipment,
                notes = notes,
                exerciseType = exerciseType,
                synergists = synergists,
                defaultWarmupSets = defaultWarmupSets
            )
            onCreated(created)
        }
    }

    fun updateExercise(
        exercise: ExerciseEntity,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            repository.updateExercise(exercise)
            onDone()
        }
    }

    fun deleteExercise(
        exercise: ExerciseEntity,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            repository.deleteExercise(exercise)
            onDone()
        }
    }

    // --- Analytics Exercise Selection ---
    fun selectExerciseForAnalytics(exercise: ExerciseEntity) {
        _selectedAnalyticsExercise.value = exercise
        viewModelScope.launch {
            repository.getAllHistoricalSetsForExercise(exercise.id).collect {
                _historicalSetsForSelected.value = it
            }
        }
    }

    fun updateCalcValues(weightKg: Float, reps: Int, rpe: Float? = _calcRpe.value) {
        _calcWeightKg.value = weightKg
        _calcReps.value = reps
        _calcRpe.value = rpe
    }

    suspend fun getRoutineExercisesSync(routineId: Long): List<RoutineExerciseEntity> {
        return repository.getRoutineExercises(routineId).stateIn(viewModelScope).value
    }

    suspend fun getSetsForSession(sessionId: Long): List<WorkoutSetEntity> {
        return repository.getSetsForSession(sessionId)
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
        }
    }

    // --- SQLite Database Backup & Restore ---
    fun exportBackup(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val json = repository.exportBackupJson()
            onReady(json)
        }
    }

    fun parseBackup(jsonString: String): com.example.util.ParsedBackupInfo? {
        return try {
            com.example.util.DatabaseBackupManager.parseBackupJson(jsonString)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun restoreBackup(
        backupInfo: com.example.util.ParsedBackupInfo,
        replaceExisting: Boolean,
        onComplete: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            try {
                repository.restoreBackup(backupInfo, replaceExisting)
                onComplete(true)
            } catch (e: Exception) {
                e.printStackTrace()
                onComplete(false)
            }
        }
    }
}
