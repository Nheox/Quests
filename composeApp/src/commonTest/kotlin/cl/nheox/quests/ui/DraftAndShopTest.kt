package cl.nheox.quests.ui

import cl.nheox.quests.domain.Clock
import cl.nheox.quests.domain.Difficulty
import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.domain.Shop
import cl.nheox.quests.events.DeviceIdentity
import cl.nheox.quests.events.FileEventLog
import cl.nheox.quests.events.Vault
import cl.nheox.quests.projection.QuestDraft
import cl.nheox.quests.projection.QuestStore
import java.nio.file.Path
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.io.path.createTempDirectory
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Nothing is written until a draft is confirmed, deleting takes a whole
 * branch, and the shop's effects stay within the rules of §5.7.
 */
class DraftAndShopTest {

    private val root: Path = createTempDirectory("quests-draft-test")
    private val clock = Clock.fixed(Instant.parse("2026-10-22T12:00:00Z"), ZoneId.of("UTC"))
    private val today: LocalDate = LocalDate.of(2026, 10, 22)
    private val device = DeviceIdentity("macbook")
    private val vault = Vault(root)
    private val store = QuestStore(vault, device, FileEventLog(vault, device), clock, Random(1)).also { it.load() }
    private val app = AppState(store, clock)

    @AfterTest
    fun cleanUp() {
        root.toFile().deleteRecursively()
    }

    private fun state() = store.state.value

    @Test
    fun `an abandoned draft writes nothing`() {
        app.goToView(QuestView.TODAY)
        app.openQuickAdd()
        app.draft = app.draft.copy(difficulty = Difficulty.HIGH)
        app.closeQuickAdd()
        assertTrue(state().quests.isEmpty())
    }

    @Test
    fun `a draft keeps its settings and lets the title override them`() {
        app.goToView(QuestView.TODAY)
        app.openQuickAdd()
        app.draft = app.draft.copy(difficulty = Difficulty.HIGH, estimatedMinutes = 30)
        app.quickAddText = "Write methods ~2h"
        val id = app.submitDraft()!!
        val quest = state().quests.getValue(id)
        assertEquals("Write methods", quest.title)
        assertEquals(Difficulty.HIGH, quest.difficulty)
        assertEquals(120, quest.estimatedMinutes)
        assertEquals(today, quest.dueDate, "added from Today, so due today")
        assertFalse(app.quickAddOpen)
    }

    @Test
    fun `adding a sub-quest again and again leaves no empty children`() {
        val parent = store.createQuest(QuestDraft("Thesis"))
        repeat(5) { app.openSubQuest(state().quests.getValue(parent)) }
        assertNull(app.submitDraft(), "no title, nothing to add")
        assertTrue(state().children(parent).isEmpty())

        app.quickAddText = "Methods"
        val child = app.submitDraft()!!
        assertEquals(parent, state().quests.getValue(child).parentId)
        assertEquals(1, state().children(parent).size)
    }

    @Test
    fun `deleting several quests takes their sub-quests and undoes as one`() {
        val a = store.createQuest(QuestDraft("A"))
        store.createQuest(QuestDraft("A1", parentId = a))
        val b = store.createQuest(QuestDraft("B"))
        app.delete(listOf(a, b))
        assertTrue(state().quests.isEmpty())
        store.undo()
        assertEquals(3, state().quests.size)
    }

    @Test
    fun `buying spends points and a used coffee lifts energy for two hours`() {
        store.adjustPoints(50)
        assertTrue(store.buy(Shop.COFFEE))
        assertEquals(50 - Shop.COFFEE.cost, state().profile.rewardPointBalance)
        val item = state().items.values.single()
        assertEquals(Shop.COFFEE, Shop.of(item))

        val before = app.energy(state())
        store.useItem(item.id)
        assertEquals((before + 20).coerceAtMost(100), app.energy(state()))
        assertEquals(0, Shop.energyBonus(state().items.values, clock.now().plusSeconds(2 * 3600 + 1)))
    }

    @Test
    fun `a booster doubles points and never xp`() {
        val plain = store.createQuest(QuestDraft("Plain", difficulty = Difficulty.HIGH))
        val boosted = store.createQuest(QuestDraft("Boosted", difficulty = Difficulty.HIGH))
        store.completeQuest(plain)
        store.adjustPoints(100)
        store.buy(Shop.BOOSTER)
        store.useItem(state().items.values.single().id)
        store.completeQuest(boosted)

        val p = state().quests.getValue(plain)
        val b = state().quests.getValue(boosted)
        assertEquals(p.xpAwarded, b.xpAwarded)
        assertEquals(p.rewardPoints * 2, b.rewardPoints)
    }

    @Test
    fun `the shop refuses a purchase the purse cannot cover`() {
        assertFalse(store.buy(Shop.BOOSTER))
        assertTrue(state().items.isEmpty())
        assertEquals(0, state().profile.rewardPointBalance)
    }

    @Test
    fun `the manual parses into titled sections`() {
        val sections = Manual.parse(
            """
            # Quests

            Intro line.

            ## First
            A **bold** paragraph
            over two lines.

            - one
            - two
            """.trimIndent(),
        )
        assertEquals(listOf("", "First"), sections.map { it.title })
        assertEquals(3, sections[1].blocks.size)
        assertEquals("A **bold** paragraph over two lines.", sections[1].blocks.first().text)
    }
}
