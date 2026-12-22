package cl.nheox.quests.i18n

import cl.nheox.quests.domain.Difficulty
import cl.nheox.quests.domain.DueBucket
import cl.nheox.quests.domain.EnergyBand
import cl.nheox.quests.domain.Fear
import cl.nheox.quests.domain.Language
import cl.nheox.quests.domain.LaunchView
import cl.nheox.quests.domain.PriorityBreakdown
import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.domain.Reminder
import cl.nheox.quests.domain.Repetition
import cl.nheox.quests.domain.SortKey
import cl.nheox.quests.domain.SuggestionReason
import cl.nheox.quests.domain.ThemeMode
import cl.nheox.quests.domain.Urgency
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Month
import java.time.YearMonth

/**
 * Every piece of user-facing text in the app.
 *
 * An interface of named properties rather than a string table looked up by key,
 * because a missing key should be a compile error and not a blank label
 * discovered by a user. Only English ships (§1), but the interface stays: a
 * translation is then one new implementation that the compiler checks for
 * completeness, not a hunt through every screen for hard-coded text.
 *
 * Every string here was written fresh for this app. Nothing is lifted from the
 * app that inspired it (§2).
 */
public interface Strings {
    // The parts of the app

    public val appName: String
    public val navStanding: String
    public val navToday: String
    public val navLogbook: String
    public val navSkills: String
    public val navStats: String
    public val navScratchpad: String
    public val navRewards: String
    public val navShop: String
    public val navInventory: String
    public val navProfile: String
    public val navSettings: String
    public val navManual: String
    public val sectionProjects: String
    public val sectionProgress: String
    public val sectionRewards: String
    public fun view(value: QuestView): String
    public fun launchView(value: LaunchView): String
    public fun todayProgress(done: Int, total: Int): String

    // Menus

    public val menuFile: String
    public val menuEdit: String
    public val menuQuest: String
    public val menuView: String
    public val menuGo: String

    /** The menu every Mac app has for its window. */
    public val menuWindow: String

    public val menuHelp: String
    public val menuPlanFor: String
    public val menuRate: String
    public val menuOrganise: String
    public val menuMoreLists: String

    // What can be done with quests

    public val actionNewQuest: String
    public val actionAddQuest: String
    public val actionComplete: String
    public val actionFail: String
    public val actionReopen: String
    public val actionMarkWorked: String
    public val actionDuplicate: String
    public val actionDelete: String
    public val actionAddSubQuest: String
    public val actionMoveUnder: String
    public val actionPromote: String
    public val actionPinToTop: String
    public val actionPinToBottom: String
    public val actionClearPin: String
    public val actionSkills: String
    public val actionShareAsText: String
    public val actionExportBranch: String
    public val actionShowInTree: String
    public val actionSelect: String
    public val actionSelectAll: String
    public val actionClearSelection: String

    // What can be done with the app

    public val actionQuickCapture: String
    public val actionWhatNow: String
    public val actionPickRandom: String
    public val actionPlanTheWeek: String
    public val actionSearch: String
    public val actionCommandPalette: String
    public val actionUndo: String
    public val actionExportNow: String
    public val actionOpenFolder: String
    public val actionChooseFolder: String
    public val actionReload: String
    public val actionCompact: String
    public val actionThisWeek: String
    public val actionPreviousWeek: String
    public val actionNextWeek: String
    public val actionExpandAll: String
    public val actionCollapseAll: String
    public val actionSidebar: String
    public val actionFullScreen: String
    public val actionMinimise: String

    /** Between the window's own size and as large as the screen lets it be. */
    public val actionZoom: String

    public val actionCloseWindow: String
    public val actionQuit: String

    // What can be done anywhere

    public val actionAdd: String
    public val actionSave: String
    public val actionCancel: String
    public val actionClose: String
    public val actionDone: String
    public val actionClear: String
    public val actionRemove: String

    /** In a menu: opens the dialog to change it in. */
    public val actionEdit: String

    /** In a menu: asks first. */
    public val actionDeleteAsk: String

    public val actionMore: String
    public val actionShowAll: String
    public val actionFold: String
    public val actionUnfold: String
    public val actionCut: String
    public val actionCopy: String
    public val actionPaste: String

    // Keys

    public val keysMoving: String

