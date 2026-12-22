package cl.nheox.quests.projection

import cl.nheox.quests.domain.InventoryItem
import cl.nheox.quests.domain.Profile
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.domain.QuestState
import cl.nheox.quests.domain.Reward
import cl.nheox.quests.domain.ScratchpadEntry
import cl.nheox.quests.domain.Settings
import cl.nheox.quests.domain.Skill
import cl.nheox.quests.events.Event
import kotlinx.serialization.json.JsonElement
import java.time.Instant

/**
 * One run of events on its way into a state.
 *
 * The states before and after are immutable. In between, everything is changed
 * in place: copying the world once per event made two years of history take
 * seconds to open. Events have to arrive in clock order, which [Projector],
 * the only caller, sees to.
 */
internal class Fold(private val start: QuestsState) {
    private val quests = Table(start.quests)
    private val deletedQuests = Table(start.deletedQuests)
    private val deletedQuestIds = Changing(start.deletedQuestIds) { LinkedHashSet(it) }
    private val skills = Table(start.skills)
    private val rewards = Table(start.rewards)
    private val items = Table(start.items)
    private val notes = Table(start.notes)
    private val completions = Changing(start.completions) { ArrayList(it) }
    private val failures = Changing(start.failures) { ArrayList(it) }
    private val claims = Changing(start.claims) { ArrayList(it) }
    private val levelUps = Changing(start.levelUps) { ArrayList(it) }
    private var profile = start.profile
    private var settings = start.settings
    private var added = 0

    fun result(): QuestsState = QuestsState(
        quests = quests.now,
        deletedQuests = deletedQuests.now,
        deletedQuestIds = deletedQuestIds.now,
        skills = skills.now,
        rewards = rewards.now,
        items = items.now,
        notes = notes.now,
        profile = profile,
        settings = settings,
        completions = completions.now,
        failures = failures.now,
        claims = claims.now,
        levelUps = levelUps.now,
        eventCount = start.eventCount + added,
    )

    fun add(event: Event) {
        added++
        when (event) {
            is Event.QuestCreated -> create(event)
            is Event.QuestChanged -> changeQuest(event.id) { it.withFields(event.fields, Quest::withField).copy(updatedAt = event.ts) }
            is Event.QuestWorked -> changeQuest(event.id) { it.copy(lastWorkedAt = event.at, updatedAt = event.ts) }
            is Event.QuestCompleted -> quests[event.id]?.let { complete(it, event) }
            is Event.QuestFailed -> quests[event.id]?.let { fail(it, event) }
            is Event.QuestReopened -> quests[event.id]?.let { reopen(it, event) }
            is Event.QuestDeleted -> delete(event)
            is Event.QuestRestored -> restore(event.id)

            is Event.SkillCreated -> create(event)
            is Event.SkillChanged -> skills.change(event.id) { it.withFields(event.fields, Skill::withField) }
            is Event.SkillXpGranted -> grant(mapOf(event.id to event.xp), event.ts)
            is Event.SkillDeleted -> {
                skills.remove(event.id)
                quests.changeWhere({ event.id in it.skillIds }) { it.copy(skillIds = it.skillIds - event.id) }
            }

            is Event.RewardCreated -> create(event)
            is Event.RewardChanged -> rewards.change(event.id) { it.withFields(event.fields, Reward::withField) }
            is Event.RewardDeleted -> rewards.remove(event.id)
            is Event.RewardClaimed -> rewards.change(event.id) { reward ->
                pay(-event.costPaid)
                claims.edit() += ClaimRecord(reward.id, reward.name, event.at, event.costPaid)
                reward.copy(claimCount = reward.claimCount + 1, lastClaimedAt = event.at)
            }

            is Event.ItemCreated -> create(event)
            is Event.ItemChanged -> items.change(event.id) { it.withFields(event.fields, InventoryItem::withField) }
            is Event.ItemDeleted -> items.remove(event.id)
            is Event.ItemStockChanged -> items.change(event.id) {
                it.copy(quantity = (it.quantity + event.delta).coerceAtLeast(0))
            }
            is Event.ItemUsed -> items.change(event.id) {
                val spent = if (it.consumable) event.quantity else 0
                it.copy(quantity = (it.quantity - spent).coerceAtLeast(0), lastUsedAt = event.at)
            }

            is Event.NoteCreated ->
                notes[event.id] = ScratchpadEntry(event.id, event.text, questId = event.questId, createdAt = event.ts)
            is Event.NoteChanged -> notes.change(event.id) { it.withFields(event.fields, ScratchpadEntry::withField) }
            is Event.NoteDeleted -> notes.remove(event.id)
            is Event.NotePromoted -> notes.change(event.id) { it.copy(promotedToQuestId = event.questId, done = true) }

            is Event.ProfileChanged -> profile = profile.withFields(event.fields, Profile::withField)
            is Event.SettingsChanged -> settings = settings.withFields(event.fields, Settings::withField)
            is Event.PointsAdjusted -> pay(event.delta)
        }
    }

