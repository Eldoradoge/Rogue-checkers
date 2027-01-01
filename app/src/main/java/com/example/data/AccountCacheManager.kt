package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class CachedAccountSave(
    val accountKey: String,
    val savedAtMillis: Long,
    val payloadJson: String,
    val avatarBase64: String? = null,
    val iconType: String = AccountCacheManager.SAVE_ICON_TYPE,
)

data class AccountMetaSummary(
    val displayName: String,
    val coins: Int,
    val bestRogueFloor: Int,
    val totalWins: Int,
)

/**
 * Automatically persists per-account progress files in the game's cache directory
 * (`cacheDir/rogue_checkers_accounts/account_<key>.json`) with a durable mirror in `filesDir`
 * so closing the app always writes the latest snapshot and relaunching restores it reliably.
 *
 * Also supports lossless switching between multiple local/Google accounts and newest-save-wins
 * reconciliation against Firestore cloud saves.
 */
object AccountCacheManager {

    private const val TAG = "AccountCacheManager"
    private const val DIR_NAME = "rogue_checkers_accounts"
    private const val FORMAT_ID = "rogue_checkers_account_cache"
    private const val FORMAT_VERSION = 1

    const val LOCAL_ACCOUNT_KEY = "local"
    const val AUDIO_PREFS_NAME = "rogue_checkers_audio_prefs"
    const val SAVE_ICON_TYPE = "game_cartridge"

    const val PREF_ACTIVE_ACCOUNT_KEY = "active_account_key"
    const val PREF_LAST_LOCAL_SAVE_MILLIS = "last_local_save_millis"
    const val PREF_LAST_CLOUD_SAVE_MILLIS = "last_cloud_save_millis"
    const val PREF_CLOUD_LINKED_UID = "cloud_linked_uid"
    const val PREF_CLOUD_LINKED_EMAIL = "cloud_linked_email"

    /**
     * Progress & preference stores included in every account save file.
     * Note: per-account switching keys inside AUDIO_PREFS_NAME are excluded during restore
     * so switching accounts never clobbers the active account pointer.
     */
    private val SYNCED_PREFS = listOf(
        "rogue_checkers_offline_v1",
        "rogue_checkers_saves_v1",
        "rogue_checkers_achievements_v1",
        "rogue_checkers_combo_skins_v1",
        "rogue_checkers_music_tracks_v1",
        "rogue_checkers_audio_prefs",
        "rogue_checkers_rival_voices_v1",
        "rogue_checkers_rival_skins_v1",
        "rogue_checkers_account_frames_v1",
        "rogue_checkers_waifu_gacha_v1",
    )

    private val PRESERVED_META_KEYS = setOf(
        PREF_ACTIVE_ACCOUNT_KEY,
        PREF_LAST_LOCAL_SAVE_MILLIS,
        PREF_LAST_CLOUD_SAVE_MILLIS,
        PREF_CLOUD_LINKED_UID,
        PREF_CLOUD_LINKED_EMAIL,
        CloudSaveManager.PREF_LINKED_URI,
        CloudSaveManager.PREF_LINKED_NAME,
        CloudSaveManager.PREF_LINKED_PROVIDER,
    )

    private fun sanitizeKey(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.ifBlank { LOCAL_ACCOUNT_KEY }.take(96)
    }

    private fun cacheFile(context: Context, accountKey: String): File {
        val dir = File(context.applicationContext.cacheDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "account_${sanitizeKey(accountKey)}.json")
    }

    private fun mirrorFile(context: Context, accountKey: String): File {
        val dir = File(context.applicationContext.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "account_${sanitizeKey(accountKey)}.json")
    }