    /** The keys that move around, which no menu holds, and what each does. */
    public val keysMovingRows: List<Pair<String, String>>

    // How quests are rated, repeated and ordered

    public fun difficulty(value: Difficulty): String
    public fun fear(value: Fear): String
    public fun urgency(value: Urgency): String

    /** "high urgency", "critical": said on a row only when it is high. */
    public fun urgencyMeta(urgency: Urgency): String

    /** "Every day", "Every 3 weeks". */
    public fun repetitionLabel(repetition: Repetition): String

    public fun bucket(value: DueBucket): String
    public val sortBy: String
    public fun sortKey(value: SortKey): String
    public val sortAscending: String
    public val sortDescending: String

    /** "Sort: level". */
    public fun sortedBy(what: String): String

    public val pinnedToTop: String
    public val pinnedToBottom: String

    // Amounts

    public val level: String
    public val xp: String
    public fun levelShort(level: Int): String
    public fun xpAmount(amount: Int): String
    public fun xpGained(xp: Int): String
    public fun pointsAmount(amount: Int): String

    /** "Level 12 · 8 410 XP". */
    public fun levelAndXp(level: Int, xp: Long): String

    /** "60 XP until level 9". */
    public fun xpUntilLevel(xp: Long, level: Int): String

    /** "31 / 340 XP": XP into the current level against what the level takes. */
    public fun xpProgress(total: Long, nextLevelAt: Long): String

    public fun percent(value: Float): String

    /** "38 of 84". */
    public fun outOf(count: Int, total: Int): String

    /** "+3 more". */
    public fun moreCount(count: Int): String

    /** "Write methods and 2 more": which quests a message is about. */
    public fun andMore(title: String, count: Int): String

    public fun daysCount(days: Int): String

    /** "45 min", "1h", "2h 30m". */
    public fun durationShort(minutes: Int): String

    /** How long the quests of a day take: "2h 30m", or "~2h 30m" when part of it is a guess. */
    public fun dayLoad(minutes: Int, rough: Boolean): String

    /** "14 quests · ~11h 30m". */
    public fun workSummary(count: Int, minutes: Int, rough: Boolean): String

    /** "14 quests". */
    public fun countQuests(count: Int): String

    public fun countSubQuests(count: Int): String
    public fun countOpen(count: Int): String
    public fun countSelected(count: Int): String
    public fun countSkills(count: Int): String

    /** "3 overdue", beside how much of today is done. */
    public fun overdueCount(count: Int): String

    public fun stillOpen(count: Int): String

    // Days and dates

    /** "Today", "Tomorrow", "Yesterday", or the day of the week. */
    public fun dayName(date: LocalDate, today: LocalDate): String

    /** "22 Dec". */
    public fun dayDate(date: LocalDate): String

    /** "Today 15:00", "Friday", "14 Jan", "14 Jan 2028": as short as it can be without leaving a doubt. */
    public fun dayAndTime(due: LocalDate, time: LocalTime?, today: LocalDate): String

    /** "15:00". */
    public fun clockTime(time: LocalTime): String

    /** "Thursday 22 October", the date beside the Standing title. */
    public fun longDate(date: LocalDate): String

    /** A date as a field shows it: [longDate], with the year when it is not this one. */
    public fun fieldDate(date: LocalDate, today: LocalDate): String

    /** "due today 15:00", "due tomorrow", "due Friday", "due 14 Nov", "overdue 3 days". */
    public fun dueMeta(due: LocalDate, time: LocalTime?, today: LocalDate): String

    /** "3 days late". */
    public fun daysLate(due: LocalDate, today: LocalDate): String

    /** "last worked on today", "… yesterday", "… 3 days ago", "… 3 Sep". */
    public fun lastWorkedOn(date: LocalDate, today: LocalDate): String

    /** "Added today", "Added 3 Sep". */
    public fun addedOnDay(date: LocalDate, today: LocalDate): String

    /** "10 min before", "1 day before", "When it is due". */
    public fun reminder(reminder: Reminder): String

    /** "Reminder today 14:30", "Reminder tomorrow 09:00", "Reminder Thu 29 Oct 09:00". */
    public fun reminderAt(moment: LocalDateTime, today: LocalDate): String

