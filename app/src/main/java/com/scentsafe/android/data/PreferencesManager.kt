package com.scentsafe.android.data

import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.*

class PreferencesManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("scentsafe_prefs", Context.MODE_PRIVATE)

    var isDarkMode: Boolean
        get() = prefs.getBoolean(KEY_DARK_MODE, true)
        set(value) = prefs.edit().putBoolean(KEY_DARK_MODE, value).apply()

    var textSize: String
        get() = prefs.getString(KEY_TEXT_SIZE, "medium") ?: "medium"
        set(value) = prefs.edit().putString(KEY_TEXT_SIZE, value).apply()

    var soundEnabled: Boolean
        get() = prefs.getBoolean(KEY_SOUND_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_SOUND_ENABLED, value).apply()

    var warningSound: String
        get() = prefs.getString(KEY_WARNING_SOUND, "bell") ?: "bell"
        set(value) = prefs.edit().putString(KEY_WARNING_SOUND, value).apply()

    var drowsinessSound: String
        get() = prefs.getString(KEY_DROWSINESS_SOUND, "alarm") ?: "alarm"
        set(value) = prefs.edit().putString(KEY_DROWSINESS_SOUND, value).apply()

    var appLanguage: String
        get() = prefs.getString(KEY_APP_LANGUAGE, "en") ?: "en"
        set(value) = prefs.edit().putString(KEY_APP_LANGUAGE, value).apply()

    var selectedCharacter: String
        get() = prefs.getString(KEY_SELECTED_CHARACTER, "coffee") ?: "coffee"
        set(value) = prefs.edit().putString(KEY_SELECTED_CHARACTER, value).apply()

    var useShiftMode: Boolean
        get() = prefs.getBoolean(KEY_USE_SHIFT_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_USE_SHIFT_MODE, value).apply()

    var shiftStartHour: Int
        get() = prefs.getInt(KEY_SHIFT_START_HOUR, 8)
        set(value) = prefs.edit().putInt(KEY_SHIFT_START_HOUR, value).apply()

    var shiftEndHour: Int
        get() = prefs.getInt(KEY_SHIFT_END_HOUR, 17)
        set(value) = prefs.edit().putInt(KEY_SHIFT_END_HOUR, value).apply()

    var hasAcceptedTerms: Boolean
        get() = prefs.getBoolean(KEY_ACCEPTED_TERMS, false)
        set(value) = prefs.edit().putBoolean(KEY_ACCEPTED_TERMS, value).apply()

    var hasCompletedOnboarding: Boolean
        get() = prefs.getBoolean(KEY_COMPLETED_ONBOARDING, false)
        set(value) = prefs.edit().putBoolean(KEY_COMPLETED_ONBOARDING, value).apply()

    var hasSeenWalkthrough: Boolean
        get() = prefs.getBoolean(KEY_SEEN_WALKTHROUGH, false)
        set(value) = prefs.edit().putBoolean(KEY_SEEN_WALKTHROUGH, value).apply()

    var deviceNickname: String
        get() = prefs.getString(KEY_DEVICE_NICKNAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_DEVICE_NICKNAME, value).apply()

    var lastSleepCheckDate: String
        get() = prefs.getString(KEY_LAST_SLEEP_CHECK, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_SLEEP_CHECK, value).apply()

    val needsSleepCheck: Boolean
        get() {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            return lastSleepCheckDate != today
        }

    fun markSleepChecked() {
        lastSleepCheckDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    val isZh: Boolean get() = appLanguage.startsWith("zh")

    fun localized(en: String, zh: String): String = if (isZh) zh else en

    val fontScale: Float
        get() = when (textSize) {
            "small" -> 0.85f
            "large" -> 1.35f
            else -> 1.0f
        }

    fun warningSoundFileName(): String? = when (warningSound) {
        "bell" -> "warning_bell"
        "cash" -> "warning_cash"
        "cock" -> "warning_cock"
        "custom" -> null
        else -> "warning_bell"
    }

    fun drowsinessSoundFileName(): String? = when (drowsinessSound) {
        "alarm" -> "drowsiness_alarm"
        "yay" -> "drowsiness_yay"
        "urgent" -> "drowsiness_urgent"
        "custom" -> null
        else -> "drowsiness_alarm"
    }

    companion object {
        private const val KEY_DARK_MODE = "isDarkMode"
        private const val KEY_TEXT_SIZE = "textSize"
        private const val KEY_SOUND_ENABLED = "soundEnabled"
        private const val KEY_WARNING_SOUND = "warningSound"
        private const val KEY_DROWSINESS_SOUND = "drowsinessSound"
        private const val KEY_APP_LANGUAGE = "appLanguage"
        private const val KEY_SELECTED_CHARACTER = "selectedCharacter"
        private const val KEY_USE_SHIFT_MODE = "useShiftMode"
        private const val KEY_SHIFT_START_HOUR = "shiftStartHour"
        private const val KEY_SHIFT_END_HOUR = "shiftEndHour"
        private const val KEY_ACCEPTED_TERMS = "hasAcceptedTerms"
        private const val KEY_COMPLETED_ONBOARDING = "hasCompletedOnboarding"
        private const val KEY_SEEN_WALKTHROUGH = "hasSeenWalkthrough"
        private const val KEY_DEVICE_NICKNAME = "deviceNickname"
        private const val KEY_LAST_SLEEP_CHECK = "lastSleepCheckDate"

        @Volatile
        private var INSTANCE: PreferencesManager? = null

        fun getInstance(context: Context): PreferencesManager {
            return INSTANCE ?: synchronized(this) {
                PreferencesManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
