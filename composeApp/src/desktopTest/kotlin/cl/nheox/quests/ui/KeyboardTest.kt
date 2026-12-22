@file:OptIn(InternalComposeUiApi::class)

package cl.nheox.quests.ui

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import cl.nheox.quests.Os
import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.i18n.StringsEn
import cl.nheox.quests.projection.WithStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What a key press is taken for, on a Mac and elsewhere, and when it is left alone. */
class KeyboardTest : WithStore() {

    private fun press(
        key: Key,
        control: Boolean = false,
        command: Boolean = false,
        shift: Boolean = false,
        alt: Boolean = false,
        types: Char? = null,
    ) = KeyEvent(
        key, KeyEventType.KeyDown, types?.code ?: 0,
        isCtrlPressed = control, isMetaPressed = command, isShiftPressed = shift, isAltPressed = alt,
    )

    @Test
    fun `on a Mac commands are given with Cmd, and Control by itself is not ours`() {
        assertEquals("Ctrl+K", press(Key.K, command = true).spec(mac = true))
        assertEquals("Ctrl+Shift+N", press(Key.N, command = true, shift = true).spec(mac = true))
        assertEquals("Ctrl+Meta+F", press(Key.F, command = true, control = true).spec(mac = true))
        // In every text field on a Mac, Control+F is one character forward.
        assertNull(press(Key.F, control = true).spec(mac = true))
    }

    @Test
    fun `elsewhere they are given with Ctrl, and the Windows key belongs to the system`() {
        assertEquals("Ctrl+K", press(Key.K, control = true).spec(mac = false))
        assertNull(press(Key.K, command = true).spec(mac = false))
    }

    @Test
    fun `letters, arrows and the number pad go by their names`() {
        listOf(true, false).forEach { mac ->
            assertEquals("Shift+T", press(Key.T, shift = true).spec(mac))
            assertEquals("Left", press(Key.DirectionLeft).spec(mac))
            assertEquals("Space", press(Key.Spacebar).spec(mac))
            assertEquals("Del", press(Key.Backspace).spec(mac))
            assertEquals("Enter", press(Key.NumPadEnter).spec(mac))
            assertEquals("Ctrl+7", press(Key.NumPad7, control = !mac, command = mac).spec(mac))
            assertNull(press(Key.T, alt = true).spec(mac))
            assertNull(press(Key.F5).spec(mac))
        }
    }

    @Test
    fun `punctuation goes by what it types, wherever the keyboard has it`() {
        // Spanish keyboards: "/" is Shift+7, and "[" needs Option on a Mac.
        assertEquals("/", press(Key.Seven, shift = true, types = '/').spec(mac = true))
        assertEquals("[", press(Key.LeftBracket, alt = true, types = '[').spec(mac = true))
        assertEquals("?", press(Key.Slash, shift = true).spec(mac = false))
    }

    // From here on as if at the keyboard of the computer this runs on.

    private val app by lazy { AppState(store, clock).also { it.go(Route.Planner) } }
    private val commands get() = Commands(app, state, NoActions, StringsEn)

    private fun strike(key: Key, command: Boolean = false, shift: Boolean = false, held: Boolean = false): Boolean {
        val event = press(key, control = command && !Os.isMac, command = command && Os.isMac, shift = shift)
        return Shortcuts.before(event, app, state, commands, held) || Shortcuts.after(event, app, state, commands, held)
    }

    /** Whether a key goes past a button that has the focus, from having been [clicked] or not. */
    private fun passes(key: Key, clicked: Boolean) = Shortcuts.before(press(key), app, state, commands, clicked = clicked)

    @Test
    fun `the week can be planned without touching the mouse`() {
        val report = add("Report", today)

        assertTrue(strike(Key.J))
        assertEquals(report, app.selectedId)
        assertTrue(strike(Key.DirectionRight, shift = true))
        assertEquals(today.plusDays(1), quest(report).dueDate)
        assertTrue(strike(Key.Zero))
        assertNull(quest(report).dueDate)
        assertTrue(strike(Key.Z, command = true))
        assertEquals(today.plusDays(1), quest(report).dueDate)
        assertTrue(strike(Key.Spacebar))
        assertTrue(quest(report).isDone)
    }