    /** "22 – 28 December", "29 December – 4 January". */
    public fun weekRange(first: LocalDate, last: LocalDate): String

    /** The same where there is less room: "22 – 28 Dec", "29 Dec – 4 Jan". */
    public fun weekRangeShort(first: LocalDate, last: LocalDate): String

    /** "October 2026", the title of a month in the calendar. */
    public fun monthYear(month: YearMonth): String

    public fun monthShort(month: Month): String
    public fun weekdayShort(day: DayOfWeek): String

    /** The single letter under a day of the week's bar chart. */
    public fun weekdayInitial(day: DayOfWeek): String

    public val previousMonth: String
    public val nextMonth: String

    // The planner

    public val viewWeek: String
    public val viewList: String
    public val viewTree: String
    public val unscheduled: String
    public val unscheduledHint: String
    public val unscheduledEmpty: String
    public val actionShowUnscheduled: String
    public val actionHideUnscheduled: String
    public val overdue: String
    public val actionMoveToToday: String
    public val weekAhead: String

    /** A day with nothing on it, where its load would be. */
    public val dayFree: String

    // Another day for a quest

    public val rescheduleToday: String
    public val rescheduleTomorrow: String
    public val reschedulePlusWeek: String
    public val reschedulePlusMonth: String
    public val rescheduleNextRepetition: String
    public val reschedulePickDay: String

    // Lists, and what they say with nothing in them

    public val messageSearchPlaceholder: String
    public val searchHint: String
    public val messageNoResults: String
    public val messageNoQuests: String
    public val messageNothingDueToday: String
    public val messageNoOverdue: String
    public val messageNothingUpcoming: String
    public val messageNoReminders: String
    public val messageNoSkillQuests: String
    public val questsEmpty: String
    public val questsEmptyHint: String
    public val todayEmptyHint: String
    public val logbookEmpty: String

    // What was just done

    public fun questsCompleted(count: Int): String
    public fun questsFailed(count: Int): String
    public fun questsDeleted(count: Int): String

    /** "Added to Friday 8 January", for a quest that went to a day that is not on screen. */
    public fun addedOn(date: LocalDate?, today: LocalDate): String

    /** "Moved to Friday 8 January", or to no day at all. */
    public fun rescheduledTo(date: LocalDate?, today: LocalDate): String

    /** "Moved 1 quest", "Moved 3 quests": the snackbar after Move under…. */
    public fun questsMoved(count: Int): String

    /** "under Methods" or "to the top level", under the snackbar's line. */
    public fun movedDetail(parentTitle: String?): String

    public val messageSkipped: String
    public val messageMarkedWorked: String
    public fun levelUpMessage(skill: String, level: Int): String
    public val messageRewardClaimed: String
    public fun boughtItem(name: String): String
    public fun itemWorking(name: String): String
    public val messageNotEnoughPoints: String

    /** "Cleared 3 finished lines". */
    public fun scratchpadCleared(count: Int): String

    public val messageCopied: String
    public val messageExported: String

    /**
     * What exporting a branch did: saved as [savedAs] (a path inside the data
     * folder, or null if writing failed) and [copied] to the clipboard or not.
     */
    public fun branchExported(savedAs: String?, copied: Boolean): String

    public fun compactedSummary(events: Int, fields: Int): String
    public val messageNothingToCompact: String
    public val messageCaptureUnavailable: String

    /** A change that could not be written to [folder], with the system's own [reason] if it gave one. */
    public fun notSaved(folder: String, reason: String?): String
    public fun folderNotFound(folder: String): String

    // A new quest

    public val messageQuickAddPlaceholder: String
    public val actionCreateQuest: String
    public val newSubQuest: String
    public val subQuestPlaceholder: String
    public val newQuestShowSyntax: String
    public val newQuestHideSyntax: String

    /** One line that uses most of what [quickAddSyntax] lists. */
    public val quickAddExample: String

    /** What can be typed into a new quest's title, and what it sets. */
    public val quickAddSyntax: List<Pair<String, String>>

    // A quest's details

