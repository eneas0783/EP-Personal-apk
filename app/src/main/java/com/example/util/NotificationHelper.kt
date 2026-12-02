package com.example.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.service.WorkoutTimerService

object NotificationHelper {

    const val CHANNEL_ALERTS_ID = "ep_training_rest_timer_alerts"
    const val CHANNEL_PROGRESS_ID = "ep_training_timer_progress"

    const val PROGRESS_NOTIFICATION_ID = 1001
    const val COMPLETION_NOTIFICATION_ID = 1002

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

            // 1. Canal de Alta Prioridade para Alertas Pop-up (Heads-up) de Fim de Descanso
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_ALARM)
                .build()

            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS_ID,
                "Alertas de Descanso",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificações pop-up emitidas quando o tempo de descanso entre séries ou exercícios é finalizado."
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 450, 150, 450, 150, 600)
                setSound(soundUri, audioAttributes)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableLights(true)
            }
            notificationManager.createNotificationChannel(alertsChannel)

            // 2. Canal de Baixa Prioridade para Notificação de Progresso do Timer em Segundo Plano
            val progressChannel = NotificationChannel(
                CHANNEL_PROGRESS_ID,
                "Contagem do Descanso em Andamento",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Exibe o tempo restante do descanso na barra de notificações enquanto o app está minimizado."
                enableVibration(false)
                setSound(null, null)
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(progressChannel)
        }
    }

    /**
     * Constrói a notificação contínua (foreground service) para exibir o tempo de descanso em segundo plano.
     */
    fun buildProgressNotification(
        context: Context,
        remainingSeconds: Int,
        totalSeconds: Int,
        label: String,
        isExerciseTransition: Boolean
    ): Notification {
        createNotificationChannels(context)

        val mins = remainingSeconds / 60
        val secs = remainingSeconds % 60
        val formattedTime = String.format("%02d:%02d", mins, secs)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Ação: Adicionar +30s
        val addTimeIntent = Intent(context, WorkoutTimerService::class.java).apply {
            action = WorkoutTimerService.ACTION_ADD_SECONDS
            putExtra(WorkoutTimerService.EXTRA_SECONDS, 30)
        }
        val addTimePendingIntent = PendingIntent.getService(
            context,
            1,
            addTimeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Ação: Pular descanso
        val skipIntent = Intent(context, WorkoutTimerService::class.java).apply {
            action = WorkoutTimerService.ACTION_SKIP_TIMER
        }
        val skipPendingIntent = PendingIntent.getService(
            context,
            2,
            skipIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "Descanso em andamento • $formattedTime"
        val contentText = "$formattedTime restantes"

        val builder = NotificationCompat.Builder(context, CHANNEL_PROGRESS_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(contentText)
            .setContentIntent(openAppPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(totalSeconds, remainingSeconds, false)
            .addAction(android.R.drawable.ic_input_add, "+30s", addTimePendingIntent)
            .addAction(android.R.drawable.ic_media_next, "Pular", skipPendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)

        return builder.build()
    }

    /**
     * Exibe a notificação pop-up de alta prioridade (Heads-up) ao zerar o descanso.
     * Mensagem padronizada exclusivamente como "Descanso finalizado!".
     */
    fun showCompletionNotification(
        context: Context,
        isExerciseTransition: Boolean = false,
        currentExerciseName: String = "",
        nextExerciseName: String = ""
    ) {
        createNotificationChannels(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            10,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

        val builder = NotificationCompat.Builder(context, CHANNEL_ALERTS_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Descanso finalizado!")
            .setContentIntent(openAppPendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 450, 150, 450, 150, 600))

        try {
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.notify(COMPLETION_NOTIFICATION_ID, builder.build())
        } catch (e: SecurityException) {
            e.printStackTrace()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun cancelProgressNotification(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        notificationManager?.cancel(PROGRESS_NOTIFICATION_ID)
    }

    fun cancelCompletionNotification(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        notificationManager?.cancel(COMPLETION_NOTIFICATION_ID)
    }

    fun cancelAllNotifications(context: Context) {
        try {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            notificationManager?.cancelAll()
            NotificationManagerCompat.from(context).cancelAll()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
