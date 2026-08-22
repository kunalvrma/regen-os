# RegenOS — Lifelog Feature: Architecture Design Document

**Scope:** Data models, sync strategy, anchor-day logic, alarm scheduling, component architecture.
**Explicitly out of scope:** implementation code. This is the spec your agent builds against.

---

## 0. Key Architectural Decisions (deviations from literal spec, with reasoning)

These are calls I made that go beyond what you asked for verbatim. Flagging them up front so you can veto before your agent builds on top of them.

| # | Decision | Why |
|---|---|---|
| 1 | **Materialize `dayId` at write time**, not derived at query time from anchor scanning | Query-time windowing (`WHERE timestamp BETWEEN last_start AND last_end`) breaks the moment a `DAY_ENDED` is missing (app killed mid-day, crash) — there's no clean window to compute. Writing `dayId` onto every entry the instant it's created makes grouping an indexed `WHERE dayId = X` lookup, with zero ambiguity, forever. |
| 2 | **Client-generated UUID (String) primary keys**, not Room `autoGenerate` Long | Autoincrement IDs are local-sequence-only — they collide across devices/reinstalls and are useless as a sync join key. Sheets and Room must agree on identity from the moment a row is created, offline, before any sync round-trip happens. |
| 3 | **Apps Script Web App as sync middleman**, not raw Sheets REST API from the client | See §2.1 for full reasoning — avoids OAuth2 scope/token-refresh burden on a single-user personal app, moves conflict-resolution logic to where the source of truth lives, and it's free. |
| 4 | **Do not cache remote row numbers on the client** | You'll be editing the sheet directly (it's your source of truth). If the client caches "entry X = row 47" and you sort, filter, or delete a row manually, that mapping silently corrupts. Apps Script resolves rows by `entry_id` lookup on every sync call instead — the client stays fully decoupled from sheet row order. |
| 5 | **Alarm rescheduling is the first statement in the receiver, before any other work** | This is the exact failure class already found in this codebase's prior notification system — a silent no-op that kills the chain with no visible symptom. See §4.2. |

---

## 1. Data Schema

### 1.1 Room (local source of truth for the running app)

**`LifelogDay`** — one row per anchor-bounded day.

| Field | Type | Notes |
|---|---|---|
| `dayId` | `String` (PK) | Client UUID, generated on `DAY STARTED` |
| `startTimestamp` | `Long` | Epoch millis, exact click time |
| `endTimestamp` | `Long?` | Null while active |
| `status` | `String` enum: `ACTIVE` \| `COMPLETED` | Exactly one `ACTIVE` row should ever exist |
| `aiSummaryJson` | `String?` | Populated post `DAY_ENDED`, from Gemini |
| `mirrorToast` | `String?` | Populated post `DAY_ENDED` |
| `lastModifiedAt` | `Long` | Bumped on any local write, drives sync diffing |
| `isDeleted` | `Boolean` | Soft-delete tombstone, default `false` |

**`LifelogEntry`** — one row per event (anchor or ping).

| Field | Type | Notes |
|---|---|---|
| `entryId` | `String` (PK) | Client UUID |
| `dayId` | `String` (FK → `LifelogDay.dayId`, indexed) | Set at write time, never recomputed |
| `timestamp` | `Long` | Epoch millis |
| `entryType` | `String` enum: `DAY_STARTED` \| `DAY_ENDED` \| `HOURLY_PING` \| `MANUAL_NOTE` | |
| `content` | `String` | Free text; empty for anchor types |
| `lastModifiedAt` | `Long` | Sync diffing |
| `isDeleted` | `Boolean` | Soft-delete tombstone |

No separate `sync_status` enum — a single `lastModifiedAt` timestamp per row, compared against a stored checkpoint, is the entire diffing mechanism (§2.2). One less piece of state that can drift out of sync with reality.

### 1.2 Google Sheets (source of truth for analytics)

**Tab `Entries`**

| Column | Maps to |
|---|---|
| `entry_id` | `entryId` |
| `day_id` | `dayId` |
| `timestamp_iso` | `timestamp`, ISO 8601 **with UTC offset** — non-negotiable given cross-midnight days and exact-hour semantics |
| `entry_type` | `entryType` |
| `content` | `content` |
| `last_modified_iso` | `lastModifiedAt` |
| `deleted` | `isDeleted` |

**Tab `Days`**

| Column | Maps to |
|---|---|
| `day_id` | `dayId` |
| `start_timestamp_iso` | `startTimestamp` |
| `end_timestamp_iso` | `endTimestamp` (blank while active) |
| `status` | `status` |
| `ai_summary` | `aiSummaryJson` |
| `mirror_toast` | `mirrorToast` |
| `last_modified_iso` | `lastModifiedAt` |
| `deleted` | `isDeleted` |