    public val formSchedule: String
    public val fieldDueDate: String
    public val fieldDueTime: String
    public val fieldRepetition: String
    public val repeatNever: String
    public val fieldReminders: String
    public val actionAddReminder: String
    public val remindersNeedDay: String
    public val formEffort: String
    public val fieldEstimate: String
    public val noEstimate: String
    public val fieldDifficulty: String
    public val fieldFear: String
    public val fieldUrgency: String
    public val fieldRewardBonus: String
    public val formOrganise: String
    public val fieldSkills: String
    public val fieldNone: String
    public val fieldParent: String
    public val topLevel: String
    public val formOrder: String

    /** "9.4". */
    public fun priorityScore(breakdown: PriorityBreakdown): String

    /** "urgency 4 · due 5 · fear 0.4 · age 0": where the score comes from. */
    public fun priorityParts(breakdown: PriorityBreakdown): String

    public val fieldTitle: String
    public val notesPlaceholder: String
    public val subQuestsHeading: String

    /** "Pays 24 XP and 8 points". */
    public fun pays(xp: Int, points: Int): String

    /** "Finished 14 Dec 16:20 · 24 XP · 8 points". */
    public fun finishedFor(at: LocalDateTime, xp: Int, points: Int): String

    /** "Failed 14 Dec 16:20". */
    public fun failedOn(at: LocalDateTime): String

    // Choosing from a list

    public val pickerMove: String
    public val pickerChoose: String
    public val pickerClose: String
    public val pickerSearchSkills: String
    public val pickerSearchQuests: String
    public val pickerDurationHint: String
    public val pickerRepeatHint: String

    /** The picker's create line: "+ New skill “Cooking”", or "+ New skill…" before anything is typed. */
    public fun newSkill(name: String): String

    /** The duration picker's create line: "Use 37 min", or a prompt while nothing usable is typed. */
    public fun useMinutes(minutes: Int?): String

    /** The repeat picker's create line: "Every 3 days", or a prompt while nothing usable is typed. */
    public fun useRepetition(repetition: Repetition?): String

    public val messageCommandPlaceholder: String

    // What now?

    public val suggesterTime: String
    public fun suggestionReason(value: SuggestionReason): String
    public val suggesterNoCandidates: String

    /** "Fresh draw · 2 left": three other picks, for one of the item. */
    public fun useFreshDraw(quantity: Int): String

    // Standing

    public val standingXpThisWeek: String

    /** "up from 148 last week", "down from 210 last week", "same as last week", "nothing last week". */
    public fun weekVsLast(thisWeek: Int, lastWeek: Int): String

    public val standingClosestSkill: String
    public val standingLastTwelveWeeks: String
    public val statActiveDays: String
    public val statsStreak: String

    /** The ends of the heatmap's key, from an empty day to the best one. */
    public val heatmapLess: String

    public val heatmapMore: String

    /** A heatmap cell's tooltip: "Tue 14 Oct · 45 XP · 3 quests". */
    public fun heatmapDay(date: LocalDate, xp: Int, quests: Int): String

    /** What a screen reader hears for the whole heatmap. */
    public fun heatmapDescription(xp: Int, activeDays: Int, todayXp: Int): String

    // Insight

    public val insightSubtitle: String
    public val completedLast7Days: String
    public val xpLast7Days: String
    public val statsOverdue: String
    public val statsFearLog: String
    public val statsFearLogBody: String
    public val statsXpPerWeek: String

    /** "12 – 18 Oct · 340 XP · 9 quests". */
    public fun weekNote(first: LocalDate, xp: Int, quests: Int): String

    public val statsCompletionRate: String

    /** "12 – 18 Oct · 9 of 11 finished". */
    public fun weekRate(first: LocalDate, completed: Int, ended: Int): String

    public val statsSkillGrowth: String
    public val statsOf30Days: String

    /** The best streak of a skill that has none now: "best 6 days". */
    public fun bestStreak(days: Int): String

    public val statsNotEnoughData: String
    public val statsThisWeek: String
    public val statsCompleted: String
    public val statsFailed: String

    // Skills

    public val actionNewSkill: String
    public val skillNotStarted: String
    public val skillNoXp: String
    public val skillsUncategorised: String
    public val skillSortLevel: String
    public val skillSortName: String
    public val skillSortRecent: String
    public val actionShowSkillQuests: String
    public val skillsBalance: String
    public val skillsBalanceCaption: String

    /** Said in place of the balance of fewer skills than make a shape. */
    public val skillsBalanceNeedsMore: String

