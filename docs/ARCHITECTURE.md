# Architecture

## Stack

- **Kotlin 2.4.21**, **Compose Multiplatform 1.12.2**, desktop (JVM) target only.
- **Persistence**: append-only JSONL event logs on disk. No database.
- **Serialization**: `kotlinx.serialization`.
- **Concurrency**: `kotlinx.coroutines`.
- **Dependency injection**: by hand, through constructors, and no framework
  ([SPEC.md §8.3](SPEC.md#83-dependency-injection)). There is exactly one of each
  long-lived object, all made in `Session.open`.
- **Charts**: hand-drawn on Compose `Canvas`. No chart library — a handful of
  charts at one or two hundred lines each, against a dependency with its own
  theming, animation opinions and release cadence.
- **Network**: none. Not "disabled" — there is no networking code in the
  application at all, and `NoNetworkTest` reads the compiled classes to keep it
  so.

## Project shape

```
composeApp/src/
  commonMain/kotlin/cl/nheox/quests/
    domain/      Quest, Skill, Reward, enums; XP and level maths, energy,
                 repetition, views, sorting, the planner's days and how full
                 they are, quick-add parser, suggester, stats
    events/      event types, hybrid logical clock, JSONL reader/writer,
                 device identity, compaction
    projection/  replay into in-memory state; the store (command surface) and
                 what can be undone
    export/      iCalendar and Markdown generation
    i18n/        Strings interface + the English implementation
    ui/          the list of commands, keyboard map, sidebar, dialogs, manual
      planner/     the week: its state, its moves, dragging, the board
      screens/     the lists, a quest's details, and every other screen
      components/  design system
      charts/      hand-drawn charts
      theme/       colours, type, spacing, motion, icons
  desktopMain/kotlin/cl/nheox/quests/
    Main.kt      command line and launch
    Session.kt   an opened data folder, and what runs beside the windows
    Shell.kt     which windows are wanted; AppWindows.kt has them all, the
                 menu bar and the tray
    InstallerWindow.kt   what a Mac shows when Quests is opened from its disk
                 image, instead of all that
    platform/    paths, single instance, reminder scheduler, login item, folder
                 chooser, window memory, the Mac menu bar, installing on a Mac,
                 GNOME keybinding
  commonTest/    what needs no window: balance, planner, HLC, replay
                 determinism, quick-add, compaction, export, store, commands
  desktopTest/   what does: the keyboard, the Mac menu bar, folders, windows; and
                 two that only run when asked, Screenshots and Measure
```

Only the desktop target is enabled. Adding `androidTarget()` later is a target
declaration rather than a restructure: everything above `desktopMain` is
platform-neutral Kotlin.

> **One deviation worth naming.** `commonMain` uses `java.time` directly, which
> is not portable Kotlin. With a single JVM target this compiles and is by far
> the most readable option, and [SPEC.md §7.6](SPEC.md#76-deliberate-differences-from-the-original)
> specifically calls for `java.time`. On Android it works through core library
> desugaring. If a non-JVM target is ever added, these types are confined to
> `domain/Dates.kt`, the `Clock` interface and the model's field types, which is
> the smallest surface this could have been kept to.

## How the interface is put together

**Two kinds of state.** `QuestsState` is the projection: immutable, replaced whole
by every change, and what every screen draws from. `AppState` is what only the
interface cares about, such as where you are, what is selected and what is open,
and is never written to disk.

**One list of commands.** `Commands` has everything the app can be told to do, each
entry with its key. The Mac menu bar, the right-click menus, the palette, the
keyboard and the table at the end of the manual are all made from it. A command
added there is in all of them, and `CommandsTest` sees to it that no key means two
things.

**The computer is handed in.** What only the desktop side can do arrives as
`AppActions`. Whatever is null in it, because this system has no such thing, is
left out of the menus.

## The event log is the only source of truth

Nothing in the app holds authoritative state. Every change — including every
settings toggle — is an event appended to this device's log; the in-memory state
is a projection, rebuilt by replaying the folder.

That choice pays for itself four times over:

1. **Sync has nothing to merge.** See [SYNC.md](SYNC.md).
2. **Undo is nearly free.** The inverse of an event is another event.
3. **History exists.** The fear log and trend charts need to know what a quest's
   fear rating *was when it was finished*, which a current-state store throws
   away.
4. **The user can read and repair their own data**, which is the promise in
   [SPEC.md §3.3](SPEC.md#3-core-concept).

### Last-write-wins, per field, for free

Changes travel as a map of changed fields rather than a replacement object, so
two devices that edit the title and the due date of the same quest while both
offline each keep their edit. An explicit JSON `null` means "clear this field";
an absent key means "leave it alone".

Because the projector sorts events by hybrid logical clock before folding, a
later edit simply overwrites an earlier one as it goes. There is no separate
per-field clock table to maintain and therefore no way for it to disagree with
the log.

The wire format is dynamic, but the code that produces and consumes it is not:
writers go through `FieldPatch`, whose setters are named and typed, and the
projector reads through an exhaustive `when` over the same constants.

### Payouts are recorded, not recomputed

`QuestCompleted` carries the XP and points it paid and the per-skill
distribution. Recomputing from the current formula at replay time would mean
retuning the balance silently rewrote history — a skill levelled last year could
un-level itself after an update.

## Threading

Writes are append-then-project, in that order: if the write fails (a full disk, a
sync folder on an unmounted drive) the state in memory is left alone and the user
is told, so the UI can never show a change that is not on disk. A command
that takes several quests writes all of its events at once.

The lines are with the system by then, so a crash of the app cannot lose them.
Having the drive itself confirm them follows a moment later, away from the
windows: on some Macs that takes tens of milliseconds, several frames for every
quest ticked off. Only a power cut within that moment could cost a change.

The exported files wait for a second without changes and are written in the
background, and once more on quitting if anything is still waiting.

The hybrid logical clock is an `AtomicReference`, because reminders fire from a
background coroutine while the UI writes from the main one.

## Performance

Replay is a fold over a sorted list. It is done in place and published once, as an
immutable state, so the UI can never observe a half-applied change. Reading the
JSON is the longer half of it, and is shared out between the processor's cores. A
persisted index (SQLDelight) gets added only if replay measurably stops being
fast enough.

Where it stood in December 2026, on the Macs GitHub lends: an M1 with three
cores and an i7-8700B with four, both virtual machines, so good for comparing one
change with the next rather than with a Mac of your own. Two years is 18 000
events, at eight quests a day.

| | Apple silicon | Intel |
|---|---|---|
| First frame of the installed app, with two weeks of quests | 1.5–2.3 s | 1.6–2.1 s |
| First frame, with two years of them | 2.3–3.2 s | 2.4–5.4 s |
| Reading two years, at launch | 0.5–0.7 s | 1.0–1.5 s |
| Reading them again, with `Ctrl+R` | 0.1–0.2 s | 0.2–0.4 s |
| Completing a quest, with two years of them | 2–4 ms | 3–6 ms |
| Memory, with two weeks, and with two years | 160 and 265 MB | 215 and 290 MB |
| An open window with nothing to do | 0.7% of a core | 0.6% of a core |

`Measure` times the slow paths again, on your own computer:

```sh
QUESTS_MEASURE=/tmp/measure ./gradlew :composeApp:desktopTest --tests '*Measure*' --info
```

Three things are easy to undo without noticing:

- **Never ask Java for the name of this computer.** `InetAddress.getLocalHost()`
  asks the network for it, and on a Mac that does not know its own name every
  launch waited half a minute for no answer. `NoNetworkTest` fails if it is back.
- **The details beside a list wait while an arrow key is held down**
  ([`settled`](../composeApp/src/commonMain/kotlin/cl/nheox/quests/ui/components/Settled.kt)).
  They take longer to draw than the key takes to repeat, and the cursor would lag
  behind it.
- **The Mac app has its classes stored ready loaded**, which nothing else would
  tell you had stopped working; CI checks it. See
  [packaging/macos](../packaging/macos/README.md#what-is-added-after-jpackage).

## What is and is not built

Implemented: M1 through M5 of [SPEC.md §9](SPEC.md#9-milestones) — event log and
projection, quest CRUD, the three ratings, complete/fail/reopen, the week planner,
skills and derived levels, all views and sorts, keyboard navigation,
single-instance plumbing, `quests --capture`, quick capture, quick-add parsing,
the command palette, due dates, repetition, reminders, tray presence, `.ics` and
Markdown export, hierarchy and its tree, scratchpad with promotion, search, bulk
operations, undo, reward points, rewards with escalating cost, inventory, stats,
radar and trend charts, the fear log, the suggester, compaction, the shop and its
consumables, the tray menu, the Mac menu bar, the manual panel, window memory and
Open at login; and from M6, `.deb` and `.dmg` packaging for both processors, with
stored classes and an installer on macOS. The interface is English only; Spanish shipped in 0.4
and was dropped.

Not built:

- **macOS signing and notarisation.** Needs an Apple Developer certificate. What
  it takes is in [packaging/macos](../packaging/macos/README.md#what-signing-will-need).
- **Stored classes for Linux.** The `.deb` starts the way Java does by itself.
- **Redo**, and **holding the command key to reveal every shortcut**
  ([SPEC.md §7.4](SPEC.md#74-desktop-native-surfaces)). Undo goes one step back;
  every key is in the menus, the palette and the manual.
- **Noticing what another computer synced.** The folder is read at launch and on
  *Reload from disk*.
- **The Room** ([SPEC.md §7.5](SPEC.md#75-launch-reminders-and-the-room)), which
  the specification puts last.
- **Flathub submission.** The manifest is in `packaging/flatpak`; submitting it
  needs a published release to point at.
- **The GlobalShortcuts portal spike** ([SPEC.md §8.6](SPEC.md#86-known-risk-global-hotkeys-on-linux--and-how-it-is-solved)).
  The keybinding fallback is implemented and is the plan of record; the spike to
  see whether the portal can be driven over D-Bus from an XWayland JVM client has
  not been done.
- **Markdown *rendering* in notes.** Notes are stored and exported as Markdown;
  the editor shows them as plain text.
- **Per-event completion sounds.** One on/off toggle, per
  [SPEC.md §7.3](SPEC.md#73-dropped-and-why) — still marked `[decide]` there.
