package com.example.legal

import android.content.Context
import androidx.core.content.edit

object EulaPreferences {
    const val CURRENT_EULA_VERSION = 4
    const val CURRENT_AGE_GATE_VERSION = 1
    const val EFFECTIVE_DATE = "December 26, 2026"

    private const val PREFS_NAME = "rogue_checkers_prefs"
    private const val KEY_ACCEPTED_VERSION = "eula_accepted_version"
    private const val KEY_ACCEPTED_AT = "eula_accepted_at"
    private const val KEY_AGE_GATE_VERSION = "age_gate_version"
    private const val KEY_AGE_VERIFIED_AT = "age_gate_verified_at"

    fun isAgeConfirmed(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_AGE_GATE_VERSION, 0) >= CURRENT_AGE_GATE_VERSION
    }

    fun confirmedAgeTimestampMillis(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_AGE_VERIFIED_AT, 0L)
    }

    fun confirmAge18Plus(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit(commit = true) {
            putInt(KEY_AGE_GATE_VERSION, CURRENT_AGE_GATE_VERSION)
            putLong(KEY_AGE_VERIFIED_AT, System.currentTimeMillis())
        }
    }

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
        prefs.edit(commit = true) {
            putInt(KEY_ACCEPTED_VERSION, CURRENT_EULA_VERSION)
            putLong(KEY_ACCEPTED_AT, System.currentTimeMillis())
        }
    }
}