    public val skillsChoose: String

    /** "Bioinformatics: 1 204 XP, level 9". */
    public fun skillStanding(name: String, xp: Long, level: Int): String

    public val skillsEmpty: String
    public val skillsEmptyHint: String

    // Rewards, the shop and the inventory

    public val actionNewReward: String
    public val rewardsSubtitle: String
    public val sectionReadyToClaim: String
    public val sectionSavingUp: String

    /** "claimed 3 times · +5 points after every 2 claims", or what applies of it. */
    public fun rewardDescription(claimCount: Int, costIncrement: Int?, incrementEvery: Int?): String

    /** "52 more points needed": why a reward cannot be claimed yet. */
    public fun morePointsNeeded(points: Int): String

    /** "● You have 148 points": the purse at the top of a catalogue. */
    public fun youHavePoints(points: Int): String

    public val actionClaim: String
    public val rewardsEmpty: String
    public val rewardsEmptyHint: String
    public val shopSubtitle: String
    public val sectionActiveNow: String
    public val sectionForSale: String
    public fun activeUntil(time: LocalTime): String

    /** "you have 3". */
    public fun youHave(quantity: Int): String

    public val actionBuy: String
    public val actionNewItem: String
    public val inventorySubtitle: String
    public val sectionConsumables: String
    public val sectionKeepsakes: String

    /** "3 left". */
    public fun itemsLeft(quantity: Int): String

    public val itemOutOfStock: String
    public val actionUse: String
    public val actionRestock: String
    public val actionGoToShop: String
    public val inventoryEmpty: String
    public val inventoryEmptyHint: String

    // Changing or deleting a skill, a reward or an item

    public val editSkill: String
    public val editReward: String
    public val editItem: String
    public val fieldName: String
    public val fieldCategory: String

    /** What a category is for, by example. */
    public val categoryPlaceholder: String

    public val fieldCost: String
    public val fieldPoints: String

    /** What a reward's cost rises by, in points, and after how many claims it does. */
    public val fieldCostIncrement: String

    public val fieldIncrementEvery: String
    public val fieldClaims: String
    public val fieldQuantity: String
    public val fieldConsumable: String
    public val consumableBody: String
    public val keepsakeBody: String

    /** "Delete “Cooking”?" */
    public fun deleteAsk(name: String): String

    /** What goes with a skill of [xp]. */
    public fun deleteSkillBody(xp: Long): String

    public val deleteRewardBody: String
    public val deleteItemBody: String

    // The scratchpad

    public val actionNewNote: String
    public val scratchpadSubtitle: String
    public val scratchpadPlaceholder: String
    public val actionPromoteNote: String

    /** What a scratchpad line that became a quest is marked with. */
    public val scratchpadPromoted: String

    public val actionOpenQuest: String
    public val actionCopyAll: String
    public val actionClearFinished: String
    public val scratchpadEmpty: String
    public val scratchpadEmptyHint: String

    // The profile

    public val profileSubtitle: String
    public val profileYou: String
    public val profileName: String
    public val profileNameBody: String
    public val profileRecord: String
    public val statOpen: String
    public val statCompleted: String
    public val statFailed: String
    public val statBestStreak: String
    public val statSkills: String
    public val statPoints: String
    public val statClaimed: String
    public val actionSeeInsight: String

    // Settings

    public val settingsGeneral: String
    public val settingsLaunchView: String
    public val settingsLaunchViewBody: String
    public val settingsTheme: String
    public val settingsThemeBody: String

    /** "System", "Dark", "Light". */
    public fun themeMode(value: ThemeMode): String

    public val settingsOpenAtLogin: String
    public val settingsOpenAtLoginBody: String
    public val settingsOpenAtLoginUnavailable: String
    public val settingsTray: String
    public val settingsTrayBody: String
    public val settingsReminders: String
    public val settingsRemindersBody: String

    // Energy

    public val energy: String
    public fun energyBand(value: EnergyBand): String
    public val energyHowSet: String
    public val energyAuto: String
    public val energyAutoBody: String
    public val energyManual: String
    public val energyManualBody: String
    public val energyTimes: String
    public val energyTimesBody: String
    public val energyLevel: String
    public val energyLevelBody: String
    public val energyNow: String
    public val energyNote: String

