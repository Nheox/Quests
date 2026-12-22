package cl.nheox.quests.ui.components

import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What typing into a field for a time is taken for. */
class TimeFieldTest {

    /** What is written while [text] is typed, one character after the other. */
    private fun whileTyping(text: String): List<LocalTime> = text.indices.mapNotNull { wholeTime(text.take(it + 1)) }

    @Test
    fun `nothing is written before the whole time is there`() {
        // "9:3" is a time too, but not the one that is being typed.
        assertEquals(listOf(LocalTime.of(9, 30)), whileTyping("9:30"))
        assertEquals(listOf(LocalTime.of(9, 30)), whileTyping("09:30"))
        assertEquals(listOf(LocalTime.of(12, 30)), whileTyping("1230"))
        assertEquals(emptyList(), whileTyping("25:00"))
    }

    @Test
    fun `a field that is left makes the best of what is in it`() {
        assertEquals(LocalTime.of(9, 0), parseTime("9"))
        assertEquals(LocalTime.of(21, 0), parseTime("21:"))
        assertEquals(LocalTime.of(9, 5), parseTime("9:5"))
        assertEquals(LocalTime.of(9, 30), parseTime("930"))
        assertEquals(LocalTime.of(18, 45), parseTime("1845"))
    }

    @Test
    fun `what is no time of day is none`() {
        listOf("", ":", ":30", "24", "9:60", "2460", "1:2:3").forEach { assertNull(parseTime(it), it) }
    }
}
