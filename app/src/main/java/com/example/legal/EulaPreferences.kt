package com.example.legal

import android.content.Context
import androidx.core.content.edit

object EulaPreferences {
    const val CURRENT_EULA_VERSION = 2
    const val EFFECTIVE_DATE = "December 23, 2026"

    private const val PREFS_NAME = "rogue_checkers_prefs"
    private const val KEY_ACCEPTED_VERSION = "eula_accepted_version"
    private const val KEY_ACCEPTED_AT = "eula_accepted_at"

    fun isEulaAccepted(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_ACCEPTED_VERSION, 0) >= CURRENT_EULA_VERSION
    }

    fun acceptedTimestampMillis(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_ACCEPTED_AT, 0L)
    }

    fun acceptEula(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit {
            putInt(KEY_ACCEPTED_VERSION, CURRENT_EULA_VERSION)
            putLong(KEY_ACCEPTED_AT, System.currentTimeMillis())
        }
    }
}
