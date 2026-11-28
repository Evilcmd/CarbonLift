package com.carbonlift.app.ui.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.carbonlift.app.data.model.SoundVolume
import com.carbonlift.app.data.model.TimerSound
import com.carbonlift.app.data.model.UserPreferences

object SoundFeedbackHelper {
    private const val CHANNEL_ID = "rest_timer_channel"

    fun playSetChecked(prefs: UserPreferences) {
        if (prefs.checkSetVolume == SoundVolume.OFF) return
        playTone(ToneGenerator.TONE_PROP_ACK, 90, prefs.checkSetVolume.gain)
    }

    fun playLivePr(prefs: UserPreferences) {
        if (!prefs.livePrNotificationEnabled || prefs.livePrVolume == SoundVolume.OFF) return
        playTone(ToneGenerator.TONE_PROP_BEEP2, 220, prefs.livePrVolume.gain)
    }

    fun playTimerFinished(context: Context, prefs: UserPreferences) {
        if (prefs.timerVolume != SoundVolume.OFF) {
            val tone = when (prefs.timerSound) {
                TimerSound.DEFAULT -> ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD
                TimerSound.BEEP -> ToneGenerator.TONE_PROP_BEEP
                TimerSound.BELL -> ToneGenerator.TONE_CDMA_HIGH_L
                TimerSound.CHIME -> ToneGenerator.TONE_PROP_PROMPT
            }
            playTone(tone, 650, prefs.timerVolume.gain)
        }
        vibrate(context)
        if (prefs.restTimerNotificationEnabled) {
            postTimerNotification(context)
        }
    }

    private fun playTone(toneType: Int, durationMs: Int, volume: Int) {
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, volume.coerceIn(0, 100))
            tg.startTone(toneType, durationMs)
        }
    }

    private fun vibrate(context: Context) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(VibrationEffect.createOneShot(350, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    private fun postTimerNotification(context: Context) {
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Rest Timer",
                    NotificationManager.IMPORTANCE_HIGH
                )
                nm.createNotificationChannel(channel)
            }
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Rest Timer Finished")
                .setContentText("Time for your next set!")
                .setAutoCancel(true)
                .build()
            nm.notify(1001, notification)
        }
    }
}
