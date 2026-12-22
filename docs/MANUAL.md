# Quests

> This manual is part of Quests: `F1` opens it beside whatever you are doing, with a table of every key at the end. Keys are written here as on a PC. On a Mac, read `⌘` wherever it says `Ctrl`.

Quests is a planner that keeps score. Put what you have to do on the days of your week, and rate each quest once: how hard it is, how much you dread it and how urgent it is. Finishing it pays experience to the skills it trains, and points to spend.

Everything is kept as plain text in a folder you chose. Nothing leaves your computer.

## Planning the week

The **Planner** shows the seven days from today on. Quests that have no day yet wait beside them, under **Unscheduled**.

- **Drag a quest** to the day you will do it, to another day, or back to Unscheduled. `Shift+Right` and `Shift+Left` move it a day, and `T` brings it to today.
- **Add a quest** under any day, or press `N`. Every line you enter becomes a quest on that day.
- **The bar over a day** shows how full it is, with eight hours as a full day. Past that it turns amber. A quest without a duration counts as half an hour, and then the total starts with ~.
- **Quests with a time** come first, by the clock. The rest follow by priority.
- **Whatever is late** waits at the top of today. **Move to today** gives all of it today's date at once.

Turn to another week with the arrows at the top, or with `Ctrl+Left` and `Ctrl+Right`. `H` comes back to this one. **List** shows everything after today in one column, however far ahead it is.

Click a quest to see all there is to know about it beside the week. The arrow keys walk from quest to quest, and `Enter` opens the one you are on.

## Adding a quest

Press `Ctrl+N`, or **New quest**. A column opens with every setting a quest can have. Nothing is saved until you press **Create quest**, so closing it leaves nothing behind.

The title understands a shorthand: `write methods tomorrow 3pm #thesis !! ~2h` sets the day, the time, a skill, the urgency and the duration in one line. What it says wins over the settings below it. It works under a day in the planner and in quick capture too, and **What the title understands** lists all of it.

## Finding your way

- **The card at the top** shows how much of today is done, and your energy. Click it to open **Standing**, the overview of where things are.
- **Planner** is what goes on which day.
- **Today** is what to do now, with anything late above it. Its count turns red while something is late.
- **All** is every open quest, as a list or as a tree with sub-quests under their parents.
- **Reminders** are the quests that will remind you, soonest first.
- **Logbook** is what is over, completed or failed.
- **Projects** appear by themselves: any quest with sub-quests is one, shown with how far along it is.
- **Skills** has your strongest skills under it. Click one to see only its open quests, and again to see everything.

`Ctrl+F` searches every quest, finished ones included, by title, notes or skill. `Ctrl+K` finds any command by its name, with its key beside it. A right-click on a quest shows what can be done to it.

`Ctrl+B` hides the sidebar, for more room, and `Esc` closes whatever is open, one thing at a time.

## Several quests at once

Hold `Ctrl` and click to choose quests one by one, or `Shift` to take everything in between. `M` chooses the one you are on. What you do next is done to all of them, whether you drag them to a day, give them a new difficulty or complete them.

## Projects and sub-quests

Break a big quest into steps with the + beside **Sub-quests** in its details. Each step is a quest of its own with a day of its own, so the parts of a thesis chapter or a course can be spread over the week.

`Shift+M` moves a quest under another one, and `P` takes it back to the top level.

## Repeating and reminding

A quest that **repeats** comes back: completing it adds the next one, on its next day. To let one go by, choose **Plan for**, then **Next repetition**, in the quest's menu.

A quest with a date can **remind** you, some time before it is due or at a moment you choose. Reminders are notifications on this computer, and need Quests to be running. For reminders on your phone, let your calendar subscribe to `quests.ics`, which is in the `export` folder of your data.

## Finishing, failing and deleting

- **Complete** a quest with its box, or with `Space`.
- **Fail** it with the button in its details, or with `X`. Failing is an honest record, not a punishment: it costs nothing, and lets Insight show you a pattern.
- **Delete** it from its menu, or with `Del`. Its sub-quests go with it.

Each of these can be taken back with **Undo**, in the message that follows, or with `Ctrl+Z`. So can moving a quest to another day or under another quest.

Skills, rewards and things in the inventory cannot be brought back, so deleting one of those asks first.

## How lists order themselves

Every open list is sorted by **priority**: urgency, how soon it is due, how much you dread it and how long it has waited. Dread pushes a quest *up*, because the avoided thing is usually the one that matters. A quest's details show its score and what it is made of.

To put a quest first or last whatever its score, pin it with `[` or `]`. `\` lets it go. The arrows at the top of a list sort it by something else.

## Experience, levels and points

Completing a quest pays **XP** to its skills, shared out evenly. It grows with difficulty, with dread and with the time it takes. Urgency adds nothing, so leaving things late never pays more.

It also pays **points**, for you to spend.

## Rewards, Shop and Inventory

- **Rewards** are treats you set for yourself, such as an episode of a series for 20 points. A reward can get dearer each time you claim it, so a treat stays a treat.
- **The Shop** sells boosts: **Coffee** lifts your energy for two hours, **Point booster** doubles the points you earn for two hours, and **Fresh draw** gives you three new suggestions. Nothing in it can buy XP.
- **Inventory** holds what you bought until you use it, and anything of your own you want to keep count of.

## Energy and What now?

Energy runs from full when you get up to low by bedtime, by the times in Settings, or you set it by hand. It changes nothing about XP or points. It only guides **What now?**, on `A`, which suggests three quests for the energy and the time you have: something bold when you are fresh, something gentle when you are not.

## Quick capture from anywhere

A key of your own can open a small box over whatever you are doing, ready for one line, even while Quests is in the background. Settings has the command to give a key to, with a button that copies it.

- **On a Mac**, make a shortcut in the Shortcuts app with the action **Run Shell Script**, and paste the command there. Then choose **Add Keyboard Shortcut** in the shortcut's details. Shortcuts runs scripts once you turn on **Allow Running Scripts**, under Advanced in its settings.
- **On GNOME**, Settings can do it for you.
- **On other desktops**, add it in the system's keyboard settings.

## The menu bar and the tray

On a Mac, every command is in the menu bar at the top of the screen, with its key beside it. On Linux, `Ctrl+K` holds the same list.

Closing the window leaves Quests running, so that reminders still come. Its icon in the menu bar or the tray shows today's progress, your energy and the next quests that suit it, and has a quick way to add one.

**Keep running when the window is closed**, in Settings, turns that off. A Mac keeps the app in the Dock either way, until you press `Ctrl+Q`.

## Your data

Everything is in the folder you chose, with one log file for each computer. Put that folder inside any sync service, such as Syncthing, Nextcloud, Dropbox or iCloud Drive, to use Quests on several. Each computer writes only to its own file, so syncing never makes a conflict. **Reload from disk**, on `Ctrl+R`, reads what another one has just synced.

If a change cannot be written there, because the disk is full or its drive was unplugged, Quests says so and nothing changes. What you typed stays where it was, to try again.

The `export` folder holds two more files, written again soon after every change: `quests.md`, a copy of everything that is made for reading, and `quests.ics`, a calendar of your dates. Settings can turn off either.
