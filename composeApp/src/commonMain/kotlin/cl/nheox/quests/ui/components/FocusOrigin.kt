package cl.nheox.quests.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput

/**
 * How what has the keyboard came to have it: through the keys or by a click.
 *
 * As on a Mac, clicking a button is no way to give it the keyboard. One that
 * was clicked has it only in passing: it shows neither ring nor hint, Space
 * and Enter go on being about the chosen quest, and Tab goes on from it. One
 * that was reached with the keys shows both, and is pressed with them.
 */
public class FocusOrigin {
    /** Whether the keyboard was used last, rather than the pointer. */
    internal var keys: Boolean = true

    /** Whether what has the keyboard was clicked. */
    internal var clicked: Boolean = false
        private set

    /** Told by whatever gets the keyboard. True if it is to show that it has it. */
    internal fun arrived(): Boolean {
        clicked = !keys
        return keys
    }
}

public val LocalFocusOrigin: ProvidableCompositionLocal<FocusOrigin> = staticCompositionLocalOf { FocusOrigin() }

/**
 * The inside of something the keyboard is in as a whole: a window, or a box
 * that floats over one. Every key and every press is heard here first, for
 * [origin] to know which came last.
 */
@Composable
public fun FocusArea(
    modifier: Modifier = Modifier,
    origin: FocusOrigin = remember { FocusOrigin() },
    content: @Composable BoxScope.() -> Unit,
) {
    CompositionLocalProvider(LocalFocusOrigin provides origin) {
        Box(
            Modifier
                .onPreviewKeyEvent {
                    if (it.type == KeyEventType.KeyDown) origin.keys = true
                    false
                }
                .pointerInput(origin) {
                    awaitPointerEventScope {
                        while (true) {
                            if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) origin.keys = false
                        }
                    }
                }
                .then(modifier),
            content = content,
        )
    }
}
