package cl.nheox.quests.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.theme

/**
 * Draws a ring while the element has the keyboard, if the keys brought it
 * there: see [FocusOrigin].
 *
 * This is the single most important modifier in the app. §3.4 commits to
 * "everything reachable without the mouse", and a focus indicator you cannot
 * see makes that promise technically true and practically worthless — the user
 * is navigating blind. Material's default indication is tuned for touch ripple,
 * so the ring is ours.
 *
 * Must be placed *before* whatever makes the element focusable (usually
 * [clickableRow]), because `onFocusChanged` observes the focus target declared
 * after it in the chain.
 */
@Composable
public fun Modifier.focusRing(
    shape: Shape = RoundedCornerShape(Radii.md),
    color: Color = theme.accent,
): Modifier {
    val origin = LocalFocusOrigin.current
    var focused by remember { mutableStateOf(false) }
    return this
        .onFocusChanged { focused = it.isFocused && origin.arrived() }
        .border(
            BorderStroke(if (focused) 2.dp else 0.dp, if (focused) color else Color.Transparent),
            shape,
        )
}

/**
 * Clickable without Material's ripple.
 *
 * The ripple is a touch affordance; on a desktop pointer it reads as lag. Hover
 * and focus carry the feedback instead, which is why every caller passes its
 * own interaction source.
 *
 * [focusable] is false for a part of a control that takes the keyboard as a
 * whole, so the Tab key stops once per control and not once per part.
 */
@Composable
public fun Modifier.clickableRow(
    enabled: Boolean = true,
    interaction: MutableInteractionSource = remember { MutableInteractionSource() },
    focusable: Boolean = true,
    onClick: () -> Unit,
): Modifier = this
    .hoverable(interaction, enabled = enabled)
    .then(if (focusable) Modifier else Modifier.focusProperties { canFocus = false })
    .clickable(
        enabled = enabled,
        interactionSource = interaction,
        indication = null,
        onClick = onClick,
    )

/**
 * Wider than its place by [by] at each side. Lit up, a row then reaches past
 * its words, which stay in line with what is over and under them.
 */
public fun Modifier.overhang(by: Dp): Modifier = layout { row, constraints ->
    val width = constraints.maxWidth + 2 * by.roundToPx()
    val placed = row.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placed.height) { placed.place(-by.roundToPx(), 0) }
}
