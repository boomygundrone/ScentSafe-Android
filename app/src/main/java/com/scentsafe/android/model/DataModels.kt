package com.scentsafe.android.model

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName

data class Point2D(val x: Float, val y: Float)

enum class DetectionMode(val raw: String, val displayName: String) {
    MEDIA_PIPE("MEDIAPIPE", "RGB Camera");

    companion object {
        fun fromRaw(raw: String): DetectionMode =
            entries.find { it.raw == raw } ?: MEDIA_PIPE
    }
}

data class DrowsinessData(
    val blinkCount: Int,
    val eyeAspectRatio: Double,
    val mouthAspectRatio: Double,
    val state: String,
    val timestamp: String,
    val yawnCount: Int,
    val frameCount: Int,
    val appVersion: String,
    val heartRate: Int? = null,
    val heartRateMonitoring: Boolean = false,
    val detectionMode: DetectionMode = DetectionMode.MEDIA_PIPE
) {
    fun toMap(): Map<String, Any> = buildMap {
        put("blinkCount", blinkCount)
        put("eyeAspectRatio", eyeAspectRatio)
        put("mouthAspectRatio", mouthAspectRatio)
        put("state", state)
        put("timestamp", timestamp)
        put("yawnCount", yawnCount)
        put("frameCount", frameCount)
        put("appVersion", appVersion)
        put("heartRateMonitoring", heartRateMonitoring)
        put("detectionMode", detectionMode.raw)
        heartRate?.let { put("heartRate", it) }
    }
}

object DetectionConstants {
    const val EAR_THRESH = 0.18
    const val MAR_THRESH = 0.65
    const val EYES_CLOSED_DURATION = 1.5
    const val YAWN_DURATION = 2.0

    const val YAWN_THRESH = 1
    const val BLINK_THRESH = 6
    const val RAPID_BLINK_THRESH = 3

    const val DROWSINESS_YAWN_THRESH = 2
    const val DROWSINESS_BLINK_THRESH = 10
    const val DROWSINESS_RAPID_BLINK_THRESH = 5
    const val DROWSINESS_YAWN_DURATION = 4.0

    const val HEAD_DROP_DEVIATION = 12.0
    const val SUSTAINED_HEAD_DROP_DURATION = 2.0
    const val HEAD_BOB_THRESHOLD = 2
    const val HEAD_BOB_WINDOW = 15.0

    const val TIME_WINDOW = 60.0
    const val YAWN_TIME_WINDOW = 30.0
    const val BLINK_TIME_WINDOW = 10.0
    const val RAPID_BLINK_WINDOW = 5.0

    const val EAR_RANGE_PERCENT = 0.20
    const val MAR_RANGE_PERCENT = 0.55
    const val CALIBRATION_CAPTURE_DURATION = 3
    const val MOUTH_CALIBRATION_CAPTURE_DURATION = 5
    const val CALIBRATION_MIN_SAMPLES = 8
    const val CALIBRATION_VERSION = 8

    const val BASELINE_FRAMES = 50
    const val HISTORY_SIZE = 5

    const val INFERENCE_INTERVAL_MS = 0.05
    const val UI_UPDATE_INTERVAL = 0.2

    const val LOW_LIGHT_BRIGHTNESS_THRESHOLD = -1.0
    const val HIGH_LIGHT_BRIGHTNESS_THRESHOLD = 0.5
    const val FACE_LOST_TIMEOUT = 4.0
}

enum class DrowsinessState(val raw: String) {
    NORMAL("NORMAL"),
    WARNING("WARNING"),
    DANGER("DANGER");

    companion object {
        fun fromRaw(raw: String): DrowsinessState =
            entries.find { it.raw == raw } ?: NORMAL
    }
}

data class EyeClosureRecord(
    val timestamp: Long,
    val isClosed: Boolean
)

data class BlinkQualityRecord(
    val timestamp: Long,
    val duration: Double,
    val earDrop: Double
)

data class CalibrationProfile(
    val neutralEAR: Double,
    val closedEAR: Double,
    val neutralMAR: Double,
    val yawnMAR: Double,
    val neutralPitch: Double,
    val calibrationDate: Long,
    val version: Int = DetectionConstants.CALIBRATION_VERSION,
    val detectionMode: DetectionMode = DetectionMode.MEDIA_PIPE
) {
    val earThreshold: Double
        get() = closedEAR + (neutralEAR - closedEAR) * DetectionConstants.EAR_RANGE_PERCENT

    val marThreshold: Double
        get() = neutralMAR + (yawnMAR - neutralMAR) * DetectionConstants.MAR_RANGE_PERCENT

    val isValid: Boolean
        get() = neutralEAR > closedEAR
                && yawnMAR > neutralMAR
                && (neutralEAR - closedEAR) > 0.02
                && (yawnMAR - neutralMAR) > 0.05

    fun save(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = Gson().toJson(this)
        prefs.edit()
            .putString(STORAGE_KEY, json)
            .putInt(VERSION_KEY, version)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "calibration_prefs"
        private const val STORAGE_KEY = "calibrationProfile"
        private const val VERSION_KEY = "calibrationProfileVersion"

        fun load(context: Context): CalibrationProfile? {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val storedVersion = prefs.getInt(VERSION_KEY, 0)
            if (storedVersion != DetectionConstants.CALIBRATION_VERSION) {
                clear(context)
                return null
            }
            val json = prefs.getString(STORAGE_KEY, null) ?: return null
            return try {
                Gson().fromJson(json, CalibrationProfile::class.java)
            } catch (e: Exception) {
                null
            }
        }

        fun clear(context: Context) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().remove(STORAGE_KEY).remove(VERSION_KEY).apply()
        }
    }
}
