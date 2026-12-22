package cl.nheox.quests.i18n

import cl.nheox.quests.domain.Dates
import cl.nheox.quests.domain.Difficulty
import cl.nheox.quests.domain.DueBucket
import cl.nheox.quests.domain.EnergyBand
import cl.nheox.quests.domain.Fear
import cl.nheox.quests.domain.LaunchView
import cl.nheox.quests.domain.PriorityBreakdown
import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.domain.Reminder
import cl.nheox.quests.domain.RepeatUnit
import cl.nheox.quests.domain.Repetition
import cl.nheox.quests.domain.SortKey
import cl.nheox.quests.domain.SuggestionReason
import cl.nheox.quests.domain.ThemeMode
import cl.nheox.quests.domain.Urgency
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Month
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

/** British English, the language the app was written in. */
public object StringsEn : Strings {
    // The parts of the app

    override val appName: String = "Quests"
    override val navStanding: String = "Standing"
    override val navToday: String = "Today"
    override val navLogbook: String = "Logbook"
    override val navSkills: String = "Skills"
    override val navStats: String = "Insight"
    override val navScratchpad: String = "Scratchpad"
    override val navRewards: String = "Rewards"
    override val navShop: String = "Shop"
    override val navInventory: String = "Inventory"
    override val navProfile: String = "Profile"
    override val navSettings: String = "Settings"
    override val navManual: String = "Manual"
    override val sectionProjects: String = "Projects"
    override val sectionProgress: String = "Progress"
    override val sectionRewards: String = "Rewards"

    override fun view(value: QuestView): String = when (value) {
        QuestView.WEEK -> "Planner"
        QuestView.TODAY -> "Today"
        QuestView.TOMORROW -> "Tomorrow"
        QuestView.OVERDUE -> "Overdue"
        QuestView.NEXT -> "Next"
        QuestView.PLAN -> "All, as a tree"
        QuestView.ALL -> "All"
        QuestView.COMPLETED -> "Completed"
        QuestView.LAST_SEVEN_DAYS -> "Last 7 days"
        QuestView.FAILED -> "Failed"
        QuestView.NO_DUE_DATE -> "No due date"
        QuestView.REMINDERS -> "Reminders"
        QuestView.UPCOMING -> "Upcoming"
    }

    override fun launchView(value: LaunchView): String = when (value) {
        LaunchView.PLANNER -> view(QuestView.WEEK)
        LaunchView.STANDING -> navStanding
        LaunchView.TODAY -> navToday
        LaunchView.ALL -> view(QuestView.ALL)
        LaunchView.PLAN -> view(QuestView.PLAN)
    }

    override fun todayProgress(done: Int, total: Int): String = when { total == 0 -> "Nothing due"; done == total -> "All $total done"; else -> "$done of $total done" }

    // Menus

    override val menuFile: String = "File"
    override val menuEdit: String = "Edit"
    override val menuQuest: String = "Quest"
    override val menuView: String = "View"
    override val menuGo: String = "Go"
    override val menuWindow: String = "Window"
    override val menuHelp: String = "Help"
    override val menuPlanFor: String = "Plan for"
    override val menuRate: String = "Rate"
    override val menuOrganise: String = "Organise"
    override val menuMoreLists: String = "More lists"

    // What can be done with quests

    override val actionNewQuest: String = "New quest"
    override val actionAddQuest: String = "Add a quest"
    override val actionComplete: String = "Complete"
    override val actionFail: String = "Fail"
    override val actionReopen: String = "Reopen"
    override val actionMarkWorked: String = "Mark as worked on"
    override val actionDuplicate: String = "Duplicate"
    override val actionDelete: String = "Delete"
    override val actionAddSubQuest: String = "Add sub-quest"
    override val actionMoveUnder: String = "Move under…"
    override val actionPromote: String = "Promote to top level"
    override val actionPinToTop: String = "Pin to top"
    override val actionPinToBottom: String = "Pin to bottom"
    override val actionClearPin: String = "Clear pin"
    override val actionSkills: String = "Skills…"
    override val actionShareAsText: String = "Copy as text"
    override val actionExportBranch: String = "Export branch"
    override val actionShowInTree: String = "Show in the tree"
    override val actionSelect: String = "Select"
    override val actionSelectAll: String = "Select all"
    override val actionClearSelection: String = "Clear selection"

    // What can be done with the app

    override val actionQuickCapture: String = "Quick capture"
    override val actionWhatNow: String = "What now?"
    override val actionPickRandom: String = "Pick a random quest"
    override val actionPlanTheWeek: String = "Plan the week"
    override val actionSearch: String = "Search"
    override val actionCommandPalette: String = "Command palette"
    override val actionUndo: String = "Undo"
    override val actionExportNow: String = "Export now"
    override val actionOpenFolder: String = "Open folder"
    override val actionChooseFolder: String = "Choose folder…"
    override val actionReload: String = "Reload from disk"
    override val actionCompact: String = "Compact logs"
    override val actionThisWeek: String = "This week"
    override val actionPreviousWeek: String = "Previous week"
    override val actionNextWeek: String = "Next week"
    override val actionExpandAll: String = "Expand all"
    override val actionCollapseAll: String = "Collapse all"
    override val actionSidebar: String = "Sidebar"
    override val actionFullScreen: String = "Full screen"
    override val actionMinimise: String = "Minimise"
    override val actionZoom: String = "Zoom"
    override val actionCloseWindow: String = "Close window"
    override val actionQuit: String = "Quit Quests"

    // What can be done anywhere

