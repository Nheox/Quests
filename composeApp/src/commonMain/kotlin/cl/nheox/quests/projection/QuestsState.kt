package cl.nheox.quests.projection

import cl.nheox.quests.domain.Difficulty
import cl.nheox.quests.domain.Fear
import cl.nheox.quests.domain.InventoryItem
import cl.nheox.quests.domain.IsoInstant
import cl.nheox.quests.domain.Priority
import cl.nheox.quests.domain.Profile
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.domain.Reward
import cl.nheox.quests.domain.ScratchpadEntry
import cl.nheox.quests.domain.Settings
import cl.nheox.quests.domain.Skill

/**
 * A completion, kept as history rather than folded away.
 *
 * The fear log and the trend charts are the whole reason this exists: knowing
 * that you finish 80% of low-fear quests and 22% of high-fear ones requires
 * remembering the fear rating each finished quest *had at the time*, which a
 * current-state projection throws away.
 */
public data class CompletionRecord(
    val questId: String,
    val title: String,
    val at: IsoInstant,
    val xp: Int,
    val points: Int,
    val difficulty: Difficulty,
    val fear: Fear,
    val estimatedMinutes: Int?,
    val skillIds: Set<String>,
)

public data class FailureRecord(
    val questId: String,
    val title: String,
    val at: IsoInstant,
    val difficulty: Difficulty,
    val fear: Fear,
    val pointsLost: Int,
)

public data class ClaimRecord(
    val rewardId: String,
    val name: String,
    val at: IsoInstant,
    val costPaid: Int,
)

/** A level crossed during this replay, so the UI can celebrate it once. */
public data class LevelUp(
    val skillId: String,
    val skillName: String,
    val fromLevel: Int,
    val toLevel: Int,
    val at: IsoInstant,
)

/**
 * The whole world, derived from the logs and authoritative over nothing.
 *
 * Immutable: the projector produces a new one per fold step. For a personal
 * quest list this costs nothing measurable and buys a trivially correct undo
 * and a UI that can never observe a half-applied change.
 */
public data class QuestsState(
    val quests: Map<String, Quest> = emptyMap(),
    /**
     * Tombstoned quests, kept with their last known contents.
     *
     * The log never physically deletes anything, and neither does this: holding
     * the deleted value means undo can restore a quest *exactly* as it was,
     * including a completion, without re-emitting a completion event and so
     * paying its XP a second time.
     */
    val deletedQuests: Map<String, Quest> = emptyMap(),
    val deletedQuestIds: Set<String> = emptySet(),
    val skills: Map<String, Skill> = emptyMap(),
    val rewards: Map<String, Reward> = emptyMap(),
    val items: Map<String, InventoryItem> = emptyMap(),
    val notes: Map<String, ScratchpadEntry> = emptyMap(),
    val profile: Profile = Profile(),
    val settings: Settings = Settings(),
    val completions: List<CompletionRecord> = emptyList(),
    val failures: List<FailureRecord> = emptyList(),
    val claims: List<ClaimRecord> = emptyList(),
    val levelUps: List<LevelUp> = emptyList(),
    val eventCount: Int = 0,
) {
    /*
     * What the screens ask for again and again, worked out once per state and
     * only when first asked. A state never changes, so neither do these; a
     * list that asks every row for its sub-quests would otherwise read the
     * whole history once per row.
     */
    public val openQuests: List<Quest> by lazy(LazyThreadSafetyMode.PUBLICATION) { quests.values.filter { it.isOpen } }

    private val childrenByParent: Map<String, List<Quest>> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        quests.values.filter { it.parentId != null }
            .groupBy { it.parentId.orEmpty() }
            .mapValues { (_, children) -> children.sortedWith(compareBy({ it.createdAt }, { it.id })) }
    }

    public val totalXp: Long by lazy(LazyThreadSafetyMode.PUBLICATION) { skills.values.sumOf { it.totalXp } }

    public fun quest(id: String?): Quest? = id?.let { quests[it] }

    public fun skill(id: String?): Skill? = id?.let { skills[it] }

    /**
     * A quest's direct children, in creation order.
     *
     * Creation order because it needs no clock: this is what delete, export and
     * counts walk, and none of them should depend on the time of day. Anything
     * that *presents* siblings orders them with
     * [Priority.order], as the tree does.
     */
    public fun children(parentId: String): List<Quest> = childrenByParent[parentId].orEmpty()

    public fun roots(): List<Quest> =
        quests.values.filter { it.parentId == null || it.parentId !in quests }

    /**
     * A quest and every descendant, breadth first. Used by delete.
     *
     * Each quest is visited once, so a parent cycle in a hand-edited log ends
     * the walk instead of looping forever.
     */
    public fun branch(id: String): List<Quest> {
        val root = quests[id] ?: return emptyList()
        val out = mutableListOf(root)
        val seen = mutableSetOf(id)
        val queue = ArrayDeque(children(id))
        while (queue.isNotEmpty()) {
            val next = queue.removeFirst()
            if (!seen.add(next.id)) continue
            out += next
            queue.addAll(children(next.id))
        }
        return out
    }

    /**
     * A quest's ancestors, outermost first — the path a picker shows so two
     * quests with one title can be told apart. Stops at a missing parent, and
     * at a cycle should a hand-edited log ever contain one.
     */
    public fun ancestors(id: String): List<Quest> {
        val out = ArrayDeque<Quest>()
        val seen = mutableSetOf(id)
        var parentId = quests[id]?.parentId
        while (parentId != null && seen.add(parentId)) {
            val parent = quests[parentId] ?: break
            out.addFirst(parent)
            parentId = parent.parentId
        }
        return out.toList()
    }

    /**
     * Where [ids] can be moved: every open quest except those being moved and
     * everything under them, since a quest inside its own branch would make
     * the tree a cycle.
     */
    public fun moveTargets(ids: Collection<String>): List<Quest> {
        val excluded = ids.flatMap { branch(it) }.mapTo(mutableSetOf()) { it.id }
        return quests.values.filter { it.isOpen && it.id !in excluded }
    }

    public fun skillsOf(quest: Quest): List<Skill> =
        quest.skillIds.mapNotNull { skills[it] }.sortedBy { it.name.lowercase() }

    public fun skillByName(name: String): Skill? =
        skills.values.firstOrNull { it.name.equals(name, ignoreCase = true) }

    public fun globalNotes(): List<ScratchpadEntry> =
        notes.values.filter { it.questId == null }.sortedBy { it.createdAt }
}
