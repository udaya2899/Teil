# Teil — Agent & Contributor Guide

Single entry point for humans and LLM agents working in this repository. For local toolchain and Firebase project setup, see [CONTRIBUTING.md](CONTRIBUTING.md).

## 1. Reading Order & Hard Rules

Read in this order before proposing or making changes:

1. [CONTEXT.md](CONTEXT.md) — fixed domain vocabulary and avoided terms.
2. [DESIGN.md](DESIGN.md) — Munich '72 pictogram design system and layout/motion rules.
3. [docs/adr/](docs/adr/) — architectural and product decisions (`0001`–`0007`).
4. [PRODUCT.md](PRODUCT.md) and [docs/PRD.md](docs/PRD.md) — target product scope (reconciled against live code in Section 5 below).

**Hard product & design rules (never violate):**

- **Domain terms vs. UI copy ([CONTEXT.md](CONTEXT.md)):** Use the domain terms (`chore`, `step`, `round`, `due window`, `weight`, `cost`, `suggestion`, `claim`, `pass`, `skip`, `invitation`, `contribution`, `ledger`, `recap`, `tilt`, `share`, `household`, `member`, `capacity`, `hard limit`, `household pause`, `proposal`, `check-in`) in code, ADRs, and Firestore. In `strings.xml`, use the plain everyday UI copy from the mapping table in [CONTEXT.md](CONTEXT.md) (e.g., `Ready`, `Activity`, `Effort`, `One-off`, `Spotted`, `Mental`, `Suggested change`, `Put back`, `Step-by-step`). Never use shaming/scoreboard terms (`overdue`, `deadline`, `points`, `score`, `owe`, `debt`, `scoreboard`, `streak`, `leaderboard`, `sick mode`, `vacation mode`, `vote`).
- **No shame, no scoreboard ([ADR-0002](docs/adr/0002-no-scoreboard.md)):** No point totals, leaderboards, streaks, badge counts, debt wording, or partner verification. Fairness is a soft, decaying tilt (`TiltCalculator`, 14-day half-life) plus an un-totalled list of others' recent work.
- **No gatekeeping ([ADR-0006](docs/adr/0006-shared-standards-and-invisible-work.md)):** Only household-wide agreements (`weight`, `share`, `interval`, `steps`) require everyone via async `Proposal`s. Self-approval is blocked in both `HouseholdEngine` and `firestore.rules`.
- **Weight ≠ Cost ([ADR-0001](docs/adr/0001-weight-and-cost-are-separate.md)):** Shared `weight` counts in the ledger; private per-member `cost` only drives suggestions and lives under owner-only `privateCosts/{uid}` in Firestore.
- **Munich '72 visual rules ([DESIGN.md](DESIGN.md)):**
  - Zero red (`#FF0000` family) and zero pure black (`#000000`), including M3 `error` slots and dark mode. Use Ink Navy (`#17304D`), Olympic Night Navy (`#0F2033`), and Olympic Orange (`#F29A2E`).
  - Strictly flat: no drop shadows, gradients, or card wrappers (`0dp` tonal elevation on chrome/FAB). Separate zones with `SilverDividerBand` (`8dp`), tint bands, or `1dp` hairlines.
  - Kind-coded `4dp`-cornered pictogram plaques (`Meadow` green for physical, `Sky` blue for cognitive); authored Canvas/vector glyphs only — no raw emoji.
  - Minimum `48dp` touch targets (`52dp` hero/sheet primary buttons). Respect `SensoryProfile.CALM` and system `ANIMATOR_DURATION_SCALE == 0f` via `rememberReduceMotion(...)`.
- **UI copy:** All user-facing strings belong in [app/src/main/res/values/strings.xml](app/src/main/res/values/strings.xml). Do not hardcode English copy in Composables or widgets.
- **GitHub Actions lockfile:** Keep readable semver tags in `.github/workflows/*.yml` and always lock them with the official `gh actions-lock` extension (`.github/workflows/actions.lock`). Do not hand-paste commit SHAs in workflow YAML; after any workflow change run `gh actions-lock` and `gh actions-lock --verify`.

## 2. Architecture & Unidirectional Data Flow

Native Kotlin + Jetpack Compose + Glance widgets (`app`), pure-Kotlin engine (`domain`), Firebase Anonymous Auth (+ optional email linking) and Cloud Firestore (`firestore.rules`).

