# Contributing to Teil

Thanks for contributing to Teil. Before submitting changes, please read:

- [AGENTS.md](AGENTS.md) — Architecture, data flow, non-obvious invariants, and live implemented-vs-planned status.
- [CONTEXT.md](CONTEXT.md) — Fixed domain vocabulary and terms to avoid.
- [DESIGN.md](DESIGN.md) — Munich '72 visual design system and typography rules.
- [docs/adr/](docs/adr/) — Architecture decision records.

## Prerequisites

- **JDK 17** — Both `:app` and `:domain` configure `jvmToolchain(17)` (with Java 17 source/target compatibility in `app/build.gradle.kts`).
- **Android SDK API 37** (`platforms;android-37.0`) — `app/build.gradle.kts` sets `compileSdk = 37`, `targetSdk = 37`, and `minSdk = 31`. Point Gradle at the SDK using either:
  - the `ANDROID_HOME` environment variable, or
  - a git-ignored `local.properties` file at the repository root containing `sdk.dir=/absolute/path/to/Android/sdk`.
- **Node.js** — Required to install and run the Firestore security rules emulator tests in `firestore-tests/`. (The local Firestore emulator also requires Java 25+.)
- **Authorized Android device or emulator (API 31+)** — Required only for instrumented UI tests (`:app:connectedDebugAndroidTest`).

## Running tests and builds

Most contributions (domain logic, Compose UI, widgets, offline preview, unit/E2E tests, and local Firestore rules emulator tests) require **no Firebase project setup at all**.

### Domain tests, unit tests, debug build, and androidTest compilation

```bash
./gradlew :domain:test :app:testDebugUnitTest :app:assembleDebug :app:compileDebugAndroidTestKotlin --console=plain
```

### Firestore security rules emulator tests

The rules suite runs locally against the Firestore emulator with zero deployment:

```bash
# First-time setup (installs devDependencies from lockfile)
npm --prefix firestore-tests ci

# Run the Firestore rules test suite
npm --prefix firestore-tests test
```

### Instrumented end-to-end tests

```bash
./gradlew :app:connectedDebugAndroidTest --console=plain
```

On Google Play AVDs (and physical devices), make sure you accept the USB debugging prompt so `adb devices` lists your target as `device` rather than `unauthorized`.

### GitHub Actions lockfile

If you add or modify files under `.github/workflows/`, keep readable semver tags in the workflow YAML and update `.github/workflows/actions.lock` using the official `gh actions-lock` extension (never hand-paste commit SHAs):

```bash
# First-time setup
gh extension install github/gh-actions-lock

# Update and verify the lockfile
gh actions-lock
gh actions-lock --verify
```

### Release APK signing

```bash
./gradlew :app:assembleRelease
```

Release builds are R8-minified and resource-shrunk. If no custom keystore is configured, Gradle falls back to the local Android `debug` signing config. To sign with your own keystore, create a git-ignored `keystore.properties` at the repository root:

```properties
storeFile=path/to/your-release.keystore
storePassword=your-store-password
keyAlias=your-key-alias
keyPassword=your-key-password
```

### In-app updates (Firebase Hosting)

On pushes to `main`, CI builds a signed release APK with `VERSION_CODE=$GITHUB_RUN_NUMBER`, computes its SHA-256 checksum, generates `updates/latest.json`, and deploys both files to Firebase Hosting on `teil-household-2611` (`https://teil-household-2611.web.app/updates/latest.json`).

To enable the Hosting deploy in GitHub Actions, add a repository secret named `FIREBASE_SERVICE_ACCOUNT` containing the raw JSON key for a service account on `teil-household-2611` with Firebase Hosting Admin permissions. Without that secret, CI still builds and uploads `teil-latest.apk` and `latest.json` to the rolling GitHub prerelease and skips the Hosting deploy.

## Optional: dev/staging Firebase project (or self-hosting)

End users installing the APK already share the hosted multi-tenant Firebase backend (`teil-household-2611`), with strict per-household isolation enforced by [`firestore.rules`](firestore.rules) (`memberUids` isolation and owner-only `privateCosts/{uid}`). You only need a separate Firebase project if you are testing live two-phone cloud sync, deploying experimental `firestore.rules` without touching production, or explicitly self-hosting:

1. **Create a Firebase project** and add a **Cloud Firestore Standard** database (for example, region `eur3`).
2. **Enable authentication providers** under **Firebase Authentication → Sign-in method**:
   - **Anonymous**
   - **Email/Password**
   (These match `auth.providers` in [`firebase.json`](firebase.json).)
3. **Register an Android app** in the Firebase console with package name `app.teil`. Download its `google-services.json` and replace [`app/google-services.json`](app/google-services.json).
   > **Note:** `app/google-services.json` is tracked in git for the shared backend (`teil-household-2611`). Avoid committing your personal config to shared pull requests.
4. **Target your project** when deploying rules by updating [`.firebaserc`](.firebaserc) (also tracked — avoid committing your project ID to shared PRs) or passing `--project <your-project-id>` to `firebase-tools`.
5. **Deploy Firestore rules and indexes**:
   ```bash
   npx -y firebase-tools@latest deploy --only firestore
   ```
   (Or with an explicit project ID: `npx -y firebase-tools@latest deploy --only firestore --project <your-project-id>`.)

## Debugging and screenshot helpers

`MainActivity` reads two optional string intent extras when launched (see [`MainActivity.kt`](app/src/main/kotlin/app/teil/MainActivity.kt)):

- `--es teil_tab <tab>` — Initial destination: `now` (default), `rounds`, `ledger`, or `household`.
- `--es teil_sheet <sheet>` — Sheet to open on launch: `log` (Quick log), `capacity` (Capacity picker), or `round` (First round).

Example `adb` commands:

```bash
# Launch directly on the Ledger tab
adb shell am start -n app.teil/.MainActivity --es teil_tab ledger

# Launch on the Now tab with the Quick log sheet open
adb shell am start -n app.teil/.MainActivity --es teil_tab now --es teil_sheet log

# Launch with the Capacity or First round sheet open
adb shell am start -n app.teil/.MainActivity --es teil_sheet capacity
adb shell am start -n app.teil/.MainActivity --es teil_sheet round
```

## Before submitting a change

- Double-check your changes against [AGENTS.md](AGENTS.md), [CONTEXT.md](CONTEXT.md), [DESIGN.md](DESIGN.md), and [docs/adr/](docs/adr/).
- Keep copy in `app/src/main/res/values/strings.xml` and preserve the calm, non-scoreboard vocabulary defined in [CONTEXT.md](CONTEXT.md).
- Run the Gradle verification command and `npm --prefix firestore-tests test` before opening a pull request.
