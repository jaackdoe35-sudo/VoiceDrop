package com.jaackdoe.voicedrop.playback

import android.content.Context

/**
 * Process-wide preference shared by the playback service and the UI controller.
 * The audio render thread reads the volatile flag; UI changes persist locally.
 */
object SpeechClaritySettings {
    private const val PREFERENCES = "playback_preferences"
    private const val KEY_SPEECH_CLARITY = "speech_clarity_enabled"

    @Volatile
    var enabled: Boolean = false
        private set

    fun load(context: Context): Boolean {
        enabled = context.applicationContext
            .getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getBoolean(KEY_SPEECH_CLARITY, false)
        return enabled
    }

    fun setEnabled(context: Context, value: Boolean) {
        enabled = value
        context.applicationContext
            .getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SPEECH_CLARITY, value)
            .apply()
    }
}
