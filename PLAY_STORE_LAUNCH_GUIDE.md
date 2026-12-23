# Rogue Checkers — Google Play & Play Games Launch Guide

Everything in the app codebase is wired and ready to link directly to **Google Play Console**, **Google Play Games Services v2**, and your **Firebase** backend. Complete the console steps below when you publish.

---

## 1. App & Backend Identifiers

| Item | Value |
| :--- | :--- |
| **Application ID / Package Name** | `com.aistudio.roguecheckers.kxrqvn` |
| **Version** | `8.0` (`versionCode = 8`) |
| **Firebase Project ID** | `gen-lang-client-0156301720` |
| **Firestore Database ID** | `ai-studio-android-rogueche-c7533c5f-956a-4392-b403-fcc37345fb9c` |
| **Minimum / Target SDK** | `minSdk 24` / `targetSdk 37` |
| **EULA Version** | `2` (Effective December 23, 2026) |

---

## 2. Google Play App Signing & SHA Fingerprints

1. Create the app in **Google Play Console** and upload your first signed `.aab` to an **Internal Testing** track.
2. Open **Release → Setup → App integrity → App signing** and copy the **App signing key** **SHA-1** and **SHA-256** fingerprints (and also your **Upload key** SHA-1 for local testing).
3. Add those SHA-1 and SHA-256 fingerprints in:
   - **Firebase Console → Project Settings → Your Android app (`com.aistudio.roguecheckers.kxrqvn`)** — then re-download `app/google-services.json` if needed so Google Sign-In works for Play-signed installs.
   - **Google Cloud Console → APIs & Services → Credentials** (used by Play Games Services OAuth client).

---

## 3. Google Play Games Services v2 Setup

1. In **Google Play Console → Grow → Play Games Services → Setup and management → Configuration**, create a new Play Games Services project (choose the Cloud project `gen-lang-client-0156301720` if linking Firebase, or create one linked to this app).
2. Add an **Android credential** for package `com.aistudio.roguecheckers.kxrqvn` with your **App signing SHA-1** fingerprint.
3. Copy the numeric **Project ID** (12+ digits) into:
   - `app/src/main/res/values/play_games_ids.xml` → `game_services_project_id`
4. Create the **15 Achievements** below in Play Console and copy each generated ID into `app/src/main/res/values/play_games_ids.xml`:

| Resource Name | Title | Description | Reward |
| :--- | :--- | :--- | :--- |
| `achievement_first_crypt_clear` | First Descent | Clear Floor 1 in Crypt Run. | — |
| `achievement_rogue_floor_3` | Relic Seeker | Reach Floor 3 in Crypt Run. | — |
| `achievement_rogue_floor_5` | Sylvan Survivor | Reach Floor 5 in Crypt Run. | Hidden animated board (`verdant_overgrowth`) |
| `achievement_rogue_floor_8` | Crypt Sovereign | Reach Floor 8 in Crypt Run. | — |
| `achievement_relic_hoarder` | Mythic Arbiter | Clear a Crypt Run floor with 5+ modifiers bound. | Hidden animated pieces (`phoenix_heart`) |
| `achievement_rogue_score_5000` | Ashborn Sovereign | Score 5,000+ points in a single Crypt Run. | Hidden animated board (`ember_sanctuary`) |
| `achievement_ai_easy_win` | First Blood | Defeat the Novice AI. | — |
| `achievement_ai_medium_win` | Knight's Bane | Defeat the Knight AI. | — |
| `achievement_ai_hard_win` | Stormbreaker | Defeat the Inquisitor AI. | Hidden animated board (`abyssal_tempest`) |
| `achievement_ai_trifecta` | Automaton Slayer | Defeat Novice, Knight, and Inquisitor AI. | Hidden animated pieces (`storm_leviathan`) |
| `achievement_capture_master` | Bramble Reaper | Capture 10+ enemy pieces in a single match. | Hidden animated pieces (`sylvan_amber`) |
| `achievement_veteran_10` | Seasoned Tactician | Win 10 ranked matches across Crypt Run or AI modes. | — |
| `achievement_combo_3_chain` | Storm Caller | Reach a 3× consecutive capture combo in Crypt Run or a match. | Hidden animated combo meter (`combo_abyssal_surge`) |
| `achievement_combo_5_chain` | Chain Reaper | Reach a 5× consecutive capture combo in Crypt Run or a match. | Hidden animated combo meter (`combo_verdant_bloom`) |
| `achievement_combo_8_chain` | Ashen Cataclysm | Reach an 8× consecutive capture combo in Crypt Run or a match. | Hidden animated combo meter (`combo_phoenix_inferno`) |

