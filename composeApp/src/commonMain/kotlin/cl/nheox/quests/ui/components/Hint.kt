package cl.nheox.quests.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import cl.nheox.quests.Os
import cl.nheox.quests.ui.theme.Motion
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.theme
import kotlinx.coroutines.delay

/**
 * Key names the way the platform writes them.
 *
 * Shortcuts are written once, PC-style ("Ctrl+Shift+N"), and shown as a Mac
 * user reads them ("⇧⌘N") on a Mac. A Mac user who sees "Ctrl" next to a
 * button reasonably presses Control, which does nothing.
 */
public object KeyLabels {
    /** Apple's order: Control, Shift, Command. */
    private val macModifiers = listOf("Meta" to "⌃", "Shift" to "⇧", "Ctrl" to "⌘")

    private val arrows = mapOf("Left" to "←", "Right" to "→", "Up" to "↑", "Down" to "↓")
    private val macKeys = arrows + macModifiers + mapOf("Del" to "⌫", "Enter" to "↩")
    private val names = macKeys.keys + listOf("Alt", "Space", "Esc", "Tab", "Home", "PageUp", "PageDown")
    private val functionKey = Regex("F\\d+")

    /** Whether [text] is a key, with or without others held down, rather than something to type: "Ctrl+N", "Space", "X". */
    public fun isKey(text: String): Boolean =
        text.length == 1 || text.split('+').all { it.length == 1 || it in names || functionKey.matches(it) }

    /** [spec] as this computer writes it. Several keys, set apart by spaces, stay several. */
    public fun format(spec: String): String = format(spec, Os.isMac)

    internal fun format(spec: String, mac: Boolean): String = spec.split(' ').joinToString("  ") { one(it, mac) }

    private fun one(spec: String, mac: Boolean): String {
        // A lone "+" is a key too, not a separator with nothing on either side.
        val parts = if (spec.length > 1) spec.split('+') else listOf(spec)
        val key = parts.last()
        val held = parts.dropLast(1)
        if (!mac) return (held + (arrows[key] ?: key)).joinToString("+")
        return macModifiers.filter { (name, _) -> name in held }.joinToString("") { it.second } + (macKeys[key] ?: key)
    }
}

/**
 * Wraps a control so that resting the pointer on it — or reaching it with the
 * keyboard — names what it does and the key that does the same (§7.4).
 *
 * The delay is the platform's own rhythm: long enough that sweeping the
 * pointer across a toolbar does not flash a row of labels, short enough that
 * someone who stops to wonder gets an answer. Whoever clicks it has not
 * wondered, and gets none until the pointer comes back.
 */
@Composable
public fun Hinted(
    label: String,
    shortcut: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val origin = LocalFocusOrigin.current
    var focused by remember { mutableStateOf(false) }
    var settled by remember { mutableStateOf(false) }
    var clicked by remember { mutableStateOf(false) }
    LaunchedEffect(hovered, clicked) {
        settled = false
        if (!hovered) clicked = false
        if (hovered && !clicked) {
            delay(HoverDelayMillis)
            settled = true
        }
    }
    val visible = remember { MutableTransitionState(false) }
    visible.targetState = settled || (focused && !hovered)

    // Min constraints pass through, so a weighted or stretched control
    // stays the size its row gave it.
    Box(
        modifier
            .hoverable(interaction)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) clicked = true
                }
            }
            .onFocusChanged { focused = it.hasFocus && origin.arrived() },
        propagateMinConstraints = true,
    ) {
        content()
        if (visible.currentState || visible.targetState) {
            Popup(
                popupPositionProvider = remember { BelowAnchor(gap = 6) },
                properties = PopupProperties(focusable = false),
            ) {
                AnimatedVisibility(
                    visibleState = visible,
                    enter = fadeIn(Motion.tween(Motion.SHORT)),
                    exit = fadeOut(Motion.tween(Motion.SHORT)),
                ) {
                    HintBubble(label, shortcut)
                }
            }
        }
    }
}

@Composable
private fun HintBubble(label: String, shortcut: String?) {
    val shape = RoundedCornerShape(Radii.md - 1.dp)
    Row(
        Modifier
            .padding(Space.xs)
            .shadow(4.dp, shape)
            .floating(shape)
            .padding(horizontal = Space.sm, vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = theme.text, maxLines = 1)
        if (shortcut != null) KeyCap(shortcut)
    }
}

private const val HoverDelayMillis = 550L

/** Centred under the anchor, kept inside the window, flipped above when there is no room below. */
private class BelowAnchor(private val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x = (anchorBounds.center.x - popupContentSize.width / 2)
            .coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val below = anchorBounds.bottom + gap
        val y = if (below + popupContentSize.height <= windowSize.height) {
            below
        } else {
            anchorBounds.top - gap - popupContentSize.height
        }
        return IntOffset(x, y.coerceAtLeast(0))
    }
}
