package cl.nheox.quests.projection

import cl.nheox.quests.domain.Difficulty
import cl.nheox.quests.domain.EnergyMode
import cl.nheox.quests.domain.Fear
import cl.nheox.quests.domain.InventoryItem
import cl.nheox.quests.domain.Iso
import cl.nheox.quests.domain.Language
import cl.nheox.quests.domain.LaunchView
import cl.nheox.quests.domain.Profile
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.domain.Reminder
import cl.nheox.quests.domain.Repetition
import cl.nheox.quests.domain.Reward
import cl.nheox.quests.domain.ScratchpadEntry
import cl.nheox.quests.domain.Settings
import cl.nheox.quests.domain.Skill
import cl.nheox.quests.domain.ThemeMode
import cl.nheox.quests.domain.Urgency
import cl.nheox.quests.events.EventCodec
import cl.nheox.quests.events.FieldPatch
import cl.nheox.quests.events.ItemFields
import cl.nheox.quests.events.NoteFields
import cl.nheox.quests.events.ProfileFields
import cl.nheox.quests.events.QuestFields
import cl.nheox.quests.events.RewardFields
import cl.nheox.quests.events.SettingsFields
import cl.nheox.quests.events.SkillFields
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import java.time.LocalDate
import java.time.LocalTime

/*
 * What one changed field of a `*Changed` event means: the reading half of
 * [FieldPatch], with the same names.
 *
 * A field that can be empty is emptied by an explicit null. Any other keeps
 * what it had when its value cannot be read, and a name this version has never
 * heard of changes nothing: a newer release wrote it.
 */

internal fun Quest.withField(key: String, value: JsonElement): Quest = when (key) {
    QuestFields.TITLE -> value.text?.let { copy(title = it) }
    QuestFields.NOTES -> value.text?.let { copy(notes = it) }
    QuestFields.DIFFICULTY -> value.oneOf(Difficulty.entries)?.let { copy(difficulty = it) }
    QuestFields.FEAR -> value.oneOf(Fear.entries)?.let { copy(fear = it) }
    QuestFields.URGENCY -> value.oneOf(Urgency.entries)?.let { copy(urgency = it) }
    QuestFields.ESTIMATED_MINUTES -> copy(estimatedMinutes = value.number)
    QuestFields.DUE_DATE -> copy(dueDate = value.date)
    QuestFields.DUE_TIME -> copy(dueTime = value.time)
    QuestFields.REPETITION -> copy(repetition = value.read(Repetition.serializer()))
    QuestFields.REMINDERS -> value.read(ListSerializer(Reminder.serializer()))?.let { copy(reminders = it) }
    // Refusing a self-parent here rather than at the call site means a
    // hand-edited log cannot produce a cycle that hangs the tree view.
    QuestFields.PARENT_ID -> if (value.text == id) null else copy(parentId = value.text)
    // An int pins (see Pin.of for how legacy values read); an explicit null
    // clears the pin and returns the quest to the automatic order.
    QuestFields.MANUAL_ORDER -> copy(manualOrder = value.number)
    QuestFields.SKILL_IDS -> value.read(SetSerializer(String.serializer()))?.let { copy(skillIds = it) }
    QuestFields.REWARD_BONUS -> copy(rewardBonus = value.number)
    else -> null
} ?: this

internal fun Skill.withField(key: String, value: JsonElement): Skill = when (key) {
    SkillFields.NAME -> value.text?.let { copy(name = it) }
    SkillFields.CATEGORY -> copy(category = value.text)
    SkillFields.ICON -> value.text?.let { copy(icon = it) }
    SkillFields.NOTES -> value.text?.let { copy(notes = it) }
    else -> null
} ?: this

internal fun Reward.withField(key: String, value: JsonElement): Reward = when (key) {
    RewardFields.NAME -> value.text?.let { copy(name = it) }
    RewardFields.ICON -> value.text?.let { copy(icon = it) }
    RewardFields.NOTES -> value.text?.let { copy(notes = it) }
    RewardFields.COST -> value.number?.let { copy(cost = it) }
    RewardFields.COST_INCREMENT -> copy(costIncrement = value.number)
    RewardFields.INCREMENT_EVERY -> copy(incrementEvery = value.number)
    else -> null
} ?: this

