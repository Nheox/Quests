package cl.nheox.quests.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.theme

/*
 * What the pages that are read rather than worked in are made of: cards with
 * a name over them, side by side where the window is wide enough for that.
 */

/** A card with a name over it, and what goes with the name at its right. */
@Composable
public fun Panel(
    title: String,
    modifier: Modifier = Modifier,
    titleColour: Color = theme.text,
    count: Int? = null,
    subtitle: String? = null,
    trailing: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth().card().padding(Space.lg)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = titleColour, maxLines = 1)
            if (count != null) Text(count.toString(), style = MaterialTheme.typography.labelMedium, color = theme.textFaint)
            Spacer(Modifier.weight(1f))
            trailing()
        }
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
        Spacer(Modifier.height(Space.sm))
        content()
    }
}

/**
 * Parts side by side where the page is at least [from] wide, each given its
 * share of the width by [content]'s `place`, and one under the other where it
 * is not. With [level], those side by side are as tall as the tallest.
 */
@Composable
public fun Split(
    from: Dp,
    modifier: Modifier = Modifier,
    level: Boolean = true,
    content: @Composable (place: (share: Float) -> Modifier) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (maxWidth >= from) {
            Row(
                if (level) Modifier.fillMaxWidth().height(IntrinsicSize.Min) else Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.md),
            ) {
                content { share -> if (level) Modifier.weight(share).fillMaxHeight() else Modifier.weight(share) }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Space.md)) { content { Modifier } }
        }
    }
}

/**
 * One figure with a card to itself: what it counts, the figure, a few words
 * that put it in proportion, and a [picture] of it before or [after] them.
 */
@Composable
public fun FigureTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    detailColour: Color = theme.textMuted,
    after: Boolean = false,
    picture: (@Composable () -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth().card().padding(Space.lg), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = theme.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.lg)) {
            if (picture != null && !after) picture()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xxs)) {
                Text(value, style = MaterialTheme.typography.headlineMedium, color = theme.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (detail != null) {
                    Text(detail, style = MaterialTheme.typography.bodySmall, color = detailColour, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            if (picture != null && after) picture()
        }
    }
}

/** A figure in passing: a name over an amount. */
@Composable
public fun Figure(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = theme.textFaint, maxLines = 1)
        Text(value, style = MaterialTheme.typography.titleMedium, color = theme.text, maxLines = 1)
    }
}

/** A row of a panel that goes somewhere when it is clicked, lit up while it is pointed at. */
@Composable
public fun PanelRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(Radii.md)
    Row(
        modifier
            .overhang(Space.sm)
            .fillMaxWidth()
            .heightIn(min = height)
            .background(if (hovered) theme.track else Color.Transparent, shape)
            .focusRing(shape)
            .clickableRow(interaction = interaction, onClick = onClick)
            .padding(horizontal = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
        content = content,
    )
}

/**
 * A row of a [CardColumn], right across it. A hairline starting at [inset]
 * sets it off from the one over it, unless it is the [first]. With
 * [onClick] it goes somewhere, and lights up while it is pointed at.
 */
@Composable
public fun CardRow(
    first: Boolean,
    modifier: Modifier = Modifier,
    inset: Dp = Space.lg,
    height: Dp = 52.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    if (!first) HLine(Modifier.padding(start = inset))
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = height)
            .background(if (hovered) theme.track else Color.Transparent)
            .then(if (onClick == null) Modifier.hoverable(interaction) else Modifier.focusRing().clickableRow(interaction = interaction, onClick = onClick))
            .padding(horizontal = Space.lg, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md),
        content = content,
    )
}
