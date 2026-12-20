# Teil

Teil is a household chore-splitting app for neurodivergent households (e.g. ADHD, AuDHD). It keeps a fair, shared record of who did what, and uses each member's personal strengths to suggest who should do what next.

## Domain terms vs. UI copy

The glossary below defines Teil's **internal domain vocabulary** (used in Kotlin models, ADRs, and Firestore). In the **user-facing UI** (`strings.xml`), Teil translates technical terms into plain, everyday English while keeping every anti-shame rule (never `overdue`, `deadline`, `points`, `score`, `owe`, `debt`, `scoreboard`, `streak`, `leaderboard`, `sick mode`, `vacation mode`, or `vote`).

| Domain term | UI copy |
|---|---|
| `Round` | **Ready** (tab/list) / **ready chore** (prose); raising a round → **Needs doing now** / **Add to Ready list** |
| `Ledger` | **Activity** |
| `Contribution` | **entry** / **what you did** |
| `Weight` | **Effort** (`Small / Medium / Large effort`; still never `points` or `score`) |
| `Cost` | **How it felt** (private reaction: `Easy / Okay / Draining`) |
| `Ad-hoc` | **One-off** |
| `Notice` | **Spotted** |
| `Cognitive` | **Mental** (planning, booking, bills, admin) |
| `Proposal` | **Suggested change** |
| `Tilt` | **Roughly even** / **%1$s did more lately** |
| `Release` | **Put back** |
| `Focus mode` | **Step-by-step** |

## Language

### Chores and effort

**Chore**:
The definition of a piece of household work — physical or cognitive (e.g. anticipating needs, booking appointments, admin, meal planning, or keeping Teil's chores current) — what it is, its weight, and how it recurs (on an interval after last completion, or as-needed).
_Avoid_: Task, job, to-do

**Step**:
One part of a chore's optional checklist. Together, a chore's steps are the household's shared definition of "done"; changing them requires every member's agreement.
_Avoid_: Subtask, item, checklist item

**Round**:
One due occurrence of a chore that can be assigned to and completed by a member. Completing a round adds a contribution to the ledger — unless it was done by someone outside the household, in which case it closes with no contribution.
_Avoid_: Task, instance, turn, occurrence

**Due window**:
The period in which a round is ideally done. When it passes, the round becomes "ready when you are" — never "overdue".
_Avoid_: Due date, deadline, overdue

**Weight**:
The household-agreed effort value of a chore — the same for every member. It is what counts in the ledger. Changing it requires every member's agreement.
_Avoid_: Points, score (UI copy uses **Effort**; code/docs use `weight`)

**Cost**:
How draining a specific chore is for a specific member. Personal and used only to decide assignment, never counted in the ledger. Learned gradually from the member's quick reactions after completing rounds; the member can override it. Private to the member by default — hidden from others in the app to avoid judgment, not as a security guarantee; they may choose to share individual costs with the household.
_Avoid_: Difficulty, spoons, personal weight

### Assignment

**Suggestion**:
Teil's non-binding recommendation that a particular member take a round, based on cost, capacity and tilt.
_Avoid_: Assignment, allocation, order

**Claim**:
A member taking ownership of a round. A claimed round stays theirs until completed or released.
_Avoid_: Assignment, booking, lock

**Pass**:
A member declining a suggestion. Free, reason-less, and without penalty.
_Avoid_: Reject, skip, decline

**Skip**:
Closing a round as not needed this time — "not anyone, not now". Any member can skip; it creates no contribution and resets the chore's recurrence. Distinct from a pass ("not me").
_Avoid_: Dismiss, cancel, pass

**Invitation**:
A member's offer for another member to do a round alongside them, at the same time (body doubling). Declining it works like a pass, and it never mentions the tilt.
_Avoid_: Request, challenge, ask

### Fairness

**Contribution**:
A completed piece of work recorded in the ledger — a completed round, ad-hoc work, or noticing and raising an as-needed round. May be shared by several members who did it together, splitting its weight equally. Can be logged after the fact; never requires confirmation by another member. Only the member(s) who made it can edit or delete it.
_Avoid_: Completion, entry, log, check-off

**Ledger**:
The household's record of contributions and their weights, from which fairness between members is derived. Surfaces each member's recent completed work (without totals by default) so effort stays visible to everyone.
_Avoid_: Scoreboard, history, log

**Recap**:
A periodic summary showing a member's own recent contributions alongside an un-totalled list of what other members completed, making invisible work easy to recall without becoming a scoreboard.
_Avoid_: Report, stats, leaderboard, summary score

**Tilt**:
How far the household currently is from level, shown as a gentle direction rather than numbers. Derived from the ledger with older chores counting progressively less, so it reflects recent patterns. Members see the tilt, not each other's totals (unless the household opts in).
_Avoid_: Debt, owing, deficit, score gap

**Share**:
A member's agreed baseline proportion of the household's chore weight (equal by default). Changing it requires every member's agreement. "Level" means each member's recent weight matches their share, adjusted for capacity.
_Avoid_: Quota, split, percentage, allocation

### Members

**Household**:
A group of adults who share chores and one ledger. Typically a couple, but may have any number of members.
_Avoid_: Home, family, group, team

**Member**:
An adult belonging to a household, with equal standing to every other member.
_Avoid_: User, partner, flatmate, participant

**Capacity**:
A member's self-declared current ability to take on chores — full, low, or paused — intended for temporary dips. Lowered capacity reduces what is expected of them without counting against them in the tilt; sustained stretches prompt a check-in to review shares. Visible to the household; no reason required.
_Avoid_: Sick mode, excuse, leave, availability

**Hard limit**:
A chore a member never does (e.g. due to sensory aversion). Teil never suggests it to them. Visible to the household, no reason required, and not counted against them — the member who does it earns its weight as usual.
_Avoid_: Exclusion, boundary, veto, opt-out

**Household pause**:
A period, set by any member, when the whole household is away: no rounds come due, notifications stop, and the tilt is frozen. On return, the backlog is released gradually, most-needed first.
_Avoid_: Vacation mode, holiday, away mode

### Agreements

**Proposal**:
A member's suggested change to something requiring every member's agreement (a weight, share, interval, or chore's steps). Answered asynchronously; expires quietly if not accepted — silence is not consent.
_Avoid_: Request, vote, motion

**Check-in**:
An optional, regular, short guided conversation the household has together, gathering pending proposals, hard-limit weights, sustained capacity gaps, and patterns Teil has noticed. Opens with what went well before adjustments, and may include an optional prompt for expectations outside Teil.
_Avoid_: Meeting, review, retro
