package cl.nheox.quests.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.theme

/**
 * How much a button asks for attention. One [PRIMARY] a screen at most: two
 * main actions are none.
 */
public enum class ButtonStyle { PRIMARY, PLAIN, QUIET, DANGER }

/**
 * A button that is a button: one rectangle, one label, a hover state and a
 * visible focus ring. The focus ring is not decoration — it is the whole of
 * "keyboard first" (§3.4) made visible, and an app whose focus is invisible is
 * keyboard-navigable only in theory.
 *
 * As tall as a desktop button rather than a fingertip. A disabled one keeps
 * its shape, so a form still shows what will finish it. Where there is no room
 * for its words, one that [shrinks] is its icon alone.
 */
@Composable
public fun QuestButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: Glyph? = null,
    style: ButtonStyle = ButtonStyle.PLAIN,
    enabled: Boolean = true,
    compact: Boolean = false,
    shrinks: Boolean = false,
    shortcut: String? = null,
) {
    if (shortcut != null) {
        Hinted(text, shortcut, modifier) {
            QuestButton(text, onClick, Modifier, glyph, style, enabled, compact, shrinks)
        }
        return
    }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val lift = if (hovered && enabled) 0.06f else 0f
    val fill = when {
        !enabled -> theme.track
        style == ButtonStyle.PRIMARY -> theme.text.copy(alpha = lift * 2).compositeOver(theme.accent)
        style == ButtonStyle.DANGER -> theme.danger.copy(alpha = 0.12f + lift)
        style == ButtonStyle.QUIET -> theme.text.copy(alpha = lift)
        else -> theme.text.copy(alpha = 0.08f + lift)
    }
    val ink = when {
        !enabled -> theme.textFaint
        style == ButtonStyle.PRIMARY -> theme.onAccent
        style == ButtonStyle.DANGER -> theme.danger
        style == ButtonStyle.QUIET -> if (hovered) theme.text else theme.textMuted
        else -> theme.text
    }
    val shape = RoundedCornerShape(Radii.md)
    Row(
        modifier
            .height(if (compact) 24.dp else 28.dp)
            .background(fill, shape)
            .focusRing(shape)
            .clickableRow(enabled = enabled, interaction = interaction, onClick = onClick)
            .padding(horizontal = if (compact) Space.sm else 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        // Centred for a button given a minimum width; the same as start-aligned otherwise.
        horizontalArrangement = Arrangement.Center,
    ) {
        if (glyph != null) QuestIcon(glyph, size = if (compact) 12.dp else 13.dp, tint = ink)
        Text(
            text,
            modifier = (if (shrinks) Modifier.wholeOrNothing() else Modifier).padding(start = if (glyph != null) 6.dp else 0.dp),
            style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Takes no room at all where there is not enough of it. */
private fun Modifier.wholeOrNothing(): Modifier = layout { content, room ->
    if (content.maxIntrinsicWidth(room.maxHeight) > room.maxWidth) {
        layout(0, 0) {}
    } else {
        val placeable = content.measure(room)
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
}

/**
 * An icon says less than a word, so every icon button names itself, and the
 * key that does the same, when the pointer rests on it.
 */
@Composable
public fun IconAction(
    glyph: Glyph,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = theme.textMuted,
    size: Dp = 28.dp,
    enabled: Boolean = true,
    active: Boolean = false,
    shortcut: String? = null,
) {
    Hinted(description, shortcut, modifier) {
        val interaction = remember { MutableInteractionSource() }
        val hovered by interaction.collectIsHoveredAsState()
        val shape = RoundedCornerShape(Radii.md - 1.dp)
        Box(
            Modifier
                .size(size)
                .alpha(if (enabled) 1f else 0.35f)
                .background(
                    when {
                        active -> theme.selection
                        hovered && enabled -> theme.track
                        else -> Color.Transparent
                    },
                    shape,
                )
                .focusRing(shape)
                .clickableRow(enabled = enabled, interaction = interaction, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            QuestIcon(
                glyph,
                size = size * 0.54f,
                tint = when {
                    active -> theme.accent
                    hovered && enabled && tint == theme.textMuted -> theme.text
                    else -> tint
                },
                description = description,
            )
        }
    }
}

/**
 * One choice among a few, as a small rounded chip: the way a setting with a
 * handful of common values is picked without opening anything.
 */
@Composable
public fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: Glyph? = null,
    tint: Color = theme.accent,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(Radii.pill)
    val ink = if (selected) tint else if (hovered) theme.text else theme.textMuted
    Row(
        modifier
            .height(24.dp)
            .background(if (selected) tint.copy(alpha = 0.16f) else theme.text.copy(alpha = if (hovered) 0.13f else 0.07f), shape)
            .focusRing(shape)
            .clickableRow(interaction = interaction, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (glyph != null) QuestIcon(glyph, size = 11.dp, tint = ink)
        Text(label, style = MaterialTheme.typography.labelMedium, color = ink, maxLines = 1)
    }
}

/**
 * Two or three ways of looking at one thing, side by side in one groove —
 * Week or List, Completed or Failed. A switch, not navigation: the sidebar
 * entry stays the same while this changes what it shows.
 */
@Composable
public fun SegmentSwitch(
    options: List<Pair<String, Glyph?>>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.height(28.dp).background(theme.track, RoundedCornerShape(Radii.md)).padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        options.forEachIndexed { index, (label, glyph) ->
            val interaction = remember { MutableInteractionSource() }
            val hovered by interaction.collectIsHoveredAsState()
            val on = index == selected
            val shape = RoundedCornerShape(Radii.md - 2.dp)
            val ink = if (on || hovered) theme.text else theme.textMuted
            Row(
                Modifier
                    .height(24.dp)
                    .then(if (on) Modifier.shadow(1.dp, shape).background(theme.thumb, shape) else Modifier)
                    .focusRing(shape)
                    .clickableRow(interaction = interaction, onClick = { onSelect(index) })
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (glyph != null) QuestIcon(glyph, size = 13.dp, tint = ink)
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = ink,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}
