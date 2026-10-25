package cl.nheox.quests.i18n

import cl.nheox.quests.domain.Difficulty
import cl.nheox.quests.domain.DueBucket
import cl.nheox.quests.domain.EnergyBand
import cl.nheox.quests.domain.Fear
import cl.nheox.quests.domain.LaunchView
import cl.nheox.quests.domain.PriorityBreakdown
import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.domain.RepeatUnit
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
    public val appName: String
    public val tagline: String
    public val navToday: String
    public val navTomorrow: String
    public val navOverdue: String
    public val navNext: String
    public val navPlan: String
    public val navAll: String
    public val navLastSevenDays: String
    public val navNoDueDate: String
    public val navSkills: String
    public val navRewards: String
    public val navInventory: String
    public val navScratchpad: String
    public val navStats: String
    public val navSettings: String
    public val navHelp: String
    public val navStanding: String
    public val sectionQuests: String
    public val sectionProgress: String
    public val sectionApp: String
    public val actionNewQuest: String
    public val actionEdit: String
    public val actionDuplicate: String
    public val actionDelete: String
    public val actionComplete: String
    public val actionFail: String
    public val actionReopen: String
    public val actionMarkWorked: String
    public val actionPinToTop: String
    public val actionPinToBottom: String
    public val actionClearPin: String
    public val actionPromote: String
    public val actionAddSubQuest: String
    public val actionSearch: String
    public val actionUndo: String
    public val actionSave: String
    public val actionCancel: String
    public val actionClose: String
    public val actionClear: String
    public val actionAdd: String
    public val actionRemove: String
    public val actionClaim: String
    public val actionUse: String
    public val actionRestock: String
    public val actionPickRandom: String
    public val actionShareAsText: String
    public val actionShowInPlan: String
    public val actionCreateQuest: String
    public val newQuestTitleHint: String
    public val newQuestShowSyntax: String
    public val newQuestHideSyntax: String

    /** "Due today unless the title gives a date": the default a list's own day sets. */
    public fun newQuestDefaultDue(due: LocalDate, today: LocalDate): String
    public val actionExportBranch: String
    public val actionExpandAll: String
    public val actionCollapseAll: String
    public val actionCopyAll: String
    public val actionClearFinished: String
    public val actionClearSelection: String
    public val actionCommandPalette: String
    public val actionQuickCapture: String
    public val actionWhatNow: String
    public val actionExportNow: String
    public val actionChooseFolder: String
    public val actionReload: String
    public val actionCompact: String
    public val actionOpenFolder: String
    public val actionBack: String
    public val actionDone: String
    public val actionPromoteNote: String
    public val fieldTitle: String
    public val fieldNotes: String
    public val fieldDifficulty: String
    public val fieldFear: String
    public val fieldUrgency: String
    public val fieldEstimate: String
    public val fieldDueDate: String
    public val fieldDueTime: String
    public val fieldRepetition: String
    public val fieldReminders: String
    public val fieldSkills: String
    public val fieldCategory: String
    public val fieldCost: String
    public val fieldCostIncrement: String
    public val fieldIncrementEvery: String
    public val fieldQuantity: String
    public val fieldConsumable: String
    public val fieldName: String
    public val fieldRewardBonus: String
    public val fieldRewardBonusBody: String
    public val fieldPoints: String
    public val fieldNone: String
    public val fieldOptional: String
    public val rescheduleToday: String
    public val rescheduleTomorrow: String
    public val reschedulePlusWeek: String
    public val reschedulePlusMonth: String
    public val rescheduleNextRepetition: String
    public val rescheduleClear: String
    public val rescheduleTitle: String
    public val rescheduleOverdueTitle: String
    public val rescheduleOverdueBody: String
    public val sortBy: String
    public val sortAscending: String
    public val sortDescending: String
    public val statsTitle: String
    public val statsFearLog: String
    public val statsFearLogBody: String
    public val statsTrends: String
    public val statsXpPerWeek: String
    public val statsCompletionRate: String
    public val statsSkillGrowth: String
    public val statsRadar: String
    public val statsStreak: String
    public val statsLongestStreak: String
    public val statsOpen: String
    public val statsOverdue: String
    public val statsCompleted: String
    public val statsFailed: String
    public val statsThisWeek: String
    public val statsAllTime: String
    public val statsStillAvoiding: String
    public val statsNotEnoughData: String
    public val statsDays: String
    public val level: String
    public val xp: String
    public val rewardPoints: String
    public val energy: String
    public val energyManual: String
    public val energyManualBody: String
    public val energyAuto: String
    public val energyAutoBody: String
    public val energyHigh: String
    public val energyMedium: String
    public val energyLow: String
    public val energySpent: String
    public val energyNote: String
    public val suggesterTitle: String
    public val suggesterMinutes: String
    public val suggesterNoCandidates: String
    public val suggesterRefresh: String
    public val standingLastTwelveWeeks: String
    public val standingHeatmapCaption: String
    public val standingXpThisWeek: String
    public val standingClosestSkill: String
    public val standingWhatNow: String
    public val standingNothingOpen: String
    public val actionStart: String
    public val messageNoQuests: String
    public val messageNothingDueToday: String
    public val messageNoOverdue: String
    public val messageNoReminders: String
    public val pickerMove: String
    public val pickerChoose: String
    public val pickerClose: String
    public val pickerSearchSkills: String
    public val pickerSearchQuests: String
    public val pickerDurationHint: String
    public val pickerRepeatHint: String
    public val actionMoveUnder: String
    public val actionAddInline: String
    public val actionChange: String
    public val rewardsSubtitle: String
    public val inventorySubtitle: String
    public val sectionReadyToClaim: String
    public val sectionSavingUp: String
    public val sectionConsumables: String
    public val sectionKeepsakes: String
    public val actionNewReward: String
    public val actionNewItem: String
    public val itemOutOfStock: String
    public val skillsBalance: String
    public val skillsChoose: String
    public val skillsBalanceCaption: String
    public val skillsUncategorised: String
    public val skillNotStarted: String
    public val skillNoXp: String
    public val actionNewSkill: String
    public val skillSortLevel: String
    public val skillSortName: String
    public val skillSortRecent: String
    public val settingsGeneral: String
    public val settingsTheme: String
    public val settingsThemeBody: String
    public val settingsTrayBody: String
    public val energyHowSet: String
    public val energyTimes: String
    public val energyTimesBody: String
    public val energyLevel: String
    public val energyLevelBody: String
    public val energyNow: String
    public val settingsRemindersBody: String
    public val settingsYourData: String
    public val settingsDataFolder: String
    public val settingsDataFolderBody: String
    public val settingsDeviceShort: String
    public val settingsCalendarFile: String
    public val settingsCalendarBody: String
    public val settingsMarkdownFile: String
    public val settingsMarkdownBody: String
    public val settingsExportBody: String
    public val settingsHotkeyBody: String
    public val settingsAdvanced: String
    public val settingsCompactBody: String
    public val settingsReloadBody: String
    public val fieldParent: String
    public val topLevel: String
    public val repeatNever: String
    public val noEstimate: String
    public val messageNotEnoughPoints: String
    public val messageQuestCompleted: String
    public val messageQuestFailed: String
    public val messageQuestDeleted: String
    public val messageRewardClaimed: String
    public val messageSaved: String
    public val messageExported: String
    public val messageCopied: String
    public val messageSearchPlaceholder: String
    public val messageCommandPlaceholder: String
    public val messageQuickAddPlaceholder: String
    public val messageNoResults: String
    public val messageSelected: String
    public val messageSubQuests: String
    public val messageLogLines: String
    public val messageSkippedLines: String
    public val messageCompacted: String
    public val messageNothingToCompact: String
    public val settingsDevice: String
    public val settingsFailureCosts: String
    public val settingsFailureCostsBody: String
    public val settingsReminders: String
    public val settingsTray: String
    public val settingsLaunchView: String
    public val settingsLaunchViewBody: String
    public val settingsHotkey: String
    public val settingsHotkeyInstall: String
    public val settingsHotkeyInstalled: String
    public val settingsHotkeyFailed: String
    public val settingsAbout: String
    public val settingsLicence: String
    public val firstRunTitle: String
    public val firstRunBody: String
    public val firstRunChoose: String
    public val firstRunUseFolder: String
    public val firstRunCreateFolder: String
    public val firstRunNewFolder: String
    public val firstRunEmptyFolder: String
    public val firstRunOtherFiles: String
    public val firstRunPreviousUnavailable: String
    public val firstRunCannotCreate: String
    public val firstRunCannotOpen: String
    public val folderChooserTitle: String
    public val folderNotAFolder: String
    public val folderNotWritable: String
    public val folderAlreadyInUse: String
    public val helpTitle: String
    public val helpShortcuts: String
    public val helpQuickAdd: String
    public val helpQuickAddBody: String
    public val helpHotkeyTitle: String
    public val helpSyncTitle: String
    public val helpCalendarTitle: String
    public val scratchpadPlaceholder: String
    public val scratchpadGlobal: String
    public val scratchpadForQuest: String

    /** "Cleared 3 finished lines". */
    public fun scratchpadCleared(count: Int): String

    /**
     * What exporting a branch did: saved as [savedAs] (a path inside the data
     * folder, or null if writing failed) and [copied] to the clipboard or not.
     */
    public fun branchExported(savedAs: String?, copied: Boolean): String
    public val skillsEmpty: String
    public val rewardsEmpty: String
    public val inventoryEmpty: String
    public val questsEmpty: String
    public val balanceNote: String
    public val pinnedToTop: String
    public val pinnedToBottom: String
    public val priorityAutomatic: String
    public val messageCaptureUnavailable: String

    public fun xpAmount(amount: Int): String
    public fun pointsAmount(amount: Int): String
    public fun levelUpMessage(skill: String, level: Int): String
    public fun countSelected(count: Int): String
    public fun countSubQuests(count: Int): String
    public fun countOverdue(count: Int): String
    public fun countOpen(count: Int): String
    public fun dueOn(date: String): String
    public fun completedOn(date: String): String
    public fun repeatsEvery(every: Int, unit: String): String
    public fun remindBefore(minutes: Int): String
    public fun skippedLinesWarning(count: Int): String
    public fun compactedSummary(events: Int, fields: Int): String
    public fun streakDays(days: Int): String
    public fun percent(value: Float): String

    /** "of 7 done", after the big count of quests finished today. */
    public fun todayOfTotal(total: Int): String

    /** "quest" or "quests", after the big overdue count. */
    public fun questsWord(count: Int): String

    /** "up from 148 last week", "down from 210 last week", "same as last week", "nothing last week". */
    public fun weekVsLast(thisWeek: Int, lastWeek: Int): String

    /** "60 XP until level 9". */
    public fun xpUntilLevel(xp: Long, level: Int): String

    /** "level 14", beside a skill's bar. */
    public fun levelLower(level: Int): String

    /** "11 days", "1 day", "today": how long an overdue quest has waited. */
    public fun overdueFor(days: Long): String

    /** "+3 more". */
    public fun moreCount(count: Int): String

    /** The picker's create line: "+ New skill “Cooking”", or "+ New skill…" before anything is typed. */
    public fun newSkill(name: String): String

    /** The duration picker's create line: "Use 37 min", or a prompt while nothing usable is typed. */
    public fun useMinutes(minutes: Int?): String

    /** "Every day", "Every 3 weeks". */
    public fun repetitionLabel(repetition: Repetition): String

    /** The repeat picker's create line: "Every 3 days", or a prompt while nothing usable is typed. */
    public fun useRepetition(repetition: Repetition?): String

    /** "● You have 148 points": the purse at the top of a catalogue. */
    public fun youHavePoints(points: Int): String

    /** "52 more points needed": why a reward cannot be claimed yet. */
    public fun morePointsNeeded(points: Int): String

    /** "claimed 3 times · +5 points after every 2 claims", or what applies of it. */
    public fun rewardDescription(claimCount: Int, costIncrement: Int?, incrementEvery: Int?): String

    /** "consumable" or "keeps", for an inventory item. */
    public fun itemDescription(consumable: Boolean): String

    /** "you have 3". */
    public fun youHave(quantity: Int): String

    /** "System", "Dark", "Light". */
    public fun themeMode(value: ThemeMode): String

    /** "Sort: level". */
    public fun sortedBy(what: String): String

    /** "last worked on today", "… yesterday", "… 3 days ago", "… on 3 Sep". */
    public fun lastWorkedOn(date: LocalDate, today: LocalDate): String

    /** "31 / 340 XP": XP into the current level against what the level takes. */
    public fun xpProgress(total: Long, nextLevelAt: Long): String

    /** "Moved 1 quest", "Moved 3 quests": the snackbar after Move under…. */
    public fun questsMoved(count: Int): String

    /** "under Methods" or "to the top level", under the snackbar's line. */
    public fun movedDetail(parentTitle: String?): String

    /** "due today 15:00", "due tomorrow", "due Friday", "due 14 Nov", "overdue 3 days". */
    public fun dueMeta(due: LocalDate, time: LocalTime?, today: LocalDate): String

    /** "45 min", "90 min", "2h 30m": an estimate, short. */
    public fun durationShort(minutes: Int): String

    /** "high urgency", "critical": said on a row only when it is high. */
    public fun urgencyMeta(urgency: Urgency): String

    /** "Reminder today 14:30", "Reminder tomorrow 09:00", "Reminder Thu 29 Oct 09:00". */
    public fun reminderAt(moment: LocalDateTime, today: LocalDate): String

    /** "10 min · 6 XP", or "6 XP" when the quest has no estimate. */
    public fun questMeta(minutes: Int?, xp: Int): String

    /** The line over the What now? picks: why these, at this energy. */
    public fun energyCaption(band: EnergyBand): String

    /** The single letter under a day of the week's bar chart. */
    public fun weekdayInitial(day: DayOfWeek): String

    /** A heatmap cell's tooltip: "Tue 14 Oct · 45 XP · 3 quests". */
    public fun heatmapDay(date: LocalDate, xp: Int, quests: Int): String

    /** What a screen reader hears for the whole heatmap. */
    public fun heatmapDescription(xp: Int, activeDays: Int, todayXp: Int): String

    /** "Thursday 22 October", the date beside the Standing title. */
    public fun longDate(date: LocalDate): String

    /** A date as a field shows it: [longDate], with the year when it is not this one. */
    public fun fieldDate(date: LocalDate, today: LocalDate): String

    /** "October 2026", the title of a month in the calendar. */
    public fun monthYear(month: YearMonth): String

    public fun weekdayShort(day: DayOfWeek): String
    public fun monthShort(month: Month): String

    /** "Use ~/Quests", the first-run button when the offered folder exists. */
    public fun firstRunUse(path: String): String

    /** "Create ~/Quests", the first-run button when it does not. */
    public fun firstRunCreate(path: String): String

    /** "Existing quests found — 2 devices": one log per device in the folder. */
    public fun firstRunExisting(devices: Int): String

    public fun folderCannotRemember(configDir: String): String
    public fun folderSwitchScheduled(path: String): String
    public fun folderSwitchPending(path: String): String
    public fun folderSwitched(path: String): String
    public fun folderSwitchConflict(file: String): String
    public fun folderSwitchFailed(path: String): String

    /** "Priority 9.4 — urgency 4 · due 5 · fear 0.4 · age 0", for the detail pane. */
    public fun priorityBreakdown(breakdown: PriorityBreakdown): String

    public fun difficulty(value: Difficulty): String
    public fun fear(value: Fear): String
    public fun urgency(value: Urgency): String
    public fun repeatUnit(value: RepeatUnit): String
    public fun view(value: QuestView): String
    public fun bucket(value: DueBucket): String
    public fun sortKey(value: SortKey): String
    public fun energyBand(value: EnergyBand): String
    public fun launchView(value: LaunchView): String
    public fun suggestionReason(value: SuggestionReason): String
    public fun deletedDetail(title: String, count: Int): String
    public val newSubQuest: String
    public fun underParent(title: String): String
    public val subQuestPlaceholder: String
    public val inAWeek: String
    public val actionCreateSubQuest: String
    public val actionMore: String
    public val messageMarkedWorked: String
    public val navLogbook: String
    public val navShop: String
    public val navProfile: String
    public val navManual: String
    public val sectionProjects: String
    public val sectionRewards: String
    public fun levelShort(level: Int): String
    public fun todayProgress(done: Int, total: Int): String
    public val viewList: String
    public val viewTree: String
    public val messageNothingUpcoming: String
    public val messageNoSkillQuests: String
    public fun filteredBySkill(name: String): String
    public val shopSubtitle: String
    public val sectionActiveNow: String
    public val sectionForSale: String
    public fun activeUntil(time: LocalTime): String
    public val actionBuy: String
    public fun boughtItem(name: String): String
    public val profileYou: String
    public val profileName: String
    public val profileNameBody: String
    public val profileRecord: String
    public val statCompleted: String
    public val statFailed: String
    public val statThisWeek: String
    public val statSkills: String
    public val statPoints: String
    public val statClaimed: String
    public val statBestStreak: String
    public val statOpen: String
    public fun daysCount(days: Int): String
    public val actionSeeInsight: String
    public val actionNewNote: String
    public fun itemWorking(name: String): String
    public val manualKeyboard: String
    public val manualSearch: String
    public fun trayToday(done: Int, total: Int): String
    public fun trayEnergy(energy: Int, band: String, points: Int): String
    public val trayNextUp: String
    public val trayNothingToSuggest: String
    public fun trayOverdue(count: Int): String
    public val trayNewQuest: String
    public val trayOpen: String
    public val trayOpenQuest: String
    public val trayQuit: String
    public val settingsOpenAtLogin: String
    public val settingsOpenAtLoginBody: String
    public val settingsOpenAtLoginUnavailable: String
}

public object Translations {
    /**
     * Every language resolves to English, including a stored
     * [cl.nheox.quests.domain.Language.ES] from an older settings event. The
     * lookup stays so a future translation slots in here without touching the
     * call sites.
     */
    public fun of(language: cl.nheox.quests.domain.Language): Strings = when (language) {
        cl.nheox.quests.domain.Language.EN, cl.nheox.quests.domain.Language.ES -> StringsEn
    }
}
