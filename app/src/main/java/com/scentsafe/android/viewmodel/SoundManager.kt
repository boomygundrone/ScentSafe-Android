package com.scentsafe.android.viewmodel

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.scentsafe.android.data.PreferencesManager
import com.scentsafe.android.model.DrowsinessState

class SoundManager(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private var testPlayer: MediaPlayer? = null
    private val prefs = PreferencesManager.getInstance(context)

    fun playWarningSound() {
        if (!prefs.soundEnabled) return
        val fileName = prefs.warningSoundFileName() ?: return
        playBundledSound(fileName)
    }

    fun playDangerSound() {
        if (!prefs.soundEnabled) return
        val fileName = prefs.drowsinessSoundFileName() ?: return
        playBundledSound(fileName)
    }

    fun playAlertForState(state: DrowsinessState) {
        when (state) {
            DrowsinessState.NORMAL -> stopPlaying()
            DrowsinessState.WARNING -> {} // Only visual warning
            DrowsinessState.DANGER -> playDangerSound()
        }
    }

    fun testWarningSound() {
        if (!prefs.soundEnabled) return
        stopTestSound()
        val fileName = prefs.warningSoundFileName() ?: return
        testPlayBundled(fileName)
    }

    fun testDangerSound() {
        if (!prefs.soundEnabled) return
        stopTestSound()
        val fileName = prefs.drowsinessSoundFileName() ?: return
        testPlayBundled(fileName)
    }

    fun stopTestSound() {
        testPlayer?.stop()
        testPlayer?.release()
        testPlayer = null
    }

    private fun playBundledSound(name: String) {
        stopPlaying()
        val resId = context.resources.getIdentifier(name, "raw", context.packageName)
        if (resId == 0) return

        try {
            mediaPlayer = MediaPlayer.create(context, resId)?.apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                start()
                setOnCompletionListener {
                    it.release()
                    mediaPlayer = null
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun testPlayBundled(name: String) {
        val resId = context.resources.getIdentifier(name, "raw", context.packageName)
        if (resId == 0) return

        try {
            testPlayer = MediaPlayer.create(context, resId)?.apply {
                start()
                setOnCompletionListener {
                    it.release()
                    testPlayer = null
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stopPlaying() {
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
    }

    companion object {
        fun triggerVibration(context: Context) {
            val vibrator = getVibrator(context) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(200)
            }
        }

        fun triggerSOSVibration(context: Context) {
            val vibrator = getVibrator(context) ?: return
            // SOS pattern: 3 short, 3 long, 3 short
            val pattern = longArrayOf(
                0, 100, 100, 100, 100, 100, // 3 short
                200, 300, 200, 300, 200, 300, // 3 long
                200, 100, 100, 100, 100, 100  // 3 short
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, -1)
            }
        }

        private fun getVibrator(context: Context): Vibrator? {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }
    }
}
