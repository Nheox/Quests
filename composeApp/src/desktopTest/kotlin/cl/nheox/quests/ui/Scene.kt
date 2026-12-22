@file:OptIn(ExperimentalCoroutinesApi::class, InternalComposeUiApi::class)

package cl.nheox.quests.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerButtons
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import java.awt.Container
import java.awt.event.KeyEvent as AwtKeyEvent

/**
 * A window for the tests that need one, with nothing on a screen, and a pointer
 * and a keyboard to use it with.
 *
 * Its time passes only as [frame] says, and everything in it runs on the thread
 * of the test, as in the app it runs on that of the window. Otherwise its timers
 * would go off on a thread of their own, and one that did so in the middle of a
 * frame would break it.
 */
internal class Scene(width: Int, height: Int, density: Float = 1f, content: @Composable () -> Unit) : AutoCloseable {
    private val time = TestCoroutineScheduler()
    private val scene = ImageComposeScene(
        width,
        height,
        Density(density),
        coroutineContext = StandardTestDispatcher(time),
        content = content,
    )

    override fun close() = scene.close()

    /** Lets [millis] go by, and draws. */
    fun frame(millis: Long) {
        time.advanceTimeBy(millis)
        draw()
    }

    private fun draw() = scene.render(time.currentTime * 1_000_000)

    /** Lets a second go by, after which whatever was set off is over. */
    fun settle() = repeat(5) { frame(200) }

    /** What there is to see now, as a PNG. */
    fun picture(): ByteArray {
        settle()
        return checkNotNull(draw().encodeToData()).bytes
    }

    fun pointTo(at: Offset) {
        scene.sendPointerEvent(PointerEventType.Move, at)
        settle()
    }

    fun click(at: Offset, button: PointerButton = PointerButton.Primary) {
        pointTo(at)
        val held = PointerButtons(isPrimaryPressed = button == PointerButton.Primary, isSecondaryPressed = button == PointerButton.Secondary)
        scene.sendPointerEvent(PointerEventType.Press, at, buttons = held, button = button)
        scene.sendPointerEvent(PointerEventType.Release, at, button = button)
        settle()
    }

    fun strike(key: Key, times: Int = 1) = repeat(times) {
        listOf(KeyEventType.KeyDown, KeyEventType.KeyUp).forEach { scene.sendKeyEvent(KeyEvent(key, it)) }
        settle()
    }

    /** A letter reaches a text field as what it says, apart from the key that was struck for it. */
    fun type(text: String) = text.forEach {
        val typed = AwtKeyEvent(Container(), AwtKeyEvent.KEY_TYPED, 0, 0, AwtKeyEvent.VK_UNDEFINED, it)
        scene.sendKeyEvent(KeyEvent(Key.Unknown, KeyEventType.Unknown, it.code, nativeEvent = typed))
        settle()
    }
}
