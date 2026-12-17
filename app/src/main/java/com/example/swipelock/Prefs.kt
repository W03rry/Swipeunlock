package com.example.swipelock

import android.content.Context

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("swipelock", Context.MODE_PRIVATE)

    fun enabled(c: Context) = sp(c).getBoolean("enabled", false)
    fun setEnabled(c: Context, v: Boolean) = sp(c).edit().putBoolean("enabled", v).apply()

    /** Какую долю экрана надо протянуть, чтобы разблокировать (0.1..0.6) */
    fun threshold(c: Context) = sp(c).getFloat("threshold", 0.3f)
    fun setThreshold(c: Context, v: Float) = sp(c).edit().putFloat("threshold", v).apply()

    /** Длительность анимации открытия, мс */
    fun duration(c: Context) = sp(c).getFloat("duration", 300f)
    fun setDuration(c: Context, v: Float) = sp(c).edit().putFloat("duration", v).apply()

    fun clock(c: Context) = sp(c).getBoolean("clock", true)
    fun setClock(c: Context, v: Boolean) = sp(c).edit().putBoolean("clock", v).apply()

    fun hint(c: Context) = sp(c).getBoolean("hint", true)
    fun setHint(c: Context, v: Boolean) = sp(c).edit().putBoolean("hint", v).apply()
}
