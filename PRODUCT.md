# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Stack

Native Kotlin, Jetpack Compose (app) and Glance (home-screen widgets). Android-only for v1; domain logic in pure Kotlin modules so a later KMP/iOS port stays possible ([ADR-0004](docs/adr/0004-native-android.md)). Local-first with Firebase sync ([ADR-0005](docs/adr/0005-local-first-firebase.md)).

## Users

A two-adult neurodivergent household (one ADHD, one AuDHD), both on Android. The model supports N adults with equal standing, but the UX is couple-first. They use Teil in passing: glancing at a home-screen widget, logging something they just did, deciding "what should I do now?" with limited executive function, sometimes during low-capacity or burnout stretches. No kids as members.

## Product Purpose

Teil keeps a fair, shared record of household effort (physical and cognitive chores) and suggests who should do what next based on each member's personal strengths. It exists so neither member has to be the household's memory, and so fairness can be discussed without shame. Success: both members keep using it through a bad month, the tilt stays near level, and no one feels judged.

## Positioning

Weight and cost are separate: a household-agreed weight counts in the ledger, while a private per-member cost (learned from quick reactions) only drives suggestions ([ADR-0001](docs/adr/0001-weight-and-cost-are-separate.md)). Fairness is a soft, decaying tilt alongside un-totalled visibility of each member's recent work, never a scoreboard ([ADR-0002](docs/adr/0002-no-scoreboard.md)). Built for ADHD/AuDHD emotional dysregulation, shame, and executive-function limits rather than for productivity.

## Operating Context

- Home-screen widgets are a primary interface, not an extra: Next up, Quick log, My rounds, Household, plus a capacity Quick Settings tile.
- Notifications: per-member presets (Gentle digest default / Nudge me / Quiet), at most one per round, quiet hours, actions Done / Later / Pass.
- Joining a household by scanning a QR invite; anonymous identity, optional linked email.
- Optional fortnightly check-in the household does together, opening with what went well.
- Personal, never-monetized app; dogfooded on both phones from the first slice.

## Capabilities and Constraints

- Terminology is fixed by [CONTEXT.md](CONTEXT.md): chore, step, round, due window, weight, cost, suggestion, claim, pass, skip, invitation, contribution, ledger, recap, tilt, share, household, member, capacity, hard limit, household pause, proposal, check-in. UI copy uses these terms and avoids the listed alternatives (no "task", "overdue", "points", "score", "owe").
- Recurrence: interval-after-completion and as-needed; due windows that lapse into "ready when you are", never overdue.
- Capacity: full / low / paused, self-declared, visible, no reason required, intended for temporary dips (sustained stretches prompt a check-in to review shares, [ADR-0007](docs/adr/0007-temporary-capacity-and-share-reviews.md)). Lower capacity makes Teil quieter.
- Shared standards & invisible work: changing a chore's steps requires every member's agreement via a proposal, and noticing as-needed rounds or maintaining Teil itself counts as weighted cognitive work ([ADR-0006](docs/adr/0006-shared-standards-and-invisible-work.md)).
- Logging is one tap, forgiving: after-the-fact, ad-hoc (S/M/L), editable/deletable only by its author(s).
- Costs learned from 😌/😐/😩 reactions after completing a round; private by default, shareable per chore.
- Per-member sensory profile: Calm / Balanced / Lively; respects the system animation setting.
- English only, all strings in resources from day one.
- Out of scope for v1: shopping lists, money, calendars, meal planning, kids ([ADR-0003](docs/adr/0003-v1-scope-chores-only.md)).
- Full requirement list and build order: [docs/PRD.md](docs/PRD.md).

## Brand Commitments

- Name: Teil (German, "part / share").
- Logo mark: a Munich '72 geometric `≈` ("approximately equal") symbol built strictly from `0°` horizontal and `45°` diagonal strokes (`res/drawable/teil_logo.xml`), expressing approximate, shame-free balance rather than exact scorekeeping. Adaptive launcher icon renders Deep Navy (`#102A43`) on flat Munich Sky Band (`#6CB4E4`) with a single-colour monochrome layer for Android Material You themed icons; in-app chrome pairs the `≈` mark inside a `4dp`-cornered plaque beside `"Teil"` in the `Now` header band and tablet navigation rail.
- Voice: invite, never command; warm, plain, brief. Never shaming, never debt language.
- Widgets follow Material You (PRD decision 22).

## Evidence on Hand

PRD, glossary, ADRs, and a primary-source literature review ([docs/research.md](docs/research.md)). No users beyond the two household members, no testimonials, no store listing. Do not fabricate any.

## Product Principles

1. Never shame: no scoreboards, debt language, overdue, red, badge counts or streaks.
2. No gatekeeping between adults; only household-wide agreements (weights, shares, intervals, steps) need everyone.
3. Invite, never command: passing is free and reason-less.
4. Never show a wall: at most a handful of ready rounds visible at once.
5. Calm by default, celebration on top, tuned per member; lower capacity means a quieter Teil.

## Accessibility & Inclusion

- Visual overwhelm: very low clutter, one thing at a time per screen; progressive disclosure over dense lists.
- Reading load / dyslexia: short copy, generous type, no dense text blocks.
- Respect system font scale and the system animation setting; never rely on colour alone (no red/green status semantics).