```mermaid
erDiagram
    LifelogDay ||--o{ LifelogEntry : "contains"
    LifelogDay {
        string dayId PK
        long startTimestamp
        long endTimestamp
        string status
        string aiSummaryJson
        string mirrorToast
        long lastModifiedAt
        bool isDeleted
    }
    LifelogEntry {
        string entryId PK
        string dayId FK
        long timestamp
        string entryType
        string content
        long lastModifiedAt
        bool isDeleted
    }
```

---

## 2. Sync Strategy

### 2.1 Apps Script vs. direct Sheets REST API — decision: Apps Script

| Concern | Direct Sheets API v4 | Apps Script Web App |
|---|---|---|
| Auth | OAuth2, `spreadsheets` scope, token refresh logic lives in the app | Single shared-secret token in a header — you're the only user, this is sufficient |
| Conflict logic location | Duplicated or entirely client-side | Lives server-side, next to the actual truth |
| Row resolution | Client must track row numbers or do its own scanning | Script does keyed lookup (`entry_id`) server-side, cheaply |
| Round trips | Multiple raw calls (read, then write) per sync | One `doPost` call does read + diff + write + return deltas |
| Cost | Free | Free |

**Verdict:** Apps Script wins on every axis except raw API familiarity. It's not close.

### 2.2 Sync flow

Single endpoint: `doPost(e)` on the deployed Apps Script Web App.

**Request (app → script):**
```
{
  "deviceLastSync": <epoch millis checkpoint>,
  "authToken": "<shared secret>",
  "days": [ ...LifelogDay rows with lastModifiedAt > deviceLastSync... ],
  "entries": [ ...LifelogEntry rows with lastModifiedAt > deviceLastSync... ]
}
```

**Script logic:**
1. For each incoming row, look up `entry_id`/`day_id` in the sheet (`TextFinder` or a pre-built `Map` from a single `getDataRange()` read — do this once per invocation, not per row).
2. Not found → append row.
3. Found → compare incoming `last_modified_iso` vs. the sheet's stored value. **Last-Write-Wins**, row-level: newer timestamp overwrites the row wholesale.
4. Collect every sheet row with `last_modified_iso > deviceLastSync` that wasn't just written by this request — these are the script's "server changes" to hand back.
5. Return:
```
{
  "serverDays": [...],
  "serverEntries": [...],
  "newSyncCheckpoint": <epoch millis, server's own clock at request time>
}
```
6. App applies `serverDays`/`serverEntries` into Room (same LWW comparison against local `lastModifiedAt`), then persists `newSyncCheckpoint` to DataStore.

```mermaid
sequenceDiagram
    participant App as RegenOS App
    participant WM as WorkManager
    participant AS as Apps Script
    participant GS as Google Sheet

    App->>WM: enqueue SyncWorker (unique work)
    WM->>AS: POST doPost {deviceLastSync, dirty rows}
    AS->>GS: read full range, build entry_id map
    AS->>GS: append/overwrite rows (LWW by timestamp)
    AS->>GS: collect rows changed since deviceLastSync
    AS-->>WM: {serverDays, serverEntries, newCheckpoint}
    WM->>App: apply server changes into Room (LWW)
    WM->>App: persist newCheckpoint to DataStore
```

### 2.3 LWW scope call

This is a single-user, effectively single-writer-at-a-time system in practice — you're either editing on the phone or in the sheet, rarely both in the same second. Full field-level CRDT merge logic is over-engineering for that access pattern. Row-level LWW by `lastModifiedAt` is the right amount of machinery.

**Where it can bite:** if you go offline for a stretch, hand-edit historical rows in the sheet, then reopen the app before it's had a chance to pull — the app's local edits from that offline window (if any) will stomp your sheet edits if its `lastModifiedAt` happens to be newer. Low-probability, but real. If it starts happening, the fix is field-level merge on `Days` only (small table, worth the complexity); `Entries` should stay row-level LWW regardless — no realistic reason to co-edit the same ping from two places.

### 2.4 Triggers

- **Push+pull bundled** (single `doPost` round trip): on app foreground/resume, on manual pull-to-refresh in Time Machine, immediately after `DAY_ENDED` finalization (with the AI summary payload attached).
- **Opportunistic push**, fire-and-forget: after each hourly entry save, enqueued as `WorkManager` unique work (`ExistingWorkPolicy.REPLACE` so bursts collapse into one job).
- **Never pull on the hourly alarm fire.** A network call inside an `AlarmManager` receiver's execution window is exactly the kind of thing that gets killed mid-flight by Doze/OEM background limits. The alarm's only job is: write to Room, reschedule the next alarm, hand off sync to WorkManager. Network is always deferred.

