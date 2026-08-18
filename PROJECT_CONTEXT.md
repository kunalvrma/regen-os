# PROJECT_CONTEXT.md — regenOS + Lifelog Unified System

## 1. Overview & Vision
**regenOS** is a personal native Android operating system built with Kotlin and Jetpack Compose. It serves as a unified life-tracking HUD, combining:
1. **Live Checkpoint Tracker:** Periodic habit and workday tracking HUD.
2. **30-Minute Prompt Lifelogger:** Proactive activity logging system that prompts the user every 30 minutes to capture free-text logs without rigid taxonomy requirements.
3. **AI Intelligence Layer:** Powered by Gemini 2.0 Flash (`gemini-2.0-flash`) via REST API with a local keyword-parser fallback to automatically extract activity descriptions, categories (`work`, `movement`, `social`, `nourish`, `drift`, `rest`, `general`), mood (`GOOD`, `NEUTRAL`, `BAD`), and energy levels (`HIGH`, `MEDIUM`, `LOW`).
4. **Google Apps Script & Sheets Sync:** Asynchronous background synchronization to Google Sheets with UUID deduplication and offline queuing.
5. **Missed Ping & Sleep Inference:** Automated tracking of missed pings (storing missed timestamps instead of treating them as failures) and sleep period inference after 4+ consecutive missed pings followed by a morning check-in.

---

## 2. Repository Architecture & Directory Structure
Canonical Repository: `https://github.com/kunalvrma/regen-os`
Local Root: `C:\Users\NITRO\KunalV\regen-os`

```text
regen-os/
├── app/
│   ├── build.gradle.kts                     # Android dependencies (Compose, Serialization, Lifecycle)
│   └── src/main/
│       ├── AndroidManifest.xml              # Receivers, permissions (POST_NOTIFICATIONS, SCHEDULE_EXACT_ALARM)
│       ├── java/com/kunalv/regenos/
│       │   ├── MainActivity.kt              # Main entry point, Intent handling (open_lifelog extra), 4-tab bar
│       │   ├── ai/
│       │   │   └── GeminiParser.kt          # Gemini 2.0 Flash REST caller & keyword-parser fallback
│       │   ├── lifelog/
│       │   │   ├── LifelogEntry.kt          # Data models (LifelogEntry, Mood, Energy, MissedPing, SleepPeriod)
│       │   │   ├── LifelogReceiver.kt       # 30-min Alarm BroadcastReceiver & NotificationChannel sound logic
│       │   │   ├── LifelogRepository.kt     # SharedPreferences offline queue, entry history, Apps Script sync
│       │   │   ├── LifelogScheduler.kt      # AlarmManager wall-clock 30-min interval scheduling
│       │   │   ├── LifelogScreen.kt         # LIFELOG Tab UI (Tab index 2) with entry list & sync status
│       │   │   ├── LifelogViewModel.kt      # State management & async entry submission
│       │   │   └── QuickLogModal.kt         # Overlay Compose Dialog for quick logging & mood/energy chips
│       │   ├── notifications/
│       │   │   ├── BootReceiver.kt          # Alarm rescheduling on device boot
│       │   │   └── NotificationReceiver.kt  # Checkpoint reminder alarm receiver
│       │   ├── settings/
│       │   │   └── SettingsScreen.kt        # Dual tone selectors (Checkpoint & Lifelog) + API key configuration
│       │   └── ui/
│       │       └── theme/Type.kt            # Typography definitions (titleLarge, etc.)
│       └── res/                             # Launcher icons, layouts, drawables
├── AppsScript/
│   └── Lifelog.gs                           # Google Apps Script Web App (Sheet tab 'Lifelog', LockService, GET/POST)
├── CHANGELOG.md                             # Version release notes
└── PROJECT_CONTEXT.md                       # Comprehensive project documentation (this file)
```

---

