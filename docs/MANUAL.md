# Quests

Quests is a to-do list that keeps score. You rate each quest once, by how hard it is, how much you dread it and how urgent it is. The app orders your lists for you. Finishing a quest pays experience to the skills it belongs to, and points you can spend.

Everything lives as plain files in a folder you chose. Nothing leaves your computer.

## Getting started

Press **+** in the corner, or **Ctrl N** (**⌘N** on a Mac). A pane opens with every setting a quest can have. Give it a title, adjust what you like, and press **Create quest**. Nothing is saved until you do, so closing the pane leaves nothing behind.

The title understands a short-hand: `write methods tomorrow 3pm #thesis !! ~2h` sets the day, the time, a skill, the urgency and the estimate in one line. What the title sets wins over the controls below it.

## The sidebar

- **The card at the top** shows how much of today is done, your energy and your purse. Click it to open **Standing**, the overview of where things stand.
- **Today** is what to do now. Anything late sits above, under *Overdue*. The count turns red while something is late.
- **Upcoming** is every quest dated after today, grouped by when it is due.
- **All** is every open quest. Switch between **List** and **Tree** at the top; the tree shows sub-quests under their parents.
- **Reminders** lists the quests that will remind you, soonest first.
- **Logbook** holds what is finished. Switch between **Completed** and **Failed** at the top.
- **Projects** appear on their own: any quest with sub-quests is a project, shown with how far along it is. Click one to see it in the tree.
- Under **Skills**, your strongest skills show their level. Click one to see only its open quests; click again to see everything.

## Projects and sub-quests

Break a big quest into steps with **Add sub-quest** in its toolbar. The new step opens in the same pane as a new quest, already linked to its parent, and is only saved once it has a title.

Use sub-quests for anything with parts: a thesis chapter, a course, a side project. Each one then appears under **Projects** in the sidebar.

To move a quest under another one, choose **Move under…** from its **•••** menu, or press **Shift M**.

## Finishing, failing and deleting

- **Complete** a quest with its checkbox, the **Complete** button, or **Space**.
- **Fail** a quest with the **Fail** button in its pane, or **X**. Failing is an honest record, not a punishment: it costs nothing, and it shows up in Insight so you can see patterns.
- **Delete** a quest with the trash icon that appears when you point at it, from the **•••** menu, or with **Delete**. Deleting removes it and its sub-quests entirely.

Each of these can be taken back from the bar at the bottom of the window, or with **Ctrl Z**.

## How lists order themselves

Every open list is sorted by **priority**: urgency, how soon it is due, how much you dread it, and how long it has waited. Dread pushes a quest *up*, because the avoided thing is usually the one that matters. The quest's pane shows its score, item by item.

To override the order, pin a quest to the top or bottom with **[** and **]**. **\\** returns it to automatic order.

## Experience, levels and points

Completing a quest pays **XP** to its skills. XP grows with difficulty, with dread and with the time it takes. It is never affected by urgency, so leaving things late pays nothing extra. Skills level up over time.

Completing a quest also pays **points**. Spend them on **Rewards**, treats you set for yourself, or in the **Shop**.

## Rewards, Shop and Inventory

- **Rewards** are real-life treats you define, such as an episode of a series for 20 points. A reward can get dearer each time you claim it, so a treat stays a treat.
- **The Shop** sells boosts inside the app: **Coffee** lifts your energy for two hours, **Point booster** doubles the points you earn for two hours, and **Fresh draw** gives three new suggestions. Nothing in the shop can buy XP.
- **Inventory** holds what you bought until you use it. You can also keep your own items there.

## Energy and What now?

Energy runs from full when you wake to low by bedtime, following the times set in Settings, or you can set it by hand. It changes nothing about XP or points. It only guides **What now?** (press **A**), which suggests three quests for the energy and time you have: something bold when you are fresh, something gentle when you are not.

## Quick capture from anywhere

Bind a key in your system settings to run `quests --capture`. Pressing it opens a small capture box over whatever you are doing, even when Quests is in the background. On GNOME, Settings can set this up for you.

## The menu bar

Quests keeps running in the menu bar (or system tray) while the window is closed, so reminders still arrive. Its menu shows today's progress, your energy, the next suggested quest, and a quick way to add one.

## Your data

Everything is stored in the folder you chose, as one log file per device. Put that folder inside any sync service, such as Syncthing, Nextcloud, Dropbox or iCloud Drive, to use Quests on several computers. Each device writes only its own file, so syncing never conflicts.

Settings can also write a Markdown copy of everything and a calendar feed of your due dates.