    // --------------------------------------------------------------- quests

    private fun create(event: Event.QuestCreated) {
        // A tombstone always wins over a late-arriving creation, otherwise a
        // deleted quest could reappear when an old log finally syncs.
        if (event.id in deletedQuestIds.now) return
        quests[event.id] = Quest(
            id = event.id,
            title = event.title,
            notes = event.notes,
            difficulty = event.difficulty,
            fear = event.fear,
            urgency = event.urgency,
            estimatedMinutes = event.estimatedMinutes,
            dueDate = event.dueDate,
            dueTime = event.dueTime,
            repetition = event.repetition,
            reminders = event.reminders,
            parentId = event.parentId,
            // QuestCreated.manualOrder is legacy creation order, never a pin,
            // so it is not read: every quest starts in the automatic order.
            skillIds = event.skillIds,
            createdAt = event.ts,
            updatedAt = event.ts,
            rewardBonus = event.rewardBonus,
        )
    }

    /**
     * Edits a quest wherever it currently lives.
     *
     * An edit can legitimately arrive after a delete — another device had the
     * quest open while this one deleted it. Applying it to the tombstoned copy
     * costs nothing and means the edit is still there if the delete is undone.
     */
    private inline fun changeQuest(id: String, change: (Quest) -> Quest) {
        val home = if (quests[id] != null) quests else deletedQuests
        home.change(id, change)
    }

    private fun complete(quest: Quest, event: Event.QuestCompleted) {
        quests[quest.id] = quest.copy(
            state = QuestState.DONE,
            completedAt = event.at,
            updatedAt = event.ts,
            lastWorkedAt = event.at,
            xpAwarded = event.xp,
            rewardPoints = event.points,
        )
        pay(event.points)
        grant(event.skillXp, event.at)
        completions.edit() += CompletionRecord(
            questId = quest.id,
            title = quest.title,
            at = event.at,
            xp = event.xp,
            points = event.points,
            difficulty = quest.difficulty,
            fear = quest.fear,
            estimatedMinutes = quest.estimatedMinutes,
            skillIds = quest.skillIds,
        )
    }

    private fun fail(quest: Quest, event: Event.QuestFailed) {
        quests[quest.id] = quest.copy(state = QuestState.FAILED, updatedAt = event.ts, completedAt = event.at)
        pay(-event.pointsLost)
        failures.edit() += FailureRecord(
            questId = quest.id,
            title = quest.title,
            at = event.at,
            difficulty = quest.difficulty,
            fear = quest.fear,
            pointsLost = event.pointsLost,
        )
    }

    /**
     * Takes a finish back. Its record leaves the history too, so the fear log
     * is not quietly inflated by undo.
     */
    private fun reopen(quest: Quest, event: Event.QuestReopened) {
        quests[quest.id] = quest.copy(
            state = QuestState.OPEN,
            completedAt = null,
            updatedAt = event.ts,
            xpAwarded = 0,
            rewardPoints = 0,
        )
        pay(-event.pointsReturned)
        grant(event.skillXpReturned.mapValues { -it.value }, event.ts)
        completions.edit().removeAll { it.questId == quest.id && it.at == quest.completedAt }
        failures.edit().removeAll { it.questId == quest.id && it.at == quest.completedAt }
    }

