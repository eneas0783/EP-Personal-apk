package com.example.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import com.example.util.NotificationHelper
import com.example.util.SoundVibrationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TimerCompletionEvent(
    val isExerciseTransition: Boolean,
    val currentExerciseName: String,
    val nextExerciseName: String
)

class WorkoutTimerService : Service() {

    companion object {
        const val ACTION_START_TIMER = "com.example.service.ACTION_START_TIMER"
        const val ACTION_ADD_SECONDS = "com.example.service.ACTION_ADD_SECONDS"
        const val ACTION_TOGGLE_PAUSE = "com.example.service.ACTION_TOGGLE_PAUSE"
        const val ACTION_SKIP_TIMER = "com.example.service.ACTION_SKIP_TIMER"
        const val ACTION_STOP_SERVICE = "com.example.service.ACTION_STOP_SERVICE"

        const val EXTRA_DURATION_SECONDS = "extra_duration_seconds"
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_IS_EXERCISE_TRANSITION = "extra_is_exercise_transition"
        const val EXTRA_CURRENT_EXERCISE_NAME = "extra_current_exercise_name"
        const val EXTRA_NEXT_EXERCISE_NAME = "extra_next_exercise_name"
        const val EXTRA_SECONDS = "extra_seconds"

        // Shared states observable by ViewModel / UI
        private val _remainingSeconds = MutableStateFlow(0)
        val remainingSeconds: StateFlow<Int> = _remainingSeconds.asStateFlow()

        private val _totalSeconds = MutableStateFlow(0)
        val totalSeconds: StateFlow<Int> = _totalSeconds.asStateFlow()

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _timerLabel = MutableStateFlow("Descanso")
        val timerLabel: StateFlow<String> = _timerLabel.asStateFlow()

        private val _isServiceActive = MutableStateFlow(false)
        val isServiceActive: StateFlow<Boolean> = _isServiceActive.asStateFlow()

        private val _completionEvent = MutableSharedFlow<TimerCompletionEvent>(extraBufferCapacity = 1)
        val completionEvent: SharedFlow<TimerCompletionEvent> = _completionEvent.asSharedFlow()

        fun startTimer(
            context: Context,
            durationSeconds: Int,
            label: String,
            isExerciseTransition: Boolean,
            currentExerciseName: String = "",
            nextExerciseName: String = ""
        ) {
            val intent = Intent(context, WorkoutTimerService::class.java).apply {
                action = ACTION_START_TIMER
                putExtra(EXTRA_DURATION_SECONDS, durationSeconds)
                putExtra(EXTRA_LABEL, label)
                putExtra(EXTRA_IS_EXERCISE_TRANSITION, isExerciseTransition)
                putExtra(EXTRA_CURRENT_EXERCISE_NAME, currentExerciseName)
                putExtra(EXTRA_NEXT_EXERCISE_NAME, nextExerciseName)
            }
            try {
                // Start as standard service first; promotes to foreground service safely
                context.startService(intent)
            } catch (e: Exception) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(intent)
                    } else {
                        context.startService(intent)
                    }
                } catch (t: Throwable) {
                    t.printStackTrace()
                }
            }
        }

        fun addSeconds(context: Context, secondsToAdd: Int) {
            val intent = Intent(context, WorkoutTimerService::class.java).apply {
                action = ACTION_ADD_SECONDS
                putExtra(EXTRA_SECONDS, secondsToAdd)
            }
            context.startService(intent)
        }

        fun togglePause(context: Context) {
            val intent = Intent(context, WorkoutTimerService::class.java).apply {
                action = ACTION_TOGGLE_PAUSE
            }
            context.startService(intent)
        }

        fun skipTimer(context: Context) {
            isGloballyCancelled.set(true)
            _isRunning.value = false
            _isServiceActive.value = false
            _remainingSeconds.value = 0
            NotificationHelper.cancelAllNotifications(context)
            try {
                context.stopService(Intent(context, WorkoutTimerService::class.java))
            } catch (_: Exception) { }
        }

        fun stopAll(context: Context) {
            isGloballyCancelled.set(true)
            _isRunning.value = false
            _isServiceActive.value = false
            _remainingSeconds.value = 0
            _totalSeconds.value = 0
            NotificationHelper.cancelAllNotifications(context)
            try {
                context.stopService(Intent(context, WorkoutTimerService::class.java))
            } catch (_: Exception) { }
        }

        private val isGloballyCancelled = java.util.concurrent.atomic.AtomicBoolean(false)
    }

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private var countdownJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var currentLabel = "Descanso"
    private var isExerciseTransition = false
    private var currentExerciseName = ""
    private var nextExerciseName = ""
    private var targetEndTimeMillis = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannels(this)
        acquireWakeLock()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_TIMER -> {
                val duration = intent.getIntExtra(EXTRA_DURATION_SECONDS, 60)
                currentLabel = intent.getStringExtra(EXTRA_LABEL) ?: "Descanso"
                isExerciseTransition = intent.getBooleanExtra(EXTRA_IS_EXERCISE_TRANSITION, false)
                currentExerciseName = intent.getStringExtra(EXTRA_CURRENT_EXERCISE_NAME) ?: ""
                nextExerciseName = intent.getStringExtra(EXTRA_NEXT_EXERCISE_NAME) ?: ""

                isGloballyCancelled.set(false)
                startTimerCountdown(duration)
            }
            ACTION_ADD_SECONDS -> {
                val toAdd = intent.getIntExtra(EXTRA_SECONDS, 15)
                val newRemaining = (_remainingSeconds.value + toAdd).coerceAtLeast(0)
                _remainingSeconds.value = newRemaining
                _totalSeconds.value = maxOf(_totalSeconds.value, newRemaining)
                targetEndTimeMillis += (toAdd * 1000L)
                updateNotification()
            }
            ACTION_TOGGLE_PAUSE -> {
                val nextState = !_isRunning.value
                _isRunning.value = nextState
                if (nextState) {
                    targetEndTimeMillis = System.currentTimeMillis() + (_remainingSeconds.value * 1000L)
                }
                updateNotification()
            }
            ACTION_SKIP_TIMER, ACTION_STOP_SERVICE -> {
                isGloballyCancelled.set(true)
                stopTimerCountdown(completedNaturally = false)
            }
        }
        return START_NOT_STICKY
    }

    private fun startTimerCountdown(durationSeconds: Int) {
        countdownJob?.cancel()
        isGloballyCancelled.set(false)

        _totalSeconds.value = durationSeconds
        _remainingSeconds.value = durationSeconds
        _timerLabel.value = currentLabel
        _isRunning.value = true
        _isServiceActive.value = true
        targetEndTimeMillis = System.currentTimeMillis() + (durationSeconds * 1000L)

        val initialNotification = NotificationHelper.buildProgressNotification(
            this,
            durationSeconds,
            durationSeconds,
            currentLabel,
            isExerciseTransition
        )

        val foregroundType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else 0

        try {
            ServiceCompat.startForeground(
                this,
                NotificationHelper.PROGRESS_NOTIFICATION_ID,
                initialNotification,
                foregroundType
            )
        } catch (t: Throwable) {
            t.printStackTrace()
            try {
                ServiceCompat.startForeground(
                    this,
                    NotificationHelper.PROGRESS_NOTIFICATION_ID,
                    initialNotification,
                    0
                )
            } catch (t2: Throwable) {
                t2.printStackTrace()
            }
        }

        countdownJob = serviceScope.launch {
            while (_remainingSeconds.value > 0 && !isGloballyCancelled.get()) {
                delay(1000)
                if (isGloballyCancelled.get()) return@launch
                if (_isRunning.value) {
                    val now = System.currentTimeMillis()
                    val calculatedRemaining = ((targetEndTimeMillis - now + 999) / 1000).toInt().coerceAtLeast(0)
                    _remainingSeconds.value = calculatedRemaining
                    if (calculatedRemaining <= 0) break
                    updateNotification()
                }
            }
            if (!isGloballyCancelled.get()) {
                handleTimerCompleted()
            }
        }
    }

    private fun updateNotification() {
        if (isGloballyCancelled.get()) return
        val notification = NotificationHelper.buildProgressNotification(
            this,
            _remainingSeconds.value,
            _totalSeconds.value,
            currentLabel,
            isExerciseTransition
        )
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
        notificationManager?.notify(NotificationHelper.PROGRESS_NOTIFICATION_ID, notification)
    }

    private fun handleTimerCompleted() {
        if (isGloballyCancelled.get()) return
        _isRunning.value = false
        _isServiceActive.value = false

        // 1. Emitir Alerta Sonoro e Vibratório
        SoundVibrationHelper.playTimerCompletion(applicationContext, isExerciseTransition)

        // 2. Exibir Notificação Pop-up Heads-Up com Alta Prioridade ("Descanso finalizado!")
        NotificationHelper.showCompletionNotification(
            context = applicationContext,
            isExerciseTransition = isExerciseTransition
        )

        // 3. Emitir evento para o app em primeiro plano exibir pop-up na interface
        _completionEvent.tryEmit(
            TimerCompletionEvent(
                isExerciseTransition = isExerciseTransition,
                currentExerciseName = currentExerciseName,
                nextExerciseName = nextExerciseName
            )
        )

        stopTimerCountdown(completedNaturally = true)
    }

    private fun stopTimerCountdown(completedNaturally: Boolean) {
        countdownJob?.cancel()
        countdownJob = null
        _isRunning.value = false
        _isServiceActive.value = false
        _remainingSeconds.value = 0

        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        NotificationHelper.cancelProgressNotification(this)
        if (!completedNaturally) {
            NotificationHelper.cancelAllNotifications(this)
        }

        releaseWakeLock()
        stopSelf()
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock == null) {
                val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
                wakeLock = powerManager?.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "EPTraining:RestTimerWakeLock"
                )?.apply {
                    setReferenceCounted(false)
                    acquire(10 * 60 * 1000L) // Timeout máximo de 10 minutos por segurança
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            wakeLock = null
        }
    }

    override fun onDestroy() {
        isGloballyCancelled.set(true)
        countdownJob?.cancel()
        countdownJob = null
        _isServiceActive.value = false
        _isRunning.value = false
        _remainingSeconds.value = 0
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        NotificationHelper.cancelProgressNotification(this)
        releaseWakeLock()
        super.onDestroy()
    }
}
