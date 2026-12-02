package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object SoundVibrationHelper {

    /**
     * Emite sinal sonoro e padrão de vibração específicos quando o tempo de descanso zera.
     * @param isExerciseTransition Indica se é a transição entre exercícios (true) ou descanso entre séries (false).
     */
    fun playTimerCompletion(context: Context, isExerciseTransition: Boolean = false) {
        // 1. VIBRAÇÃO
        try {
            // Padrão de vibração:
            // Transição entre exercícios: 3 pulsos mais longos e marcantes
            // Descanso entre séries: 3 pulsos ritmados e energéticos
            val vibrationPattern = if (isExerciseTransition) {
                longArrayOf(0, 500, 200, 500, 200, 800)
            } else {
                longArrayOf(0, 350, 150, 350, 150, 500)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                val vibrator = vibratorManager?.defaultVibrator
                val effect = VibrationEffect.createWaveform(vibrationPattern, -1)
                vibrator?.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = VibrationEffect.createWaveform(vibrationPattern, -1)
                    vibrator?.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(vibrationPattern, -1)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 2. SINAL SONORO (Bipe de treino + Ringtone de alarme do sistema)
        // Disparamos em corrotina para fazer a sequência de bipes característicos de cronômetro de academia
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Tenta tocar o ringtone de notificação/alarme padrão do sistema Android
                val alertUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

                val ringtone = RingtoneManager.getRingtone(context, alertUri)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    ringtone?.audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                }
                ringtone?.play()
            } catch (e: Exception) {
                e.printStackTrace()
            }

            try {
                // Bipes energéticos estilo cronômetro esportivo usando ToneGenerator
                val toneGen = ToneGenerator(AudioManager.STREAM_ALARM, 100)
                if (isExerciseTransition) {
                    // Sequência especial para transição de exercício: Bipe - Bipe - Bipão longo
                    toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 250)
                    delay(350)
                    toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 250)
                    delay(350)
                    toneGen.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 600)
                } else {
                    // Sequência rápida de fim de série: 3 bipes ritmados
                    toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 200)
                    delay(250)
                    toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 200)
                    delay(250)
                    toneGen.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 450)
                }
                delay(700)
                toneGen.release()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
