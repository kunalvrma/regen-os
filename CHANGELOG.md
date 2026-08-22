# changelog

all notable changes to regen/os android, and the roadmap for what's next.

---

## v1.1 — it has a face now

**released:** august 2026
**status:** in testing

v1.0 worked but looked like a template — stock android robot icon, white flash on launch, and one palette regardless of the hour.

### what's in
- **dark mode** — long-press the ring on the live screen to flip it. haptic confirms, and the choice persists in `regen_prefs`. no settings screen, so the gesture lives on the one element that's always on screen
- **a real logo** — segmented ring plus marker dot, drawn from the same six-checkpoint geometry the live ring uses. replaces the stock launcher icon, and covers the adaptive icon (background/foreground/monochrome for android 13+ themed icons) and a dedicated monochrome notification icon
- **animated splash** — the marker travels one full day-loop, laying down the six checkpoint arcs behind it, then settles at the top (noon) and pulses. hands off to the app with a crossfade

### notes
- all 84 hardcoded color references moved behind a `LocalRegenColors` composition local, mirroring the `LocalRegenTypography` pattern already in the codebase. the light palette is byte-identical to v1.0 — nothing shifts unless you turn dark mode on
- the dark palette isn't an inversion. the "deep" roles are emphasis text, so they get *brighter* in dark, not darker
- the android 12+ system splash reads its background from resources before the app can read its own preference, so that one frame follows the OS dark setting (`values-night`) rather than the in-app toggle. unavoidable without a launch-blocking read
- no new dependencies. the splash uses platform theme attributes, not `core-splashscreen`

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
