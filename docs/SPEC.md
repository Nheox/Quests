# Quests — Feature Specification v0.7

An open-source, local-first gamified planner for **macOS and Linux desktop**,
inspired by the discontinued LifeRPG. This document is the independent
specification the project builds from. It describes *what* the app does and
*why*, in its own terms.

Changelog from v0.6:

- **Planning is the centre again.** A planner, specified in §7.2: the next seven
  days side by side, the quests without a day beside them, and how full each
  day is. The app opens on it.
- **Upcoming** is the planner as a list, and no longer a place of its own.
  **Standing** is behind the card at the top of the sidebar (§7.2, §7.5).
- **The menu bar is the system's**, on macOS. On Linux the same commands are in
  the palette, the right-click menus and the manual, and not in a bar inside
  the window (§7.4).
- **Undo** also takes back a move to another day. Skills, rewards and items
  cannot be brought back, so deleting one asks first (§7.1).
- **Nothing waits for the disk**: §7.6 says what follows in the background, and
  §8.5 what the packages do about the time it takes to start.
- Motion has two durations instead of three (§7.6).

Changelog from v0.5:

- **Views consolidated** into five that never overlap: Today (overdue shown
  under its own heading), Upcoming, All (list or tree), Reminders, Logbook
  (completed or failed) (§7.2).
- **The sidebar is the app's home ground**: today's progress, Projects (every
  quest with sub-quests), skill levels as filters, and Rewards, Shop and
  Inventory kept as three separate places (§7.2).
- **Delete and fail separated.** A row's remove button deletes, with undo;
  failing is a deliberate act in the quest's pane (§7.1).
- **Draft-first creation.** New quests and sub-quests show every setting before
  anything is written (§7.1).
- **Shop built** with three consumables; their effects are specified (§5.7).
- **Tray no longer deferred**: a native menu that works as a small dashboard
  (§7.4, §8.4).
- **Manual** shipped as a panel on F1, built from `docs/MANUAL.md` (§7.2).
- **Window and login**: first launch fills the screen, later launches remember;
  Open at login is a per-device setting (§7.4).

Changelog from v0.4:

- Written in an impersonal voice throughout; no references to other applications
  or to the author's private setup. The repository is self-contained (§1, §2).
- Build matrix widened to **four targets**: macOS arm64 + x86_64, Linux x86_64 +
  arm64 (§1, §8.5).
- **First-run data folder picker** added; the app no longer assumes `~/Quests/`
  (§1.2, §6.1).
- **Automatic ordering** promoted to a core commitment, with a defined priority
  score (§3, §5.6).
- **The Room** added: a grid-based space furnished with reward-point purchases.
  Absorbs the "map" idea; replaces it (§7.3, §7.5).
- **Consumables with effects** added, under a hard rule: *nothing may alter XP*
  (§5.7).
- §6 rewritten in plain language with a worked example (§6.2–§6.6).
- Onboarding dropped in favour of a manual (§7.3). Tray deferred (§7.4, §8.4).
- **Launch "Standing" screen** with activity heatmap replaces the digest
  notification (§7.5).
- §8.1 now argues the **language choice** explicitly instead of asserting it.
- §8.6 (known risks) rewritten against current facts; the global-hotkey problem
  now has a solution that works everywhere, and the portal route is no longer
  believed to be blocked.
- Localisation reduced to English only. Spanish dropped.

Status: draft. Items marked **[decide]** still need a decision.

---

## 1. Decisions settled

| Question | Decision | Why |
|---|---|---|
| **Name** | **Quests** | Clear and easy to type. Known trade-off: poor discoverability against games and VR hardware — accepted. |
| **Platforms** | macOS and Linux desktop, **arm64 and x86_64 on both**. Windows is unsupported but will run from the same JVM target. | A desktop tracker suits deep-focus work, where the phone is deliberately out of reach. Intel Macs are still in active use and are explicitly supported (§8.5). |
| **Android / iOS** | Not in scope. Architecture stays multiplatform-ready, so adding `androidTarget()` later is a target declaration, not a rewrite. | Direct consequence of the above. |
| **Stack** | Kotlin + Compose Multiplatform, desktop (JVM) target. The alternatives were weighed, not assumed — see §8.1. | One language end to end; fastest path to a working app for a solo author; door left open. |
| **Licence** | **GPLv3** | Keeps improvements open. Sole copyright holder, so revisitable until outside contributors arrive. |
| **Revenue** | None. Donations only (Liberapay / GitHub Sponsors). | Removes the need for a server, accounts, a privacy policy, and any liability for user data. |
| **In-app purchases** | None, ever. The in-app shop spends **reward points only** — a currency earned by completing quests. No real money crosses the app. | §7.3. |
| **Distribution** | **Linux:** `.deb` (x86_64, arm64) on GitHub Releases *and* Flathub (both arches). **macOS:** `.dmg` for arm64 and x86_64 on GitHub Releases, signed and notarised if a Developer ID is available (§8.5). | `.deb` is free from the Compose plugin and unconfined; Flathub reaches every other distribution with one package. |
| **Sync** | Plain files in a folder the user chooses; bring your own sync. No server, ever. | Follows from donations-only. See §6. |
| **Storage** | Append-only JSONL event logs are the source of truth. No database in v1. | Makes conflict-free sync possible and gives undo and history for free. |
| **Data location** | **Asked on first run**, with a sensible default offered. Changeable later in Settings. | The sync folder is the user's, not the app's. See §1.2. |
| **Localisation** | English only. Strings externalised so a translation is possible later without refactoring. | One maintainer, one language, no half-translated UI. |

### 1.1 Identifiers

```
repo         github.com/<owner>/quests
binary       quests
app ID       io.github.<owner>.Quests      # Flathub ID and .desktop basename
package      io.github.<owner>.quests
config       $XDG_CONFIG_HOME/quests/     (Linux)
             ~/Library/Application Support/Quests/   (macOS)
```

The app ID must be reverse-DNS and must be backed by an **installed `.desktop`
file** — this is not cosmetic, see §8.6. Still to verify before first release:
GitHub repository name, Flathub app ID availability, a brief trademark glance.

### 1.2 First run

On first launch the app asks one question: **where should the data live?**

- A folder picker, with a default offered (`~/Quests`) and a one-line
  explanation that this folder can be placed inside any sync tool's folder.
- The chosen path, the device ID and the device's display name are written to
  the **config directory** (above), which is deliberately *outside* the data
  folder and is never synced.