WorkManager is used here specifically because it survives process death and retries with backoff — decoupling "did I capture the data" (must never fail, handled synchronously in Room) from "did I sync it" (best-effort, can be delayed/retried indefinitely).

---

## 3. Anchor Logic Strategy

Because `dayId` is stamped at write time (§0, decision 1), grouping is a solved problem before it starts — the repository never scans for anchors, it just filters on a foreign key.

**`startNewDay()`**
- Guard: query for an existing `status = ACTIVE` row. If one exists, reject and surface an error state to the UI — do not silently auto-close the stale day. A double-start is a data-integrity bug you want visible, not papered over.
- Generate `dayId = UUID`, insert `LifelogDay(status=ACTIVE, startTimestamp=now)`, insert `LifelogEntry(entryType=DAY_STARTED, dayId=dayId)`.
- Schedule the first hourly alarm (§4).

**`endCurrentDay()`**
- Query the single `ACTIVE` row (defensive check: exactly one, else log and pick the most recent).
- Set `endTimestamp=now`, `status=COMPLETED`, insert `DAY_ENDED` entry.
- Cancel all pending alarms for this chain.
- Enqueue the Gemini summary job (§6), then the sync push.

**`logHourlyPing(content)`**
- Resolve `dayId` via `SELECT dayId FROM LifelogDay WHERE status = 'ACTIVE' LIMIT 1`.
- Edge case: alarm fires in the race window right after `Stop` was clicked, and no `ACTIVE` day exists anymore. **Do not drop the entry.** Write it with a sentinel `dayId = "ORPHANED"` and flag it for reconciliation in the UI, rather than crashing or silently discarding a real data point. Losing a ping is worse than a slightly awkward orphan bucket.

**Time Machine pagination**
```
SELECT * FROM LifelogDay
WHERE status = 'COMPLETED' AND isDeleted = 0
ORDER BY startTimestamp DESC
LIMIT :pageSize OFFSET :offset
```
then, per selected day:
```
SELECT * FROM LifelogEntry
WHERE dayId = :dayId AND isDeleted = 0
ORDER BY timestamp ASC
```
Both indexed (`dayId`, and `status + startTimestamp` composite). Use Paging3's `PagingSource` against the first query — this is exactly the "paginate through DB rows" case the library exists for; no custom pagination logic needed. No calendar-date reasoning enters this layer at all.

---

## 4. Alarm Scheduling

### 4.1 Why `setRepeating` is disqualified

`AlarmManager.setRepeating()` has been inexact since API 19 and gets batched with other system alarms for battery — it cannot guarantee top-of-hour firing. This rules out a single long-lived repeating alarm entirely.

### 4.2 Design: self-rescheduling chain

One exact alarm is scheduled for the next top-of-hour at a time. The receiver's **first statement**, before anything else — before showing a notification, before touching the network, before any work that could throw or get killed — is rescheduling the next hour's alarm. This ordering is the whole safeguard: if the chain-continuation logic runs *after* other work, any failure or process kill in that other work silently breaks the chain with no visible symptom until you notice hours of missing pings. **This is the same failure class already flagged in this codebase's existing notification scheduler** — worth treating as a known trap for this app specifically, not a generic best practice.

```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> DayActive: Start Lifelog\n(insert DAY_STARTED, schedule next hour)
    DayActive --> AlarmFires: exact alarm @ top of hour
    AlarmFires --> DayActive: reschedule next hour FIRST,\nthen persist ping + notify
    DayActive --> Idle: Stop Lifelog\n(cancel alarm, insert DAY_ENDED)
    DayActive --> DayActive: device reboot\n(BOOT_COMPLETED checks for ACTIVE day,\nresumes chain if found)
```

Receiver logic order, strictly:
1. Read `status` of the current `ACTIVE` day from Room (fast, local, synchronous).
2. If not `ACTIVE` → do nothing, do not reschedule. Chain ends here cleanly.
3. If `ACTIVE` → schedule the next hour's exact alarm immediately.
4. Only then: post the heads-up notification and hand off entry-capture.

### 4.3 Exactness mechanism

