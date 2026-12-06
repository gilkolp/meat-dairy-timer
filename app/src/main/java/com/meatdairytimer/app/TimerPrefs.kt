package com.meatdairytimer.app

import android.content.Context

object TimerPrefs {
    private const val PREFS = "meat_dairy_prefs"
    private const val KEY_END_MS = "end_ms"
    private const val KEY_LABEL = "meal_label"

    fun saveTimer(context: Context, endTimeMs: Long, label: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_END_MS, endTimeMs)
            .putString(KEY_LABEL, label)
            .apply()
    }

    fun clearTimer(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_END_MS)
            .remove(KEY_LABEL)
            .apply()
    }

    fun getEndTimeMs(context: Context): Long {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong(KEY_END_MS, 0L)
    }

    fun getLabel(context: Context): String {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LABEL, "בשר") ?: "בשר"
    }
}
