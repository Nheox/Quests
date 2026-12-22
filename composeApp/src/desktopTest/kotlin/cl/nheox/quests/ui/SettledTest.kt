package cl.nheox.quests.ui

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import cl.nheox.quests.ui.components.settled
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the details beside a list follow while the cursor runs down it. */
class SettledTest {
    private var value by mutableStateOf(0)
    private val seen = mutableListOf<Int>()

    private fun watch(steps: Scene.() -> Unit) = Scene(width = 10, height = 10) {
        val shown = settled(value)
        SideEffect { if (seen.lastOrNull() != shown) seen += shown }
    }.use {
        it.pass(1_000)
        it.steps()
    }

    private fun Scene.pass(millis: Long) = repeat((millis / FRAME).toInt()) { frame(FRAME) }

    @Test
    fun `one change is followed at once`() = watch {
        value = 1
        pass(FRAME)
        assertEquals(listOf(0, 1), seen)
        pass(500)
        value = 2
        pass(FRAME)
        assertEquals(listOf(0, 1, 2), seen)
    }

    @Test
    fun `of a quick run only the first is shown, and the one it stops at`() = watch {
        for (step in 1..20) {
            value = step
            pass(3 * FRAME)
        }
        assertEquals(listOf(0, 1), seen)
        pass(200)
        assertEquals(listOf(0, 1, 20), seen)
    }

    private companion object {
        const val FRAME = 10L
    }
}
