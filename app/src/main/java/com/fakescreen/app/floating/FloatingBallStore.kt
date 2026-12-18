package com.fakescreen.app.floating

import android.content.Context

/** Remembers where the user last dropped the floating ball (screen pixels). */
object FloatingBallStore {
    private const val PREFS = "fakescreen_floating_ball"
    private const val KEY_X = "x"
    private const val KEY_Y = "y"

    fun load(context: Context): Pair<Int, Int>? {
        val prefs = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_X) || !prefs.contains(KEY_Y)) return null
        return prefs.getInt(KEY_X, 0) to prefs.getInt(KEY_Y, 0)
    }

    fun save(context: Context, x: Int, y: Int) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_X, x)
            .putInt(KEY_Y, y)
            .apply()
    }
}
