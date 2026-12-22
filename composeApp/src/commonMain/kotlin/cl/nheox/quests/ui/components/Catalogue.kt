package cl.nheox.quests.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/*
 * The catalogue: things that are had for points, each on a card with the one
 * thing that can be done with it. Rewards, the shop and the inventory are
 * laid out with it.
 */

/** The points there are to spend, at the top of a page where they are spent. */
@Composable
public fun PointsBadge(points: Int, modifier: Modifier = Modifier) {
    Row(
        modifier
            .height(28.dp)
            .background(theme.selection, RoundedCornerShape(Radii.pill))
            .padding(horizontal = Space.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        QuestIcon(Glyph.COIN, size = 13.dp, tint = theme.accent)
        Text(strings.youHavePoints(points), style = MaterialTheme.typography.labelLarge, color = theme.text, maxLines = 1)
    }
}

/**
 * Cards in as many columns as fit, all of one width, and of one height along
 * a row. A row that is not full keeps the width of the others.
 */
@Composable
public fun <T> CardGrid(
    items: List<T>,
    modifier: Modifier = Modifier,
    minWidth: Dp = 236.dp,
    card: @Composable (item: T, modifier: Modifier) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val columns = ((maxWidth + Space.md) / (minWidth + Space.md)).toInt().coerceIn(1, MAX_COLUMNS)
        Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
            items.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                    row.forEach { card(it, Modifier.weight(1f).fillMaxHeight()) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private const val MAX_COLUMNS = 4

/**
 * One thing in a catalogue: what it is and a line or two about it, then
 * whatever stands between the reader and having it, then [footer] — what it
 * costs or how many there are, and the button.
 *
 * [dimmed] is for what cannot be had now, so that what can stands out without
 * a second colour. [menu] holds what is done to it rarely.
 */
@Composable
public fun CatalogueCard(
    glyph: Glyph,
    name: String,
    description: String,
    modifier: Modifier = Modifier,
    tint: Color = theme.accent,
    dimmed: Boolean = false,
    menu: (() -> List<MenuEntry>)? = null,
    between: @Composable ColumnScope.() -> Unit = {},
    footer: @Composable RowScope.() -> Unit,
) {
    Column(
        (if (menu == null) modifier else modifier.contextMenu(menu)).card().padding(Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            GlyphBadge(glyph, if (dimmed) theme.textFaint else tint)
            Spacer(Modifier.weight(1f))
            if (menu != null) MenuButton(Glyph.DOTS, strings.actionMore, size = 24.dp, entries = menu)
        }
        Text(
            name,
            style = MaterialTheme.typography.titleMedium,
            color = if (dimmed) theme.textMuted else theme.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (description.isNotBlank()) {
            Text(description, style = MaterialTheme.typography.bodySmall, color = theme.textMuted, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        // Whatever the cards of a row hold, their last lines are level.
        Spacer(Modifier.weight(1f))
        between()
        Row(
            Modifier.fillMaxWidth().heightIn(min = 28.dp).padding(top = Space.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
            content = footer,
        )
    }
}

/** A glyph on a round ground of its own colour, much thinned: what a card is about, before its words are read. */
@Composable
public fun GlyphBadge(glyph: Glyph, tint: Color, modifier: Modifier = Modifier, size: Dp = 32.dp) {
    Box(modifier.size(size).background(tint.copy(alpha = 0.14f), RoundedCornerShape(Radii.pill)), contentAlignment = Alignment.Center) {
        QuestIcon(glyph, size = size * 0.5f, tint = tint)
    }
}

/** What something costs, with the coin that says the cost is in points. */
@Composable
public fun RowScope.Price(points: Int, affordable: Boolean) {
    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        QuestIcon(Glyph.COIN, size = 13.dp, tint = if (affordable) theme.accent else theme.textFaint)
        Text(
            strings.pointsAmount(points),
            style = MaterialTheme.typography.labelLarge,
            color = if (affordable) theme.text else theme.textMuted,
            maxLines = 1,
        )
    }
}