    fun getActiveAccountKey(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(AUDIO_PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(PREF_ACTIVE_ACCOUNT_KEY, LOCAL_ACCOUNT_KEY)
            ?.takeIf { it.isNotBlank() } ?: LOCAL_ACCOUNT_KEY
    }

    fun setActiveAccountMeta(
        context: Context,
        accountKey: String,
        cloudLinkedUid: String?,
        cloudLinkedEmail: String?,
    ) {
        val prefs = context.applicationContext.getSharedPreferences(AUDIO_PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putString(PREF_ACTIVE_ACCOUNT_KEY, sanitizeKey(accountKey))
            if (cloudLinkedUid.isNullOrBlank()) remove(PREF_CLOUD_LINKED_UID)
            else putString(PREF_CLOUD_LINKED_UID, cloudLinkedUid)
            if (cloudLinkedEmail.isNullOrBlank()) remove(PREF_CLOUD_LINKED_EMAIL)
            else putString(PREF_CLOUD_LINKED_EMAIL, cloudLinkedEmail)
        }.commit()
    }

    fun getLinkedCloudUid(context: Context): String? {
        val prefs = context.applicationContext.getSharedPreferences(AUDIO_PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(PREF_CLOUD_LINKED_UID, null)?.takeIf { it.isNotBlank() }
    }

    fun getLinkedCloudEmail(context: Context): String? {
        val prefs = context.applicationContext.getSharedPreferences(AUDIO_PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(PREF_CLOUD_LINKED_EMAIL, null)?.takeIf { it.isNotBlank() }
    }

    fun getLastLocalSaveMillis(context: Context): Long {
        val prefs = context.applicationContext.getSharedPreferences(AUDIO_PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(PREF_LAST_LOCAL_SAVE_MILLIS, 0L)
    }

    fun getLastCloudSaveMillis(context: Context): Long {
        val prefs = context.applicationContext.getSharedPreferences(AUDIO_PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(PREF_LAST_CLOUD_SAVE_MILLIS, 0L)
    }

    fun setLastCloudSaveMillis(context: Context, millis: Long) {
        val prefs = context.applicationContext.getSharedPreferences(AUDIO_PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(PREF_LAST_CLOUD_SAVE_MILLIS, millis).commit()
    }

    /**
     * Builds the portable JSON payload representing all game stores and settings.
     * Excludes avatar base64 so the payload stays compact for Firestore cloud sync.
     */
    fun buildStoresPayloadJson(context: Context): String {
        val appContext = context.applicationContext
        val storesObj = JSONObject()
        for (prefName in SYNCED_PREFS) {
            val prefs = appContext.getSharedPreferences(prefName, Context.MODE_PRIVATE)
            val entriesObj = JSONObject()
            for ((key, value) in prefs.all) {
                if (value == null) continue
                if (prefName == AUDIO_PREFS_NAME && key in PRESERVED_META_KEYS) continue
                val typed = encodeTypedValue(value) ?: continue
                entriesObj.put(key, typed)
            }
            storesObj.put(prefName, entriesObj)
        }
        return JSONObject().apply {
            put("format", FORMAT_ID)
            put("version", FORMAT_VERSION)
            put("stores", storesObj)
        }.toString()
    }

    fun extractSummary(context: Context, fallbackName: String = "Tactician"): AccountMetaSummary {
        val appContext = context.applicationContext
        val offlinePrefs = appContext.getSharedPreferences("rogue_checkers_offline_v1", Context.MODE_PRIVATE)
        val rawProfile = offlinePrefs.getString("profile_json", null)
        if (rawProfile != null) {
            runCatching {
                val obj = JSONObject(rawProfile)
                val name = obj.optString("displayName").ifBlank { fallbackName }.take(40)
                return AccountMetaSummary(
                    displayName = name,
                    coins = obj.optLong("coins", 0L).coerceIn(0L, 10_000_000L).toInt(),
                    bestRogueFloor = obj.optInt("bestRogueFloor", 0).coerceIn(0, 1000),
                    totalWins = obj.optInt("totalWins", 0).coerceIn(0, 1_000_000),
                )
            }
        }
        return AccountMetaSummary(
            displayName = fallbackName.ifBlank { "Tactician" }.take(40),
            coins = 0,
            bestRogueFloor = 0,
            totalWins = 0,
        )
    }

    /**
     * Synchronously writes the current account snapshot to BOTH the app cache directory
     * (`cacheDir/rogue_checkers_accounts/`) and the durable mirror (`filesDir/rogue_checkers_accounts/`).
     * Safe to invoke during `ON_PAUSE` / `ON_STOP` / `onDestroy` to prevent data loss.
     */
    fun saveAccountCacheSync(
        context: Context,
        accountKey: String = getActiveAccountKey(context),
        avatarStore: AccountAvatarStore? = null,
        savedAtMillis: Long = System.currentTimeMillis(),
        payloadJsonOverride: String? = null,
    ): Result<CachedAccountSave> = runCatching {
        val appContext = context.applicationContext
        val safeKey = sanitizeKey(accountKey)
        val payloadJson = payloadJsonOverride ?: buildStoresPayloadJson(appContext)
        val avatarB64 = avatarStore?.exportBase64()
            ?: loadAccountCacheSync(appContext, safeKey)?.avatarBase64

        val envelope = JSONObject().apply {
            put("format", FORMAT_ID)
            put("version", FORMAT_VERSION)
            put("iconType", SAVE_ICON_TYPE)
            put("accountKey", safeKey)
            put("savedAtMillis", savedAtMillis)
            put("payloadJson", payloadJson)
            if (!avatarB64.isNullOrBlank()) {
                put("avatarBase64", avatarB64)
            }
        }
        val bytes = envelope.toString().toByteArray(Charsets.UTF_8)

        // Write atomically via temp file + rename to both cacheDir and filesDir mirror
        writeAtomically(cacheFile(appContext, safeKey), bytes)
        writeAtomically(mirrorFile(appContext, safeKey), bytes)

        appContext.getSharedPreferences(AUDIO_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(PREF_LAST_LOCAL_SAVE_MILLIS, savedAtMillis)
            .commit()

        CachedAccountSave(
            accountKey = safeKey,
            savedAtMillis = savedAtMillis,
            payloadJson = payloadJson,
            avatarBase64 = avatarB64,
            iconType = SAVE_ICON_TYPE,
        )
    }.onFailure { err ->
        Log.w(TAG, "Failed writing account cache for $accountKey: ${err.message}")
    }

    suspend fun saveAccountCache(
        context: Context,
        accountKey: String = getActiveAccountKey(context),
        avatarStore: AccountAvatarStore? = null,
        savedAtMillis: Long = System.currentTimeMillis(),
        payloadJsonOverride: String? = null,
    ): Result<CachedAccountSave> = withContext(Dispatchers.IO) {
        saveAccountCacheSync(context, accountKey, avatarStore, savedAtMillis, payloadJsonOverride)
    }

    /**
     * Loads the newest valid cache file for [accountKey] (checking both `cacheDir` and `filesDir` mirror).
     */
    fun loadAccountCacheSync(
        context: Context,
        accountKey: String = getActiveAccountKey(context),
    ): CachedAccountSave? {
        val appContext = context.applicationContext
        val safeKey = sanitizeKey(accountKey)
        val candidates = listOf(cacheFile(appContext, safeKey), mirrorFile(appContext, safeKey))
            .filter { it.exists() && it.length() > 0L }

        var newest: CachedAccountSave? = null
        for (file in candidates) {
            val parsed = parseCachedSaveFile(file, safeKey) ?: continue
            if (newest == null || parsed.savedAtMillis > newest.savedAtMillis) {
                newest = parsed
            }
        }
        return newest
    }

    /**
     * Scans every cached save file across both `cacheDir/rogue_checkers_accounts` and
     * `filesDir/rogue_checkers_accounts` and returns the most recent valid save overall.
     */
    fun loadMostRecentAccountCacheSync(context: Context): CachedAccountSave? {
        val appContext = context.applicationContext
        val dirs = listOf(
            File(appContext.filesDir, DIR_NAME),
            File(appContext.cacheDir, DIR_NAME),
        )
        var newest: CachedAccountSave? = null
        for (dir in dirs) {
            val files = dir.listFiles { file ->
                file.isFile &&
                    file.name.startsWith("account_") &&
                    file.name.endsWith(".json") &&
                    file.length() > 0L
            } ?: continue
            for (file in files) {
                val fallbackKey = file.name.removePrefix("account_").removeSuffix(".json")
                val parsed = parseCachedSaveFile(file, fallbackKey) ?: continue
                if (newest == null || parsed.savedAtMillis > newest.savedAtMillis) {
                    newest = parsed
                }
            }
        }
        return newest
    }

    /**
     * Automatically restores the newest valid save file found across all local cache stores
     * if local preferences are empty or older than that save file. Returns the restored save
     * when a restore occurred, or `null` when current local state is already up to date.
     */
    fun restoreAccountCacheIfNewerSync(
        context: Context,
        avatarStore: AccountAvatarStore? = null,
    ): CachedAccountSave? {
        val newest = loadMostRecentAccountCacheSync(context)
            ?: loadAccountCacheSync(context, getActiveAccountKey(context))
            ?: return null
        val currentLocalTs = getLastLocalSaveMillis(context)
        val hasProgress = hasMeaningfulLocalProgress(context)
        val localHasSaves = localHasSavedGames(context)
        val cachedHasProgress = payloadHasProgress(newest.payloadJson)
        val cachedHasSaves = payloadHasSavedGames(newest.payloadJson)
        val shouldRestore = when {
            !hasProgress && (cachedHasProgress || cachedHasSaves) -> true
            !localHasSaves && cachedHasSaves && newest.savedAtMillis >= currentLocalTs -> true
            !hasProgress && !cachedHasProgress && newest.savedAtMillis > currentLocalTs -> true
            newest.savedAtMillis > currentLocalTs -> true
            else -> false
        }
        if (!shouldRestore) {
            return null
        }
        val restored = restoreFromPayloadJsonSync(
            context = context,
            payloadJson = newest.payloadJson,
            avatarStore = avatarStore,
            avatarBase64 = newest.avatarBase64,
            savedAtMillis = newest.savedAtMillis,
        )
        if (restored.isFailure) {
            return null
        }
        val safeKey = sanitizeKey(newest.accountKey)
        context.applicationContext
            .getSharedPreferences(AUDIO_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_ACTIVE_ACCOUNT_KEY, safeKey)
            .commit()
        return newest
    }

    private fun parseCachedSaveFile(file: File, fallbackKey: String): CachedAccountSave? = runCatching {
        val obj = JSONObject(file.readText(Charsets.UTF_8))
        val format = obj.optString("format")
        if (format != FORMAT_ID) return@runCatching null
        val payload = obj.optString("payloadJson")
        if (payload.isBlank()) return@runCatching null
        if (JSONObject(payload).optJSONObject("stores") == null) return@runCatching null
        CachedAccountSave(
            accountKey = obj.optString("accountKey", fallbackKey).ifBlank { fallbackKey },
            savedAtMillis = obj.optLong("savedAtMillis", 0L),
            payloadJson = payload,
            avatarBase64 = obj.optString("avatarBase64").takeIf { it.isNotBlank() },
            iconType = obj.optString("iconType", SAVE_ICON_TYPE).ifBlank { SAVE_ICON_TYPE },
        )
    }.getOrNull()

    /**
     * Restores all game stores & preferences from [payloadJson] synchronously via `.commit()`.
     * Preserves the account linkage pointer keys in `AUDIO_PREFS_NAME`.
     */
    fun restoreFromPayloadJsonSync(
        context: Context,
        payloadJson: String,
        avatarStore: AccountAvatarStore? = null,
        avatarBase64: String? = null,
        savedAtMillis: Long = System.currentTimeMillis(),
    ): Result<Unit> = runCatching {
        val appContext = context.applicationContext
        val root = JSONObject(payloadJson)
        val storesObj = root.optJSONObject("stores")
            ?: error("Save snapshot is missing store entries.")

        // Snapshot current account linkage keys before replacing prefs
        val audioPrefs = appContext.getSharedPreferences(AUDIO_PREFS_NAME, Context.MODE_PRIVATE)
        val preservedMeta = PRESERVED_META_KEYS.mapNotNull { key ->
            audioPrefs.all[key]?.let { key to it }
        }.toMap()

        for (prefName in SYNCED_PREFS) {
            val entriesObj = storesObj.optJSONObject(prefName) ?: continue
            val prefs = appContext.getSharedPreferences(prefName, Context.MODE_PRIVATE)
            val editor = prefs.edit().clear()
            val keys = entriesObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val typed = entriesObj.optJSONObject(key) ?: continue
                applyTypedValue(editor, key, typed)
            }
            if (prefName == AUDIO_PREFS_NAME) {
                for ((k, v) in preservedMeta) {
                    when (v) {
                        is String -> editor.putString(k, v)
                        is Long -> editor.putLong(k, v)
                        is Boolean -> editor.putBoolean(k, v)
                        is Int -> editor.putInt(k, v)
                    }
                }
                editor.putLong(PREF_LAST_LOCAL_SAVE_MILLIS, savedAtMillis)
            }
            check(editor.commit()) { "Failed committing restored store: $prefName" }
        }

        if (avatarStore != null && !avatarBase64.isNullOrBlank()) {
            avatarStore.importBase64(avatarBase64)
        }
    }

    fun hasMeaningfulLocalProgress(context: Context): Boolean {
        val appContext = context.applicationContext
        if (localHasSavedGames(appContext)) return true

        val offlinePrefs = appContext.getSharedPreferences("rogue_checkers_offline_v1", Context.MODE_PRIVATE)
        val rawProfile = offlinePrefs.getString("profile_json", null)
        if (rawProfile != null && isProfileJsonMeaningful(rawProfile)) return true
        val rawMatches = offlinePrefs.getString("matches_json", null)
        if (!rawMatches.isNullOrBlank() && rawMatches != "[]") return true

        val achPrefs = appContext.getSharedPreferences("rogue_checkers_achievements_v1", Context.MODE_PRIVATE)
        if (achPrefs.all.values.any { (it as? Set<*>)?.isNotEmpty() == true || (it is String && it.length > 2) }) return true

        val gachaPrefs = appContext.getSharedPreferences("rogue_checkers_waifu_gacha_v1", Context.MODE_PRIVATE)
        if (gachaPrefs.all.values.any {
                when (it) {
                    is Int -> it > 0
                    is Long -> it > 0L
                    is Set<*> -> it.isNotEmpty()
                    is String -> it.length > 2 && it != "{}" && it != "[]"
                    else -> false
                }
            }
        ) return true

        return false
    }

    fun localHasSavedGames(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences("rogue_checkers_saves_v1", Context.MODE_PRIVATE)
        return prefs.all.any { (key, value) -> key.startsWith("save_") && value is String && value.length > 2 }
    }

    internal fun payloadHasSavedGames(payloadJson: String): Boolean = runCatching {
        val stores = JSONObject(payloadJson).optJSONObject("stores") ?: return@runCatching false
        val saves = stores.optJSONObject("rogue_checkers_saves_v1") ?: return@runCatching false
        val keys = saves.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            if (!k.startsWith("save_")) continue
            val v = saves.optJSONObject(k)?.optString("v").orEmpty()
            if (v.length > 2) return@runCatching true
        }
        false
    }.getOrDefault(false)

    internal fun payloadHasProgress(payloadJson: String): Boolean = runCatching {
        if (payloadHasSavedGames(payloadJson)) return@runCatching true
        val stores = JSONObject(payloadJson).optJSONObject("stores") ?: return@runCatching false
        val offline = stores.optJSONObject("rogue_checkers_offline_v1")
        if (offline != null) {
            val rawProfile = offline.optJSONObject("profile_json")?.optString("v").orEmpty()
            if (rawProfile.isNotBlank() && isProfileJsonMeaningful(rawProfile)) return@runCatching true
            val rawMatches = offline.optJSONObject("matches_json")?.optString("v").orEmpty()
            if (rawMatches.isNotBlank() && rawMatches != "[]") return@runCatching true
        }
        val ach = stores.optJSONObject("rogue_checkers_achievements_v1")
        if (ach != null && ach.length() > 0) {
            val keys = ach.keys()
            while (keys.hasNext()) {
                val entry = ach.optJSONObject(keys.next()) ?: continue
                if (entry.optString("t") == "ss" && (entry.optJSONArray("v")?.length() ?: 0) > 0) return@runCatching true
                if (entry.optString("t") == "s" && entry.optString("v").length > 2) return@runCatching true
            }
        }
        val gacha = stores.optJSONObject("rogue_checkers_waifu_gacha_v1")
        if (gacha != null && gacha.length() > 0) {
            val keys = gacha.keys()
            while (keys.hasNext()) {
                val entry = gacha.optJSONObject(keys.next()) ?: continue
                val t = entry.optString("t")
                if ((t == "i" || t == "l") && entry.optLong("v", 0L) > 0L) return@runCatching true
                if (t == "ss" && (entry.optJSONArray("v")?.length() ?: 0) > 0) return@runCatching true
                if (t == "s") {
                    val v = entry.optString("v")
                    if (v.length > 2 && v != "{}" && v != "[]") return@runCatching true
                }
            }
        }
        false
    }.getOrDefault(false)

    private fun isProfileJsonMeaningful(rawProfile: String): Boolean = runCatching {
        val obj = JSONObject(rawProfile)
        val totalGames = obj.optLong("totalGames", 0L)
        val totalWins = obj.optLong("totalWins", 0L)
        val bestFloor = obj.optLong("bestRogueFloor", 0L)
        val bestScore = obj.optLong("bestRogueScore", 0L)
        val coins = obj.optLong("coins", 150L)
        val boards = obj.optJSONArray("unlockedBoardSkins")?.length() ?: 1
        val pieces = obj.optJSONArray("unlockedPieceSkins")?.length() ?: 1
        val displayName = obj.optString("displayName", "Tactician")
        totalGames > 0L ||
            totalWins > 0L ||
            bestFloor > 0L ||
            bestScore > 0L ||
            coins != 150L ||
            boards > 1 ||
            pieces > 1 ||
            (displayName.isNotBlank() && displayName != "Tactician")
    }.getOrDefault(false)

    private fun writeAtomically(target: File, bytes: ByteArray) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.outputStream().use { out ->
            out.write(bytes)
            out.fd.sync()
        }
        if (!tmp.renameTo(target)) {
            target.writeBytes(bytes)
            tmp.delete()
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
        editor: SharedPreferences.Editor,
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
