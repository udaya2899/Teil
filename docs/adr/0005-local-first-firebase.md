# Local-first, synced via Firebase

Each phone holds the full household state and applies every action locally first, so widgets update instantly and the app works offline; changes sync in the background through Firestore (EU region). Identity uses Firebase anonymous auth, with members joining a household by scanning a QR invite — no passwords or Google accounts for members. Push (digests, invitations) uses FCM.

## Considered Options

- **Cloudflare Worker + Durable Object per household** — cleaner data ownership, but we'd hand-write sync; rejected to spend effort on widgets and UX instead.
- **Serverless LAN sync** — rejected: no invitations or digests while a member is away from home.

## Consequences

- Phones need Google Play Services (FCM). Reinstall/reset loses an anonymous identity unless the member has linked an email.
- Because the ledger is mostly append-only, migrating off Firebase later stays feasible.
