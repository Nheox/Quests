@file:OptIn(InternalComposeUiApi::class)

package cl.nheox.quests.ui

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import java.awt.Container
import java.awt.event.KeyEvent as AwtKeyEvent

/*
 * A pointer and a keyboard for the tests that use what is drawn, with nothing on
 * a screen. Each of them draws until what it set off is over.
 */

internal fun ImageComposeScene.settle() = repeat(5) { render(it * 200_000_000L) }

/** What there is to see now. */
internal fun ImageComposeScene.picture(): ByteArray {
    settle()
    return checkNotNull(render(1_000_000_000L).encodeToData()).bytes
}

internal fun ImageComposeScene.pointTo(at: Offset) {
    sendPointerEvent(PointerEventType.Move, at)
    settle()
}

internal fun ImageComposeScene.click(at: Offset) {
    pointTo(at)
    listOf(PointerEventType.Press, PointerEventType.Release).forEach {
        sendPointerEvent(it, at, button = PointerButton.Primary)
        settle()
    }
}

internal fun ImageComposeScene.strike(key: Key, times: Int = 1) = repeat(times) {
    listOf(KeyEventType.KeyDown, KeyEventType.KeyUp).forEach { sendKeyEvent(KeyEvent(key, it)) }
    settle()
}

/** A letter reaches a text field as what it says, apart from the key that was struck for it. */
internal fun ImageComposeScene.type(text: String) = text.forEach {
    val typed = AwtKeyEvent(Container(), AwtKeyEvent.KEY_TYPED, 0, 0, AwtKeyEvent.VK_UNDEFINED, it)
    sendKeyEvent(KeyEvent(Key.Unknown, KeyEventType.Unknown, it.code, nativeEvent = typed))
    settle()
}
