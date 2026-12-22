package cl.nheox.quests.projection

import cl.nheox.quests.domain.Balance
import cl.nheox.quests.domain.Clock
import cl.nheox.quests.domain.Difficulty
import cl.nheox.quests.domain.Fear
import cl.nheox.quests.domain.Ids
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.domain.QuickAdd
import cl.nheox.quests.domain.Shop
import cl.nheox.quests.domain.ShopItem
import cl.nheox.quests.domain.Urgency
import cl.nheox.quests.events.DeviceIdentity
import cl.nheox.quests.events.Event
import cl.nheox.quests.events.FieldPatch
import cl.nheox.quests.events.FileEventLog
import cl.nheox.quests.events.HlcGenerator
import cl.nheox.quests.events.NoteFields
import cl.nheox.quests.events.QuestFields
import cl.nheox.quests.events.Vault
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import java.nio.file.FileSystemException
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate
import kotlin.random.Random

/** What the last reading of the folder found. */
public data class LoadReport(val events: Int, val skippedLines: Int)

/** What went wrong with the data folder, for the user to be told. */
public sealed interface FolderProblem {
    /** A change could not be written, and so did not happen. */
    public class NotSaved(error: IOException) : FolderProblem {
        /** The system's own words for why, when it has any besides the name of the file. */
        public val reason: String? = if (error is FileSystemException) error.reason else error.message
    }

    /** The folder was to be read again and is not there. What was read before stays on screen. */
    public class NotFound : FolderProblem
}

/**
 * The application's command surface: the single place where an intent becomes
 * events, and the only thing in the app that writes to disk.
 *
 * A command that takes several quests writes all of its events at once, so a
 * change is on disk either whole or not at all, and is taken back in one step.
 *
 * Deliberately not a ViewModel and deliberately not injected by a framework.
 * Manual constructor injection, as settled in docs/ARCHITECTURE.md — the thing
 * has one instance for the life of the process.
 */
