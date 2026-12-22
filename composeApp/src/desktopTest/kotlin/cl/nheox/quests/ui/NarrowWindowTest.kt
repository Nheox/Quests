package cl.nheox.quests.ui

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.use
import cl.nheox.quests.i18n.StringsEn
import cl.nheox.quests.projection.QuestDraft
import cl.nheox.quests.projection.WithStore
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.ScreenHeader
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.QuestsTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What gives way, and in which order, when the window is too narrow for everything in it. */
class NarrowWindowTest : WithStore() {
    private val app by lazy { AppState(store, clock).also { it.go(Route.Planner) } }

    @Test
    fun `without a column of its own, the sidebar goes once something was chosen in it`() {
        app.fitSidebar(false)
        assertFalse(app.sidebarOpen)

        app.toggleSidebar()
        assertTrue(app.sidebarOpen)
        assertFalse(app.sidebarBeside)

        app.go(Route.Skills)
        assertFalse(app.sidebarOpen)
    }

    @Test
    fun `beside the page it stays`() {
        app.fitSidebar(true)
        app.go(Route.Skills)
        app.escape()
        assertTrue(app.sidebarBeside)
    }

    @Test
    fun `Esc puts it away and leaves the rest as it was`() {
        val id = store.createQuest(QuestDraft(title = "Order primers"))
        app.fitSidebar(false)
        app.selectedId = id
        app.toggleSidebar()

        app.escape()
        assertFalse(app.sidebarOpen)
        assertEquals(id, app.selectedId)
    }

    /** How wide the button in a bar of this width is drawn. */
    private fun buttonIn(bar: Int, title: String): Int {
        var width = 0
        ImageComposeScene(bar, 60) {
            QuestsTheme(dark = false, strings = StringsEn, clock = clock) {
                ScreenHeader(title) {
                    QuestButton("New quest", {}, Modifier.onSizeChanged { width = it.width }, Glyph.PLUS, shrinks = true)
                }
            }
        }.use { it.render() }
        return width
    }

    @Test
    fun `a button is its icon alone where there is no room for its words, and never less`() {
        val whole = buttonIn(bar = 800, title = "Planner")
        val icon = 13 + 2 * 11
        assertTrue(whole > icon)
        assertEquals(icon, buttonIn(bar = whole + 50, title = "Planner"))
        // A long title is cut short before the icon is.
        assertEquals(icon, buttonIn(bar = 150, title = "Statistics for experimental design"))
    }
}