- Changing the location later moves the device's own log and snapshots and
  rewrites the config. No other device is affected, because no device owns
  another device's files (§6.3).

Nothing else is asked. There is no tour, no sample data, no account.

---

## 2. Provenance and licensing posture

**Derived from.** A factual inventory of the original application's resource
*name table* (extracted from `resources.arsc`), plus publicly available
write-ups and reviews describing its behaviour.

**Deliberately not used.** No decompiled source (`smali`) was read. No layout
XML, drawable, icon, sound, or user-facing string from the original was copied
or consulted for wording. No XP, level, or cost formula from the original is
known to this project, and none is reproduced.

**Rules for the build:**

- All strings written fresh. No phrase lifted from the original.
- All icons and artwork original or permissively licensed, with attribution
  recorded in `NOTICE` (§7.3 lists the approved sources).
- All balance numbers designed from first principles — see §5.
- Nothing from the original APK in the repository, **including commit history**.
- Application name, icon and branding entirely original.
- No balance constant copied from any commercial game, for the reasons in §5.0.

---

## 3. Core concept

The user maintains a list of real-life quests. Each carries subjective ratings
of how hard, how frightening, and how urgent it is. Completing a quest grants
experience to the skills it is linked to, plus a spendable currency. Skills
level up over time, producing a profile of what the user actually did rather
than what they intended to do.

Five design commitments distinguish this from a generic to-do app:

1. **Fear is a first-class dimension**, separate from difficulty. A two-minute
   phone call can be terrifying; a four-hour spreadsheet can be trivial but
   dull. Tracking fear separately lets the app reward emotional difficulty,
   which is where procrastination actually lives.
2. **Failure is an explicit outcome.** A quest can be *failed*, not merely left
   undone. This keeps the record honest and lets the app reason about patterns.
3. **The list orders itself.** The user rates a quest once; the app decides what
   rises. Manual ordering exists as an override, not as the daily mechanism —
   a list that must be hand-sorted stops being sorted within a week. The
   priority score is defined, documented and visible (§5.6).
4. **The user owns the files.** Plain text on disk, in a folder they choose,
   readable without the app. No account, no server, no telemetry.
5. **Keyboard first.** This is a desktop app, not a phone app in a bigger
   window. Everything reachable without the mouse, and every shortcut visible
   where its action is (§7.4).

---

## 4. Domain model

```
Quest
  id, title, notes
  difficulty   : enum  (7 levels, §5.1)
  fear         : enum  (5 levels)
  urgency      : enum  (5 levels)
  estimatedDuration : Duration?
  dueAt        : Instant?          // date, optionally with time
  repetition   : Repetition?
  parentId     : Quest.id?         // hierarchy
  manualOrder  : Int?              // null unless the user has pinned it
  state        : OPEN | DONE | FAILED
  completedAt, lastWorkedAt : Instant?
  rewardBonus  : Int?              // optional hand-set extra, §7.2
  skillIds     : Set<Skill.id>     // many-to-many
  // xp, rewardPoints and priority are DERIVED, never stored (§5)

Skill
  id, name, category?, icon, notes
  totalXp : Long                   // level is derived, never stored

Reward                             // a real-life treat the user defines
  id, name, icon, cost : Int
  costIncrement : Int?             // escalating price...
  incrementEvery : Int?            // ...after every N claims
  claimCount, lastClaimedAt

ShopItem                           // app-side purchases: consumables, furniture
  id, name, icon, cost : Int
  kind   : CONSUMABLE | FURNITURE
  effect : ConsumableEffect?       // §5.7, null for furniture
  footprint : GridSize?            // furniture only

InventoryItem
  id, shopItemId?, name, icon, quantity : Int
  consumable : Bool
  activeUntil, lastUsedAt : Instant?

RoomPlacement                      // §7.5
  id, shopItemId, x : Int, y : Int, rotation : Int

ScratchpadEntry                    // lightweight checklist
  id, questId?, text, done
  // promotable into a full Quest

Profile
  displayName, avatar
  rewardPointBalance : Int
  energyMode : MANUAL | WAKING_HOURS
  wakeTime, sleepTime
  manualEnergy : Int?
  roomSize : GridSize
```

Total XP is the stored truth and level is computed, so curve changes are
non-destructive. The same holds for XP per quest, reward points and priority:
they are functions of the quest's ratings, recomputed on read. Changing a
formula never requires migrating data.

---

## 5. Balance design

### 5.0 Where these numbers come from

They are this project's own invention, designed from first principles and
sanity-checked for pacing. **No constant is taken from a published game**, and
none should be, for two reasons.

*Practical.* A game's curve is tuned for a world where the designer controls the
supply of tasks. A classic MMO curve where the top level costs tens of millions
of points assumes thousands of hours of farmable content. Here the supply of
quests is whatever life produces — a few a day. Transplanting a grind curve
makes every level past the first handful unreachable, and the progression stops
meaning anything.

