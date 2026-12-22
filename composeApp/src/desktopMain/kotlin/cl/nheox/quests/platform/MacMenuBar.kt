package cl.nheox.quests.platform

import cl.nheox.quests.i18n.Strings
import cl.nheox.quests.ui.Commands
import cl.nheox.quests.ui.Shortcuts
import cl.nheox.quests.ui.components.MenuDivider
import cl.nheox.quests.ui.components.MenuEntry
import cl.nheox.quests.ui.components.MenuItem
import cl.nheox.quests.ui.components.Submenu
import java.awt.Desktop
import java.awt.KeyboardFocusManager
import java.awt.event.InputEvent
import java.awt.event.KeyEvent
import javax.swing.JCheckBoxMenuItem
import javax.swing.JMenu
import javax.swing.JMenuBar
import javax.swing.JMenuItem
import javax.swing.KeyStroke
import javax.swing.event.MenuEvent
import javax.swing.event.MenuListener

/**
 * The app's commands in the menu bar at the top of a Mac's screen (§7.4).
 *
 * One bar for the whole app rather than one in each window, so it is the same
 * while the capture box is in front, and still there when no window is open.
 *
 * A menu is filled in when it is opened. What it says is then always true, and
 * a closed one costs nothing while the arrow keys run down a list.
 */
internal class MacMenuBar(
    private val text: Strings,
    private val commands: () -> Commands,
    /** Whether a text field has the keyboard. */
    private val typing: () -> Boolean,
    private val choose: (MenuItem) -> Unit,
) {
    fun install() {
        MacIntegration.onDesktop(Desktop.Action.APP_MENU_BAR) { setDefaultMenuBar(build()) }
    }

    internal fun build(): JMenuBar = JMenuBar().apply { commands().menus.forEach { add(menu(it.label)) } }

    private fun menu(label: String) = JMenu(label).apply {
        fun fill() {
            removeAll()
            entries(label).forEach { append(it) }
        }
        // Filled before it is ever opened too: with no window to hear them,
        // the keys in it are for macOS to find.
        fill()
        addMenuListener(
            object : MenuListener {
                override fun menuSelected(event: MenuEvent) = fill()
                override fun menuDeselected(event: MenuEvent) = Unit
                override fun menuCanceled(event: MenuEvent) = Unit
            },
        )
    }

    private fun entries(label: String): List<MenuEntry> {
        val entries = commands().menus.firstOrNull { it.label == label }?.entries.orEmpty()
        return if (label == text.menuEdit) entries.take(1) + clipboard() + entries.drop(1) else entries
    }

    /** What every Mac app's Edit menu has under Undo. A text field does these by itself, so they are only pressed for it. */
    private fun clipboard(): List<MenuEntry> = listOf(MenuDivider) +
        listOf(text.actionCut to "Ctrl+X", text.actionCopy to "Ctrl+C", text.actionPaste to "Ctrl+V")
            .map { (label, key) -> MenuItem(label, shortcut = key, enabled = typing()) {} }

    private fun JMenu.append(entry: MenuEntry) {
        when (entry) {
            MenuDivider -> addSeparator()
            is Submenu -> add(JMenu(entry.label).apply { entry.entries.forEach { append(it) } })
            is MenuItem -> add(item(entry))
        }
    }

    private fun item(entry: MenuItem): JMenuItem {
        val item = entry.checked?.let { JCheckBoxMenuItem(entry.label, it) } ?: JMenuItem(entry.label)
        val key = entry.shortcut?.let(::keyStroke)
        item.isEnabled = entry.enabled
        item.accelerator = key
        item.addActionListener {
            when {
                key == null -> choose(entry)
                entry.shortcut in Shortcuts.textKeys && typing() -> press(key)
                // Pressed with no window open, the item is as old as the last time its menu was. The key is asked again.
                else -> commands().forKey(entry.shortcut)?.let(choose)
            }
        }
        return item
    }

    /** Presses a key in the text field being typed in, as if at the keyboard. */
    private fun press(key: KeyStroke) {
        val field = KeyboardFocusManager.getCurrentKeyboardFocusManager().focusOwner ?: return
        val held = key.modifiers and (InputEvent.META_DOWN_MASK or InputEvent.SHIFT_DOWN_MASK)
        for (event in listOf(KeyEvent.KEY_PRESSED, KeyEvent.KEY_RELEASED)) {
            field.dispatchEvent(KeyEvent(field, event, System.currentTimeMillis(), held, key.keyCode, KeyEvent.CHAR_UNDEFINED))
        }
    }

    internal companion object {
        private val named = mapOf("," to KeyEvent.VK_COMMA, "Left" to KeyEvent.VK_LEFT, "Right" to KeyEvent.VK_RIGHT, "F1" to KeyEvent.VK_F1)

        /** The key each stands for on a Mac. */
        private val modifiers = mapOf(
            "Ctrl" to InputEvent.META_DOWN_MASK,
            "Meta" to InputEvent.CTRL_DOWN_MASK,
            "Shift" to InputEvent.SHIFT_DOWN_MASK,
        )

        /**
         * The key as Swing has it, or null for one the menu bar must not have.
         * A menu's keys work everywhere, so a bare letter in one would be taken
         * from whoever is typing it.
         */
        fun keyStroke(spec: String): KeyStroke? {
            val parts = spec.split('+')
            val key = parts.last()
            val held = parts.dropLast(1)
            if ("Ctrl" !in held && key != "F1") return null
            val code = named[key] ?: key.singleOrNull()?.takeIf { it.isLetterOrDigit() }?.let { KeyEvent.getExtendedKeyCodeForChar(it.code) } ?: return null
            return KeyStroke.getKeyStroke(code, held.sumOf { modifiers.getValue(it) })
        }
    }
}
