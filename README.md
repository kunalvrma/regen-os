# regen/os

*a personal operating system for a body running on an inverted clock.*

[live version →](./regen-os.html) — open it, it's one file.

---

## why this exists

I have a long, well-documented history of building systems more complicated than the problems they're solving. Spreadsheets with more tabs than data. Trackers that took longer to fill in than the thing they tracked. I know this about myself, and I built this anyway — which is either progress or irony, depending on the week.

Here's the actual situation: I work 6:30pm–2:30am, five nights a week. I sleep 4am–12pm, every day, including weekends, because switching back and forth is worse than just staying inverted. On top of that clock I'm running a 60-day training block (Combat Engine), a supplement and medication protocol (Regen Cycle — minoxidil twice a day, a handful of ayurvedic formulations, magnesium, the usual), two real meals, a protein and creatine target I can't hit through food alone, and a grooming routine with its own weekly rhythm.

None of that is complicated on its own. What broke me wasn't any single piece — it was that I had five separate checklists, each written like a recipe: step 1, then step 2, then step 3. The moment I missed a step — slept through the window, got held late at work, just forgot — the whole day felt compromised. Not "I missed one thing." *The whole system failed today.* And once a system feels failed, the honest move is to just stop and restart tomorrow. Which meant I was really running the protocol maybe half the days I meant to.

That's not a discipline problem. That's an architecture problem. So I fixed the architecture.

## the actual problem

A timetable is a row of dominoes. Everything is scheduled relative to the thing before it, so one missed tile takes down everything downstream — and once you're staring at a fallen row, there's no obvious place to jump back in, so you don't.

I didn't need more willpower. I needed a system where missing something doesn't cost me anything except the thing I missed.

## the fix: checkpoints, not a timetable

regen/os doesn't think in a schedule. It thinks in **states**. There are six of them — Morning, Forge, Reset, Midpoint, Wind-Down, Sleep — and they loop every 24 hours, anchored to my wake time instead of the wall clock. Forge is Combat Engine's slot; I don't touch what happens inside it, I just make sure everything else in my day is built around it instead of competing with it.

The rule that actually matters: **no checkpoint knows the others exist.** Morning doesn't check whether Forge happened. Forge doesn't check Morning. Each one fires independently, off the current time, whether or not I showed up for the last one. Standing in front of the app at any hour of the day tells me exactly one thing: what's true *right now.* Not what I owe from six hours ago.

## tiers, not to-do lists

Inside every checkpoint, not everything is worth the same amount of guilt. So instead of one undifferentiated list, everything is sorted into three tiers:

- **never skip** — the handful of things where consistency *is* the mechanism (minoxidil, meals, sunlight, magnesium before sleep). Miss these enough and the thing they're supposed to do stops happening.
- **if convenient** — genuinely useful, genuinely optional on any given day.
- **optional** — pure upside, zero cost to drop.

There are exactly seven never-skip items across the entire day. I can hold seven things in my head. I could not hold the forty-something individual line items across five old checklists, and pretending I could was most of the problem.

One more rule, and this is the one that actually saved the system: **no make-up doses.** If I miss the morning minoxidil dose, I do not take a double dose that night. I skip it and resume tomorrow, on schedule. Catching up feels responsible but it isn't — it's a new, unplanned decision wearing the costume of discipline. The system doesn't do that, so I don't have to negotiate with myself about it.

### sublocks: for the things that aren't daily

A few things only happen on specific days — hair oil on Tuesday and Friday, a weekly D3 dose on Sunday night. Early on I had these written as a note *inside* the daily checkpoint ("Tue/Fri only — ..."), which meant I was reading and mentally discarding it five days out of seven. That's the same failure mode as the timetable, just smaller: making me do the filtering instead of the system.

So those live as **sublocks** — content attached to a checkpoint that only renders on the days it actually applies. On a Wednesday, Reset simply doesn't mention oil at all; there's nothing to skip because there was never anything shown. The bird's-eye view still shows every sublock, always, labeled with its day — because that view's job is to be the complete map, not the live "right now."

One detail worth naming because it's the kind of thing that quietly breaks a system like this: my day doesn't turn over at midnight, it turns over at noon, because that's when I wake up. Wind-Down and the tail end of a work shift both happen *after* midnight by the calendar but still belong to the day that started at the previous noon. So "Sunday night" for the D3 dose means the Wind-Down that follows Sunday — even though the phone's clock already says Monday by then. Every day-based rule in the app resolves against that logical day, not the calendar date, specifically so this doesn't quietly misfire once a week.

## two ways to look at it

**live** — the default screen. One state, right now, nothing else. This is the view for the other 99% of the time — glance, act, put the phone away.

**bird's-eye** — the whole loop unrolled at once. Every checkpoint, every tier, every formulation, laid out top to bottom regardless of what time it is. I use it when I'm updating the protocol itself, not when I'm living inside it. It's the map; the live view is the territory.

## what it deliberately isn't

No login. No streaks. No push notifications. No history, no logs, no analytics — the app doesn't remember yesterday and it isn't trying to. Every time I open it, it computes "now" fresh from the device clock and throws the rest away.

This was a real decision, not laziness. A streak is a second system riding on top of the first one — now I'm not just managing my protocol, I'm managing my *record* of my protocol, and protecting a number becomes its own source of guilt when the number breaks. I've built that trap for myself before. Not doing it again. The absence of tracking is the feature.

## how it's built

One HTML file. No framework, no build step, no dependencies, no backend. The state logic is maybe 150 lines of vanilla JS reading `Date()` and walking an array of time ranges. The ring is hand-drawn SVG. That's the entire stack.

The repo being one file isn't an accident either — it's the same argument as everything above, applied to the codebase instead of the routine. A thing that's trivial to open, read, and change end to end is a thing I'll actually keep maintaining.

## running it

Clone it, open `regen-os.html` in a browser, or enable GitHub Pages on this repo and load it from your phone's home screen. No install, no server, no account.

## a boundary worth stating

Combat Engine is its own protocol, developed and logged separately. regen/os references its training slot — it does not contain, duplicate, or override its programming. If you're looking for the actual workouts, they're not here.

## license

MIT. Fork it, strip out the parts that are specific to my life, put your own protocol in — that's most of the point of writing it down like this instead of just keeping it in my head.

---

*if i miss one checkpoint, the rest still runs.*