```text
Compose UI (TeilApp / screens / sheets)  &  Glance Widgets (NextUpWidget / QuickLogWidget)
        │
        ▼
  TeilViewModel  (app/src/main/kotlin/app/teil/ui/TeilViewModel.kt)
        │
        ▼
  HouseholdStore  (app/src/main/kotlin/app/teil/data/HouseholdStore.kt)
   ├── SyncedHouseholdStore (production; TeilApplication.kt)
   ├── LocalFileHouseholdStore (local JSON only)
   └── InMemoryHouseholdStore (unit tests)
        │
        ▼
  HouseholdEngine.reduce(session, action, nowMs, nextId)
   (domain/src/main/kotlin/app/teil/domain/HouseholdEngine.kt)
        │
        ├──▶ Local JSON cache (filesDir/teil_household_v1.json)
        ├──▶ GlanceAppWidget.updateAll() (NextUpWidget, QuickLogWidget)
        └──▶ Background SyncedHouseholdStore.pushActionToFirestore(...)
              └── FirestoreMappers  ↔  Cloud Firestore  ↔  firestore.rules
```

**Key modules & files:**

| Path | Responsibility |
|---|---|
| `domain/src/main/kotlin/app/teil/domain/` | Pure Kotlin models (`TeilModels.kt`), reducer (`HouseholdEngine.kt`), `TiltCalculator.kt`, `InviteLinkCodec.kt`, `SampleHousehold.kt` |
| `app/src/main/kotlin/app/teil/data/` | `HouseholdStore.kt` seam, `SyncedHouseholdStore.kt`, `FirestoreMappers.kt` |
| `app/src/main/kotlin/app/teil/ui/` | `TeilApp.kt` (adaptive `<600dp` bar / `>=600dp` rail), `TeilViewModel.kt`, `screens/`, `sheets/TeilSheetHost.kt`, `components/`, `theme/` |
| `app/src/main/kotlin/app/teil/widget/` | `NextUpWidget.kt`, `QuickLogWidget.kt`, `WidgetPreviews.kt` |
| `app/src/main/kotlin/app/teil/MainActivity.kt` | Edge-to-edge host, intent extras, `onResume()` dispatches `RefreshDueRounds` |
| `firestore.rules` | Authoritative schema, privacy, immutability, QR-join, and proposal rules |

**Toolchain versions** (`app/build.gradle.kts`, `domain/build.gradle.kts`, `gradle/libs.versions.toml`): Kotlin `2.3.20`, AGP `9.0.1`, `jvmToolchain(17)`, `compileSdk = 37`, `targetSdk = 37`, `minSdk = 31`, Compose BOM `2026.03.01`, Glance `1.2.0`, Firebase BOM `35.2.0`.

## 3. Non-Obvious Invariants & Traps

