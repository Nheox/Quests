# Changelog

## Unreleased

### The planner

- Quests opens on **your week**: the seven days from today on, side by side, with
  the quests that have no day yet beside them. Drag one to the day you will do
  it, or a whole selection, or use `Shift+Left` and `Shift+Right`.
- A bar over each day shows **how full it is** against eight hours, and turns
  amber past that. Quests without an estimate count as half an hour.
- Type a quest straight into a day. The line takes the same shorthand as anywhere
  else and stays open for the next one.
- Late quests wait at the top of today, with one button to move them all there.
- *Opens on*, in Settings, starts the app on Standing, Today, All or the tree
  instead.

### Getting around

- The sidebar has the **Planner**; **Today**, with anything late under a red
  *Overdue*; **All**, as a list or as a tree; **Reminders**; and the **Logbook**,
  completed or failed. Each answers one question, and together they replace ten
  views that overlapped. The others are still under *Go → More lists*.
- Below them, **Projects**: every quest with sub-quests, with how far along it is.
  The strongest skills, each of which shows only its quests when clicked.
  **Rewards**, **Shop** and **Inventory**. `Ctrl+B` folds the sidebar away, and a
  small window does so by itself.
- A card at the top shows how much of today is done, and your energy. It opens
  **Standing**, the overview.
- A quest's details open in a column beside the week or the list, with every field
  in place and nothing to save. While none is chosen, that column says what to do
  next and how full the days ahead are.
- **One list of commands** behind the menus, the palette and the keyboard, and new
  with it: a menu on a right-click, on quests, skills, rewards and items.
- The **manual**, on `F1`, is `docs/MANUAL.md` itself, searchable, beside whatever
  is open. It ends with every key, written the way your computer writes them.

### Quests

- **Failing and deleting are apart.** Failing is in a quest's details and on `X`;
  deleting is in its menu and on `Del`.
- Deleting a quest takes its sub-quests with it and asks nothing, since *Undo*
  brings them back. Undo now also covers moving to another day or under another
  quest and skipping a repetition, and takes back a change to several quests in one
  step.
- A new quest opens with every setting shown, and nothing is written until
  *Create*. A new sub-quest does the same, so empty ones can no longer pile up.
- `Ctrl` and `Shift` with a click choose several quests, the way they choose files.

### Skills, rewards and the shop

- Skills, rewards and items can be changed after they were made. Deleting one
  cannot be undone, so that asks first and says what goes with it.
- **Shop**: Coffee (energy +20 for two hours), Point booster (double points for two
  hours, never XP) and Fresh draw (three new suggestions). What you buy waits in
  the inventory until you use it.
- **Profile**: your name, your level and the record so far.
- New charts, with colours for skills that colour-blind readers can tell apart, in
  the light theme and in the dark one.

### On a Mac

- **An installer.** Open Quests in its disk image, and one button puts it into
  Applications, or updates the one that is there, and opens it. The disk image has
  a look of its own, and no longer asks you to agree to the licence first.
- **One line for Terminal** fetches the right version for the Mac and opens that
  installer. An app that comes this way opens without a warning, with no security
  setting changed. It is on the page of each release.
- **A menu bar of its own**, at the top of the screen, with every command and its
  key. It is there while the window is closed, too.
- The window reaches up to its title bar, goes into full screen with `⌃⌘F`, and
  comes back to the size it had.
- `⌘` gives commands, and `⌃` is left to macOS and to text.
- **The app no longer looks up its own name on the network when it starts.** Where
  nothing answered, that held up every launch for half a minute. It is also what
  made macOS ask about finding devices on local networks.
- **It starts faster**: in about 60% of the time, and in half with two years of
  quests. The package carries the app's code prepared for Java, for Apple silicon
  and for Intel, which makes the download 11 MB larger.
- Settings shows the command to give a key to in the Shortcuts app, for quick
  capture.
- Minimising keeps the window's thumbnail in the Dock instead of covering it with
  the app icon.
- The icon is clear at its smallest too, in the Finder's lists and in title bars.
  macOS used to draw coloured noise there.

### Faster

- Opening a long history takes a fraction of the time it did, on every core the
  processor has.
- Finishing a quest no longer waits for the drive to confirm it or for the calendar
  and the Markdown copy to be written. Those follow a second after the last
  change.
- The planner, the lists and the charts redraw only what changed. While an arrow key
  is held down the cursor runs ahead, and the details follow when it stops.

### Desktop

- The first launch asks where the data should live, and fills the screen. Later
  ones reopen at the size and place the window was left.
- The tray uses the white "Q" mark, as a template image on macOS so the menu bar
  tints it. Its menu shows today's progress, energy and points, the next three
  quests for the energy left, anything overdue, and *New quest*, *What now?* and
  *Open*.
- Reminders say when the quest is and how long it takes.
- **Open at login** in Settings: a LaunchAgent on macOS, an autostart entry on
  Linux.
- A **Theme** setting: light, dark, or whatever the system uses.

### Fixed

- A change that cannot be written, to a full disk or a drive that was unplugged, is
  said to be so, and what was typed for it stays. The window used to close with an
  error.
- A data folder that goes missing while the app is open is not made again, empty.
- Compacting the log no longer loses lines it could not read, or lines from another
  computer.
- A log whose last line an editor left without its end no longer loses that line and
  the next.
- Only the newest snapshot of each device is loaded; the older ones were read
  again at every launch, for nothing.
- A time typed into a quest is the one that is saved. Typing `09:30` used to end as
  09:00. `9` and `930` are understood too.
- A button that was clicked no longer keeps a ring and a hint.
- Space and `Enter` press a button that was reached with `Tab`, and are about the
  chosen quest otherwise. In the form of a new quest, `Enter` creates it from
  anywhere.
- A name typed in full in the command palette comes first.
- A pointer resting over the command palette or a list to choose from no longer
  takes the highlight from the arrow keys, and Enter takes the first match of what
  was typed.
- A key held down goes on moving, but no longer repeats a command: leaning on `D`
  makes one copy.
- With the tray icon turned off, reminders show in the window. They used to be lost.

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
