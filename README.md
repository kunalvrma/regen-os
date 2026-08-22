# regen/os — android

*the same operating system. now it actually wakes me up.*

this is the native android app for regen/os, now expanded with **Lifelog** — a robust, anchor-based daily tracking module synced directly to Google Sheets via Apps Script, enriched by Gemini AI.

---

## architecture & lifelog rebuild

The original iteration of this app was a stateless computation engine. It has been entirely rebuilt to support continuous, Doze-surviving data collection while keeping the "no-bloat" ethos intact. 

### The Lifelog Module
- **Anchor-Based Days:** Days are no longer defined by arbitrary midnight bounds. A day begins strictly when you hit "Start Day" and ends when you conclude it. All entries belong to these explicit `LifelogDay` anchors.
- **Exact Alarms & Doze Survival:** We rely on `AlarmManager.setExactAndAllowWhileIdle()` coupled with an immediate self-rescheduling receiver (`LifelogAlarmReceiver`) to guarantee hourly pings even in deep Doze mode.
- **Inline Replies:** When pinged, you can reply directly from the notification tray. The entry is securely routed through `LifelogRepository` to ensure zero data drops.

### Sync & Storage
- **Room Local Cache:** Device-first storage using Room DB. All reads and writes are heavily protected off the main thread using Dispatchers.IO. 
- **Last-Write-Wins (LWW):** Two-way sync to Google Sheets via WorkManager and an Apps Script deployment. In the event of a conflict, the client performs standard Last-Write-Wins logic based on `lastModifiedAt` timestamps.
- **Clean Slate:** There is *no* historical migration path from old un-anchored SharedPreferences data. Start with a fresh Google Sheet. 

### Security & Setup
No plaintext credentials. Setup requires defining two secure tokens:
1. **Gemini API Key:** Stored via Google Tink AES256-GCM encrypted DataStore.
2. **Apps Script URL:** Stored alongside the API key.

*You can configure both by launching the app and navigating to the Settings screen.*

## building it

```bash
# requires JDK 17 and Android SDK
./gradlew assembleDebug

# install on a connected device
adb install app/build/outputs/apk/debug/app-debug.apk
```

## permissions

- `SCHEDULE_EXACT_ALARM` — guarantee hourly pings
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` — survive deep Doze cycles
- `POST_NOTIFICATIONS` — Android 13+ requirement
- `RECEIVE_BOOT_COMPLETED` — reschedule alarms after phone restart

## license

MIT.