    override val actionAdd: String = "Add"
    override val actionSave: String = "Save"
    override val actionCancel: String = "Cancel"
    override val actionClose: String = "Close"
    override val actionDone: String = "Done"
    override val actionClear: String = "Clear"
    override val actionRemove: String = "Remove"
    override val actionEdit: String = "Edit…"
    override val actionDeleteAsk: String = "Delete…"
    override val actionMore: String = "More"
    override val actionShowAll: String = "Show all"
    override val actionFold: String = "Fold"
    override val actionUnfold: String = "Unfold"
    override val actionCut: String = "Cut"
    override val actionCopy: String = "Copy"
    override val actionPaste: String = "Paste"

    // Keys

    override val keysMoving: String = "Moving around"

    override val keysMovingRows: List<Pair<String, String>> = listOf(
        "Up Down" to "The quest above or below, also with K and J",
        "Left Right" to "The day before or after in the planner; fold or unfold in the tree",
        "Shift+Left Shift+Right" to "Move the quest a day earlier or later",
        "Enter" to "Open the quest's details, and close them again",
        "N" to "Add a quest to the day you are on",
        "Tab" to "Go through every button and field",
        "Esc" to "Close what is open, one thing at a time",
    )

    // How quests are rated, repeated and ordered

    override fun difficulty(value: Difficulty): String = when (value) {
        Difficulty.TRIVIAL -> "Trivial"
        Difficulty.VERY_LOW -> "Very low"
        Difficulty.LOW -> "Low"
        Difficulty.MODERATE -> "Moderate"
        Difficulty.HIGH -> "High"
        Difficulty.VERY_HIGH -> "Very high"
        Difficulty.EXTREME -> "Extreme"
    }

    override fun fear(value: Fear): String = when (value) {
        Fear.NONE -> "None"
        Fear.MILD -> "Mild"
        Fear.MODERATE -> "Moderate"
        Fear.STRONG -> "Strong"
        Fear.SEVERE -> "Severe"
    }

    override fun urgency(value: Urgency): String = when (value) {
        Urgency.WHENEVER -> "Whenever"
        Urgency.LOW -> "Low"
        Urgency.NORMAL -> "Normal"
        Urgency.HIGH -> "High"
        Urgency.CRITICAL -> "Critical"
    }

    override fun urgencyMeta(urgency: Urgency): String = when (urgency) {
        Urgency.CRITICAL -> "critical"
        else -> "${urgency(urgency).lowercase()} urgency"
    }

    override fun repetitionLabel(repetition: Repetition): String {
        val unit = when (repetition.unit) {
            RepeatUnit.HOUR -> "hour"
            RepeatUnit.DAY -> "day"
            RepeatUnit.WEEK -> "week"
            RepeatUnit.MONTH -> "month"
            RepeatUnit.YEAR -> "year"
        }
        return if (repetition.every == 1) "Every $unit" else "Every ${plural(repetition.every, unit)}"
    }

    override fun bucket(value: DueBucket): String = when (value) {
        DueBucket.OVERDUE -> "Overdue"
        DueBucket.TODAY -> "Today"
        DueBucket.TOMORROW -> "Tomorrow"
        DueBucket.THIS_WEEK -> "This week"
        DueBucket.LATER -> "Later"
        DueBucket.SOMEDAY -> "Someday"
    }

    override val sortBy: String = "Sort by"

    override fun sortKey(value: SortKey): String = when (value) {
        SortKey.PRIORITY -> "Priority"
        SortKey.MANUAL -> "Manual order"
        SortKey.NAME -> "Name"
        SortKey.CREATED -> "Created"
        SortKey.UPDATED -> "Updated"
        SortKey.DUE_DATE -> "Due date"
        SortKey.REMINDER -> "Next reminder"
        SortKey.DIFFICULTY -> "Difficulty"
        SortKey.FEAR -> "Fear"
        SortKey.URGENCY -> "Urgency"
        SortKey.DURATION -> "Duration"
        SortKey.XP -> "XP"
        SortKey.XP_TO_NEXT_LEVEL -> "XP to next level"
        SortKey.LAST_WORKED -> "Last worked on"
        SortKey.COMPLETED -> "Date completed"
        SortKey.RANDOM -> "Random"
    }

    override val sortAscending: String = "Ascending"
    override val sortDescending: String = "Descending"
    override fun sortedBy(what: String): String = "Sort: $what"
    override val pinnedToTop: String = "Pinned to top"
    override val pinnedToBottom: String = "Pinned to bottom"

    // Amounts

    override val level: String = "Level"
    override val xp: String = "XP"
    override fun levelShort(level: Int): String = "Level $level"
    override fun xpAmount(amount: Int): String = "${grouped(amount.toLong())} XP"
    override fun xpGained(xp: Int): String = "+${xpAmount(xp)}"
    override fun pointsAmount(amount: Int): String = plural(amount, "point")
    override fun levelAndXp(level: Int, xp: Long): String = "${levelShort(level)} · ${xpAmount(xp.toInt())}"
    override fun xpUntilLevel(xp: Long, level: Int): String = "${grouped(xp)} XP until level $level"
    override fun xpProgress(total: Long, nextLevelAt: Long): String = "${grouped(total)} / ${grouped(nextLevelAt)} XP"
    override fun percent(value: Float): String = "${(value * 100).toInt()}%"
    override fun outOf(count: Int, total: Int): String = "$count of $total"
    override fun moreCount(count: Int): String = "+$count more"
    override fun andMore(title: String, count: Int): String = if (count <= 1) title else "$title and ${count - 1} more"
    override fun daysCount(days: Int): String = plural(days, "day")

    override fun durationShort(minutes: Int): String =
        if (minutes < 60) "$minutes min" else Dates.formatMinutes(minutes)

    override fun dayLoad(minutes: Int, rough: Boolean): String =
        (if (rough) "~" else "") + durationShort(minutes)

    override fun workSummary(count: Int, minutes: Int, rough: Boolean): String =
        if (minutes == 0) countQuests(count) else "${countQuests(count)} · ${dayLoad(minutes, rough)}"