    // Settings: your data

    public val settingsYourData: String
    public val settingsDataFolder: String
    public val settingsDataFolderBody: String

    /** Over the path of the data folder. */
    public val settingsWhere: String

    public fun folderSwitchPending(path: String): String
    public val settingsDevice: String
    public val settingsDeviceShort: String
    public val settingsCalendarFile: String
    public val settingsCalendarBody: String
    public val settingsMarkdownFile: String
    public val settingsMarkdownBody: String
    public val settingsExportBody: String

    // Settings: a key for quick capture

    public val settingsHotkey: String
    public val settingsHotkeyBody: String
    public val settingsHotkeyInstall: String
    public val settingsHotkeyInstalled: String
    public val settingsHotkeyFailed: String
    public val settingsCaptureCommand: String

    /** Where the app cannot set the key itself: what to do with the command shown beside it. */
    public val settingsCaptureCommandBody: String

    // Settings: the rest

    public val settingsAdvanced: String
    public val settingsFailureCosts: String
    public val settingsFailureCostsBody: String
    public val settingsReloadBody: String
    public val settingsCompactBody: String
    public val settingsAbout: String
    public val settingsLicence: String

    /** "1 204 events replayed". */
    public fun eventsReplayed(count: Int): String

    public fun skippedLinesWarning(count: Int): String

    /** What it means that lines of the log could not be read. */
    public val skippedLinesBody: String

    // Choosing the data folder

    public val firstRunTitle: String
    public val firstRunBody: String
    public val firstRunChoose: String

    /** "Use ~/Quests", the first-run button when the offered folder exists. */
    public fun firstRunUse(path: String): String

    /** "Create ~/Quests", the first-run button when it does not. */
    public fun firstRunCreate(path: String): String

    public val firstRunUseFolder: String
    public val firstRunCreateFolder: String
    public val firstRunNewFolder: String
    public val firstRunEmptyFolder: String

    /** "Existing quests found — 2 devices": one log per device in the folder. */
    public fun firstRunExisting(devices: Int): String

    public val firstRunOtherFiles: String
    public val firstRunPreviousUnavailable: String
    public val firstRunCannotCreate: String
    public val firstRunCannotOpen: String
    public val folderChooserTitle: String
    public val folderNotAFolder: String
    public val folderNotWritable: String
    public val folderAlreadyInUse: String
    public fun folderCannotRemember(configDir: String): String
    public fun folderSwitchScheduled(path: String): String
    public fun folderSwitched(path: String): String
    public fun folderSwitchConflict(file: String): String
    public fun folderSwitchFailed(path: String): String

    // Installing on a Mac, from the disk image

    public val installerTitle: String
    public val installerBody: String
    public val installerAction: String

    /** Where there is a Quests already. */
    public val installerReplace: String
    public val installerReplaceBody: String
    public val installerReplaceAction: String

    /** The folder it goes to. [own] is the one in the person's home, for an account that may not change the shared one. */
    public fun installerFolder(own: Boolean): String
    public fun installerWhere(folder: String, megabytes: Int): String
    public val installerInstalling: String
    public fun installerCopying(folder: String): String
    public val installerDone: String
    public fun installerDoneBody(folder: String): String
    public val installerOpen: String
    public val installerAgain: String
    public fun installerNoRoom(needed: Int, free: Int): String
    public fun installerCannotWrite(folder: String): String
    public val installerShowInFinder: String
    public val installerStillOpen: String
    public fun installerVersion(version: String): String
    public val installerLicence: String
    public val installerBack: String

    // The tray

    public fun trayToday(done: Int, total: Int): String
    public fun trayOverdue(count: Int): String
    public fun trayEnergy(energy: Int, band: String, points: Int): String
    public val trayNextUp: String
    public val trayOpenQuest: String
    public val trayNothingToSuggest: String
    public val trayNewQuest: String
    public val trayOpen: String

    // The manual

    public val manualSearch: String
    public val manualKeyboard: String
}

public object Translations {
    /**
     * Every language resolves to English, including a stored [Language.ES]
     * from an older settings event. The lookup stays so a future translation
     * slots in here without touching the call sites.
     */
    public fun of(language: Language): Strings = when (language) {
        Language.EN, Language.ES -> StringsEn
    }
}
