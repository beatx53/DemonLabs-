package com.example.data.preference

import android.content.Context
import android.content.SharedPreferences

class JarvisPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("jarvis_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_USER_AGE = "user_age"
        private const val KEY_USER_OCCUPATION = "user_occupation"
        private const val KEY_USER_COUNTRY = "user_country"
        private const val KEY_DAILY_SCREEN_TIME = "user_screen_time"
        
        private const val KEY_ASSISTANT_NICKNAME = "assistant_nickname"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_SPEECH_RATE = "speech_rate"
        private const val KEY_SPEECH_PITCH = "speech_pitch"
        
        private const val KEY_ALARM_HOUR = "alarm_hour"
        private const val KEY_ALARM_MINUTE = "alarm_minute"
        private const val KEY_ALARM_ACTIVE = "alarm_active"
    }

    var userName: String
        get() = prefs.getString(KEY_USER_NAME, "Shenol") ?: "Shenol"
        set(value) = prefs.edit().putString(KEY_USER_NAME, value).apply()

    var onboardingCompleted: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, value).apply()

    var userAge: String
        get() = prefs.getString(KEY_USER_AGE, "25") ?: "25"
        set(value) = prefs.edit().putString(KEY_USER_AGE, value).apply()

    var userOccupation: String
        get() = prefs.getString(KEY_USER_OCCUPATION, "Developer") ?: "Developer"
        set(value) = prefs.edit().putString(KEY_USER_OCCUPATION, value).apply()

    var userCountry: String
        get() = prefs.getString(KEY_USER_COUNTRY, "Sri Lanka") ?: "Sri Lanka"
        set(value) = prefs.edit().putString(KEY_USER_COUNTRY, value).apply()

    var dailyScreenTime: Float
        get() = prefs.getFloat(KEY_DAILY_SCREEN_TIME, 5.0f)
        set(value) = prefs.edit().putFloat(KEY_DAILY_SCREEN_TIME, value).apply()

    var assistantNickname: String
        get() = prefs.getString(KEY_ASSISTANT_NICKNAME, "Neco") ?: "Neco"
        set(value) = prefs.edit().putString(KEY_ASSISTANT_NICKNAME, value).apply()

    var language: String
        get() = prefs.getString(KEY_LANGUAGE, "EN") ?: "EN" // "EN", "SI" (Sinhala), "TA" (Tamil)
        set(value) = prefs.edit().putString(KEY_LANGUAGE, value).apply()

    var speechRate: Float
        get() = prefs.getFloat(KEY_SPEECH_RATE, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_SPEECH_RATE, value).apply()

    var speechPitch: Float
        get() = prefs.getFloat(KEY_SPEECH_PITCH, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_SPEECH_PITCH, value).apply()

    var alarmHour: Int
        get() = prefs.getInt(KEY_ALARM_HOUR, 7)
        set(value) = prefs.edit().putInt(KEY_ALARM_HOUR, value).apply()

    var alarmMinute: Int
        get() = prefs.getInt(KEY_ALARM_MINUTE, 0)
        set(value) = prefs.edit().putInt(KEY_ALARM_MINUTE, value).apply()

    var alarmActive: Boolean
        get() = prefs.getBoolean(KEY_ALARM_ACTIVE, false)
        set(value) = prefs.edit().putBoolean(KEY_ALARM_ACTIVE, value).apply()
}
