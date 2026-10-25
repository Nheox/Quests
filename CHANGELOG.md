# Changelog

## Unreleased — the interface pass

### The sidebar

- Five quest lists that each answer one question, replacing eight that
  overlapped: **Today** (with anything late under its own red *Overdue*
  heading), **Upcoming**, **All** (as a list or a tree, the tree being the old
  Plan), **Reminders** and **Logbook** (completed or failed).
- A card at the top with today's progress ring, energy and the purse; clicking
  it opens Standing.
- **Projects**: every quest with sub-quests, with how far along it is.
- The strongest skills under **Skills**, with their level; clicking one shows
  only its quests.
- **Rewards**, **Shop** and **Inventory** as three separate entries.
- Profile, Settings and the manual at the foot of the sidebar. The app name
  and the device line are gone.

### Quests

- The row's hover button **deletes** (with Undo) instead of failing. Failing
  is in the quest's pane and on `X`, where it cannot be clicked by accident.
- Delete no longer asks first; it can be undone. Deleting several quests takes
  their sub-quests with them.
- New quests open with **every setting shown** — difficulty, fear, urgency,
  day, estimate, skills — and nothing is written until *Create*. **Add
  sub-quest** opens the same pane, so it can no longer pile up empty children.
- The quest pane's actions: a toolbar (sub-quest, worked on, duplicate), a
  **•••** menu for the rest with Delete set apart, and only Complete and Fail
  at the bottom.

### Everywhere

- The floating **+** is on every screen that can add something, and adds what
  that screen holds: a quest, a skill, a reward, an item, a note.
- Every icon button names itself and its shortcut after a moment's hover, or
  when reached with the keyboard; shortcuts show as `⌘`/`⇧` glyphs on a Mac.
- Prices in points wear the points' coin, not the XP spark.

### New screens

- **Shop**: Coffee (energy +20 for two hours), Point booster (double points
  for two hours, never XP) and Fresh draw (three new suggestions). Bought items
  wait in the inventory until used.
- **Profile**: name, overall level, and the record so far.
- **Manual** on `F1`: `docs/MANUAL.md`, bundled with the app, searchable,
  beside whatever is open. It replaces the Help screen and its tables.

### Desktop

- The main window fills the screen's usable area on first launch, then
  reopens at the size and place it was left.
- The tray uses the white "Q" mark, as a template image on macOS so the menu
  bar tints it. Its menu shows today's progress, energy and points, the next
  three quests for the energy left (each can be completed from the menu),
  anything overdue, and New Quest, What now? and Open.
- Minimising on macOS keeps the window's thumbnail in the Dock instead of
  covering it with the app icon.
- **Open at login** in Settings: a LaunchAgent on macOS, an autostart entry on
  Linux.

## 0.1.0 — unreleased

First working build. Milestones M1 through M5 of
[docs/SPEC.md](docs/SPEC.md#9-milestones), plus `.deb` packaging from M6.

### Core

- Append-only JSONL event log, one file per device, as the only source of truth.
- Hybrid logical clocks giving a total order, so replay is deterministic
  regardless of log read order.
- Last-write-wins per field; tombstones for deletions; additive values applied
  as deltas.
- In-memory projection, rebuilt by replaying the folder on launch.
- Compaction: a device rewrites its own log, dropping only superseded field
  edits, leaving a snapshot behind. Completion and failure history is never
  compacted away.

### Quests

- Difficulty (7), fear (5) and urgency (5), estimated duration, due date with
  optional time, notes, many-to-many skill links.
- Complete, fail, reopen, duplicate, delete, mark as worked on.
- Hierarchy with sub-quests, re-parenting, promotion to top level; the Plan tree.
- Repetition (hourly to yearly, and every N of each); completing a repeating
  quest spawns its next occurrence as a new quest, so the record of how often it
  was actually done survives.
- Reminders as offsets before the due time.
- Views: Today, Tomorrow, Overdue, Next, Plan, All, No due date, Completed,
  Failed, Last 7 days. Fourteen sort keys, both directions.
- Search, multi-select, bulk complete/fail/reschedule/skill-assignment/delete.
- Snackbar undo for complete, fail, delete and claim, replacing confirmation
  dialogs.

### Progression

- Skills with stored XP and derived levels, so retuning the curve is
  non-destructive.
- XP from difficulty × fear × duration. Urgency and energy deliberately excluded
  from every payout — see [docs/BALANCE.md](docs/BALANCE.md).
- Reward points, rewards with escalating cost after every N claims, inventory
  with consumable and permanent items.
- Energy, manual or from a sleep schedule, feeding the suggester and the bar and
  nothing else.

### Insight

- The fear log: completion rate by fear level, measured against everything ever
  raised at that level rather than only what was resolved, because avoidance
  shows up as never resolving a quest at all.
- XP per week, completion rate over time, per-skill growth and streaks, and a
  radar of where effort actually goes.
- "What now?" — three candidates given current energy, minutes available and the
  fear and urgency of what is open, each with the reasons it was chosen.

### Desktop

- Global quick capture via `quests --capture` handed to the running instance
  over a Unix domain socket, rather than an in-app key grab, which cannot work
  reliably on Wayland. See [docs/HOTKEY.md](docs/HOTKEY.md).
- Quick-add parsing: `write methods tomorrow 3pm #thesis !! ~2h`, in English and
  Spanish.
- Command palette (`Ctrl+K`) built from the same action list as the keyboard map.
- Full keyboard navigation with a visible focus ring.
- Tray presence with today's count, reminder notifications, daily digest and an
  overdue summary on launch.
- Generated `export/quests.ics` calendar feed and `export/quests.md` snapshot,
  written atomically after every change.
- A custom dark-first design system: original icon set drawn in code,
  hand-drawn charts, no icon font and no chart library.
- English and Spanish.

### Packaging

- `.deb` via jpackage, including the `/usr/bin/quests` symlink that global quick
  capture depends on.
- One application-menu entry, not two: the `.deb` no longer also registers the
  entry jpackage generates, and neither installing nor removing the package can
  fail over a menu entry.
- Flatpak manifest and AppStream metainfo, not yet submitted to Flathub.
- macOS `.dmg`, unsigned; signing and notarisation configured but not enabled.

### Known gaps

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md#what-is-and-is-not-built).
