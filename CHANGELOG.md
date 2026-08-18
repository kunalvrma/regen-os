# changelog

all notable changes to regen/os android, and the roadmap for what's next.

---

## [v1.1.0] - 2026-08-19
### Added
- **Lifelog Integration**: Merged Lifelog 30-minute prompt logger into regenOS as Tab 2 (LIFELOG).
- **Overlay Logger**: Added `QuickLogModal` for fast activity logging with Mood (😊/😐/😔) and Energy (🔋/🪫) chips.
- **Intelligence Layer**: Direct REST integration with Gemini 2.0 Flash (`gemini-2.0-flash`) to infer activities, mood, energy, and category from free-text, with keyword parser fallback.
- **Google Apps Script Backend**: Added `AppsScript/Lifelog.gs` for Google Sheets sync with UUID deduplication.
- **Notification Controls**: Added dual notification sound configuration in Settings for Checkpoint Reminders and Lifelog Prompts with Android 8+ dynamic channel update.
- **Missed Ping & Sleep Inference**: Auto-logs missed pings and infers sleep windows after 4+ consecutive missed pings followed by morning check-in.

---

## v1.0 — first build

**released:** july 2025
**status:** in testing

the initial port. everything the web version does, plus notifications.

### what's in
- full checkpoint engine ported from the web version (six checkpoints, three tiers, conditional sublocks, logical day math)
- live view with ring visualization, checkpoint card, countdown bar
- bird's-eye view with every block unrolled
- exact alarm notifications — 15 min before + at checkpoint start
- daily self-reschedule (11:55 AM alarm re-arms the next day automatically)
- boot receiver to re-register alarms after phone restart
- work day toggle with persistence
- notification permission request on first launch
- edge-to-edge display, warm light theme matching the web version

### what's not in (by design)
- no streaks, no history, no analytics
- no settings screen
- no dark mode
- no widget
- no custom notification sound (infrastructure is ready, sound file not yet chosen)

---

## roadmap

everything below is conditional. i'm using v1 as-is for at least a month before touching any of this. if the system works — and i mean *actually works*, as in i follow the checkpoints more consistently than i did with the web version — then i'll add features. if it doesn't, i'll figure out why before building more.

### near term (if v1 proves itself)
- **custom notification sound** — already wired up, just needs the audio file
- **notification action buttons** — "dismiss" and maybe "snooze 5m" right on the notification
- **home screen widget** — glanceable current checkpoint without opening the app

### medium term
- **persistent status bar notification** — always-visible current block, tapping opens the app
- **settings screen** — adjustable notification lead time, manual day-boundary override
- **dark mode** — the web version doesn't have it, but the phone at 3 AM makes a strong case

### long term (maybe never)
- **wear os companion** — checkpoint on the wrist
- **protocol editor** — edit checkpoints, tiers, and items from within the app instead of recompiling
- **sync with web version** — shared protocol definition, maybe a json file

### explicitly not planned
- cloud sync, accounts, or any form of backend
- social features
- gamification, streaks, or rewards
- third-party integrations
- anything that turns this into a general-purpose habit tracker

this is a personal tool. the scope stays personal.

---

*if i miss one checkpoint, the rest still runs.*