## 3. UI Architecture (4-Tab Layout)
The main navigation uses Jetpack Compose with a persistent `RegenBottomBar`:
- **Tab 0: LIVE** (`LiveScreen`) — Checkpoint HUD and workday toggle.
- **Tab 1: MAP** (`BirdsEyeScreen`) — High-level map / bird’s eye visualization.
- **Tab 2: LIFELOG** (`LifelogScreen`) — Lifelog entries list, sync status indicator, "+ Log what you just did" button, and `QuickLogModal` dialog overlay.
- **Tab 3: SETTINGS** (`SettingsScreen`) — Apps Script Web App URL input, Gemini API Key input, and dual Ringtone Pickers for Checkpoints and Lifelog Prompts.

### Deep Linking / Notification Launcher
When a 30-minute Lifelog notification is tapped:
1. `LifelogReceiver` fires a pending intent targeting `MainActivity` with `putExtra("open_lifelog", true)`.
2. `MainActivity` reads `open_lifelog`, forces `currentTab` to index 2 (LIFELOG), and opens `QuickLogModal` automatically.

---

## 4. Lifelog Core Engine & Scheduling

### Alarm Scheduler (`LifelogScheduler.kt`)
- Calculates exact 30-minute wall-clock boundaries using `System.currentTimeMillis()` rounding:
  `val nextPingMs = ((System.currentTimeMillis() / intervalMs) + 1) * intervalMs`
- Registers alarms with `AlarmManager.setExactAndAllowWhileIdle` (falling back to `setAndAllowWhileIdle` if exact alarm permissions are restricted on Android 12+).

### Notification & Channel Sound Management (`LifelogReceiver.kt`)
- On notification broadcast trigger:
  1. Records missed ping timestamp to `LifelogRepository`.
  2. Inspects `SharedPreferences` (`lifelog_tone`).
  3. **Android 8+ Dynamic Channel Fix:** Checks if `NotificationChannel("lifelog_channel")` sound matches selected tone URI. If changed, deletes old channel and re-creates channel with `AudioAttributes` and the updated sound.
  4. Triggers prompt notification: *"What did you just do? Tap to log your activity"*.
  5. Automatically schedules next 30-minute ping via `LifelogScheduler.scheduleNextPing(context)`.

---

## 5. Intelligence Layer (Gemini REST + Keyword Fallback)

### Dual Parsing Pipeline (`GeminiParser.kt`)
1. **Gemini REST Mode:** Sends free-text log to `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=YOUR_API_KEY` using direct `HttpsURLConnection`.
   - Formatted system prompt instructs Gemini to output structured JSON array containing `activity`, `category`, `mood`, `energy`, and `context`.
2. **Keyword Fallback Mode:** If Gemini API key is missing, network request fails, or payload is malformed:
   - Scans text using keyword patterns (e.g., `code`/`work`/`study` → `work`; `walk`/`run`/`gym` → `movement`; `eat`/`coffee` → `nourish`).
   - Assigns default mood (`NEUTRAL`) and energy (`MEDIUM`).

---

## 6. Google Apps Script Backend (`AppsScript/Lifelog.gs`)
- **Deployment:** Google Apps Script Web App deployed with access set to *"Anyone"*.
- **Database:** Appends rows to tab `Lifelog` in Google Sheets.
- **Columns:** `ID`, `Timestamp`, `Date`, `Time`, `Hour`, `Activity`, `Mood`, `Energy`, `Category`, `Context`, `Weekday`, `Week`, `Month`.
- **Concurrency & Deduplication:** Uses `LockService.getScriptLock()` and checks existing `ID` column to prevent duplicate syncs from offline retries.

---

## 7. Build & Verification Status
- **Build Status:** Verified green with `.\gradlew.bat assembleDebug`.
- **APK Location:** `regen-os/app/build/outputs/apk/debug/app-debug.apk`.
- **Git Commit:** `0a692c3` pushed to `https://github.com/kunalvrma/regen-os.git` on `main`.
