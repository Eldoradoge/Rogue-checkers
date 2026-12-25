package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Zero-permission local save backup & restore using Android's Storage Access Framework (SAF).
 * Allows players to preserve all progress, coins, skins, music discs, trophies, saved matches,
 * audio/voice preferences, and custom avatar even when reinstalling or switching devices.
 */
object ProgressBackupManager {

    private const val FORMAT_ID = "rogue_checkers_backup"
    private const val FORMAT_VERSION = 1
    private const val MAX_BACKUP_BYTES = 5 * 1024 * 1024

    private val BACKED_UP_PREFS = listOf(
        "rogue_checkers_offline_v1",
        "rogue_checkers_saves_v1",
        "rogue_checkers_achievements_v1",
        "rogue_checkers_combo_skins_v1",
        "rogue_checkers_music_tracks_v1",
        "rogue_checkers_audio_prefs",
        "rogue_checkers_rival_voices_v1",
    )

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        avatarStore: AccountAvatarStore,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val appContext = context.applicationContext
            val root = JSONObject().apply {
                put("format", FORMAT_ID)
                put("version", FORMAT_VERSION)
                put("exportedAtMillis", System.currentTimeMillis())

                val storesObj = JSONObject()
                for (prefName in BACKED_UP_PREFS) {
                    val prefs = appContext.getSharedPreferences(prefName, Context.MODE_PRIVATE)
                    val entriesObj = JSONObject()
                    for ((key, value) in prefs.all) {
                        if (value == null) continue
                        val typed = encodeTypedValue(value) ?: continue
                        entriesObj.put(key, typed)
                    }
                    storesObj.put(prefName, entriesObj)
                }
                put("stores", storesObj)

                avatarStore.exportBase64()?.let { put("avatarBase64", it) }
            }

            val bytes = root.toString(2).toByteArray(Charsets.UTF_8)
            appContext.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: error("Could not open destination file.")
        }
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        avatarStore: AccountAvatarStore,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val appContext = context.applicationContext
            val rawBytes = appContext.contentResolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(8192)
                val out = java.io.ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    require(total <= MAX_BACKUP_BYTES) { "Backup file is too large." }
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            } ?: error("Could not open backup file.")

            val root = JSONObject(String(rawBytes, Charsets.UTF_8))
            require(root.optString("format") == FORMAT_ID) {
                "This file is not a valid Rogue Checkers backup."
            }
            require(root.optInt("version", 0) >= 1) {
                "Unsupported backup version."
            }

            val storesObj = root.optJSONObject("stores")
                ?: error("Backup file is missing saved data.")

            var restoredStores = 0
            for (prefName in BACKED_UP_PREFS) {
                val entriesObj = storesObj.optJSONObject(prefName) ?: continue
                val prefs = appContext.getSharedPreferences(prefName, Context.MODE_PRIVATE)
                val editor = prefs.edit().clear()
                val keys = entriesObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val typed = entriesObj.optJSONObject(key) ?: continue
                    applyTypedValue(editor, key, typed)
                }
                check(editor.commit()) { "Failed writing restored progress." }
                restoredStores += 1
            }

            if (root.has("avatarBase64")) {
                avatarStore.importBase64(root.optString("avatarBase64"))
            }
            check(restoredStores > 0) { "Backup file did not contain any progress data." }
            restoredStores
        }
    }

    private fun encodeTypedValue(value: Any): JSONObject? = when (value) {
        is String -> JSONObject().put("t", "s").put("v", value)
        is Boolean -> JSONObject().put("t", "b").put("v", value)
        is Int -> JSONObject().put("t", "i").put("v", value)
        is Long -> JSONObject().put("t", "l").put("v", value)
        is Float -> JSONObject().put("t", "f").put("v", value.toDouble())
        is Set<*> -> {
            val arr = JSONArray()
            value.filterIsInstance<String>().forEach { arr.put(it) }
            JSONObject().put("t", "ss").put("v", arr)
        }
        else -> null
    }

    private fun applyTypedValue(
        editor: android.content.SharedPreferences.Editor,
        key: String,
        typed: JSONObject,
    ) {
        when (typed.optString("t")) {
            "s" -> if (typed.has("v")) editor.putString(key, typed.getString("v"))
            "b" -> if (typed.has("v")) editor.putBoolean(key, typed.getBoolean("v"))
            "i" -> if (typed.has("v")) editor.putInt(key, typed.getInt("v"))
            "l" -> if (typed.has("v")) editor.putLong(key, typed.getLong("v"))
            "f" -> if (typed.has("v")) editor.putFloat(key, typed.getDouble("v").toFloat())
            "ss" -> {
                val arr = typed.optJSONArray("v") ?: return
                val set = mutableSetOf<String>()
                for (i in 0 until arr.length()) {
                    set += arr.optString(i)
                }
                editor.putStringSet(key, set)
            }
        }
    }
}
