package cl.nheox.quests.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KeyLabelsTest {

    @Test
    fun `a Mac shows its own signs, in Apple's order`() {
        val expected = mapOf(
            "Ctrl+K" to "⌘K",
            "Ctrl+Shift+N" to "⇧⌘N",
            "Ctrl+Meta+F" to "⌃⌘F",
            "Shift+T" to "⇧T",
            "Del" to "⌫",
            "Enter" to "↩",
            "Ctrl+Left" to "⌘←",
            "Space" to "Space",
            // Held down for a click, say.
            "Ctrl" to "⌘",
        )
        assertEquals(expected, expected.mapValues { (spec, _) -> KeyLabels.format(spec, mac = true) })
    }

    @Test
    fun `everywhere else keys are spelled out, with arrows as arrows`() {
        val expected = mapOf("Ctrl+Shift+N" to "Ctrl+Shift+N", "Ctrl+Left" to "Ctrl+←", "Del" to "Del", "+" to "+")
        assertEquals(expected, expected.mapValues { (spec, _) -> KeyLabels.format(spec, mac = false) })
    }

    @Test
    fun `a key is told apart from something to type`() {
        listOf("Ctrl+N", "Shift+Right", "Space", "F1", "X", "[", "\\", "Ctrl").forEach { assertTrue(KeyLabels.isKey(it), it) }
        listOf("quests --capture", "export", "+3d", "~2h", "#thesis", "a+b=c").forEach { assertFalse(KeyLabels.isKey(it), it) }
    }

    @Test
    fun `several keys stay several`() {
        assertEquals("↓  J", KeyLabels.format("Down J", mac = true))
    }
}
