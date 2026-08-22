# regen/os — android

*the same operating system. now it actually wakes me up.*

this is the native android app for [regen/os](https://github.com/kunalvrma/regen-os) — my personal checkpoint system for running a protocol on an inverted clock. the web version was the proof of concept. this is the daily driver.

---

## why an app

the web version works. it's one html file, it does everything it needs to do, and i still use it as the reference implementation. but it has one structural gap: it can't reach me. i have to open it to know what's happening. if i'm asleep, or deep in a work session, or just forgot — i miss the checkpoint entirely, not because i chose to skip it, but because nothing told me it was time.

that's not a discipline problem. that's a notification problem. and a browser tab can't solve it — not reliably, not through doze mode, not when the phone's been idle for three hours. so i built the native version. same engine, same checkpoints, same tiers, same ring. plus alarms that actually fire.

## what it does

- **the full regen/os engine** — six checkpoints, three tiers, conditional sublocks, logical day math, the whole state machine ported line for line from the web version
- **exact notifications** — 15 minutes before every checkpoint, and again when it starts. uses `AlarmManager.setExactAndAllowWhileIdle`, which is the only thing on android that reliably fires through doze mode
- **daily self-reschedule** — an alarm fires at 11:55 AM every day (five minutes before my day-boundary) and re-arms the entire next day's alarms. this means notifications work indefinitely, even if i never open the app
- **boot persistence** — alarms don't survive a phone restart. a `BootReceiver` re-registers everything when the phone powers on
- **the work day toggle** — same as the web version, but it persists. tap to override, tap again to reset to auto. only affects midpoint's blurb and the day tag — nothing else changes
- **live view + bird's-eye view** — same two screens. live shows what's true right now. bird's-eye shows the whole loop unrolled. tab bar at the bottom, nothing else
- **dark mode** — long-press the ring on the live screen. it buzzes, it flips, it remembers. there's no settings screen to put it in, so it lives on the one element that's always on screen

## what it deliberately doesn't do

same rules as the web version: no login, no streaks, no history, no analytics. every launch is a fresh computation from the device clock. the absence of tracking is still the feature.

i also haven't added a settings screen, a widget, or anything else that would make this feel like a "real app." this is a tool. it tells me what's happening and reminds me when something's about to happen. that's the scope.

## architecture

```
com.kunalv.regenos
├── engine/          — state machine, segment data, time math (port of the JS)
├── notifications/   — AlarmManager scheduling, broadcast receivers, daily reschedule
├── ui/
│   ├── theme/       — colors, typography, composable theme
│   ├── components/  — ring, checkpoint card, tier blocks, countdown bar
│   └── screens/     — live view, bird's-eye view
├── RegenViewModel   — 15-second tick, state computation, workday persistence
└── MainActivity     — entry point, permission requests, tab navigation
```

kotlin, jetpack compose, no third-party dependencies beyond the standard androidx stack. no room, no retrofit, no dagger, no datastore. SharedPreferences for the single piece of state that actually needs to persist (the workday override). that's it.

## building it

```bash
# requires JDK 17 and Android SDK
./gradlew assembleDebug

# install on a connected device
adb install app/build/outputs/apk/debug/app-debug.apk
```

or clone it, open it in android studio, hit run.

## permissions

- `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` — the only way to guarantee alarms fire at the right time
- `POST_NOTIFICATIONS` — android 13+ requires explicit permission
- `RECEIVE_BOOT_COMPLETED` — reschedule alarms after restart

the app asks for notification permission on first launch. if you deny it, everything still works except the notifications — which is the whole reason this version exists, so maybe don't deny it.

## relationship to the web version

the [web version](https://github.com/kunalvrma/regen-os) is still canonical. the checkpoint data, tier content, time math, and segment definitions in this app are line-for-line ports of the javascript. if i change the protocol, i'll update the web version first and port the changes here.

this repo doesn't replace that one. it just solves the one problem that a browser can't.

## license

MIT.

---

*if i miss one checkpoint, the rest still runs.*
