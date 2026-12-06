package com.meatdairytimer.app

import android.content.Context

object TimerPrefs {
    private const val PREFS = "meat_dairy_prefs"
    private const val KEY_END_MS = "end_ms"
    private const val KEY_TOTAL_MS = "total_ms"
    private const val KEY_PAUSED_REM_MS = "paused_rem_ms"
    private const val KEY_MEAL_TYPE = "meal_type"
    private const val KEY_LABEL = "meal_label"
    private const val KEY_CHICKEN_MIN = "chicken_minutes"
    private const val KEY_BEEF_MIN = "beef_minutes"

    fun saveRunningTimer(context: Context, endTimeMs: Long, totalMs: Long, mealType: String, label: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_END_MS, endTimeMs)
            .putLong(KEY_TOTAL_MS, totalMs)
            .putLong(KEY_PAUSED_REM_MS, 0L)
            .putString(KEY_MEAL_TYPE, mealType)
            .putString(KEY_LABEL, label)
            .apply()
    }

    fun savePausedTimer(context: Context, remainingMs: Long, totalMs: Long, mealType: String, label: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_END_MS, 0L)
            .putLong(KEY_TOTAL_MS, totalMs)
            .putLong(KEY_PAUSED_REM_MS, remainingMs)
            .putString(KEY_MEAL_TYPE, mealType)
            .putString(KEY_LABEL, label)
            .apply()
    }

    fun clearTimer(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_END_MS)
            .remove(KEY_TOTAL_MS)
            .remove(KEY_PAUSED_REM_MS)
            .remove(KEY_MEAL_TYPE)
            .remove(KEY_LABEL)
            .apply()
    }

    fun getEndTimeMs(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_END_MS, 0L)

    fun getTotalMs(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_TOTAL_MS, 0L)

    fun getPausedRemainingMs(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_PAUSED_REM_MS, 0L)

    fun getMealType(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_MEAL_TYPE, "") ?: ""

    fun getLabel(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LABEL, "בשר") ?: "בשר"

    fun saveMealDurations(context: Context, chickenMinutes: Int, beefMinutes: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_CHICKEN_MIN, chickenMinutes.coerceAtLeast(1))
            .putInt(KEY_BEEF_MIN, beefMinutes.coerceAtLeast(1))
            .apply()
    }

    fun getChickenMinutes(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_CHICKEN_MIN, 240)

    fun getBeefMinutes(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_BEEF_MIN, 360)
}