    @Test
    fun `while something is being typed, letters and the keys of text are the field's`() {
        val report = add("Report", today)
        strike(Key.J)
        app.typingFocus.gained(this)

        assertFalse(strike(Key.X))
        assertFalse(strike(Key.Spacebar))
        assertFalse(strike(Key.Z, command = true))
        assertTrue(quest(report).isOpen)
        assertTrue(strike(Key.Two, command = true), "but not the ones for getting around")
        assertEquals(Route.Quests(QuestView.TODAY), app.route)
    }

    @Test
    fun `Space presses a button that was reached with Tab, but not again one that was clicked`() {
        val report = add("Report", today)
        strike(Key.J)

        assertFalse(passes(Key.Spacebar, clicked = false))
        assertTrue(quest(report).isOpen)
        assertTrue(passes(Key.Spacebar, clicked = true))
        assertTrue(quest(report).isDone)
        assertFalse(passes(Key.DirectionDown, clicked = true), "which moves in what was clicked, if it moves in it")
    }

    @Test
    fun `while a new quest is being written, Enter creates it and no key touches the chosen one`() {
        val report = add("Report", today)
        strike(Key.J)
        app.openQuickAdd()
        app.quickAddText = "Slides"
        app.writing = true

        listOf(Key.X, Key.Spacebar, Key.Delete, Key.D).forEach { assertFalse(strike(it)) }
        assertTrue(quest(report).isOpen)
        assertTrue(passes(Key.Enter, clicked = true))
        assertEquals(setOf("Report", "Slides"), state.quests.values.map { it.title }.toSet())
        assertFalse(app.writing)
    }

    @Test
    fun `behind a dialog no quest is touched, and Esc is the way out of it`() {
        val report = add("Report", today)
        strike(Key.J)
        app.overlay = Overlay.Reschedule(listOf(report))

        assertFalse(strike(Key.X))
        assertTrue(quest(report).isOpen)
        assertTrue(strike(Key.Escape))
        assertNull(app.overlay)
    }

    @Test
    fun `a key held down goes on moving, and does everything else once`() {
        val report = add("Report", today)
        val slides = add("Slides", today.plusDays(1))
        strike(Key.J)
        assertEquals(report, app.selectedId)
        strike(Key.DirectionRight, held = true)
        assertEquals(slides, app.selectedId)
        strike(Key.DirectionRight, command = true, held = true)
        assertEquals(today.plusDays(7), app.planner.firstDay)

        assertTrue(strike(Key.D, held = true), "heard, so that nothing else takes it either")
        assertEquals(2, state.quests.size)
        app.planner.inspecting = true
        assertTrue(strike(Key.Enter, held = true))
        assertTrue(strike(Key.Escape, held = true))
        assertTrue(app.planner.inspecting)
    }

    @Test
    fun `a key is held until it is let go, or another one is pressed`() {
        val held = HeldKey()
        fun hear(key: Key, type: KeyEventType = KeyEventType.KeyDown): Boolean {
            held.hear(KeyEvent(key, type))
            return held.repeating
        }
        assertFalse(hear(Key.D))
        assertTrue(hear(Key.D))
        assertTrue(hear(Key.D))
        assertFalse(hear(Key.D, KeyEventType.KeyUp))
        assertFalse(hear(Key.D), "pressed again")
        assertFalse(hear(Key.J))
        assertFalse(hear(Key.D))
        held.forget()
        assertFalse(hear(Key.D), "let go where it could not be heard")
    }

    @Test
    fun `left and right fold the tree`() {
        val thesis = add("Thesis")
        val methods = add("Methods", parent = thesis)
        strike(Key.Six, command = true)
        app.selectedId = methods

        assertTrue(strike(Key.DirectionLeft))
        assertEquals(thesis, app.selectedId, "a row with nothing under it goes up to its parent")
        assertTrue(strike(Key.DirectionLeft))
        assertEquals(setOf(thesis), app.treeCollapsed)
        assertTrue(strike(Key.DirectionRight))
        assertEquals(emptySet(), app.treeCollapsed)
    }
}

internal val NoActions = AppActions(
    exportNow = {}, compact = { null }, installHotkey = null, openFolder = {}, chooseFolder = {}, exportBranch = {}, copyText = { true },
)