    override fun countQuests(count: Int): String = if (count == 0) "No quests" else plural(count, "quest")

    override fun countSubQuests(count: Int): String = plural(count, "sub-quest")
    override fun countOpen(count: Int): String = plural(count, "open quest")
    override fun countSelected(count: Int): String = "$count selected"
    override fun countSkills(count: Int): String = plural(count, "skill")
    override fun overdueCount(count: Int): String = "$count overdue"
    override fun stillOpen(count: Int): String = "$count still open"

    // Days and dates

    override fun dayName(date: LocalDate, today: LocalDate): String = when (date) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        today.minusDays(1) -> "Yesterday"
        else -> weekdayLong(date.dayOfWeek)
    }

    override fun dayDate(date: LocalDate): String = "${date.dayOfMonth} ${monthShort(date.month)}"

    override fun dayAndTime(due: LocalDate, time: LocalTime?, today: LocalDate): String {
        val day = when (ChronoUnit.DAYS.between(today, due)) {
            in -1L..6L -> dayName(due, today)
            else -> if (due.year == today.year) dayDate(due) else "${dayDate(due)} ${due.year}"
        }
        return listOfNotNull(day, time?.let(::clockTime)).joinToString(" ")
    }

    // Locale.ROOT: some locales format digits in another script.
    override fun clockTime(time: LocalTime): String = String.format(Locale.ROOT, "%02d:%02d", time.hour, time.minute)

    override fun longDate(date: LocalDate): String = "${weekdayLong(date.dayOfWeek)} ${date.dayOfMonth} ${monthLong(date.month)}"

    override fun fieldDate(date: LocalDate, today: LocalDate): String =
        if (date.year == today.year) longDate(date) else "${longDate(date)} ${date.year}"

    override fun dueMeta(due: LocalDate, time: LocalTime?, today: LocalDate): String {
        val days = ChronoUnit.DAYS.between(today, due)
        if (days < 0) return "overdue ${plural(-days.toInt(), "day")}"
        val day = when {
            days == 0L -> "today"
            days == 1L -> "tomorrow"
            days < 7 -> weekdayLong(due.dayOfWeek)
            else -> dayDate(due)
        }
        return listOfNotNull("due", day, time?.let(::clockTime)).joinToString(" ")
    }

    override fun daysLate(due: LocalDate, today: LocalDate): String =
        "${plural(ChronoUnit.DAYS.between(due, today).toInt(), "day")} late"

    override fun lastWorkedOn(date: LocalDate, today: LocalDate): String {
        val days = ChronoUnit.DAYS.between(date, today)
        return when {
            days <= 0L -> "last worked on today"
            days == 1L -> "last worked on yesterday"
            days < 7 -> "last worked on $days days ago"
            else -> "last worked on ${dayDate(date)}"
        }
    }

    override fun addedOnDay(date: LocalDate, today: LocalDate): String = when (date) {
        today -> "Added today"
        today.minusDays(1) -> "Added yesterday"
        else -> "Added " + if (date.year == today.year) dayDate(date) else "${dayDate(date)} ${date.year}"
    }

    override fun reminder(reminder: Reminder): String = when (reminder) {
        is Reminder.At -> "${dayDate(reminder.date)} ${clockTime(reminder.time)}"
        is Reminder.BeforeDue -> {
            val minutes = reminder.minutesBefore
            when {
                minutes == 0 -> "When it is due"
                minutes % MINUTES_A_DAY == 0 -> "${daysCount(minutes / MINUTES_A_DAY)} before"
                minutes % 60 == 0 -> "${plural(minutes / 60, "hour")} before"
                else -> "$minutes min before"
            }
        }
    }

    override fun reminderAt(moment: LocalDateTime, today: LocalDate): String {
        // Locale.ROOT: some locales format digits in another script.
        val time = String.format(Locale.ROOT, "%02d:%02d", moment.hour, moment.minute)
        val day = when (moment.toLocalDate()) {
            today -> "today"
            today.plusDays(1) -> "tomorrow"
            else -> "${weekdayShort(moment.dayOfWeek)} ${moment.dayOfMonth} ${monthShort(moment.month)}"
        }
        return "Reminder $day $time"
    }

    override fun weekRange(first: LocalDate, last: LocalDate): String = range(first, last, ::monthLong)
    override fun weekRangeShort(first: LocalDate, last: LocalDate): String = range(first, last, ::monthShort)
    override fun monthYear(month: YearMonth): String = "${monthLong(month.month)} ${month.year}"
    override fun monthShort(month: Month): String = monthLong(month).take(3)
    override fun weekdayShort(day: DayOfWeek): String = weekdayLong(day).take(3)
    override fun weekdayInitial(day: DayOfWeek): String = weekdayLong(day).take(1)
    override val previousMonth: String = "Previous month"
    override val nextMonth: String = "Next month"

    // The planner

    override val viewWeek: String = "Week"
    override val viewList: String = "List"
    override val viewTree: String = "Tree"
    override val unscheduled: String = "Unscheduled"
    override val unscheduledHint: String = "Drag a quest to the day you will do it."
    override val unscheduledEmpty: String = "Every quest has a day."
    override val actionShowUnscheduled: String = "Unscheduled quests"
    override val actionHideUnscheduled: String = "Hide unscheduled quests"
    override val overdue: String = "Overdue"
    override val actionMoveToToday: String = "Move to today"
    override val weekAhead: String = "The next seven days"
    override val dayFree: String = "free"

    // Another day for a quest

    override val rescheduleToday: String = "Today"
    override val rescheduleTomorrow: String = "Tomorrow"
    override val reschedulePlusWeek: String = "In a week"
    override val reschedulePlusMonth: String = "In a month"
    override val rescheduleNextRepetition: String = "Next repetition"
    override val reschedulePickDay: String = "Pick a day…"

    // Lists, and what they say with nothing in them

    override val messageSearchPlaceholder: String = "Search quests…"
    override val searchHint: String = "Search looks through titles, notes, and the names of skills."
    override val messageNoResults: String = "No matches."
    override val messageNoQuests: String = "Nothing here."
    override val messageNothingDueToday: String = "Nothing due today. That is allowed."
    override val messageNoOverdue: String = "Nothing overdue."
    override val messageNothingUpcoming: String = "Nothing scheduled after today."
    override val messageNoReminders: String = "No reminders to come. Add one from a quest's details."
    override val messageNoSkillQuests: String = "No open quests for this skill."
    override val questsEmpty: String = "No quests yet. Press N to add one."
    override val questsEmptyHint: String = "Add the first thing you want done. Give it a day, and it is on your week."
    override val todayEmptyHint: String = "Move something here from the week, or add a new quest."
    override val logbookEmpty: String = "Nothing finished yet. What you complete is kept here."

    // What was just done

    override fun questsCompleted(count: Int): String = if (count == 1) "Quest completed" else "$count quests completed"
    override fun questsFailed(count: Int): String = if (count == 1) "Quest failed" else "$count quests failed"
    override fun questsDeleted(count: Int): String = if (count == 1) "Quest deleted" else "$count quests deleted"

    override fun addedOn(date: LocalDate?, today: LocalDate): String =
        if (date == null) "Added without a day" else "Added to ${onThe(date, today)}"

    override fun rescheduledTo(date: LocalDate?, today: LocalDate): String =
        if (date == null) "Moved to Unscheduled" else "Moved to ${onThe(date, today)}"

    override fun questsMoved(count: Int): String = "Moved ${plural(count, "quest")}"
    override fun movedDetail(parentTitle: String?): String = parentTitle?.let { "under $it" } ?: "to the top level"
    override val messageSkipped: String = "Moved on to the next repetition"
    override val messageMarkedWorked: String = "Marked as worked on today"
    override fun levelUpMessage(skill: String, level: Int): String = "$skill reached level $level"
    override val messageRewardClaimed: String = "Reward claimed"
    override fun boughtItem(name: String): String = "$name is in your inventory"
    override fun itemWorking(name: String): String = "$name is working for the next two hours"
    override val messageNotEnoughPoints: String = "Not enough reward points."

    override fun scratchpadCleared(count: Int): String = "Cleared ${plural(count, "finished line")}"

    override val messageCopied: String = "Copied to clipboard"
    override val messageExported: String = "Export written"

    override fun branchExported(savedAs: String?, copied: Boolean): String = when {
        savedAs != null && copied -> "Branch copied, and saved as $savedAs"
        savedAs != null -> "Branch saved as $savedAs"
        copied -> "Branch copied. It could not be saved to the export folder."
        else -> "The branch could not be exported"
    }

    override fun compactedSummary(events: Int, fields: Int): String =
        "Dropped ${plural(events, "superseded event")} and ${plural(fields, "superseded field")}"
    override val messageNothingToCompact: String = "Nothing to compact."
    override val messageCaptureUnavailable: String = "Global quick capture is unavailable on this system; the app itself is unaffected."

    override fun notSaved(folder: String, reason: String?): String =
        "Not saved: Quests couldn't write to $folder." + reason?.let { " ${it.trimEnd('.')}." }.orEmpty()

    override fun folderNotFound(folder: String): String = "Quests couldn't find $folder. What you see is from before."

    // A new quest

    override val messageQuickAddPlaceholder: String = "What needs doing?"
    override val actionCreateQuest: String = "Create quest"
    override val newSubQuest: String = "New sub-quest"
    override val subQuestPlaceholder: String = "What is one step of it?"
    override val newQuestShowSyntax: String = "What the title understands"
    override val newQuestHideSyntax: String = "Hide"
    override val quickAddExample: String = "write methods tomorrow 3pm #thesis !! ~2h"

    override val quickAddSyntax: List<Pair<String, String>> = listOf(
        "today  tomorrow  mon…sun" to "The day",
        "next week  +3d  +2w" to "A day from now",
        "2026-10-20  20/10" to "A date, day first",
        "3pm  15:00  at 9:30am" to "The time; today, if there is no date",
        "~2h  ~90m  ~1h30m  ~45" to "How long it takes",
        "#thesis  #\"lab work\"" to "A skill, made if it is new",
        "*  to  *******" to "Difficulty, trivial to extreme",
        "^  to  ^^^^" to "Fear, mild to severe",
        "!  !!" to "Urgency, high or critical",
        "d:high  f:strong  u:low" to "The same three, in words",
        "daily  weekly  monthly" to "Repeats",
        "every day  every 2 weeks" to "Repeats, spelled out",
    )

    // A quest's details

    override val formSchedule: String = "When"
    override val fieldDueDate: String = "Date"
    override val fieldDueTime: String = "Time"
    override val fieldRepetition: String = "Repeats"
    override val repeatNever: String = "Doesn't repeat"
    override val fieldReminders: String = "Reminders"
    override val actionAddReminder: String = "Add a reminder"
    override val remindersNeedDay: String = "Needs a date first"
    override val formEffort: String = "Effort"
    override val fieldEstimate: String = "Duration"
    override val noEstimate: String = "No estimate"
    override val fieldDifficulty: String = "Difficulty"
    override val fieldFear: String = "Fear"
    override val fieldUrgency: String = "Urgency"
    override val fieldRewardBonus: String = "Bonus"
    override val formOrganise: String = "Belongs to"
    override val fieldSkills: String = "Skills"
    override val fieldNone: String = "None"
    override val fieldParent: String = "Part of"
    override val topLevel: String = "Top level"
    override val formOrder: String = "Order"
    override fun priorityScore(breakdown: PriorityBreakdown): String = score(breakdown.total)

    override fun priorityParts(breakdown: PriorityBreakdown): String =
        "urgency ${score(breakdown.urgency)} · due ${score(breakdown.due)} · " +
            "fear ${score(breakdown.fear)} · age ${score(breakdown.age)}"

    override val fieldTitle: String = "Title"
    override val notesPlaceholder: String = "Notes"
    override val subQuestsHeading: String = "Sub-quests"
    override fun pays(xp: Int, points: Int): String = "Pays ${xpAmount(xp)} and ${pointsAmount(points)}"

    override fun finishedFor(at: LocalDateTime, xp: Int, points: Int): String =
        "Finished ${moment(at)} · ${xpAmount(xp)} · ${pointsAmount(points)}"

    override fun failedOn(at: LocalDateTime): String = "Failed ${moment(at)}"

    // Choosing from a list

    override val pickerMove: String = "move"
    override val pickerChoose: String = "choose"
    override val pickerClose: String = "close"
    override val pickerSearchSkills: String = "Search skills…"
    override val pickerSearchQuests: String = "Search quests…"
    override val pickerDurationHint: String = "Search, or type minutes…"
    override val pickerRepeatHint: String = "Search, or type e.g. 3 days…"
    override fun newSkill(name: String): String = if (name.isBlank()) "+ New skill…" else "+ New skill “$name”"

    override fun useMinutes(minutes: Int?): String =
        if (minutes == null) "Type a number of minutes" else "Use ${durationShort(minutes)}"

    override fun useRepetition(repetition: Repetition?): String =
        repetition?.let { repetitionLabel(it) } ?: "Type a number and a unit, e.g. 3 days"

    override val messageCommandPlaceholder: String = "Type a command…"

    // What now?

    override val suggesterTime: String = "Time"

    override fun suggestionReason(value: SuggestionReason): String = when (value) {
        SuggestionReason.FITS_THE_TIME -> "fits the time you have"
        SuggestionReason.OVERDUE -> "overdue"
        SuggestionReason.DUE_TODAY -> "due today"
        SuggestionReason.URGENT -> "urgent"
        SuggestionReason.GOOD_ENERGY_FOR_FEAR -> "your energy is high enough for the scary one"
        SuggestionReason.GENTLE_ON_LOW_ENERGY -> "gentle on low energy"
        SuggestionReason.UNTOUCHED_FOR_A_WHILE -> "untouched for a while"
        SuggestionReason.CLOSE_TO_A_LEVEL -> "would tip a skill over a level"
        SuggestionReason.QUICK_WIN -> "a quick win"
    }

    override val suggesterNoCandidates: String = "Nothing fits right now. Try a longer window."
    override fun useFreshDraw(quantity: Int): String = "Fresh draw · $quantity left"

    // Standing

    override val standingXpThisWeek: String = "XP this week"

    override fun weekVsLast(thisWeek: Int, lastWeek: Int): String = when {
        lastWeek == 0 -> "nothing last week"
        thisWeek > lastWeek -> "up from $lastWeek last week"
        thisWeek < lastWeek -> "down from $lastWeek last week"
        else -> "same as last week"
    }

    override val standingClosestSkill: String = "Closest to next level"
    override val standingLastTwelveWeeks: String = "Last 12 weeks"
    override val statActiveDays: String = "Active days"
    override val statsStreak: String = "Streak"
    override val heatmapLess: String = "Less"
    override val heatmapMore: String = "More"

    override fun heatmapDay(date: LocalDate, xp: Int, quests: Int): String {
        val day = "${weekdayShort(date.dayOfWeek)} ${date.dayOfMonth} ${monthShort(date.month)}"
        return if (quests == 0) "$day · nothing finished" else "$day · ${xpAmount(xp)} · ${plural(quests, "quest")}"
    }

    override fun heatmapDescription(xp: Int, activeDays: Int, todayXp: Int): String {
        val days = plural(activeDays, "day")
        return "Activity over the last 12 weeks: ${xpAmount(xp)} across $days. Today: ${xpAmount(todayXp)}."
    }

    // Insight

    override val insightSubtitle: String = "How the work has gone"
    override val completedLast7Days: String = "Finished in 7 days"
    override val xpLast7Days: String = "XP in 7 days"
    override val statsOverdue: String = "Overdue"
    override val statsFearLog: String = "Fear log"
    override val statsFearLogBody: String = "How often quests actually get finished, by how frightening they were."
    override val statsXpPerWeek: String = "XP per week"
    override fun weekNote(first: LocalDate, xp: Int, quests: Int): String = "${weekFrom(first)} · ${xpAmount(xp)} · ${countQuests(quests).lowercase()}"
    override val statsCompletionRate: String = "Completion rate"
    override fun weekRate(first: LocalDate, completed: Int, ended: Int): String = "${weekFrom(first)} · " + if (ended == 0) "nothing ended" else "$completed of $ended finished"
    override val statsSkillGrowth: String = "Skill growth"
    override val statsOf30Days: String = "XP in the last 30 days"
    override fun bestStreak(days: Int): String = "best ${daysCount(days)}"
    override val statsNotEnoughData: String = "Not enough history yet. Finish a few quests and come back."
    override val statsThisWeek: String = "This week"
    override val statsCompleted: String = "Completed"
    override val statsFailed: String = "Failed"

    // Skills

    override val actionNewSkill: String = "New skill"
    override val skillNotStarted: String = "not started yet"
    override val skillNoXp: String = "no XP yet"
    override val skillsUncategorised: String = "Other"
    override val skillSortLevel: String = "level"
    override val skillSortName: String = "name"
    override val skillSortRecent: String = "recent"
    override val actionShowSkillQuests: String = "Show its quests"
    override val skillsBalance: String = "Balance"
    override val skillsBalanceCaption: String = "Which skills you have been working on most"
    override val skillsBalanceNeedsMore: String = "With three skills or more, this shows which ones your work goes to."
    override val skillsChoose: String = "Choose skills"
    override fun skillStanding(name: String, xp: Long, level: Int): String = "$name: ${xpAmount(xp.toInt())}, level $level"
    override val skillsEmpty: String = "No skills yet. Add one, then link quests to it."
    override val skillsEmptyHint: String = "Or name one in a new quest, with a # before it, and it is made for you."

    // Rewards, the shop and the inventory

    override val actionNewReward: String = "New reward"
    override val rewardsSubtitle: String = "Treats you set yourself, paid for with points"
    override val sectionReadyToClaim: String = "Ready to claim"
    override val sectionSavingUp: String = "Saving up for"

    override fun rewardDescription(claimCount: Int, costIncrement: Int?, incrementEvery: Int?): String {
        val claimed = when (claimCount) {
            0 -> "Never claimed"
            1 -> "Claimed once"
            else -> "Claimed $claimCount times"
        }
        val rises = if (costIncrement != null && incrementEvery != null && costIncrement > 0 && incrementEvery > 0) {
            val after = if (incrementEvery == 1) "every claim" else "every $incrementEvery claims"
            "+${pointsAmount(costIncrement)} after $after"
        } else {
            null
        }
        return listOfNotNull(claimed, rises).joinToString(" · ")
    }

    override fun morePointsNeeded(points: Int): String =
        if (points == 1) "1 more point needed" else "${grouped(points.toLong())} more points needed"

    override fun youHavePoints(points: Int): String = "You have ${pointsAmount(points)}"
    override val actionClaim: String = "Claim"
    override val rewardsEmpty: String = "No rewards yet. Add something worth working for."
    override val rewardsEmptyHint: String = "An evening off, a good coffee, a new book: you set the price, and finished quests pay for it."
    override val shopSubtitle: String = "Spend points on boosts inside the app. XP is never for sale."
    override val sectionActiveNow: String = "Working now"
    override val sectionForSale: String = "For sale"
    override fun activeUntil(time: LocalTime): String = "Until ${clockTime(time)}"
    override fun youHave(quantity: Int): String = "You have $quantity"
    override val actionBuy: String = "Buy"
    override val actionNewItem: String = "New item"
    override val inventorySubtitle: String = "Things you own; consumables run out as you use them"
    override val sectionConsumables: String = "Consumables"
    override val sectionKeepsakes: String = "Keepsakes"
    override fun itemsLeft(quantity: Int): String = "$quantity left"
    override val itemOutOfStock: String = "Out of stock"
    override val actionUse: String = "Use"
    override val actionRestock: String = "Add one"
    override val actionGoToShop: String = "Go to the shop"
    override val inventoryEmpty: String = "Nothing in the inventory."
    override val inventoryEmptyHint: String = "What you buy in the shop comes here, and so can anything else you would like to keep count of."

    // Changing or deleting a skill, a reward or an item

    override val editSkill: String = "Skill"
    override val editReward: String = "Reward"
    override val editItem: String = "Item"
    override val fieldName: String = "Name"
    override val fieldCategory: String = "Category"
    override val categoryPlaceholder: String = "Science, Body, Home…"
    override val fieldCost: String = "Cost"
    override val fieldPoints: String = "points"
    override val fieldCostIncrement: String = "Goes up by"
    override val fieldIncrementEvery: String = "After every"
    override val fieldClaims: String = "claims"
    override val fieldQuantity: String = "How many"
    override val fieldConsumable: String = "Consumable"
    override val consumableBody: String = "Runs out as you use it"
    override val keepsakeBody: String = "Stays, however often it is used"
    override fun deleteAsk(name: String): String = "Delete “$name”?"
    override fun deleteSkillBody(xp: Long): String = if (xp == 0L) CANNOT_UNDO else "Its ${xpAmount(xp.toInt())} goes with it, and out of your level too. $CANNOT_UNDO"
    override val deleteRewardBody: String = "Points already spent on it stay spent. $CANNOT_UNDO"
    override val deleteItemBody: String = "It leaves the inventory, however many there are. $CANNOT_UNDO"

    // The scratchpad

    override val actionNewNote: String = "New note"
    override val scratchpadSubtitle: String = "Thoughts, before they are quests"
    override val scratchpadPlaceholder: String = "Add a line…"
    override val actionPromoteNote: String = "Promote to quest"
    override val scratchpadPromoted: String = "a quest now"
    override val actionOpenQuest: String = "Open the quest"
    override val actionCopyAll: String = "Copy all"
    override val actionClearFinished: String = "Clear finished"
    override val scratchpadEmpty: String = "Nothing jotted down."
    override val scratchpadEmptyHint: String = "Put a thought here before deciding what it is. Any line can be made into a quest later."

    // The profile

    override val profileSubtitle: String = "Your record so far"
    override val profileYou: String = "You"
    override val profileName: String = "Name"
    override val profileNameBody: String = "Shown in the sidebar. Stays on your devices, like everything else."
    override val profileRecord: String = "The record"
    override val statOpen: String = "Open now"
    override val statCompleted: String = "Finished"
    override val statFailed: String = "Failed"
    override val statBestStreak: String = "Best streak"
    override val statSkills: String = "Skills"
    override val statPoints: String = "Points to spend"
    override val statClaimed: String = "Rewards claimed"
    override val actionSeeInsight: String = "See the trends in Insight"

    // Settings

    override val settingsGeneral: String = "General"
    override val settingsLaunchView: String = "Opens on"
    override val settingsLaunchViewBody: String = "The screen Quests shows when it starts"
    override val settingsTheme: String = "Theme"
    override val settingsThemeBody: String = "Light or dark, or whatever the system uses"

    override fun themeMode(value: ThemeMode): String = when (value) {
        ThemeMode.SYSTEM -> "System"
        ThemeMode.DARK -> "Dark"
        ThemeMode.LIGHT -> "Light"
    }

    override val settingsOpenAtLogin: String = "Open at login"
    override val settingsOpenAtLoginBody: String = "Start Quests when you log in to this computer, so reminders are there from the start"
    override val settingsOpenAtLoginUnavailable: String = "Available once Quests is installed; not from a development run or inside Flatpak"
    override val settingsTray: String = "Keep running when the window is closed"
    override val settingsTrayBody: String = "In the tray or the menu bar. Without it, reminders show only in the window"
    override val settingsReminders: String = "Reminders"
    override val settingsRemindersBody: String = "Desktop notifications while Quests is running"

    // Energy

    override val energy: String = "Energy"

    override fun energyBand(value: EnergyBand): String = when (value) {
        EnergyBand.HIGH -> "High"
        EnergyBand.MEDIUM -> "Medium"
        EnergyBand.LOW -> "Low"
        EnergyBand.SPENT -> "Spent"
    }

    override val energyHowSet: String = "How energy is set"
    override val energyAuto: String = "Auto"
    override val energyAutoBody: String = "Drains across your day, from wake-up to bedtime."
    override val energyManual: String = "Manual"
    override val energyManualBody: String = "Set it yourself, for days that do not follow your usual rhythm."
    override val energyTimes: String = "Wake up · bedtime"
    override val energyTimesBody: String = "Used to work out your energy across the day"
    override val energyLevel: String = "Energy level"
    override val energyLevelBody: String = "Your energy right now, set by hand"
    override val energyNow: String = "Energy now"
    override val energyNote: String = "Energy never changes XP. It is there for What now? and for this bar"

    // Settings: your data

    override val settingsYourData: String = "Your data"
    override val settingsDataFolder: String = "Data folder"
    override val settingsDataFolderBody: String = "Everything is saved here as plain text; put it in any sync tool's folder"
    override val settingsWhere: String = "Where it is"
    override fun folderSwitchPending(path: String): String = "Switching to $path at the next launch."
    override val settingsDevice: String = "This device"
    override val settingsDeviceShort: String = "Only this computer writes its own log, so syncing never conflicts"
    override val settingsCalendarFile: String = "Calendar file"
    override val settingsCalendarBody: String = "Also save due dates as a calendar your phone can read"
    override val settingsMarkdownFile: String = "Markdown copy"
    override val settingsMarkdownBody: String = "A readable copy of everything, in export/quests.md"
    override val settingsExportBody: String = "Write both files now instead of at the next change"

    // Settings: a key for quick capture

    override val settingsHotkey: String = "Global quick capture"
    override val settingsHotkeyBody: String = "A key that opens the capture box from anywhere"
    override val settingsHotkeyInstall: String = "Install GNOME shortcut"
    override val settingsHotkeyInstalled: String = "Shortcut installed."
    override val settingsHotkeyFailed: String = "Could not install it automatically. Give the command below a key in your keyboard settings."
    override val settingsCaptureCommand: String = "A key for quick capture"
    override val settingsCaptureCommandBody: String = "Give this command a key, in the Shortcuts app on a Mac or in your desktop's keyboard settings, and the capture box opens from anywhere"

    // Settings: the rest

    override val settingsAdvanced: String = "Advanced"
    override val settingsFailureCosts: String = "Failing a quest costs its reward points"
    override val settingsFailureCostsBody: String = "Off to begin with: a failure is recorded, not punished"
    override val settingsReloadBody: String = "Read the folder again, for changes another computer just synced"
    override val settingsCompactBody: String = "Snapshot this computer's log and shorten it behind the snapshot"
    override val settingsAbout: String = "About"
    override val settingsLicence: String = "Licensed under the GNU General Public License v3."
    override fun eventsReplayed(count: Int): String = "${plural(count, "event")} replayed"
    override fun skippedLinesWarning(count: Int): String = plural(count, "unreadable log line") + if (count == 1) " was skipped" else " were skipped"
    override val skippedLinesBody: String = "Such lines stay in the file, untouched. A newer version of Quests on another computer may have written them."

    // Choosing the data folder

    override val firstRunTitle: String = "Where should your quests live?"
    override val firstRunBody: String = "Everything is plain text in one folder. Put it inside Syncthing, Dropbox, OneDrive or iCloud Drive to share it between computers."
    override val firstRunChoose: String = "Choose or create a folder…"
    override fun firstRunUse(path: String): String = "Use $path"
    override fun firstRunCreate(path: String): String = "Create $path"
    override val firstRunUseFolder: String = "Use this folder"
    override val firstRunCreateFolder: String = "Create this folder"
    override val firstRunNewFolder: String = "New folder — Quests will create it."
    override val firstRunEmptyFolder: String = "Empty folder, ready to use."

    override fun firstRunExisting(devices: Int): String = "Existing quests found — ${plural(devices, "device")}"

    override val firstRunOtherFiles: String = "Quests will keep its files beside what is already here."
    override val firstRunPreviousUnavailable: String = "Quests couldn't open the folder it used last time. If it is on a drive, connect the drive, or choose another folder."
    override val firstRunCannotCreate: String = "Quests couldn't create or write to that folder. Choose another one."
    override val firstRunCannotOpen: String = "Quests couldn't read the quests in that folder. Choose another one."
    override val folderChooserTitle: String = "Choose a folder for your quests"
    override val folderNotAFolder: String = "That is a file, not a folder."
    override val folderNotWritable: String = "Quests can't write to this folder."
    override val folderAlreadyInUse: String = "That is already the data folder."
    override fun folderCannotRemember(configDir: String): String = "Quests couldn't save this choice in $configDir."

    override fun folderSwitchScheduled(path: String): String =
        "From the next launch Quests will use $path, with a copy of this device's log. The current folder is left untouched."

    override fun folderSwitched(path: String): String = "Now using $path. The previous folder was left untouched."

    override fun folderSwitchConflict(file: String): String =
        "Kept the current folder: the new one already holds a different $file."

    override fun folderSwitchFailed(path: String): String =
        "Kept the current folder: this device's files could not be copied to $path."

    // Installing on a Mac, from the disk image

    override val installerTitle: String = "Install Quests"
    override val installerBody: String = "Plan your week, and see what each day can hold."
    override val installerAction: String = "Install"
    override val installerReplace: String = "Update Quests"
    override val installerReplaceBody: String =
        "This replaces the Quests you have, and closes it first if it is open. Your quests stay where they are."
    override val installerReplaceAction: String = "Update"
    override fun installerFolder(own: Boolean): String = if (own) "the Applications folder in your home" else "your Applications folder"
    override fun installerWhere(folder: String, megabytes: Int): String = "Takes $megabytes\u00A0MB in $folder"
    override val installerInstalling: String = "Installing…"
    override fun installerCopying(folder: String): String = "Copying into $folder…"
    override val installerDone: String = "Quests is ready"
    override fun installerDoneBody(folder: String): String = "It is in $folder."
    override val installerOpen: String = "Open Quests"
    override val installerAgain: String = "Try again"
    override fun installerNoRoom(needed: Int, free: Int): String =
        "There is not enough room. Quests needs $needed\u00A0MB, and $free\u00A0MB are free."
    override fun installerCannotWrite(folder: String): String = "macOS didn't let Quests into $folder. You can drag it there yourself."
    override val installerShowInFinder: String = "Show in Finder"
    override val installerStillOpen: String = "The Quests you have is still open. Quit it, then try again."
    override fun installerVersion(version: String): String = "Version $version · Free software"
    override val installerLicence: String = "Licence"
    override val installerBack: String = "Back"

    // The tray

    override fun trayToday(done: Int, total: Int): String = if (total == 0) "Today: nothing due" else "Today: $done of $total done"
    override fun trayOverdue(count: Int): String = "Overdue ($count)"
    override fun trayEnergy(energy: Int, band: String, points: Int): String = "Energy $energy · $band  ·  ${pointsAmount(points)}"
    override val trayNextUp: String = "Next up, for your energy"
    override val trayOpenQuest: String = "Open in Quests"
    override val trayNothingToSuggest: String = "Nothing open. Enjoy it."
    override val trayNewQuest: String = "New quest…"
    override val trayOpen: String = "Open Quests"

    // The manual

    override val manualSearch: String = "Search the manual"
    override val manualKeyboard: String = "Keyboard"

    // How numbers, days and dates are written

    /** "1 day", "3 days". */
    private fun plural(count: Int, one: String): String = "${grouped(count.toLong())} $one" + if (count == 1) "" else "s"

    /**
     * "1 210": thousands set apart by a narrow no-break space, the SI
     * convention, which reads the same in every locale and never lets a
     * number wrap in the middle.
     */
    private fun grouped(value: Long): String {
        val digits = abs(value).toString()
        val head = digits.length % 3
        val groups = listOfNotNull(digits.take(head).ifEmpty { null }) + digits.drop(head).chunked(3)
        return (if (value < 0) "−" else "") + groups.joinToString("\u202F")
    }

    // Spelled out rather than taken from java.time's display names, which
    // follow the JVM's default locale: on a machine set to another language
    // they would put foreign day names into an English interface.
    private fun weekdayLong(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "Monday"
        DayOfWeek.TUESDAY -> "Tuesday"
        DayOfWeek.WEDNESDAY -> "Wednesday"
        DayOfWeek.THURSDAY -> "Thursday"
        DayOfWeek.FRIDAY -> "Friday"
        DayOfWeek.SATURDAY -> "Saturday"
        DayOfWeek.SUNDAY -> "Sunday"
    }

    private fun monthLong(month: Month): String = when (month) {
        Month.JANUARY -> "January"
        Month.FEBRUARY -> "February"
        Month.MARCH -> "March"
        Month.APRIL -> "April"
        Month.MAY -> "May"
        Month.JUNE -> "June"
        Month.JULY -> "July"
        Month.AUGUST -> "August"
        Month.SEPTEMBER -> "September"
        Month.OCTOBER -> "October"
        Month.NOVEMBER -> "November"
        Month.DECEMBER -> "December"
    }

    private fun range(first: LocalDate, last: LocalDate, name: (Month) -> String): String =
        if (first.month == last.month) {
            "${first.dayOfMonth} – ${last.dayOfMonth} ${name(last.month)}"
        } else {
            "${first.dayOfMonth} ${name(first.month)} – ${last.dayOfMonth} ${name(last.month)}"
        }

    /** A day in the middle of a sentence: "today", "tomorrow", "Friday 8 January". */
    private fun onThe(date: LocalDate, today: LocalDate): String = when (date) {
        today -> "today"
        today.plusDays(1) -> "tomorrow"
        else -> fieldDate(date, today)
    }

    private fun moment(at: LocalDateTime): String = "${dayDate(at.toLocalDate())} ${clockTime(at.toLocalTime())}"

    /** Up to two decimals and no trailing zeros: "4", "0.4", "0.35". */
    private fun score(value: Double): String =
        BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

    private fun weekFrom(first: LocalDate): String = weekRangeShort(first, first.plusDays(6))

    private const val CANNOT_UNDO = "This cannot be undone."

    private const val MINUTES_A_DAY = 24 * 60
}