    private fun delete(event: Event.QuestDeleted) {
        quests.remove(event.id)?.let { deletedQuests[event.id] = it }
        deletedQuestIds.edit() += event.id
        // Orphaned children are promoted to top level rather than hidden, so
        // deleting a parent can never silently take a branch out of every view.
        quests.changeWhere({ it.parentId == event.id }) { it.copy(parentId = null, updatedAt = event.ts) }
    }

    private fun restore(id: String) {
        deletedQuests.remove(id)?.let { quests[id] = it }
        deletedQuestIds.edit() -= id
    }

    // ----------------------------------------------------- everything else

    // Creating what is already there says what it is called now, and leaves
    // what has been earned, claimed or stocked since alone.

    private fun create(event: Event.SkillCreated) {
        val skill = skills[event.id] ?: Skill(event.id, event.name, createdAt = event.ts)
        skills[event.id] =
            skill.copy(name = event.name, category = event.category, icon = event.icon, notes = event.notes)
    }

    private fun create(event: Event.RewardCreated) {
        val reward = rewards[event.id] ?: Reward(event.id, event.name, cost = event.cost, createdAt = event.ts)
        rewards[event.id] = reward.copy(
            name = event.name,
            cost = event.cost,
            icon = event.icon,
            notes = event.notes,
            costIncrement = event.costIncrement,
            incrementEvery = event.incrementEvery,
        )
    }

    private fun create(event: Event.ItemCreated) {
        val item = items[event.id]
            ?: InventoryItem(event.id, event.name, quantity = event.quantity, createdAt = event.ts)
        items[event.id] =
            item.copy(name = event.name, icon = event.icon, notes = event.notes, consumable = event.consumable)
    }

    private fun pay(points: Int) {
        profile = profile.copy(rewardPointBalance = profile.rewardPointBalance + points)
    }

    /**
     * Adds XP to skills, and reports every level that crosses.
     *
     * XP taken back is not reported as a level *down*: a message announcing a
     * demotion a second after one announcing a promotion would be noise, not
     * information.
     */
    private fun grant(xp: Map<String, Int>, at: Instant) {
        for ((id, amount) in xp) {
            skills.change(id) { skill ->
                val after = skill.copy(totalXp = (skill.totalXp + amount).coerceAtLeast(0))
                if (after.level > skill.level) levelUps.edit() += LevelUp(id, skill.name, skill.level, after.level, at)
                after
            }
        }
    }

    private inline fun <T> T.withFields(fields: Map<String, JsonElement>, withField: (T, String, JsonElement) -> T): T =
        fields.entries.fold(this) { changed, (key, value) -> withField(changed, key, value) }
}

/**
 * Part of the state a fold started from, copied the first time it changes. A
 * part that does not change is handed on as it was, so a screen that watches
 * only skills can tell at a glance that they are still the same ones.
 */
private open class Changing<C : Any, M : C>(private val original: C, private val copy: (C) -> M) {
    private var changed: M? = null

    val now: C get() = changed ?: original

    fun edit(): M = changed ?: copy(original).also { changed = it }
}

/** Everything of one kind, by id. */
private class Table<T : Any>(rows: Map<String, T>) :
    Changing<Map<String, T>, LinkedHashMap<String, T>>(rows, { LinkedHashMap(it) }) {

    operator fun get(id: String): T? = now[id]

    operator fun set(id: String, row: T) {
        edit()[id] = row
    }

    fun remove(id: String): T? = if (id in now) edit().remove(id) else null

    inline fun change(id: String, change: (T) -> T) {
        get(id)?.let { set(id, change(it)) }
    }

    inline fun changeWhere(test: (T) -> Boolean, change: (T) -> T) {
        now.filterValues(test).forEach { (id, row) -> set(id, change(row)) }
    }
}