- **Pure Kotlin `:domain`:** [domain/build.gradle.kts](domain/build.gradle.kts) allows only `kotlinx-serialization-json` (plus `junit` in tests). Never add Android, Compose, or Firebase imports to `:domain`. Keep state transitions deterministic by passing `nowMs` and `nextId` into `HouseholdEngine.reduce`.
- **Silent Firestore rejection trap:** `SyncedHouseholdStore.pushActionToFirestore` wraps all remote writes in `runCatching { ... }.onFailure { Log.w(TAG, ...) }` ([SyncedHouseholdStore.kt](app/src/main/kotlin/app/teil/data/SyncedHouseholdStore.kt#L518-L767)). A rule mismatch fails silently at runtime while the local UI still looks updated. Whenever you touch a write or schema field:
  1. Match [firestore.rules](firestore.rules) field names, types, list/string bounds, and `affectedKeys()` exactly (e.g. proposal resolution may only touch `status`, `resolvedByUid`, `updatedAtEpochMs`).
  2. Respect immutable fields (`createdAtEpochMs` on households/proposals, `uid` on members, `createdByUid` on chores, `choreId` on rounds, `authorUid` on contributions, `proposedByUid` on proposals). Use `FirestoreMappers.choreUpdateMap` (omits `createdByUid`) for updates and restores; use `choreMap` only for creates.
  3. **Use sentinel values, never `null`:** `""` for optional strings (`claimedByUid`, `invitedTogetherByUid`, `choreId`, `resolvedByUid`, `proposedWeight`, `lastJoinCode`), `-1` for unset `proposedIntervalDays` (`0` means as-needed), `false` for `changesSteps`, `0L` for unset timestamps (`pausedSinceEpochMs`, `capacityChangedAtEpochMs`, `readySinceEpochMs`).
  4. Never write `null` for optional proposal fields (`proposedWeight`, `proposedIntervalDays`, `changesSteps`); rules accept either omitted (legacy 11-field docs) or typed sentinel values.
  5. Test rule changes with `npm --prefix firestore-tests test`.
- **No-op identity invariant:** `HouseholdEngine.reduce` returns the exact same `session` instance when `nextState == session.state`, and `promoteDueRounds` returns the exact same `HouseholdState` instance when `!changed` ([HouseholdEngine.kt](domain/src/main/kotlin/app/teil/domain/HouseholdEngine.kt#L129-L181)). Stores rely on `if (updated === session) return` (with the sole exception of `HouseholdAction.InviteTogether` in `SyncedHouseholdStore.dispatch`, line 372) to skip redundant JSON writes and `GlanceAppWidget.updateAll()` loops.
- **UI test & debug helpers:**
  - `HouseholdStore.resetForTesting(initialState)` resets state in-process and enters local test mode so `MainActivity` tests bypass Firebase onboarding ([TeilEndToEndJourneysTest.kt](app/src/androidTest/kotlin/app/teil/TeilEndToEndJourneysTest.kt#L42-L48)).
  - Use [TeilRobot](app/src/androidTest/kotlin/app/teil/TeilRobot.kt) for semantic, string-resource-based interactions instead of hardcoded copy.
  - When a `ModalBottomSheet` is open over a list containing identical chore text, scope Compose selectors with `hasAnyAncestor(isDialog())`.
  - Launch helpers in [MainActivity.kt](app/src/main/kotlin/app/teil/MainActivity.kt#L20-L26):
    `--es teil_tab now|rounds|ledger|household` and `--es teil_sheet log|capacity|round`.
- **Snackbar & `Undo` coverage:** `TeilAppContent.dispatch` maps domain actions to snackbars and `Undo`. Only actions listed in `recordUndo` ([HouseholdEngine.kt](domain/src/main/kotlin/app/teil/domain/HouseholdEngine.kt#L131-L146)) push onto `undoStack` (depth 12).
- **Widget refresh:** `NextUpWidget` dispatches `RefreshDueRounds` inside `provideGlance` and both widgets re-render via `persistAndRefreshWidgets`. Keep `NextUpWidget` and `QuickLogWidget` aligned with `HouseholdStore` actions.

## 4. Verification Commands

Run these before finishing any change (add/update targeted tests for changed logic):

```bash
# 1. Domain tests, app unit tests, debug APK, and androidTest compilation
./gradlew :domain:test :app:testDebugUnitTest :app:assembleDebug :app:compileDebugAndroidTestKotlin --console=plain

# 2. Automated Firestore security rules emulator tests (requires Node.js + Java 25+)
npm --prefix firestore-tests test

# 3. Instrumented E2E UI tests (requires authorized API 31+ device/emulator)
./gradlew :app:connectedDebugAndroidTest --console=plain

# 4. If editing .github/workflows/*.yml, verify the GitHub Actions lockfile
gh actions-lock --verify
```

For contributor Firebase setup and first-time `npm --prefix firestore-tests ci`, see [CONTRIBUTING.md](CONTRIBUTING.md).

## 5. Implemented vs. Planned Status Matrix

Reconciles [PRODUCT.md](PRODUCT.md) and [docs/PRD.md](docs/PRD.md) against the live codebase.

### Shipped

| Area | Status in codebase |
|---|---|
| Local-first store & sync | `SyncedHouseholdStore` + `teil_household_v1.json` cache + Firestore EU sync with persistent offline cache, Anonymous Auth, `SyncStatus` indicator, JSON export via share sheet (`ACTION_SEND`). |
| Onboarding, invite & recovery | Create/join household, single-use proof-of-possession QR invite (`InviteLinkCodec`, ZXing generation, Play Services code scanner, rotate code), optional email/password linking & sign-in recovery, offline preview entry/exit, leave household (deletes own `privateCosts` + `members` and removes self from `memberUids`). |
| Core screens & adaptive nav | `Now`, `Rounds`, `Ledger`, `Household` with `<600dp` `NavigationBar` / `>=600dp` `NavigationRail`, dark theme (`Olympic Night Navy`), `SensoryProfile` (`CALM` / `BALANCED` / `LIVELY`), `rememberReduceMotion`, completion sweep, `Undo` snackbars. |
| Chores, rounds & recurrence | Add chore, list/detail/edit/archive chores with `Undo`, `UPCOMING` recurrence (`intervalDays` after completion + as-needed), automatic `RefreshDueRounds` promotion on resume, claim/release/pass/skip/outside-help, `FocusMode` step-by-step sheet. |
| Logging & fairness | `QuickLogSheet` (`Chore` / `Ad-hoc` S/M/L / `Notice` as-needed round), joint contributions ("we did this together"), own-entry delete with confirmation + `Undo`, soft decaying `TiltBand` + un-totalled partner work list, private cost reaction banner (`EASY`/`OKAY`/`DRAINING`) backed by owner-only `privateCosts/{uid}`. |
| Agreements & capacity | `Capacity` (`FULL`/`LOW`/`PAUSED`, low auto-switches sensory to `CALM`, sustained-capacity notice at `>=10` days), visible hard limits editor, `Household pause` toggle, async proposals including `CHORE_CHANGE` (weight/cadence/steps applied on Agree; self-approval blocked; legacy 11-field docs supported). |
| Widgets | 2 Material You Glance widgets: `NextUpWidget` (Done / Pass) and `QuickLogWidget` (3 one-tap chore tiles + Orange "Other" pill deep-linking to `teil_sheet=log`). |
| Automated tests | `:domain:test` (`HouseholdEngineTest`, `TiltCalculatorTest`, `InviteLinkCodecTest`), `:app:testDebugUnitTest` (`FirestoreMappersTest`, `HouseholdStoreTest`), `androidTest` (`TeilEndToEndJourneysTest`, `TeilAdaptiveAndStateTest`), and `firestore-tests` emulator suite. |

### Planned / Known Gaps

| Item | Current state / gap |
|---|---|
| Guided `Check-in` sheet | Static 3-step prompt sheet ([CheckInSheetContent.kt](app/src/main/kotlin/app/teil/ui/sheets/CheckInSheetContent.kt)); does not yet dynamically pull pending proposals, hard-limit weights, sustained capacity gaps, or lopsided patterns. |
| Notifications & FCM | `NotificationPreset` enum exists on `HouseholdState`, but no FCM integration, push channels, quiet hours, or notification preset UI exist yet. |
| Additional widgets & QS tile | No Quick Settings capacity tile, no `My rounds` widget, no `Household` widget (only `NextUpWidget` and `QuickLogWidget` ship). |
| Rename / share / JSON import UI | No UI for renaming the household or a member, editing agreed `shareRatio` via proposal, opting into cross-member totals, or importing exported JSON. |
| Cost sharing & double-log check | `Chore.shareCostWithHousehold` exists in `:domain` only (no toggle/sync). No double-log detection check yet. |
| Cost reaction key bug | `HouseholdEngine.recordCostReaction` ([HouseholdEngine.kt](domain/src/main/kotlin/app/teil/domain/HouseholdEngine.kt#L327-L336)) matches by `chore.name` (`pendingCostReactionRoundTitle`) instead of `chore.id`; duplicate chore names collide. |
| `InviteTogether` in local preview | `HouseholdEngine.inviteTogether` ([HouseholdEngine.kt](domain/src/main/kotlin/app/teil/domain/HouseholdEngine.kt#L745-L750)) is a no-op locally; it only shows the banner on the partner's phone via Firestore `invitedTogetherByUid`. |
| Undo of chore archive vs. proposals | `SyncedHouseholdStore` `Undo` ([SyncedHouseholdStore.kt](app/src/main/kotlin/app/teil/data/SyncedHouseholdStore.kt#L743-L763)) restores the archived chore and rounds, but cannot restore proposals that were marked `DISMISSED` in Firestore (`firestore.rules` blocks reopening resolved proposals). |
| Multi-member tilt & `passedByUids` | `TiltCalculator` only compares `members[0]` and `members[1]`. `SyncedHouseholdStore` passes `listOf(uid)` to `passedByUids` on `PassRound` (overwriting prior passers instead of unioning). |
| Later / out-of-v1 items | Alexa (inbound only), calendar as capacity input, German localization, fixed-date chores, iOS via KMP. |
