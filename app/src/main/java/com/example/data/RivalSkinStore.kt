package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.edit
import com.example.game.CutInDisplayMode
import com.example.game.RivalSkinCatalog
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

data class RivalSkinState(
    val equippedPlayerRivalId: String = RivalSkinCatalog.DEFAULT_PLAYER_RIVAL_ID,
    val equippedOpponentRivalId: String = RivalSkinCatalog.DEFAULT_OPPONENT_RIVAL_ID,
    val unlockedRivalIds: Set<String> = setOf(
        RivalSkinCatalog.DEFAULT_PLAYER_RIVAL_ID,
        RivalSkinCatalog.DEFAULT_OPPONENT_RIVAL_ID,
    ),
    val cutInDisplayMode: CutInDisplayMode = CutInDisplayMode.HIGHLIGHTS,
    val uiFlirtEnabled: Boolean = true,
    val yandereModeEnabled: Boolean = false,
    val battleTransitionsEnabled: Boolean = true,
    val customPortraitPaths: Map<String, String> = emptyMap(),
)

/**
 * Device-local + Auto-Backup-eligible preferences for rival skins, Yandere Mode state,
 * cut-in display preferences, and zero-permission Photo Picker custom portrait overrides.
 */
object RivalSkinStore {
    const val PREFS_NAME = "rogue_checkers_rival_skins_v1"
    const val PORTRAITS_DIR = "rival_portraits"

    private const val KEY_PLAYER_RIVAL = "equipped_player_rival"
    private const val KEY_OPPONENT_RIVAL = "equipped_opponent_rival"
    private const val KEY_UNLOCKED = "unlocked_rivals"
    private const val KEY_CUTIN_MODE = "cutin_display_mode"
    private const val KEY_UI_FLIRT = "ui_flirt_enabled"
    private const val KEY_YANDERE_MODE = "yandere_mode_enabled"
    private const val KEY_BATTLE_TRANSITIONS = "battle_transitions_enabled"

    private fun portraitsDir(context: Context): File {
        val dir = File(context.applicationContext.filesDir, PORTRAITS_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun portraitFile(context: Context, skinId: String): File {
        val safeId = skinId.replace(Regex("[^a-zA-Z0-9_]"), "_")
        return File(portraitsDir(context), "${safeId}.jpg")
    }

    fun load(context: Context): RivalSkinState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val defaultUnlocked = setOf(
            RivalSkinCatalog.DEFAULT_PLAYER_RIVAL_ID,
            RivalSkinCatalog.DEFAULT_OPPONENT_RIVAL_ID,
        )
        val unlocked = (prefs.getStringSet(KEY_UNLOCKED, defaultUnlocked) ?: defaultUnlocked) + defaultUnlocked
        val playerId = prefs.getString(KEY_PLAYER_RIVAL, RivalSkinCatalog.DEFAULT_PLAYER_RIVAL_ID)
            ?: RivalSkinCatalog.DEFAULT_PLAYER_RIVAL_ID
        val opponentId = prefs.getString(KEY_OPPONENT_RIVAL, RivalSkinCatalog.DEFAULT_OPPONENT_RIVAL_ID)
            ?: RivalSkinCatalog.DEFAULT_OPPONENT_RIVAL_ID
        val cutInRaw = prefs.getString(KEY_CUTIN_MODE, CutInDisplayMode.HIGHLIGHTS.name)
        val cutInMode = runCatching {
            CutInDisplayMode.valueOf(cutInRaw ?: CutInDisplayMode.HIGHLIGHTS.name)
        }.getOrDefault(CutInDisplayMode.HIGHLIGHTS)

        val customPaths = buildMap {
            for (skin in RivalSkinCatalog.rivalSkins) {
                val file = portraitFile(context, skin.id)
                if (file.exists() && file.length() > 0L) {
                    put(skin.id, file.absolutePath)
                }
            }
        }

        return RivalSkinState(
            equippedPlayerRivalId = playerId,
            equippedOpponentRivalId = opponentId,
            unlockedRivalIds = unlocked,
            cutInDisplayMode = cutInMode,
            uiFlirtEnabled = prefs.getBoolean(KEY_UI_FLIRT, true),
            yandereModeEnabled = prefs.getBoolean(KEY_YANDERE_MODE, false),
            battleTransitionsEnabled = prefs.getBoolean(KEY_BATTLE_TRANSITIONS, true),
            customPortraitPaths = customPaths,
        )
    }

    fun savePlayerRival(context: Context, skinId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit(commit = true) {
            putString(KEY_PLAYER_RIVAL, skinId)
        }
    }

    fun saveOpponentRival(context: Context, skinId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit(commit = true) {
            putString(KEY_OPPONENT_RIVAL, skinId)
        }
    }

    fun unlockRival(context: Context, skinId: String): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updated = (prefs.getStringSet(KEY_UNLOCKED, emptySet()) ?: emptySet()) +
            setOf(
                RivalSkinCatalog.DEFAULT_PLAYER_RIVAL_ID,
                RivalSkinCatalog.DEFAULT_OPPONENT_RIVAL_ID,
                skinId,
            )
        prefs.edit(commit = true) {
            putStringSet(KEY_UNLOCKED, updated)
        }
        return updated
    }

    fun saveCutInMode(context: Context, mode: CutInDisplayMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit(commit = true) {
            putString(KEY_CUTIN_MODE, mode.name)
        }
    }

    fun saveUiFlirtEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit(commit = true) {
            putBoolean(KEY_UI_FLIRT, enabled)
        }
    }

    fun saveYandereModeEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit(commit = true) {
            putBoolean(KEY_YANDERE_MODE, enabled)
        }
    }

    fun saveBattleTransitionsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit(commit = true) {
            putBoolean(KEY_BATTLE_TRANSITIONS, enabled)
        }
    }

    /**
     * Copies and safely downscales a user-picked image from Android's zero-permission
     * Photo Picker into app-private storage so no storage permissions are ever needed.
     */
    fun importCustomPortrait(context: Context, skinId: String, sourceUri: Uri): String? {
        return runCatching {
            val resolver = context.applicationContext.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(sourceUri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val maxDim = 960
            var sampleSize = 1
            while (max(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > maxDim) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(sourceUri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val outFile = portraitFile(context, skinId)
            FileOutputStream(outFile).use { fos ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            decoded.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    fun clearCustomPortrait(context: Context, skinId: String) {
        runCatching {
            val file = portraitFile(context, skinId)
            if (file.exists()) file.delete()
        }
    }

    fun clearAllCustomPortraits(context: Context) {
        runCatching {
            portraitsDir(context).listFiles()?.forEach { it.delete() }
        }
    }

    fun reset(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit(commit = true) {
            clear()
        }
        clearAllCustomPortraits(context)
    }
}