public class QuestStore(
    private val vault: Vault,
    private val device: DeviceIdentity,
    private val log: FileEventLog,
    private val clock: Clock = Clock.System,
    private val idRandom: Random = Random.Default,
) {
    private val hlc = HlcGenerator(device.id, clock::nowMillis)

    private val _state = MutableStateFlow(QuestsState())
    public val state: StateFlow<QuestsState> = _state.asStateFlow()

    private val _loadReport = MutableStateFlow(LoadReport(events = 0, skippedLines = 0))
    public val loadReport: StateFlow<LoadReport> = _loadReport.asStateFlow()

    private val _problem = MutableStateFlow<FolderProblem?>(null)
    public val problem: StateFlow<FolderProblem?> = _problem.asStateFlow()

    /** False when the last change could not be written. Whatever was typed for it should stay then. */
    public val saved: Boolean get() = _problem.value == null

    private val _undoable = MutableStateFlow<Undoable?>(null)
    public val undoable: StateFlow<Undoable?> = _undoable.asStateFlow()

    private val _levelUps = MutableStateFlow<List<LevelUp>>(emptyList())
    public val levelUps: StateFlow<List<LevelUp>> = _levelUps.asStateFlow()

    public val deviceId: String get() = device.id
    public val vaultRoot: Path get() = vault.root

    // ------------------------------------------------------------ lifecycle

    /**
     * Replays the whole folder: at launch, and again when a sync client has
     * brought in new logs.
     *
     * Also folds every clock seen into the local one, so that anything written
     * afterwards sorts after everything already on disk even if this machine's
     * wall clock is behind another's.
     */
    public fun load() {
        // An unplugged drive, or a folder moved while the app was open.
        if (!Files.isDirectory(vault.root)) {
            _problem.value = FolderProblem.NotFound()
            return
        }
        val result = log.load()
        result.events.mapNotNull { it.clock }.maxOrNull()?.let(hlc::observe)
        _loadReport.value = LoadReport(result.events.size, result.skipped.size)
        _state.value = Projector.replay(result.events)
        // Level-ups found while replaying history are not news, so they are not
        // announced; only the ones earned in this session are.
        clearLevelUps()
    }

    public fun clearProblem() {
        _problem.value = null
    }

    public fun clearUndo() {
        _undoable.value = null
    }

    public fun clearLevelUps() {
        _levelUps.value = emptyList()
    }

    // ------------------------------------------------- quests: making them

    public fun createQuest(draft: QuestDraft): String = creation(draft).also(::emit).id

    /** No manualOrder: a new quest joins the automatic order, and only an explicit pin takes it out of it. */
    private fun creation(draft: QuestDraft): Event.QuestCreated {
        val now = clock.now()
        return Event.QuestCreated(
            ts = now,
            hlc = stamp(),
            device = device.id,
            id = Ids.quest(now.toEpochMilli(), idRandom),
            title = draft.title.trim(),
            notes = draft.notes,
            difficulty = draft.difficulty,
            fear = draft.fear,
            urgency = draft.urgency,
            estimatedMinutes = draft.estimatedMinutes,
            dueDate = draft.dueDate,
            dueTime = draft.dueTime,
            repetition = draft.repetition,
            reminders = draft.reminders,
            parentId = draft.parentId,
            skillIds = draft.skillIds,
            rewardBonus = draft.rewardBonus,
        )
    }

    /**
     * Creates a quest from one typed line (§7.3): the planner's days, the
     * new-quest column and quick capture all write through here, so a line
     * means the same thing wherever it is typed.
     *
     * What the line says wins, and [base] fills in the rest — the day it was
     * typed under, say. Returns null when nothing is left for a title, or when
     * it could not be written: there is no quest then, so the line should stay.
     */
    public fun createFromLine(line: String, base: QuestDraft = QuestDraft(title = "")): String? {
        val parsed = QuickAdd.parse(line, clock.today())
        if (parsed.title.isBlank()) return null
        val quest = creation(
            base.with(parsed).copy(
                title = parsed.title,
                skillIds = base.skillIds + parsed.skillNames.map(::findOrCreateSkill),
            ),
        )
        return quest.id.takeIf { emit(quest) }
    }

    public fun duplicateQuest(id: String): String? =
        _state.value.quests[id]?.let { creation(it.toDraft()) }?.takeIf(::emit)?.id

    // ----------------------------------------------- quests: finishing them

    /**
     * Completes every open one of [ids] as one undoable action: pays out, and
     * for a repeating quest also creates the next occurrence.
     */
    public fun completeAll(ids: Collection<String>) {
        val quests = openQuests(ids)
        if (quests.isEmpty()) return
        val events = quests.flatMap(::completion)
        if (!emitAll(events)) return
        _undoable.value = Undoable.Completed(
            questIds = quests.map { it.id },
            title = quests.first().title,
            nextIds = events.mapNotNull { (it as? Event.QuestCompleted)?.nextQuestId },
        )
    }

    /**
     * What finishing one quest writes.
     *
     * The payout is computed here and *recorded in the event*, so retuning the
     * balance later never rewrites what somebody already earned.
     */
    private fun completion(quest: Quest): List<Event> {
        // A repeating quest becomes a *new* quest rather than resetting
        // itself, so the history of how often it actually got done survives.
        val next = quest.nextOccurrence()?.let(::creation)
        // A pin is a statement about this chore, not about one occurrence
        // of it, so the next one keeps its place. It travels as a patch
        // because QuestCreated.manualOrder is legacy and never read.
        val pin = next?.let { quest.manualOrder?.let { place -> changed(next.id, pinnedAt(place)) } }

        val now = clock.now()
        val xp = quest.projectedXp()
        val done = Event.QuestCompleted(
            ts = now,
            hlc = stamp(),
            device = device.id,
            id = quest.id,
            at = now,
            xp = xp,
            // A booster bought in the shop multiplies points, never XP (§5.7).
            // Settled here and written into the event, so replay never has to
            // ask what was active at the time.
            points = quest.projectedPoints() * Shop.pointFactor(_state.value.items.values, now),
            skillXp = Balance.distribute(xp, quest.skillIds.toList()),
            nextQuestId = next?.id,
        )
        return listOfNotNull(next, pin, done)
    }

    /** The same quest one repetition later; null for one that does not repeat. */
    private fun Quest.nextOccurrence(): QuestDraft? = repetition?.let {
        val (date, time) = it.next(dueDate ?: clock.today(), dueTime)
        toDraft().copy(dueDate = date, dueTime = time)
    }

    /** Gives up on every open one of [ids], as one undoable action. */
    public fun failAll(ids: Collection<String>) {
        val quests = openQuests(ids)
        if (quests.isEmpty()) return
        val now = clock.now()
        // §10 Q2 answered as a setting rather than as a hard rule: failure is
        // recorded always, and costs points only if the user asked for stakes.
        val stakes = _state.value.settings.failureCostsPoints
        val saved = emitAll(
            quests.map { quest ->
                Event.QuestFailed(now, stamp(), device.id, quest.id, now, if (stakes) quest.projectedPoints() else 0)
            },
        )
        if (saved) _undoable.value = Undoable.Failed(quests.map { it.id }, quests.first().title)
    }

    /** Opens every finished one of [ids] again, giving back what it paid. */
    public fun reopenAll(ids: Collection<String>) {
        emitAll(reopening(ids))
    }

    private fun reopening(ids: Collection<String>): List<Event> = questsAmong(ids).filterNot { it.isOpen }.map { quest ->
        Event.QuestReopened(
            ts = clock.now(),
            hlc = stamp(),
            device = device.id,
            id = quest.id,
            xpReturned = quest.xpAwarded,
            pointsReturned = quest.rewardPoints,
            skillXpReturned = Balance.distribute(quest.xpAwarded, quest.skillIds.toList()),
        )
    }

    /** Notes that some work was done today on each of [ids]. */
    public fun markWorked(ids: Collection<String>) {
        val now = clock.now()
        emitAll(questsAmong(ids).map { Event.QuestWorked(now, stamp(), device.id, it.id, now) })
    }

    /** Deletes each of [ids] with everything under it, as one undoable action. */
    public fun deleteAll(ids: Collection<String>) {
        val current = _state.value
        val targets = ids.flatMap(current::branch).distinctBy { it.id }
        if (targets.isEmpty()) return
        // Children first, so a crash mid-write never leaves a child pointing at
        // a parent that is already gone.
        if (!emitAll(targets.reversed().map { deletion(it.id) })) return
        _undoable.value = Undoable.Deleted(targets.map { it.id }, targets.first().title)
    }

    private fun deletion(id: String): Event = Event.QuestDeleted(clock.now(), stamp(), device.id, id)

    // ------------------------------------------------ quests: changing them

    public fun changeQuest(id: String, patch: FieldPatch): Unit = changeEach(listOf(id)) { patch }

    /** A change to each of [ids], written together. An empty patch, or a quest that is gone, writes nothing. */
    private fun changeEach(ids: Collection<String>, patchOf: (Quest) -> FieldPatch) {
        emitAll(questsAmong(ids).mapNotNull { quest -> patchOf(quest).takeUnless { it.isEmpty }?.let { changed(quest.id, it) } })
    }

    private fun changed(id: String, patch: FieldPatch): Event =
        Event.QuestChanged(clock.now(), stamp(), device.id, id, patch.build())

    public fun setDifficultyForAll(ids: Collection<String>, difficulty: Difficulty): Unit =
        changeEach(ids) { FieldPatch().setEnum(QuestFields.DIFFICULTY, difficulty) }

    public fun setFearForAll(ids: Collection<String>, fear: Fear): Unit =
        changeEach(ids) { FieldPatch().setEnum(QuestFields.FEAR, fear) }

    public fun setUrgencyForAll(ids: Collection<String>, urgency: Urgency): Unit =
        changeEach(ids) { FieldPatch().setEnum(QuestFields.URGENCY, urgency) }

    public fun addSkillToAll(ids: Collection<String>, skillId: String): Unit =
        changeEach(ids) { FieldPatch().setStrings(QuestFields.SKILL_IDS, it.skillIds + skillId) }

    public fun removeSkillFromAll(ids: Collection<String>, skillId: String): Unit =
        changeEach(ids) { FieldPatch().setStrings(QuestFields.SKILL_IDS, it.skillIds - skillId) }

    // --------------------------------------------- quests: planning for a day

    /**
     * Puts every one of [ids] on [date], or on no day at all when it is null,
     * as one undoable action: what dragging a quest across the planner does,
     * and the keys that plan without a mouse.
     *
     * A due time stays: a meeting at three moved to Thursday is at three on
     * Thursday. It is left out of the event rather than written again, so a
     * time set on another device meanwhile survives. Quests already on that
     * day are left alone.
     */
    public fun moveToDay(ids: Collection<String>, date: LocalDate?) {
        val quests = questsAmong(ids).filter { it.dueDate != date }
        if (quests.isEmpty()) return
        if (!emitAll(quests.map { changed(it.id, onDay(date)) })) return
        _undoable.value = Undoable.Rescheduled(quests.map(::DayMove), to = date, title = quests.first().title)
    }

    /** Moves every open, repeating one of [ids] on by one cycle, as one undoable action. */
    public fun skipToNextRepetition(ids: Collection<String>) {
        val quests = openQuests(ids).filter { it.isRepeating }
        if (quests.isEmpty()) return
        changeEach(quests.map { it.id }) { quest -> quest.nextOccurrence()?.patchFor(quest) ?: FieldPatch() }
        if (saved) _undoable.value = Undoable.Skipped(quests.map(::DayMove), title = quests.first().title)
    }

    /** No day means no time either: a time says nothing without one. */
    private fun onDay(date: LocalDate?): FieldPatch {
        val patch = FieldPatch().setDate(QuestFields.DUE_DATE, date)
        return if (date == null) patch.clear(QuestFields.DUE_TIME) else patch
    }

    // ------------------------------------------- quests: their place in the tree

    /**
     * Moves every one of [ids] under [parentId], or to the top level when it
     * is null, as one undoable action.
     *
     * A quest that is already there, or that would land inside its own branch,
     * is left where it is rather than failing the whole move: moving five
     * quests where one is the target's own parent should still move four. A
     * cycle in the tree would be an infinite expansion, not a cosmetic problem.
     */
    public fun moveUnder(ids: Collection<String>, parentId: String?) {
        val current = _state.value
        val parent = parentId?.let { current.quests[it] ?: return }
        val moves = questsAmong(ids)
            .filter { quest -> quest.parentId != parentId && current.branch(quest.id).none { it.id == parentId } }
            .map { Move(it.id, it.parentId) }
        if (moves.isEmpty()) return
        if (!emitAll(moves.map { changed(it.questId, under(parentId)) })) return
        _undoable.value = Undoable.Moved(moves, parent?.title)
    }

    private fun under(parentId: String?): FieldPatch = FieldPatch().setStringOrNull(QuestFields.PARENT_ID, parentId)

    /**
     * Pins a quest above the automatic order of its sibling group, and above
     * any quest already pinned there.
     *
     * `min(0, lowest sibling pin) - 1`: the automatic block is anchored at 0,
     * so a top pin is always negative, and the newest one is the topmost.
     */
    public fun pinToTop(id: String): Unit = pin(id) { pins -> minOf(0, pins.minOrNull() ?: 0) - 1 }

    /** The mirror of [pinToTop]: `max(0, highest sibling pin) + 1`, always positive. */
    public fun pinToBottom(id: String): Unit = pin(id) { pins -> maxOf(0, pins.maxOrNull() ?: 0) + 1 }

    private fun pin(id: String, place: (siblings: List<Int>) -> Int) {
        val quest = _state.value.quests[id] ?: return
        changeQuest(id, pinnedAt(place(siblingsOf(quest).mapNotNull { it.manualOrder })))
    }

    /** Returns a quest to the automatic order. An explicit null on the wire. */
    public fun clearPin(id: String): Unit =
        changeEach(listOf(id)) { if (it.manualOrder == null) FieldPatch() else pinnedAt(null) }

    private fun pinnedAt(place: Int?): FieldPatch = FieldPatch().setIntOrNull(QuestFields.MANUAL_ORDER, place)

    /**
     * The other quests in [quest]'s sibling group, grouped the way the tree
     * groups them: a quest whose parent is missing — a hand-edited log, or a
     * child that synced in before its parent — sits among the roots, so it is
     * pinned relative to them.
     */
    private fun siblingsOf(quest: Quest): List<Quest> {
        val quests = _state.value.quests
        fun groupOf(q: Quest): String? = q.parentId?.takeIf { it in quests }
        val group = groupOf(quest)
        return quests.values.filter { it.id != quest.id && groupOf(it) == group }
    }

    // --------------------------------------------------------------- skills

    public fun createSkill(
        name: String,
        category: String? = null,
        icon: String = "spark",
        notes: String = "",
    ): String {
        val now = clock.now()
        val id = Ids.skill(now.toEpochMilli(), idRandom)
        emit(Event.SkillCreated(now, stamp(), device.id, id, name.trim(), category, icon, notes))
        return id
    }

    /** Used by quick-add, where `#thesis` should just work the first time too. */
    public fun findOrCreateSkill(name: String): String =
        _state.value.skillByName(name.trim())?.id ?: createSkill(name)

    public fun changeSkill(id: String, patch: FieldPatch) {
        if (patch.isEmpty) return
        emit(Event.SkillChanged(clock.now(), stamp(), device.id, id, patch.build()))
    }

    public fun deleteSkill(id: String) {
        emit(Event.SkillDeleted(clock.now(), stamp(), device.id, id))
    }

    // -------------------------------------------------------------- rewards

    public fun createReward(
        name: String,
        cost: Int,
        icon: String = "gift",
        notes: String = "",
        costIncrement: Int? = null,
        incrementEvery: Int? = null,
    ): String {
        val now = clock.now()
        val id = Ids.reward(now.toEpochMilli(), idRandom)
        emit(
            Event.RewardCreated(
                now, stamp(), device.id, id, name.trim(), cost, icon, notes, costIncrement, incrementEvery,
            ),
        )
        return id
    }

    public fun changeReward(id: String, patch: FieldPatch) {
        if (patch.isEmpty) return
        emit(Event.RewardChanged(clock.now(), stamp(), device.id, id, patch.build()))
    }

    public fun deleteReward(id: String) {
        emit(Event.RewardDeleted(clock.now(), stamp(), device.id, id))
    }

    /** Returns false when there are not enough points, so the UI can say so. */
    public fun claimReward(id: String): Boolean {
        val current = _state.value
        val reward = current.rewards[id] ?: return false
        val price = reward.currentCost
        if (current.profile.rewardPointBalance < price) return false
        val now = clock.now()
        if (emit(Event.RewardClaimed(now, stamp(), device.id, id, now, price))) _undoable.value = Undoable.Claimed(id, reward.name, price)
        return true
    }

    // ------------------------------------------------------------ inventory

    public fun createItem(
        name: String,
        quantity: Int = 1,
        consumable: Boolean = true,
        icon: String = "box",
        notes: String = "",
    ): String {
        val item = newItem(name, quantity, consumable, icon, notes)
        emit(item)
        return item.id
    }

    private fun newItem(name: String, quantity: Int, consumable: Boolean, icon: String, notes: String): Event.ItemCreated {
        val now = clock.now()
        val id = Ids.item(now.toEpochMilli(), idRandom)
        return Event.ItemCreated(now, stamp(), device.id, id, name.trim(), icon, notes, quantity, consumable)
    }

    public fun changeItem(id: String, patch: FieldPatch) {
        if (patch.isEmpty) return
        emit(Event.ItemChanged(clock.now(), stamp(), device.id, id, patch.build()))
    }

    public fun deleteItem(id: String) {
        emit(Event.ItemDeleted(clock.now(), stamp(), device.id, id))
    }

    public fun adjustItemStock(id: String, delta: Int) {
        if (delta != 0) emit(moreOf(id, delta))
    }

    private fun moreOf(id: String, delta: Int): Event = Event.ItemStockChanged(clock.now(), stamp(), device.id, id, delta)

    /**
     * Buys one of a shop item with reward points, into the inventory. False,
     * and nothing written, when the purse is short.
     */
    public fun buy(item: ShopItem): Boolean {
        val current = _state.value
        if (current.profile.rewardPointBalance < item.cost) return false
        val owned = current.items.values.firstOrNull { it.icon == item.inventoryIcon }
        emitAll(
            listOf(
                points(-item.cost, "Bought ${item.name}"),
                if (owned != null) moreOf(owned.id, 1) else newItem(item.name, 1, consumable = true, item.inventoryIcon, item.description),
            ),
        )
        return true
    }

    public fun useItem(id: String, quantity: Int = 1) {
        val item = _state.value.items[id] ?: return
        if (item.consumable && item.quantity < quantity) return
        val now = clock.now()
        emit(Event.ItemUsed(now, stamp(), device.id, id, now, quantity))
    }

    // ----------------------------------------------------------- scratchpad

    public fun addNote(text: String, questId: String? = null): String {
        val now = clock.now()
        val id = Ids.note(now.toEpochMilli(), idRandom)
        emit(Event.NoteCreated(now, stamp(), device.id, id, text.trim(), questId))
        return id
    }

    public fun toggleNote(id: String) {
        val note = _state.value.notes[id] ?: return
        val patch = FieldPatch().set(NoteFields.DONE, !note.done)
        emit(Event.NoteChanged(clock.now(), stamp(), device.id, id, patch.build()))
    }

    public fun deleteNote(id: String) {
        emit(noteDeletion(id))
    }

    private fun noteDeletion(id: String): Event = Event.NoteDeleted(clock.now(), stamp(), device.id, id)

    /**
     * Deletes the global scratchpad lines that are finished — ticked, or
     * already turned into quests — and returns how many went. Lines attached
     * to a quest are that quest's checklist and are left alone.
     */
    public fun clearFinishedNotes(): Int {
        val finished = _state.value.globalNotes().filter { it.done || it.promotedToQuestId != null }
        return if (emitAll(finished.map { noteDeletion(it.id) })) finished.size else 0
    }

    /** Promotes a checklist line into a real quest, keeping the link both ways. */
    public fun promoteNote(id: String): String? {
        val note = _state.value.notes[id] ?: return null
        note.promotedToQuestId?.let { return it }
        val quest = creation(QuestDraft(title = note.text, parentId = note.questId))
        return quest.id.takeIf { emitAll(listOf(quest, Event.NotePromoted(clock.now(), stamp(), device.id, id, quest.id))) }
    }

    // ------------------------------------------------------ profile, purse

    public fun changeProfile(patch: FieldPatch) {
        if (patch.isEmpty) return
        emit(Event.ProfileChanged(clock.now(), stamp(), device.id, patch.build()))
    }

    public fun changeSettings(patch: FieldPatch) {
        if (patch.isEmpty) return
        emit(Event.SettingsChanged(clock.now(), stamp(), device.id, patch.build()))
    }

    public fun adjustPoints(delta: Int, reason: String = "") {
        if (delta != 0) emit(points(delta, reason))
    }

    private fun points(delta: Int, reason: String): Event = Event.PointsAdjusted(clock.now(), stamp(), device.id, delta, reason)

    // ------------------------------------------------------------------ undo

    /**
     * Takes back the last destructive action.
     *
     * Undo is itself recorded as events rather than as a rollback of the log:
     * an append-only log has no rewind, and "what happened" genuinely includes
     * having changed one's mind.
     */
    public fun undo() {
        val action = _undoable.value ?: return
        val saved = emitAll(
            when (action) {
                // The next occurrence only exists because this one was finished,
                // so it goes too: otherwise the chore would be there twice.
                is Undoable.Completed -> openQuests(action.nextIds).map { deletion(it.id) } + reopening(action.questIds)
                is Undoable.Failed -> reopening(action.questIds)
                is Undoable.Deleted -> action.questIds.map { Event.QuestRestored(clock.now(), stamp(), device.id, it) }
                is Undoable.Moved -> action.moves.map { changed(it.questId, under(it.from)) }
                is Undoable.Rescheduled -> action.moves.map(::putBack)
                is Undoable.Skipped -> action.moves.map(::putBack)
                // Claim counts are additive history; refunding the points is the
                // honest inverse, and the claim stays on the record.
                is Undoable.Claimed -> listOf(points(action.costPaid, "undo claim"))
            },
        )
        if (saved) clearUndo()
    }

    /** Back on the day it came from, and at its old time if moving it took that away. */
    private fun putBack(move: DayMove): Event {
        val patch = onDay(move.date)
        val time = _state.value.quests[move.questId]?.dueTime
        if (move.date != null && move.time != time) patch.setTime(QuestFields.DUE_TIME, move.time)
        return changed(move.questId, patch)
    }

    // --------------------------------------------------------------- plumbing

    private fun questsAmong(ids: Collection<String>): List<Quest> = ids.distinct().mapNotNull { _state.value.quests[it] }

    private fun openQuests(ids: Collection<String>): List<Quest> = questsAmong(ids).filter { it.isOpen }

    private fun stamp(): String = hlc.next().encode()

    private fun emit(event: Event): Boolean = emitAll(listOf(event))

    /**
     * Appends to disk first, then updates memory.
     *
     * That order matters: if the write fails — a full disk, a sync folder on an
     * unmounted drive — the UI must not show a change that is not on disk. The
     * state is left alone then, [problem] says why, and this returns false.
     */
    private fun emitAll(events: List<Event>): Boolean {
        if (events.isEmpty()) return true
        try {
            log.append(events)
        } catch (error: IOException) {
            _problem.value = FolderProblem.NotSaved(error)
            return false
        }
        clearProblem()
        val next = Projector.apply(_state.value, events)
        val fresh = next.levelUps.drop(_state.value.levelUps.size)
        _state.value = next
        if (fresh.isNotEmpty()) _levelUps.value += fresh
        return true
    }

    public companion object {
        /** Wires the whole stack up from a folder. */
        public fun open(
            root: Path,
            device: DeviceIdentity,
            clock: Clock = Clock.System,
        ): QuestStore {
            val vault = Vault(root)
            vault.prepare()
            return QuestStore(vault, device, FileEventLog(vault, device), clock)
        }
    }
}
