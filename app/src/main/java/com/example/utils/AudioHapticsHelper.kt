package com.example.utils

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

class AudioHapticsHelper(private val context: Context) {

    private var toneGenerator: ToneGenerator? = null
    private val vibrator: Vibrator? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (e: Exception) {
            Log.e("AudioHapticsHelper", "Vibrator initialization failed: ${e.message}")
            null
        }
    }

    init {
        try {
            // Volume level 85/100
            toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 85)
        } catch (e: Exception) {
            Log.e("AudioHapticsHelper", "ToneGenerator initialization failed: ${e.message}")
        }
    }

    fun playClick() {
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 60)
            triggerVibration(50)
        } catch (e: Exception) {
            Log.e("AudioHapticsHelper", "playClick failed: ${e.message}")
        }
    }

    fun playTick() {
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 50)
        } catch (e: Exception) {
            Log.e("AudioHapticsHelper", "playTick failed: ${e.message}")
        }
    }

    fun playSuccess() {
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_PROMPT, 200)
            triggerVibration(150)
        } catch (e: Exception) {
            Log.e("AudioHapticsHelper", "playSuccess failed: ${e.message}")
        }
    }

    fun playFailure() {
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_SOFT_ERROR_LITE, 400)
            triggerVibration(300)
        } catch (e: Exception) {
            Log.e("AudioHapticsHelper", "playFailure failed: ${e.message}")
        }
    }

    fun playLevelUp() {
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 350)
            triggerVibration(250)
        } catch (e: Exception) {
            Log.e("AudioHapticsHelper", "playLevelUp failed: ${e.message}")
        }
    }

    private fun triggerVibration(durationMs: Long) {
        try {
            vibrator?.let { v ->
                if (v.hasVibrator()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        v.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        v.vibrate(durationMs)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("AudioHapticsHelper", "Vibration failed: ${e.message}")
        }
    }

    fun release() {
        try {
            toneGenerator?.release()
            toneGenerator = null
        } catch (e: Exception) {
            Log.e("AudioHapticsHelper", "release failed: ${e.message}")
        }
    }
}
