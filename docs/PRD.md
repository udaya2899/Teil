# Teil — Product Requirements

> [!NOTE]
> This document is the target v1/future product specification. For the live implemented-vs-planned status matrix, see [AGENTS.md](../AGENTS.md).

Personal (never-monetized) Android app for a two-person neurodivergent household (ADHD + AuDHD). Glossary: [CONTEXT.md](../CONTEXT.md) · ADRs: [docs/adr](./adr/) · Evidence: [research.md](./research.md)

## Design principles

1. **Never shame.** No scoreboards, debt language, overdue, red, badge counts, or streaks ([ADR-0002](./adr/0002-no-scoreboard.md)).
2. **No gatekeeping between adults.** Nothing one member does needs another's approval — except household-wide agreements (weights, shares, intervals, steps), which need everyone ([ADR-0006](./adr/0006-shared-standards-and-invisible-work.md)).
3. **Invite, never command.** Suggestions and invitations; passing is free and reason-less.
4. **Teil is the household's memory**, so no member has to be — and maintaining Teil or noticing as-needed chores counts as real work ([ADR-0006](./adr/0006-shared-standards-and-invisible-work.md)).
5. **Never show a wall.** At most a handful of "ready" rounds visible at once; backlogs release gradually.
6. **Logging is one tap**, forgiving (after-the-fact, ad-hoc, editable by its author).
7. **Calm by default, celebration on top**, tuned per member.
8. **Lower capacity ⇒ quieter Teil** (fewer notifications, Calm sensory profile).

## Decisions

| # | Topic | Decision |
|---|---|---|
| 1 | Model | Hybrid: weighted ledger at the core, suggestion layer on top |
| 2 | Effort | Shared **weight** in ledger; private per-member **cost** for suggestions ([ADR-0001](./adr/0001-weight-and-cost-are-separate.md)) |
| 3 | Visibility | Gentle **tilt**, own history in full, un-totalled list of others' recent work; others' totals opt-in ([ADR-0002](./adr/0002-no-scoreboard.md)) |
| 4 | Memory | Tilt decays (default half-life ≈ 2 weeks; design bet) |
| 5 | Burnout | Self-declared **capacity** (full / low / paused), visible, 7-day check-in; sustained low capacity ⇒ non-shaming check-in & optional share proposal ([ADR-0007](./adr/0007-temporary-capacity-and-share-reviews.md)); ~14 days lopsided ⇒ suggest a check-in to both |
| 6 | Members | N adults in model, couple-first UX, no kids |
| 7 | Level | Agreed **share** (equal default) × capacity |
| 8 | Recurrence | Interval-after-completion + as-needed; **due windows**, never overdue; fixed-date chores later |
| 9 | Assignment | Suggest → claim / pass; "what should I do now?" (time-aware); claims never auto-release, one gentle check |
| 10 | Completion | Trust-based, one-tap logging nudged close to completion, after-the-fact & ad-hoc (S/M/L) logging, no verification ([ADR-0002](./adr/0002-no-scoreboard.md)) |
| 11 | Mental load | Cognitive work (anticipating, planning, monitoring, keeping Teil tidy) = ordinary chores; noticing an as-needed round earns a small contribution ([ADR-0006](./adr/0006-shared-standards-and-invisible-work.md)) |
| 12 | Notifications | Per-member presets (Gentle digest default / Nudge me / Quiet); one notification per round max; quiet hours; Done / Later / Pass actions |
| 13 | Onboarding | Small template + defaults; costs learned from 😌/😐/😩 reactions |
| 14 | Rewards | Instant positive feedback, weekly **recap** (own work + un-totalled list of others' work), shared household wins; nothing losable |
| 15 | Starting | Optional **steps** (changed via proposals), learned time estimates, focus mode ([ADR-0006](./adr/0006-shared-standards-and-invisible-work.md)) |
| 16 | Together | Body-doubling **invitations** + joint contributions (equal split) |
| 17 | Can't-do | **Hard limits**, no cap, visible; trade suggestions to rebalance; hard-limit weights reviewed in check-ins ([ADR-0001](./adr/0001-weight-and-cost-are-separate.md)) |
| 18 | Cost privacy | Private by default, shareable per chore |
| 19 | Agreements | Async **proposals** (weights, shares, intervals, steps; expire quietly) + optional fortnightly **check-in** (includes hard-limit weights, sustained capacity gaps, and optional outside-expectations prompt) |
| 20 | Scope | Chores only ([ADR-0003](./adr/0003-v1-scope-chores-only.md)); Alexa later, inbound-only |
| 21 | Platform | Native Kotlin + Compose + Glance, Android-only ([ADR-0004](./adr/0004-native-android.md)) |
| 22 | Widgets | Next up · Quick log · capacity QS tile · My rounds · Household — instant feedback, Material You |
| 23 | Audience | Personal app, no monetization |
| 24 | Sync | Local-first + Firebase (Firestore EU, anonymous auth, QR invite, FCM) ([ADR-0005](./adr/0005-local-first-firebase.md)) |
| 25 | Double logs | Both stand, then private one-time check; edit/delete own contributions only |
| 26 | Away | **Household pause** + gradual restart |
| 27 | Outside help | Round closes, no contribution |
| 28 | Not needed | **Skip** (≠ pass); repeated skips ⇒ interval proposal |
| 29 | Language | English only (string resources from day one) |
| 30 | Sensory | Per-member Calm / Balanced / Lively; respects system animation setting |
| 31 | Release | Everything through former "v1.2" in one release |
| 32 | Build order | Four slices, installed on both phones from slice 1 |
| 33 | Recovery | Losing an anonymous identity on reset is acceptable if no email is linked |
| 34 | Export | Any member exports full household JSON (incl. all costs) via share sheet; import restores into a new household; no scheduled backups |

## Build order (one release, dogfooded throughout)

1. Household, sync, chores, rounds, contributions, tilt
2. Suggestions, capacity, hard limits, Next up + Quick log widgets, capacity tile, digest
3. Costs, shares, proposals, steps, time estimates, focus mode, My rounds + Household widgets, joint contributions, double-log check
4. Invitations, check-ins, recaps & shared wins, household pause, lopsided-load nudges, trade suggestions, sensory profiles, export/import

## Later

Alexa (inbound only) · calendar as capacity input · German · fixed-date chores · iOS via KMP