5. Create the **4 Leaderboards** below (Numeric score, **Larger is better**, no decimals) and copy each generated ID into `app/src/main/res/values/play_games_ids.xml`:

| Resource Name | Name | Game Mode |
| :--- | :--- | :--- |
| `leaderboard_roguelike` | Crypt Run High Score | `ROGUELIKE` |
| `leaderboard_ai_easy` | Novice AI High Score | `AI_EASY` |
| `leaderboard_ai_medium` | Knight AI High Score | `AI_MEDIUM` |
| `leaderboard_ai_hard` | Inquisitor AI High Score | `AI_HARD` |

6. **Enable automatic Play Games startup (optional after real Project ID is set)**:
   - Once `game_services_project_id` is replaced with your real numeric ID, `PlayGamesManager` automatically initializes `PlayGamesSdk`, checks sign-in, syncs achievements, submits ranked scores, and activates the native Play Games Trophy & Leaderboard overlays.
   - The `tools:node="remove"` override on `PlayGamesInitProvider` in `AndroidManifest.xml` stays safe because `PlayGamesManager` calls `PlayGamesSdk.initialize(appContext)` directly whenever `isConfigured == true`.
7. Add test Google accounts under **Play Games Services → Setup and management → Testers** before publishing the Play Games configuration.

---

## 4. Google Play Data Safety & Account Deletion Checklist

The app includes **both** an upfront **EULA & Data Policy v2** launch gate and an in-app **Sanctum → Delete Account** flow that permanently erases:
- `users/{uid}` profile
- `users/{uid}/matches/*` history
- `leaderboard/{uid}_{mode}` ranked entries
- Firebase Auth user link
- Local saved games, local achievement progress, and local combo meter skins

When filling out **App content → Data safety** in Play Console:
- **Does your app collect or share required user data?** Yes
- **Is all data encrypted in transit?** Yes (HTTPS/TLS for Firebase & Play Services)
- **Do you provide a way for users to request data deletion?** Yes (in-app **Sanctum → Delete Account** + your public deletion/support webpage URL)
- **Data types collected**:
  - *Personal info → User IDs* (Firebase Auth `uid`, optional Play Games ID when linked) — App functionality
  - *Personal info → Name* (Editable public gamer tag derived from Google display name) — App functionality
  - *App activity → Other actions* (Game scores, match history, achievements, unlocked cosmetic IDs) — App functionality
- **Data NOT collected**: Email stored in DB, location, contacts, camera, microphone, photos/media, SMS/call logs, financial info, health info, advertising ID.
- **Ads / Third-party tracking**: None.

> **Required web URL**: Google Play requires hosting a public Privacy Policy URL **and** an Account Deletion URL (can be the same support page noting players can delete via **Sanctum → Delete Account** inside the app or email your support address).

---

## 5. Release Build Hardening Notes

- **ProGuard / R8**: `app/proguard-rules.pro` already includes keep rules for Firestore models, Firebase, Play Games Services v2, Credential Manager, Google ID, and Crash line-number attributes. When ready to shrink your release AAB, flip `isMinifyEnabled = true` in your Play release build configuration and test an internal-track install end-to-end.
- **Auto Backup**: `backup_rules.xml` and `data_extraction_rules.xml` preserve `rogue_checkers_saves_v1`, `rogue_checkers_achievements_v1`, and `rogue_checkers_combo_skins_v1` while excluding `rogue_checkers_prefs` so fresh reinstalls re-confirm the current EULA.
- **Post-Launch Security (Recommended)**: After linking your Play App Signing key, enable **Firebase App Check with Play Integrity** in Firebase Console to protect Firestore against non-Play clients.
- **Firestore Security Rules**: Verified with `firestore.test.js` covering unauthenticated denial, owner isolation, monotonic leaderboard updates, display-name sync, and full account deletion.
