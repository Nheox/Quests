package cl.nheox.quests.ui

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.use
import cl.nheox.quests.ui.components.settled
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the details beside a list follow while the cursor runs down it. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettledTest {
    private val time = TestCoroutineScheduler()
    private var value by mutableStateOf(0)
    private val seen = mutableListOf<Int>()

    private fun watch(steps: ImageComposeScene.() -> Unit) =
        ImageComposeScene(width = 10, height = 10, coroutineContext = StandardTestDispatcher(time)) {
            val shown = settled(value)
            SideEffect { if (seen.lastOrNull() != shown) seen += shown }
        }.use { scene ->
            scene.pass(1_000)
            scene.steps()
        }

    private fun ImageComposeScene.pass(millis: Long) {
        repeat((millis / FRAME).toInt()) {
            time.advanceTimeBy(FRAME)
            render(time.currentTime * 1_000_000)
        }
    }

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
