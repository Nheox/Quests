package cl.nheox.quests.projection

import cl.nheox.quests.export.Exporter
import cl.nheox.quests.ui.AppState
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A full disk, a drive that was unplugged, a folder that was moved: nothing may be lost to them, or look as if it were done. */
class NotSavedTest : WithStore() {

    private val file: Path get() = vault.logFile(store.deviceId)

    /** Nothing can be written where a folder stands in the log's place, not even by root. */
    private fun jam() {
        Files.deleteIfExists(file)
        Files.createDirectory(file)
    }

    @Test
    fun `a change that cannot be written does not happen`() {
        val plants = add("Water the plants", due = today)
        val methods = add("Write methods")
        val before = state
        jam()

        store.completeAll(listOf(plants))
        store.failAll(listOf(plants))
        store.deleteAll(listOf(plants, methods))
        store.moveToDay(listOf(methods), today)
        store.moveUnder(listOf(plants), methods)
        store.markWorked(listOf(methods))

        assertEquals(before, state)
        assertNull(store.undoable.value, "there is nothing to undo")
        assertIs<FolderProblem.NotSaved>(store.problem.value)
        assertFalse(store.saved)
    }

    @Test
    fun `an undo that cannot be written can be tried again`() {
        val id = add("Water the plants")
        store.completeAll(listOf(id))
        jam()
        store.undo()
        assertFalse(quest(id).isOpen)

        Files.delete(file)
        store.undo()
        assertTrue(quest(id).isOpen)
        assertTrue(store.saved, "the next change that is written puts the warning away")
    }

    @Test
    fun `what was typed stays when it could not be saved`() {
        val app = AppState(store, clock)
        jam()
        app.openQuickAdd()
        app.quickAddText = "Order primers tomorrow"

        assertNull(app.submitDraft())
        assertTrue(app.quickAddOpen)
        assertEquals("Order primers tomorrow", app.quickAddText)
        assertTrue(state.quests.isEmpty())
    }

    @Test
    fun `with the folder gone, what was read stays and no empty one takes its place`() {
        add("Write methods")
        val before = state
        vault.root.toFile().deleteRecursively()

        store.load()
        assertEquals(before, state)
        assertIs<FolderProblem.NotFound>(store.problem.value)

        store.createQuest(QuestDraft("Order primers"))
        assertTrue(Exporter(vault, clock).exportAll(state).isNotEmpty())
        assertEquals(before, state)
        assertFalse(Files.exists(vault.root))
    }
}