internal fun InventoryItem.withField(key: String, value: JsonElement): InventoryItem = when (key) {
    ItemFields.NAME -> value.text?.let { copy(name = it) }
    ItemFields.ICON -> value.text?.let { copy(icon = it) }
    ItemFields.NOTES -> value.text?.let { copy(notes = it) }
    ItemFields.CONSUMABLE -> value.flag?.let { copy(consumable = it) }
    else -> null
} ?: this

internal fun ScratchpadEntry.withField(key: String, value: JsonElement): ScratchpadEntry = when (key) {
    NoteFields.TEXT -> value.text?.let { copy(text = it) }
    NoteFields.DONE -> value.flag?.let { copy(done = it) }
    NoteFields.QUEST_ID -> copy(questId = value.text)
    else -> null
} ?: this

internal fun Profile.withField(key: String, value: JsonElement): Profile = when (key) {
    ProfileFields.DISPLAY_NAME -> value.text?.let { copy(displayName = it) }
    ProfileFields.AVATAR -> value.text?.let { copy(avatar = it) }
    ProfileFields.ENERGY_MODE -> value.oneOf(EnergyMode.entries)?.let { copy(energyMode = it) }
    ProfileFields.WAKE_TIME -> value.time?.let { copy(wakeTime = it) }
    ProfileFields.SLEEP_TIME -> value.time?.let { copy(sleepTime = it) }
    ProfileFields.MANUAL_ENERGY -> copy(manualEnergy = value.number)
    else -> null
} ?: this

internal fun Settings.withField(key: String, value: JsonElement): Settings = when (key) {
    SettingsFields.LANGUAGE -> value.oneOf(Language.entries)?.let { copy(language = it) }
    SettingsFields.SOUNDS_ENABLED -> value.flag?.let { copy(soundsEnabled = it) }
    SettingsFields.FAILURE_COSTS_POINTS -> value.flag?.let { copy(failureCostsPoints = it) }
    SettingsFields.DAILY_DIGEST_ENABLED -> value.flag?.let { copy(dailyDigestEnabled = it) }
    SettingsFields.DAILY_DIGEST_TIME -> value.time?.let { copy(dailyDigestTime = it) }
    SettingsFields.OVERDUE_SUMMARY_ON_LAUNCH -> value.flag?.let { copy(overdueSummaryOnLaunch = it) }
    SettingsFields.ICS_EXPORT_ENABLED -> value.flag?.let { copy(icsExportEnabled = it) }
    SettingsFields.MARKDOWN_EXPORT_ENABLED -> value.flag?.let { copy(markdownExportEnabled = it) }
    SettingsFields.REMINDERS_ENABLED -> value.flag?.let { copy(remindersEnabled = it) }
    SettingsFields.TRAY_ENABLED -> value.flag?.let { copy(trayEnabled = it) }
    SettingsFields.ONBOARDING_COMPLETE -> value.flag?.let { copy(onboardingComplete = it) }
    SettingsFields.START_IN_TRAY -> value.flag?.let { copy(startInTray = it) }
    // Unlike the switches above, an unreadable value is not skipped: a view
    // this version cannot open — a newer release's choice, or a hand edit —
    // means the planner, not whichever older choice the log happened to hold
    // before it.
    SettingsFields.LAUNCH_VIEW -> copy(launchView = value.oneOf(LaunchView.entries) ?: LaunchView.STANDING)
    // The same rule: a theme this version does not know follows the system.
    SettingsFields.THEME -> copy(theme = value.oneOf(ThemeMode.entries) ?: ThemeMode.SYSTEM)
    else -> null
} ?: this

// Null for an explicit null, and for a value of another kind.

private val JsonElement.text: String? get() = (this as? JsonPrimitive)?.contentOrNull

private val JsonElement.number: Int? get() = (this as? JsonPrimitive)?.intOrNull

private val JsonElement.flag: Boolean? get() = (this as? JsonPrimitive)?.booleanOrNull

private val JsonElement.date: LocalDate? get() = text?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

private val JsonElement.time: LocalTime? get() = text?.let { runCatching { LocalTime.parse(it, Iso.TIME) }.getOrNull() }

private fun <T : Enum<T>> JsonElement.oneOf(entries: List<T>): T? =
    text?.let { name -> entries.firstOrNull { it.name.equals(name, ignoreCase = true) } }

private fun <T> JsonElement.read(kind: DeserializationStrategy<T>): T? =
    if (this is JsonNull) null else runCatching { EventCodec.json.decodeFromJsonElement(kind, this) }.getOrNull()
