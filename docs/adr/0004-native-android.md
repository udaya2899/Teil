# Native Android (Kotlin, Compose, Glance), Android-only for v1

Both target members use Android, and very high-quality home-screen widgets are a core requirement — for ADHD users an always-visible, non-demanding widget is a primary interface, not an extra. Android widgets must be written natively (Glance/RemoteViews) regardless of app framework, so cross-platform frameworks (Flutter, React Native) would add a second stack without removing native work. We build natively in Kotlin with Jetpack Compose and Glance.

## Consequences

- Domain logic (ledger, tilt, suggestions) lives in pure Kotlin modules with no Android dependencies, keeping a later iOS port via Kotlin Multiplatform possible without paying for it now.