- Default: `AlarmManager.setExactAndAllowWhileIdle()`. Survives Doze for one-shot delivery.
- Fallback if testing shows drift on aggressive OEM skins (Xiaomi/Oppo/Vivo — worth explicitly testing on whatever device this actually runs on): `setAlarmClock()`. Fully exempts from Doze, treated like a literal alarm clock. Trade-off: persistent status-bar icon, higher battery draw. Present this as a toggle, not a silent upgrade — it's a real UX trade-off, not a strict improvement.
- Android 12+ requires the `SCHEDULE_EXACT_ALARM` permission. Check `AlarmManager.canScheduleExactAlarms()` before every scheduling attempt and route to the settings deep link if denied — this is another silent-degradation vector (alarms don't error, they just quietly become inexact) worth closing explicitly given this app's history.
- Request `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` as an onboarding step the first time `Start Lifelog` is used. On Indian OEM devices in particular, aggressive battery managers are a bigger practical threat to hourly delivery than stock Doze.

### 4.4 Boot survival

Register a `BOOT_COMPLETED` receiver. On boot: query for an `ACTIVE` day. If found (device rebooted mid-day — plausible given days run 2 PM–5 AM), reschedule the next top-of-hour alarm and resume the chain. If no `ACTIVE` day, do nothing. Not explicitly requested, but a chain that's "kill-resistant" and "only while a day is active" is incomplete without surviving the one kill event (reboot) that unconditionally clears all pending `AlarmManager` state.

### 4.5 Notification UX

Recommend a heads-up notification with an inline `RemoteInput` reply action, so free-text capture doesn't require unlocking and opening the app — type the sentence directly in the notification shade. Fits the "ping → one sentence → done" flow and removes friction from the one interaction that has to happen 10+ times a day.

---

## 5. Component Architecture

```
lifelog/
├── data/
│   ├── local/
│   │   ├── LifelogDayDao, LifelogEntryDao   (Room)
│   │   ├── entities + TypeConverters
│   ├── remote/
│   │   └── SheetsSyncService                (Retrofit, hits Apps Script Web App URL)
│   ├── sync/
│   │   ├── SyncEngine                       (orchestrates §2.2 flow, single-flight guarded)
│   │   └── SyncCheckpointStore              (DataStore: lastSyncTimestamp)
│   └── repository/
│       └── LifelogRepository                (§3 domain logic — single source of truth
│                                              for the rest of the app; mediates Room ↔ SyncEngine)
├── alarm/
│   ├── LifelogAlarmScheduler                (pure scheduling, testable, interface-backed)
│   ├── LifelogAlarmReceiver                 (thin — §4.2 ordering enforced here)
│   └── BootReceiver
├── ai/
│   └── GeminiSummaryService                 (builds day payload, calls Gemini, parses result)
├── ui/
│   ├── active/  ActiveDayViewModel + Compose screen
│   └── timemachine/  TimeMachineViewModel + Compose screen (Paging3)
```

Unidirectional flow throughout: `LifelogRepository` → `StateFlow` → `ViewModel` → Compose. Nothing above the repository layer talks to Room or the sync layer directly.

---

## 6. AI Summary Pipeline (brief — supports the schema fields already defined)

- Triggered from `endCurrentDay()`, enqueued as `WorkManager` (same reasoning as sync: don't block the Stop-click UI on a network call, retry on failure).
- Payload: all `LifelogEntry` rows for the finalized `dayId`, ordered by timestamp, entry type + content only.
- `GeminiSummaryService` calls the Gemini API directly from the app (personal single-user app, free tier is sufficient at this volume — no need for a server-side proxy). Store the API key via `EncryptedSharedPreferences` / Keystore, not plaintext.
- Response parsed into two fields written back to `LifelogDay`: `aiSummaryJson` (structured statistical breakdown) and `mirrorToast` (the reflection text). Both then flow into the same sync push as everything else — no separate sync path.

---

## 7. Risk Register

| Risk | Mitigation in this design | Residual risk |
|---|---|---|
| Alarm chain silently dies | Reschedule-first ordering (§4.2) | Still relies on the OS not killing the process *during* the reschedule call itself — low probability, not zero |
| Sheet manually edited into a bad state (wrong types, deleted `entry_id` column, etc.) | None built in | You are the sole editor of a spreadsheet with no schema enforcement — this is an accepted trade-off of "Sheets as source of truth," not solved by app-side code |
| Simultaneous edit on phone + sheet in the same sync window | Row-level LWW | Rare true conflict is possible; see §2.3 |
| Orphaned ping (alarm fires after Stop race) | Sentinel `dayId`, surfaced for reconciliation, never dropped | Requires you to notice and reconcile |
| Gemini API failure/timeout on `DAY_ENDED` | WorkManager retry with backoff | Day finalizes and syncs even if the summary is delayed — summary fields are nullable by design |
