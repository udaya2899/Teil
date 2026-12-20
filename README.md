# Teil

A calm, shame-free Android app for sharing household chores between two adults.

Teil keeps a shared record of physical and cognitive chores and suggests what to pick up next based on each person's energy and personal strengths — without scoreboards, overdue stamps, streaks, or red warning badges.

## How it works

- **Roughly level, never a scoreboard:** Fairness is shown as a soft, decaying tilt rather than points or debt.
- **Shared weight, private cost:** The household agrees on how heavy a chore is, while quick reactions after finishing (`Easy` / `Okay` / `Draining`) stay private to you and only guide your suggestions.
- **Capacity-aware:** Switch between `Full`, `Low`, and `Paused` capacity anytime with no explanation required. Lower capacity makes Teil quieter.
- **Local-first sync:** Every action saves locally first (so the app and home-screen widgets update instantly, even offline) and syncs in the background through Cloud Firestore (`eur3`).
- **No passwords required:** Uses Firebase Anonymous Auth and a QR invite to link phones, with optional email linking for reinstall recovery.

## Setting up on two phones

1. Download [`teil-latest.apk`](https://github.com/udaya2899/Teil/releases/tag/latest) (rolling `HEAD` build, updated on each push to `main`) or build locally (`app/build/outputs/apk/release/app-release.apk`), and install it on both Android phones (Android 12+).
2. **Phone 1:** Open Teil → **Start** → enter your name and household name → **Start household**.
3. On Phone 1, open the **Household** tab and tap **Invite partner (QR)**.
4. **Phone 2:** Open Teil → **Join** → enter your name → tap **Scan partner's QR** (or paste the invite link) → **Join household**.
5. *(Optional)* Under **Household → Sync & backup**, link an email on each phone if you want to restore your membership after a phone reset.

## Project structure

- `domain/` — Pure Kotlin domain models, tilt calculator, suggestion engine, and invite codec (no Android dependencies).
- `app/` — Jetpack Compose UI, Glance home-screen widgets (`Next up` and `Quick log`), and local-first Firestore sync (`SyncedHouseholdStore`).
- `firestore.rules` — Cloud Firestore Security Rules enforcing household isolation, private per-member costs, author-only contribution edits, and non-self-approvable proposals.
- `docs/` — [PRD](docs/PRD.md), [architecture decision records](docs/adr/), and [research notes](docs/research.md).
- [AGENTS.md](AGENTS.md) — Architecture, invariants, traps, and implemented-vs-planned status for contributors and agents.
- [CONTRIBUTING.md](CONTRIBUTING.md) — Local environment setup, tests, debugging helpers, and optional dev Firebase setup.
- [CONTEXT.md](CONTEXT.md) — Fixed domain vocabulary.
- [DESIGN.md](DESIGN.md) — Munich '72 visual design system and typography rules.

## Building and testing

Requires JDK 17 (`jvmToolchain(17)`), Android SDK API 37 (`compileSdk = 37`, `minSdk = 31`) configured via `ANDROID_HOME` or a git-ignored `local.properties` (`sdk.dir=...`), and Node.js for Firestore rules tests (emulator requires Java 25+).

```bash
# Run pure-Kotlin domain tests and Android unit tests
./gradlew :domain:test :app:testDebugUnitTest

# Run Firestore security rules emulator tests
npm --prefix firestore-tests test

# Run instrumented end-to-end UI tests (requires an authorized device or emulator, API 31+)
./gradlew :app:connectedDebugAndroidTest

# Build a signed, R8-minified release APK
./gradlew :app:assembleRelease
```

To sign release builds with a custom keystore instead of the local Android debug key, create a git-ignored `keystore.properties` at the repo root with `storeFile`, `storePassword`, `keyAlias`, and `keyPassword`.

### Firebase project

End users share the hosted multi-tenant Firebase backend (`teil-household-2611`), with each household isolated by [`firestore.rules`](firestore.rules) — no Firebase setup is required to install and use the APK. Local contributions run against offline preview and the Firestore emulator; see [CONTRIBUTING.md](CONTRIBUTING.md) for optional dev/staging or self-hosted Firebase setup.

```bash
npx -y firebase-tools@latest deploy --only firestore
```
