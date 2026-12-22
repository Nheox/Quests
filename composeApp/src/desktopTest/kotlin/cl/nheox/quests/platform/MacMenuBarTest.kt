package cl.nheox.quests.platform

import cl.nheox.quests.i18n.StringsEn
import cl.nheox.quests.projection.WithStore
import cl.nheox.quests.ui.AppActions
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.Commands
import cl.nheox.quests.ui.Route
import cl.nheox.quests.ui.components.MenuItem
import java.awt.event.InputEvent
import java.awt.event.KeyEvent
import javax.swing.JCheckBoxMenuItem
import javax.swing.JMenu
import javax.swing.JMenuItem
import javax.swing.KeyStroke
import javax.swing.event.MenuEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The commands as the Mac's own menu bar gets them. */
class MacMenuBarTest : WithStore() {

    private val app by lazy { AppState(store, clock).also { it.go(Route.Planner) } }
    private val text = StringsEn
    private val chosen = mutableListOf<MenuItem>()
    private var typing = false

    private val actions = AppActions(
        exportNow = {}, compact = { null }, installHotkey = null, openFolder = {}, chooseFolder = {}, exportBranch = {}, copyText = { true },
        toggleFullScreen = {},
    )

    private val bar = MacMenuBar(text, { Commands(app, state, actions, text) }, { typing }, { chosen += it })

    private fun menus() = bar.build().let { built -> (0 until built.menuCount).associate { built.getMenu(it).text to built.getMenu(it) } }

    private fun JMenu.items(): List<JMenuItem> = menuComponents.filterIsInstance<JMenuItem>()

    private fun JMenu.item(label: String): JMenuItem = items().first { it.text == label }

    @Test
    fun `Cmd is the key for commands, and Control the one that goes with it`() {
        val command = InputEvent.META_DOWN_MASK
        val expected = mapOf(
            "Ctrl+K" to KeyStroke.getKeyStroke(KeyEvent.VK_K, command),
            "Ctrl+Shift+N" to KeyStroke.getKeyStroke(KeyEvent.VK_N, command or InputEvent.SHIFT_DOWN_MASK),
            "Ctrl+Meta+F" to KeyStroke.getKeyStroke(KeyEvent.VK_F, command or InputEvent.CTRL_DOWN_MASK),
            "Ctrl+," to KeyStroke.getKeyStroke(KeyEvent.VK_COMMA, command),
            "Ctrl+Left" to KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, command),
            "Ctrl+1" to KeyStroke.getKeyStroke(KeyEvent.VK_1, command),
            "F1" to KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0),
        )
        assertEquals(expected, expected.mapValues { (spec, _) -> MacMenuBar.keyStroke(spec) })
    }

    @Test
    fun `a bare letter never becomes a menu's key, or nobody could type it`() {
        listOf("X", "Shift+T", "Space", "[", "Del").forEach { assertNull(MacMenuBar.keyStroke(it), it) }
        menus().values.flatMap { it.items() }.mapNotNull { it.accelerator }.forEach { key ->
            assertTrue(key.modifiers and InputEvent.META_DOWN_MASK != 0 || key.keyCode == KeyEvent.VK_F1, "$key")
        }
    }

    @Test
    fun `the bar has the app's menus, with cut, copy and paste where a Mac has them`() {
        val menus = menus()
        assertEquals(Commands(app, state, actions, text).menus.map { it.label }, menus.keys.toList())
        assertEquals(listOf(text.actionUndo, text.actionCut, text.actionCopy, text.actionPaste), menus.getValue(text.menuEdit).items().map { it.text }.take(4))
        assertFalse(menus.getValue(text.menuEdit).item(text.actionCopy).isEnabled, "nothing is being typed")
        typing = true
        assertTrue(menus().getValue(text.menuEdit).item(text.actionCopy).isEnabled)
    }

    @Test
    fun `where one is has a tick, and what cannot be done is grey`() {
        val menus = menus()
        val planner = menus.getValue(text.menuGo).items().first()
        assertTrue(planner is JCheckBoxMenuItem && planner.isSelected)
        assertFalse(menus.getValue(text.menuQuest).item(text.actionComplete).isEnabled)
    }

    @Test
    fun `a menu is filled in again each time it is opened`() {
        val questMenu = menus().getValue(text.menuQuest)
        assertFalse(questMenu.item(text.actionComplete).isEnabled)

        app.selectedId = add("Report", today)
        questMenu.menuListeners.forEach { it.menuSelected(MenuEvent(questMenu)) }
        assertTrue(questMenu.item(text.actionComplete).isEnabled)
        questMenu.item(text.actionComplete).doClick()
        assertEquals(listOf(text.actionComplete), chosen.map { it.label })
    }

    @Test
    fun `a key pressed with no menu open is asked again, not answered from an old menu`() {
        val newQuest = menus().getValue(text.menuFile).items().first()
        assertEquals(text.actionNewQuest, newQuest.text)
        app.go(Route.Skills)
        newQuest.doClick()
        assertEquals(listOf(text.actionNewSkill), chosen.map { it.label })
    }
}