*Provenance.* §2 commits to balance designed from scratch. Lifting a table from
a wiki undercuts that commitment for no gain, and wiki text is typically
published under a share-alike licence whose terms are a needless entanglement
for a GPLv3 codebase. (A formula, as a fact, is not the issue; the inventory of
someone else's tuning work is.)

What *was* borrowed is shape, not value: a gently superlinear level curve, a
multiplicative rather than additive difficulty scale, and diminishing returns on
duration. Those are conventions, not anyone's property.

**Pacing check.** A user completing roughly five quests a day at an average of
15 XP, spread across three skills, earns about 25 XP per skill per day, which
reaches **level 17 in a skill after a year** on the curve in §5.3. Fast enough
to feel like progress, slow enough that level 30 means something. All numbers
remain starting points for play-testing.

### 5.1 Rating scales

**Difficulty** (7): Trivial, Very Low, Low, Moderate, High, Very High, Extreme.
**Fear** (5): None, Mild, Moderate, Strong, Severe.
**Urgency** (5): Whenever, Low, Normal, High, Critical.

### 5.2 XP formula

```
baseXp      = 10
difficultyM = [0.5, 0.75, 1.0, 1.5, 2.25, 3.5, 5.0]       // by difficulty index
fearBonus   = [1.00, 1.10, 1.25, 1.45, 1.70]              // by fear index
durationF   = clamp(sqrt(estimatedMinutes / 30), 0.5, 4.0) // 1.0 at 30 min

xp = round(baseXp × difficultyM × fearBonus × durationF)
```

Distributed evenly across linked skills; with none linked it counts toward
overall progress only.

**Urgency deliberately does not affect XP.** Paying more for urgent work rewards
leaving things until they are urgent. Urgency drives ordering (§5.6) and the
suggester instead.

### 5.3 Level curve

```
xpForLevel(n) = round(100 × n^1.6)      // cumulative
// L2 at 303, L5 at 1210, L10 at 3981, L20 at 12_379, L50 at 56_234
```

### 5.4 Energy

Energy is a **vitality bar that drains across the waking day** — full at wake
time, low by sleep time — not a resource the user spends.

- **Waking hours** (default): decays from 100 at wake time to 20 at sleep time
  on a gentle curve; near zero during sleeping hours.
- **Manual**: the user sets 0–100 directly, for days that do not match the
  schedule.

Energy **never changes XP or reward points**. It feeds the suggester (§7.4) and
the energy bar only. Keeping it out of the reward maths avoids punishing someone
for working while tired.

### 5.5 Reward points

```
rewardPoints = round(2 × difficultyM × durationF) + (rewardBonus ?: 0)
```

Fear is excluded, so points are earned more flatly than XP and the economy stays
legible. `rewardBonus` lets a specific quest carry a hand-set premium when the
formula does not capture its worth; it is optional and usually empty.

Failing a quest costs nothing. It records the failure and nothing else —
no point penalty, ever. A tracker that fines the user for honesty gets lied to.

### 5.6 Priority score (automatic ordering)

The default order of every quest list, and of a day in the planner once its
timed quests have come first (§7.2). Recomputed on read; never stored.

```
urgencyW = [0, 1, 2, 4, 7]              // Whenever … Critical
fearW    = [0, 0.4, 0.9, 1.5, 2.2]      // None … Severe
dueW:
  overdue       → 6 + min(daysOverdue, 10) × 0.4
  due today     → 5
  due tomorrow  → 3
  due ≤ 3 days  → 2
  due ≤ 7 days  → 1
  later or none → 0
ageW     = min(daysSinceCreated × 0.05, 3.0)

priority = urgencyW + dueW + fearW + ageW
```

Three deliberate choices:

- **Fear pushes a quest up, not down.** Surfacing the avoided thing is the
  reason this app exists. The suggester (§7.4) is where fear gets tempered by
  how much is left in the tank; the list itself does not flinch.
- **Age is a slow ramp with a ceiling.** Something created three months ago and
  never touched drifts upward until it is dealt with or deleted, but it can
  never outrank a genuine emergency.
- **Difficulty is absent.** It breaks ties only — among equal priorities, the
  shorter quest comes first, so a list opens with something finishable.

`manualOrder`, when set, pins a quest within its sibling group and the score is
ignored for it. Pinning is explicit and shown with a marker; "clear manual
order" is one keystroke.

### 5.7 Consumables and boosters

Purchasable with reward points, held in the inventory, used from a quest or the
Standing screen.

```
ConsumableEffect =
  ENERGY_NUDGE(delta: Int, minutes: Int)      // e.g. +20 for 120 min
  POINT_MULTIPLIER(factor: Float, minutes: Int)
  REROLL                                      // a fresh draw from the suggester
  STREAK_SHIELD                               // protects one skill streak for a day
  ROOM_EXPANSION(blocks: Int)                 // §7.5
```

**Shipped stock** (built in, so the catalogue needs no events of its own):

| Item | Cost | Effect |
|---|---|---|
| Coffee | 12 | `ENERGY_NUDGE(+20, 120 min)` |
| Point booster | 40 | `POINT_MULTIPLIER(2, 120 min)`, applied when a quest is completed and written into its completion event |
| Fresh draw | 5 | `REROLL`: the current three suggestions step aside |

**One hard rule: no item, ever, alters XP.** XP is the record of what was
actually done, and a record that can be inflated is not a record — the fear log
and the trend charts both become decorative the moment XP can be bought.
Boosters therefore pay out in **reward points**, which are openly fictional and
exist to be spent. A "double points for the next two hours" item is a fine
motivator; a "double XP" item quietly destroys the data the app exists to
produce.

`ENERGY_NUDGE` is honest for the same reason in reverse: energy is a *hint* to
the suggester, not a record, so nudging it only changes what the app offers next
— which is exactly what someone reaching for a coffee is doing anyway.

---

## 6. Sync and storage architecture

This section is the part of the design that is least like a normal app, so it is
written out in full.

### 6.1 The shape

The user picks a folder (§1.2). Everything lives there as plain text. The app
holds no authoritative state of its own — on launch it reads the folder and
rebuilds everything in memory from it.

```
<chosen folder>/
  events-macbook.jsonl             # one log per device, append-only
  events-desktop.jsonl
  snapshots/
    macbook-00042.json             # periodic checkpoints
  export/
    quests.md                      # generated human-readable snapshot
    quests.ics                     # optional calendar feed (§7.5)
```

The user syncs that folder with whatever they already use — Syncthing, Git,
Nextcloud, OneDrive, Dropbox, iCloud Drive. Quests itself never touches a
network.

### 6.2 Why a log instead of a database

Most apps store the *current state*: one row per quest, updated in place. This
app stores the *history* instead: a line of text for every single thing that
ever happened.

```jsonc
{"ts":"…","hlc":"…","device":"macbook","type":"QuestCreated",
 "id":"q_01H…","title":"Write methods section","difficulty":"HIGH","fear":"STRONG"}
{"ts":"…","hlc":"…","device":"macbook","type":"QuestEdited","id":"q_01H…","fear":"MILD"}
{"ts":"…","hlc":"…","device":"macbook","type":"QuestCompleted","id":"q_01H…"}
```

Reading those three lines in order tells you the quest exists, that its fear
rating was lowered, and that it is done. That is the whole trick. Three things
fall out of it for free:

- **Undo** is just ignoring the last line.
- **History** ("when did I stop being scared of this?") is already recorded.
- **Merging two devices** becomes possible, which is the next section.

The price is that the log grows forever, which §6.6 handles.

### 6.3 Why one log per device

This is the single most important design decision in the sync model.

A tool like Dropbox or OneDrive cannot merge two files. If a laptop and a
desktop both edit `quests.json` while offline, the sync tool has to pick a
winner, and the loser becomes `quests (conflicted copy).json`. The data is not
lost but it is not merged either, and someone has to sort it out by hand. This
is the normal, well-known failure mode of file-synced note apps.

Quests sidesteps it entirely: **each device writes only to its own file, and
never to anyone else's.** The laptop appends to `events-macbook.jsonl`. The
desktop appends to `events-desktop.jsonl`. No file is ever written by two
devices, so no sync tool ever sees a concurrent write, so there is nothing to
conflict.

Each device *reads* every log it can see, and merges them in memory. The merge
is the app's job, where it can be done properly, rather than the sync tool's
job, where it cannot be done at all.

### 6.4 Ordering events from different devices

Merging two logs means putting their lines in order, and clocks cannot be
trusted to do that: a laptop's clock can easily be a few minutes off, which is
enough to make an older edit look newer.

So every event carries a **hybrid logical clock** (HLC) alongside its wall-clock
timestamp. An HLC is a timestamp with a counter attached, and a rule: whenever a
device sees an event from another device, it drags its own clock forward to at
least match. The effect is that if event B was written on a device that had
already seen event A, then B always sorts after A — regardless of what the two
clocks say.

Where two devices genuinely edited the same field while neither could see the
other, the later HLC wins, field by field. Lowering the fear rating on the
laptop and changing the title on the desktop both survive; two different titles
resolve to one of them, deterministically, on every device.

Deletions are recorded as **tombstones** — a "this was deleted" event — never as
removing a line. Removing lines would reintroduce exactly the conflicts this
design avoids.

### 6.5 Projection

"Projection" is the step that turns the merged event stream into the state the
UI draws: replaying every event in HLC order into in-memory objects.

No database in v1. For a personal quest list — thousands of quests, tens of
thousands of events — a full replay takes well under a second, and it happens
once at launch ([measured](ARCHITECTURE.md#performance)). A persisted index
(SQLDelight) is added **only** if replay measurably stops being fast enough, and
the event log stays the source of truth either way.

The test that protects all of this is in §8.7: given the same logs, the
projection must come out identical every single time, regardless of what order
the files were read in.

### 6.6 Compaction

Logs grow forever otherwise. Periodically, each device writes a **snapshot** —
"here is the state as of event N" — into `snapshots/`, then truncates its own
log behind that point. On the next launch, loading means reading the newest
snapshot plus whatever events came after it.

Because a device only ever compacts *its own* log, this needs no coordination
and cannot race another device. A snapshot holds what this device wrote, so
lines the app could not read, and lines another device signed (a log copied to a
new computer has them), stay in the log. Deferred until after M1; the log is
small until the app has been used for months.

### 6.7 Note on specific sync tools

The architecture is indifferent, but the documentation is not:

- **Syncthing** is the recommended default: continuous, no cloud, no quota,
  available on both target platforms.
- **Git** works well and gives a second layer of history, but requires manual
  commits or a timer.
- **OneDrive** is widely used and is fully supported on macOS. On Linux there is
  no official client, so the setup guide points at the community `onedrive`
  daemon or rclone, and says so plainly rather than pretending otherwise.
- **Files-on-demand caveat:** OneDrive and iCloud Drive can leave a file as a
  placeholder that is downloaded on first read. The log reader must therefore
  treat "file present but unreadable or zero-length" as *not yet available*,
  skip it, and retry — never as "that device has no events", which would make a
  device's history appear to vanish. This is a correctness requirement, not a
  nicety.

---

## 7. Feature inventory

### 7.1 Quest management

Create, edit, duplicate, delete. Complete, fail, reopen.

**Creating is draft-first.** A new quest opens with every setting visible and
nothing is written until it is confirmed; closing the draft leaves no trace.
Adding a sub-quest uses the same draft, already linked to its parent, so a
quest can never collect empty children.

**Deleting and failing are different acts.** Deleting removes the quest and its
sub-quests. Failing is a verdict on the quest, recorded in its history. Each has
its own key and its own place in the quest's menu; only failing has a button,
beside *Complete* in the quest's details.

**Undo takes back the last of them**, be it one quest or twenty: completing,
failing, deleting, moving to another day, moving in the tree, skipping to the
next repetition, claiming a reward. Skills, rewards and things in the inventory
have no way back, so deleting one of those asks first and says what goes with it.

**A quest holds** difficulty, fear and urgency; an estimated duration; a due
date, optionally with a time; free-text notes with Markdown; any number of
skills, assignable across a selection; and its place in the hierarchy: break
into sub-quests, re-parent, promote to top level, export a branch. Reschedule
shortcuts (today, tomorrow, +1 week, +1 month, next repetition, pick a day, no
day). Finishing, moving, rating and deleting work on a whole selection as well.
Search. Pick a random open quest. Copy a quest as text.

**Repetition**, in plain terms: a repeating quest is one that comes back. Mark
it done and it does not disappear — the app immediately creates the next
occurrence with the due date moved forward by the chosen interval, and keeps the
completed one in the history. "Water the plants, every 3 days" means that
finishing today's instance schedules one for Thursday. Supported intervals:
hourly, daily, weekly, monthly, yearly, and "every N" of each. Only the *next*
occurrence exists at any time; the app never generates a year of rows in advance.

**Ordering.** Automatic by default (§5.6), with sort overrides available per
view: name, created, updated, due date, difficulty, fear, urgency, duration, XP,
XP-to-next-level, last worked, date completed, priority, random — each
direction. Manual pinning as an override (§5.6).

### 7.2 The planner, the lists and progression

**The planner** is the app's main surface, and what it opens on. It answers one
question: what goes on which day, and does it fit?

- **Seven days, side by side**, from today on. They roll, rather than follow the
  calendar week, so that on a Friday there is still a week to plan. Earlier
  and later weeks are a page away.
- **Unscheduled quests beside them**, most pressing first. Planning is dragging a
  quest to its day, one or a whole selection, or the same with the keyboard.
- **How full a day is**, as a bar over it: the estimates of its quests against
  eight hours, amber once they come to more. A quest without an estimate counts
  as the 30 minutes its payout already assumes (§5.2), and the total then says
  that it is rough. No work counts twice: a quest without an estimate adds
  nothing when its sub-quests are there to count, or when its parent has an
  estimate that covers it.
- **Within a day**, quests with a time come first, by the clock, and the rest
  follow by priority (§5.6). Late quests wait at the top of today, to be moved one
  by one or all at once. What was finished stays at the foot of its day.
- **Adding is typing**: a line under any day takes the quick-add shorthand (§7.4)
  and stays open for the next.
- A quest's details open beside the week, never over it.

**The lists** each answer one other question:

| List | Holds |
|---|---|
| Upcoming | The planner as one list: open quests dated after today, under day headings |
| Today | Open quests due today or earlier; late ones under an *Overdue* heading |
| All | Every open quest, as a list or as the tree |
| Reminders | Open quests with a reminder still to come |
| Logbook | Finished quests, completed or failed |

Beside a list, until a quest in it is chosen, stand the suggester's picks (§7.4)
and how full the next seven days are.

**The sidebar** is the way around. It has the planner and the lists; today's
progress and energy, which open Standing (§7.5); **Projects**, meaning every
top-level quest with sub-quests, with its progress; the strongest skills with
their level, each a filter; and Rewards, Shop and Inventory as separate entries.
The profile with the point balance, Settings and the manual sit at its foot. It
folds away, and does so by itself in a small window. Brought back there, it lies
over the page until something is chosen in it.

**Reminders.** Multiple per quest, as offsets before the due time or at an
absolute time, plus a dedicated pending-reminders list. Delivered as **native
desktop notifications** that say when the quest is and how long it takes. Honest
limitation: they fire only while the app is running, which the tray (§7.4) is
there for. Late quests at the top of the planner are the safety net, and the
`.ics` export (§7.5) is there for anyone who wants alerts to reach a phone.

**Progression.** XP on completion distributed to linked skills. Derived levels
with a level-up moment. Reward points as a separate currency (§5.5). Rewards —
user-defined real-life treats — with optional escalating cost after every N
claims. Shop, inventory and consumables (§5.7). Radar chart across selected
skills. Per-skill streaks. Skill categories and per-skill notes.

**Scratchpad.** Quick checklist, per-quest and global, entries promotable into
real quests.

**Help.** No first-run tour, no walkthrough, no tips. A **manual** — the same
`docs/MANUAL.md` that is in the repository — opens as a panel beside the app on
`F1`, searchable, ending with the keyboard reference. The app should be legible
without it.

### 7.3 Dropped, and why

- **Locations and map-by-geography.** A desktop app has no business knowing
  where the user is, and the feature pulled in a maps SDK. The `location` field
  is gone. *The grid-map idea it inspired survives as The Room (§7.5), which is
  a different feature with a different purpose.*
- **Any purchase with real money.** No IAP, no paid unlocks, no feature store.
  The in-app shop exists and is worth having, but it spends **reward points**
  only — which makes it not a store at all, just the sink the economy needed.
  Nothing in the app is ever gated behind money.
- **Mobile widgets and launcher shortcuts.** No mobile target. Replaced by the
  desktop surfaces in §7.4.
- **Store rating prompts.**
- **Per-event sound file pickers.** A single sounds on/off toggle, plus a small
  built-in set, is enough. Sounds themselves stay — they are part of the feel.
- **Icon-colouring and show-icons settings.** Unnecessary with a coherent design
  system; revisit only if missed.
- **First-run onboarding.** See §7.2.

**Icon and art sources** (the question of where artwork comes from, settled
here). Only sets whose licences are compatible with GPLv3 and which allow
redistribution inside the binary:

| Use | Set | Licence |
|---|---|---|
| UI icons | Material Symbols | Apache-2.0 |
| UI icons | Lucide | ISC |
| UI icons | Tabler Icons | MIT |
| Skill / quest icons | Phosphor | MIT |
| Room furniture, game-ish art | Kenney asset packs | CC0 |
| Fallback game icons | game-icons.net | CC-BY 3.0 (attribution required) |

Avoided: anything marked "free for personal use", anything from stock-icon
aggregators requiring per-download attribution, and anything CC-BY-ND. Every set
actually used is recorded in `NOTICE` with its licence text.

### 7.4 Desktop-native surfaces

- **Global quick capture.** A system-wide shortcut opens a single input
  anywhere, takes a quest, closes. The highest-value desktop feature, and the
  one with a real technical obstacle on Linux — **see §8.6, which now has a
  solution that works on every desktop environment.**
- **Quick-add parsing.** `write methods tomorrow 3pm #thesis !! ~2h` sets due
  date, skill, urgency and duration in one line.
- **Command palette.** `Ctrl/Cmd-K` for every action, with the action's shortcut
  shown beside it.
- **One list of commands.** File, Edit, Quest, View, Go, Window and Help hold
  every command in the app, each written once with its key. Everything else is
  made from that list, so nothing can disagree with it:

  ```
  File    New quest · Quick capture · Export now · Open folder · Reload from disk ·
          Compact logs · Close window · Quit
  Edit    Undo · Search · Select all · Command palette
  Quest   Complete · Fail · Reopen · Mark as worked on · Plan for ▸ · Rate ▸ ·
          Skills… · Organise ▸ · Duplicate · Copy as text · Export branch ·
          Select · Delete
  View    Sidebar · Full screen · This, previous and next week · Unscheduled ·
          What now? · Pick a random quest · Sort by ▸ · Expand and collapse all
  Go      Planner · the lists · Standing · Skills · Insight · Scratchpad ·
          Rewards · Shop · Inventory · Profile · Settings
  Window  Minimise · Zoom
  Help    Manual
  ```

  On macOS it is the system's menu bar, native, which stays when the window is
  closed. On Linux there is no bar in the window: the command palette holds the
  same list, a quest's menu is behind a right-click and the *⋮* in its details,
  and the manual ends with every key. A bar drawn inside the window took a strip
  of the week on every screen to repeat what was already there.
- **Full keyboard navigation with visible shortcuts.** Every action reachable
  without the mouse, and every shortcut *shown* where the action is: dimmed,
  right-aligned key hints in menus and the command palette; a hint badge on
  buttons reached with `Tab`; and holding `Ctrl`/`Cmd` for half a second reveals
  every available shortcut on screen at once, as a quiet overlay. Commands are
  given with `Ctrl`, and on macOS with `⌘` instead: `⌃` by itself belongs to the
  system there, and means something else inside text. A key held down goes on
  moving, and does everything else once.
- **Mouse and keyboard together.** As on a Mac, clicking a button does not give
  it the keyboard: it keeps neither ring nor hint, and `Space` and `Enter` go on
  being about the chosen quest. In a list that is searched by typing, `Enter`
  takes the first match, and only a pointer that moves takes the highlight from
  the arrow keys.
- **"What now?" suggester.** Given current energy, time of day, minutes
  available, and the fear/urgency of open quests, propose three candidates. Uses
  the priority score (§5.6) with fear weighted by energy — when the bar is low,
  the frightening things sink and something achievable surfaces instead.
- **Fear log.** Completion rate by fear level over time, making avoidance
  patterns concrete: the share of low-fear quests finished against the share of
  high-fear ones, tracked month by month.
- **Trend charts.** XP per week, completion rate, skill growth. Colours stay
  apart for colour-blind readers, and no chart relies on colour alone.
- **Activity heatmap.** A calendar grid of the last twelve weeks, one cell per
  day, shaded by XP earned. Lives on the Standing screen (§7.5).
- **Tray / menu-bar presence.** A monochrome mark (a template image on macOS)
  whose native menu works as a small dashboard: today's progress, energy and
  points; the next three quests for the energy left, each completable from a
  submenu; anything overdue; then New Quest, What now? and Open. It uses the
  system's own menu rather than a custom popover, so it looks and behaves like
  every other menu-bar item. On GNOME it still needs the AppIndicator
  extension.
- **Window.** The first launch fills the screen's usable area; later launches
  reopen at the size and place the window was left, remembered per device.
- **Open at login.** A per-device switch: a LaunchAgent on macOS, an XDG
  autostart entry on Linux. Not synced, since it describes one computer.
- **Shortcut hints.** Every icon button names itself and its key after a short
  hover or when `Tab` reaches it; menus show keys right-aligned; on macOS keys
  are shown as `⌘`, `⇧` and `⌥`.

### 7.5 Launch, reminders and The Room

**Launch.** The app opens on the planner (§7.2), with anything late at the top of
today, rather than firing a notification at a configured hour. *Opens on* in
Settings changes that to Standing, Today, All or the tree.

**The Standing screen** answers "what is my situation?" at a glance:

- how much of today is done, XP this week against last week, and the level;
- what is overdue, and today's quests, finished ones included;
- the three suggester picks, actionable from here;
- the activity heatmap for the last twelve weeks;
- the skills closest to their next level.

It is a view like any other, behind the card at the top of the sidebar
(`Go → Standing`, or `Ctrl-0`), not a modal.

**Calendar export.** Desktop notifications cannot reach someone who
is away from the machine. For that case the app can generate `export/quests.ics`
— every quest with a due time — inside the sync folder, which any calendar
application can subscribe to. One toggle in Settings, no network code involved: it
only writes a file.

**The Room.** A small grid-based space the user furnishes with things bought
from the shop with reward points. It starts at 6×6, expands in blocks bought the
same way, and is rendered in the same flat style as the rest of the app.

This is the "map" idea, kept and redirected. A geographic map was dropped for
good reasons (§7.3), but what made the idea attractive — a place where progress
accumulates into something you can look at — does not require geography. The
Room also solves a genuine design gap: reward points currently have nowhere to
go unless the user invents real-life rewards for themselves, which many people
never get around to. A furnishable room gives the economy a sink on day one.

Honest scoping: it is cosmetic, it affects nothing else in the app, and it is
the single feature most likely to eat time in art rather than code. It is
therefore last (M7), built from CC0 asset packs (§7.3), and the app is complete
without it.

### 7.6 Deliberate differences from the original

| Area | Original | Quests |
|---|---|---|
| Platform | Phone-first | Built for a desktop window: menu bar, keyboard, multi-pane layouts, command palette |
| Aesthetics | Material 1/2-era, action-bar heavy | Custom design system, modern, dark-first, calm |
| Motion | Abrupt; modal dialogs for confirmation | **Smooth by default** — see below |
| Data | Opaque database export | Plain JSONL as the source of truth, documented and versioned, plus a generated Markdown snapshot |
| Undo | Confirmation dialogs | Snackbar undo for complete, fail, delete and move (§7.1). The event log makes this nearly free |
| Ordering | Manual, or a single sort key | Automatic priority score, documented and visible (§5.6) |
| Energy | Opaque multiplier | Waking-hours vitality bar with a documented, bounded effect (§5.4) |
| Dates | Joda-Time | `java.time` |
| Accessibility | Unclear | Keyboard-complete, screen-reader labelled, dynamic type, from the start |
| Localisation | Several languages | English only |

**What "smoother" means, concretely** — this is a specification, not a mood:

- **No modal dialogs** for anything reversible. Destructive and routine actions
  happen immediately and offer a snackbar undo; dialogs survive only where a
  decision genuinely cannot be undone.
- **Nothing is shown that is not saved.** When a change cannot be written, it does
  not happen: the app says why, and whatever was typed for it stays to try again.
- **Nothing waits for the disk.** A finished quest shows in the next frame. Its
  line is written by then; the drive's own confirmation, and the exported files,
  follow in the background.
- **Nothing appears or disappears instantly.** Every state change animates:
  150 ms for small things (hover, focus, checkbox), 220 ms for larger ones (a
  screen arriving, a bar filling). One easing curve used everywhere.
- **Editing in place.** A quest's details open in a column beside the list or
  the week, and every field in them is live: there is no edit mode and nothing to
  save. The list never jumps.
- **Reordering is physical.** When priority changes, rows slide to their new
  position with a spring rather than reappearing somewhere else.
- **One accent colour**, used for progress and the current selection only.
  Everything else is a quiet grey scale, dark-first.
- **Generous, consistent spacing** on a 4 px scale; large corner radii; no
  borders where a background shade will do.
- **Progress is felt, not announced.** XP bars fill with motion; a level-up is a
  brief, quiet moment in place, never a popup that must be dismissed.

**[decide]** — the one remaining question here is the reference point. See §10.

---

## 8. Technical architecture

### 8.1 Language and UI toolkit — the argument, not the assertion

The question "why Kotlin and not C++?" deserves a real answer, because C++ with
Qt is the one alternative that would genuinely improve some things.

| | **Kotlin + Compose (chosen)** | **C++ + Qt/QML** | **Rust + Slint/Iced** |
|---|---|---|---|
| Time to a working app, solo | Fastest. One language, GC, huge standard library, declarative UI | Slower. Manual memory management, two languages (C++ and QML), more build plumbing | Slowest. Smallest GUI ecosystem, steep learning curve |
| Smooth animation (§7.6) | Good. Compose animation APIs are first-class | **Best.** QML was designed for exactly this | Adequate |
| Native menu bar / tray | Workable; macOS menu bar is supported | **Best.** Native on every platform | Weakest |
| **Native Wayland client** | **No** — runs on AWT/X11, therefore XWayland | **Yes** | Yes |
| Startup time | ~1 s JVM start; improvable with AppCDS (§8.5) | Instant | Instant |
| Binary size | ~80–120 MB with a bundled runtime | ~30–50 MB | ~15 MB |
| Four-target builds | Easy; the JVM is the portable layer | Harder; four real native toolchains | Harder |
| Licence fit with GPLv3 | Fine | Fine (Qt's open-source licensing is GPL/LGPLv3) | Fine |
| Door to a future mobile target | Open | Effectively closed | Effectively closed |

**Decision: Kotlin + Compose.** The deciding factor is that this is a solo
project that has to reach M1 to be worth anything, and the things C++/Qt would
buy are either not needed or have cheaper answers. Specifically, the strongest
argument for Qt used to be that a native Wayland client is required for global
shortcuts — and §8.6 establishes that it is not, because the solution that works
on every desktop environment does not need one.

**What would flip this decision:** sustained comfort writing C++, a demand for
instant startup, or evidence that Compose animation cannot reach the feel
described in §7.6. None of these is in evidence; all three are checkable before
much code exists.

### 8.2 Stack

- **Language/UI**: Kotlin, Compose Multiplatform, desktop (JVM) target.
- **Project shape**: `commonMain` holds domain, event log and projection; only
  the desktop target is enabled. Adding `androidTarget()` later is a target
  declaration, not a restructure.
- **Persistence**: JSONL event logs on disk (§6), `kotlinx.serialization`.
  No database in v1.
- **Background work**: in-process coroutine scheduler for reminders, running
  while the app is open (see §8.4).
- **Single instance**: a lock file plus a local socket, so `quests --capture`
  reaches the running process instead of starting a second one. Required by the
  quick-capture design (§8.6).
- **Charts**: Compose `Canvas`, hand-drawn radar, trend and heatmap charts. The
  reason is exactly the one that makes them appealing — **homogeneity**: a chart
  library brings its own typography, palette, tooltips and easing, and no amount
  of configuration makes it agree with everything around it. Drawing them in the
  same primitive as the rest of the UI means one font scale, one palette, one
  animation curve. The cost is axis-labelling and tick maths, which is a known
  and bounded amount of work, isolated in `ui/charts/`.
- **Packaging**: `jpackage` via the Compose plugin → `.deb` and `.dmg`; Flatpak
  manifest wrapping the same app image. See §8.5.
- **No** network code of any kind in v1. This is a feature, and it is enforced
  by a test that reads the compiled app and fails if anything in it names a
  network type (`NoNetworkTest`). The one exception is the socket behind
  *Single instance*, which is a file on the same computer.

### 8.3 Dependency injection

Both things are true and the word covers them both:

- **Dependency injection as a practice — yes, everywhere.** Nothing constructs
  its own collaborators. The event log, the clock, the file system and the
  projection are all passed in as interfaces. This is what makes §8.7's tests
  possible: a test gives the domain a fake clock and an in-memory log, and the
  real implementations never run. That is non-negotiable and costs nothing.
- **A dependency injection *framework* — no.** Koin or Hilt earn their place
  when wiring becomes unmanageable: dozens of modules, scoped lifecycles, teams
  stepping on each other. Here the entire graph is a handful of objects built
  once at startup, in `Session.open`, which can be read top to bottom. A
  framework would replace that readable function with annotations and runtime
  resolution, and buy nothing.

Revisit if the composition root passes ~200 lines or lifecycle scoping appears.

### 8.4 Background presence

Reminders fire while the app is running. Closing the window hides it and the
app stays in the tray (or menu bar), where it is visible and one click from
quitting; the user can turn that off in Settings. Notifications come by way of
the tray, so without it a reminder shows in the window. Nothing starts at login
unless the user switches on *Open at login*, and that switch writes an
ordinary login item the user can see and remove outside the app.

The gap left when the app is not running is covered by the Standing screen's
overdue summary at launch (§7.5) and the optional `.ics` feed for anything that
must reach a phone.

### 8.5 Packaging and release engineering

Four artefacts per release, because `jpackage` cannot cross-compile — each
artefact must be built on its own architecture:

| Target | CI runner | Artefact |
|---|---|---|
| Linux x86_64 | `ubuntu-24.04` | `quests_<v>_amd64.deb` |
| Linux arm64 | `ubuntu-24.04-arm` | `quests_<v>_arm64.deb` |
| macOS arm64 | `macos-15` | `Quests-<v>-arm64.dmg` |
| macOS x86_64 | `macos-15-intel` | `Quests-<v>-x86_64.dmg` |

Note for planning: GitHub's Intel macOS runners are time-limited — the old
`macos-13` label was retired at the end of 2025 and replaced by `macos-15-intel`,
and GitHub has announced that x86_64 macOS runners go away after the macOS 15
image retires in late 2027. Intel support is therefore supported now and
reviewed then, not promised forever.

Improvements worth making from the start:

- **AppCDS.** Generate a class-data-sharing archive at build time and ship it in
  the app image. Cuts JVM startup noticeably, which is the main thing a user
  would otherwise notice about the technology choice. Done for macOS, and
  [measured](../packaging/macos/README.md#what-is-added-after-jpackage); not yet
  for the `.deb`.
- **A trimmed runtime.** Declare only the JDK modules actually used, so
  `jlink` produces a much smaller bundle than the default.
- **Checksums and signatures.** `SHA256SUMS` plus a detached signature on every
  release artefact, with the public key in the repository.
- **Reproducible-ish builds.** Pinned toolchain versions and a fixed build
  timestamp, so two builds of the same tag match.
- **Flathub builds both architectures** from one manifest; this is the cheapest
  arm64 Linux coverage available.
- **Homebrew cask** for macOS, so updating is `brew upgrade` rather than
  re-downloading a `.dmg`.
- **No in-app updater.** It would require network code (§8.2). Flathub, Homebrew
  and the distribution package handle updates; GitHub Releases has an RSS feed
  for everyone else.
- **macOS signing is a real cost.** Notarisation requires a paid Apple Developer
  account. While that is not in place the `.dmg` ships unsigned, and what the
  README gives first is a line for Terminal that installs it without meeting
  Gatekeeper ([how](../packaging/macos/README.md#installing-without-a-signature)).
  Nobody is asked to change a security setting.
- **One button installs it on a Mac.** Opened from the disk image, the app is its
  own installer. It never leaves a half-copied app behind, and touches nothing
  but the app.

### 8.6 Known risk: global hotkeys on Linux — and how it is solved

The problem is real and worth stating precisely, because the naive approach
fails silently on the most common Linux desktop.

**Why the obvious approach fails.** The traditional method is to grab a key via
X11 and let XWayland forward it. On GNOME 49 and later, mutter no longer honours
XWayland-side global key grabs, so the grab only fires when the app's own window
already has focus — the exact opposite of what a global shortcut is for. GNOME
49 disabled its X11 backend at compile time and GNOME 50 removed it entirely, so
this is the direction of travel, not a temporary regression. Compose Desktop
runs on AWT/X11 because OpenJDK has no shipped Wayland backend — Project
Wakefield, the effort to build one, has been explicit since its start that
native Wayland support will take years — so the app is always an XWayland client
on a Wayland session.

**The solution: let the compositor own the shortcut.** Do not grab keys in the
app at all. Register a desktop-environment keybinding that runs
`quests --capture`; the already-running instance receives it over the
single-instance socket (§8.2) and opens the capture window. The compositor owns
the key, so there is no grab, no portal and no Wayland-client requirement. This
works on X11, Wayland, GNOME, KDE, Sway, Hyprland and Niri alike — including the
wlroots compositors, whose portal backend implements no global-shortcuts support
at all and where no other route exists.

The whole cost is a one-line command the user binds. The app makes that easy:

- **GNOME:** offer to install the binding automatically via `gsettings`
  (`org.gnome.settings-daemon.plugins.media-keys custom-keybindings`).
- **KDE and others:** show the exact command with a copy button, and a link to
  the manual in Settings → Keyboard.
- **Inside Flatpak:** the `gsettings` write will usually fail in the sandbox, so
  that path falls straight through to the copy-the-command instructions. This is
  expected, not a bug, and is the reason the automatic install is an offer
  rather than a requirement.
- **macOS:** unaffected. It has working global-hotkey APIs, and the same
  `--capture` command can also be bound through Shortcuts.app for users who
  prefer that.

**The nicer route, worth one spike.** The XDG GlobalShortcuts portal is the
modern answer, and the earlier assumption that it is closed to this app now
looks too pessimistic. It is implemented by both the GNOME and KDE portal
backends; what it actually requires is a reverse-DNS app ID matching an
*installed* `.desktop` file — which the app has by §1.1 — rather than
specifically a Wayland client. The portal is a plain D-Bus interface, callable
from a JVM process regardless of which display backend draws its windows.

**Spike, early M2, ~2 hours:** register a session with the GlobalShortcuts portal
over D-Bus from an XWayland JVM process with the app ID set, bind a shortcut, and
confirm the `Activated` signal arrives while another window has focus. If it
works, prefer it on GNOME and KDE for a smoother first-run experience.

**Either way, the compositor-keybinding route stays**, because it is the only
thing that works on wlroots compositors and because it has no moving parts.
The feature is not at risk; only its polish is.

### 8.7 Testing from the start

- XP, reward points, level and priority maths: pure functions, table-driven unit
  tests. Every constant in §5 is pinned by a test, so changing one is a
  deliberate act with a visible diff.
- HLC ordering: property tests asserting that replay is deterministic regardless
  of log-read order.
- Replay: given a fixed set of logs, the projection is identical every time.
  This is the test that protects sync correctness, and it is the one that must
  never be allowed to go red.
- A check that fails if the compiled app names a network API (§8.2).
- The commands and the manual: every key means one thing, the list has every
  command, and the manual names no key that does nothing.

### 8.8 Repository layout

```
quests/
  composeApp/
    src/commonMain/kotlin/
      domain/        # Quest, Skill, Reward, enums, XP + level + priority maths
      events/        # event types, HLC, log reader/writer
      projection/    # replay into in-memory state, and the commands that change it
      ui/            # the command list, the keyboard, the sidebar
        planner/     # the week (§7.2)
        screens/     # the lists, a quest's details, everything else
        components/  # design system
        charts/      # radar, trend, heatmap
    src/desktopMain/kotlin/   # windows, menus, single instance, file dialogs, notifications
    src/commonTest/kotlin/    # XP curve, HLC ordering, replay determinism
  docs/{MANUAL.md,SPEC.md,BALANCE.md,ARCHITECTURE.md,SYNC.md,HOTKEY.md,CONTRIBUTING.md}
  packaging/{deb,flatpak,macos}/
  .github/workflows/build.yml     # the four-target matrix (§8.5)
  LICENSE            # GPLv3
  NOTICE             # third-party attributions (§7.3)
```

---

## 9. Milestones

**M1 — Core loop.** First-run folder picker, event log read/write, in-memory
projection, quest CRUD, difficulty/fear/urgency, complete and fail, skills, XP,
derived levels, priority ordering, Today and All views. Keyboard navigation and
the menu bar from the first screen. Useful at the end of this milestone.

**M2 — Capture and time.** Hotkey spike (§8.6), single-instance plumbing, global
quick capture, quick-add parsing, command palette, shortcut hints, due dates,
repetition, reminders as desktop notifications, Overdue and Tomorrow views.

**M3 — Structure.** Hierarchy and the Plan tree, scratchpad with promotion,
search, bulk operations, undo, Markdown notes.

**M4 — Economy.** Reward points, user-defined rewards with escalating cost,
shop, inventory, consumables (§5.7).

**M5 — Insight.** The Standing screen, activity heatmap, stats, radar chart,
trend charts, fear log, the "What now?" suggester, streaks.

**M6 — Ship it.** Compaction, the four-target release matrix, AppCDS and runtime
trimming, Flatpak manifest and Flathub submission, macOS signing if available,
`.ics` export, the manual.

**M7 — Comfort.** Tray / menu-bar presence done properly (§7.4), The Room
(§7.5), sounds.

**Later (unscheduled).** Android target if the workflow ever changes. Persisted
index if replay gets slow. Translations if someone volunteers. Nothing else.

---

## 10. Open questions

1. **The aesthetic reference point (§7.6).** The written specification above is a
   guess at "smoother". Which of these feels closest: the calm, fast, keyboard-
   driven density of a tool like Linear or Raycast; the soft, warm, generous
   spacing of something like Things or Bear; or something more playful and
   game-like, with more colour and more motion? One answer settles the design
   system.
2. **Room scope (§7.5).** Purely decorative, or should furniture carry small
   passive effects — a desk that extends a point multiplier's duration, say?
   Decorative is the safe answer and the current assumption.
3. **Sounds (§7.3).** A single toggle plus a built-in set is assumed. Confirm
   that nothing more is wanted.
