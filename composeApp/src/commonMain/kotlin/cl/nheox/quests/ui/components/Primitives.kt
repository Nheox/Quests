package cl.nheox.quests.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import cl.nheox.quests.ui.LocalWindowChrome
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.theme

/*
 * The small, shared pieces every screen is built from.
 *
 * Deliberately not Material's buttons and cards. Material's defaults carry
 * their own spacing, elevation and ripple opinions, and fighting them at every
 * call site is how an app ends up looking like a Material app with a different
 * accent colour — which is precisely the outcome §7.6 is trying to avoid.
 */

/**
 * The bar at the top of every screen: what it is, a quieter word about it,
 * and what can be done there, at the right.
 *
 * It is also the window's title bar where the platform lets the app draw its
 * own ([LocalWindowChrome]), so it is the one place that knows about it.
 */
@Composable
public fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    /** What to say instead where that does not fit, longest first. */
    shorter: List<String> = emptyList(),
    actions: @Composable RowScope.() -> Unit = {},
) {
    Layout(
        contents = listOf(
            { Text(title, style = MaterialTheme.typography.headlineSmall, color = theme.text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            { LongestThatFits(listOf(subtitle.orEmpty()) + shorter) },
            { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm), content = actions) },
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = LocalWindowChrome.current.titleBar)
            .height(Space.toolbarHeight)
            .padding(start = Space.xl + LocalWindowChrome.current.leading, end = Space.lg),
        measurePolicy = HeaderRow,
    )
}

/** A title no wider than this is never cut short. */
private val ShortTitle = 96.dp

/** What a longer one keeps of its start. */
private val TitleStart = 64.dp

/** With less room than this, the start of a subtitle says nothing. */
private val SubtitleRoom = 48.dp

/**
 * Title, subtitle, buttons. In a narrow window the subtitle gives way first,
 * then the words of the last button, then the end of the title.
 */
private val HeaderRow = MultiContentMeasurePolicy { (title, subtitle, actions), room ->
    val gap = Space.sm.roundToPx()
    fun upTo(width: Int) = Constraints(maxWidth = width.coerceAtLeast(0), maxHeight = room.maxHeight)
    val wanted = title.single().maxIntrinsicWidth(room.maxHeight)
    val kept = if (wanted <= ShortTitle.roundToPx()) wanted else TitleStart.roundToPx()
    val buttons = actions.single().measure(upTo(room.maxWidth - kept - gap))
    val name = title.single().measure(upTo(room.maxWidth - buttons.width - gap))
    val from = name.width + gap + Space.xs.roundToPx()
    val left = room.maxWidth - buttons.width - gap - from
    val more = subtitle.single().measure(upTo(left))
    layout(room.maxWidth, room.maxHeight) {
        fun Placeable.centredAt(x: Int) = place(x, Alignment.CenterVertically.align(height, room.maxHeight))
        name.centredAt(0)
        if (left >= SubtitleRoom.roundToPx()) more.centredAt(from)
        buttons.centredAt(room.maxWidth - buttons.width)
    }
}

/** One line of text: the first of [options] there is room for, or as much of the last as there is. */
@Composable
private fun LongestThatFits(options: List<String>, modifier: Modifier = Modifier) {
    Layout(
        content = {
            options.forEach { option ->
                Text(option, style = MaterialTheme.typography.bodyMedium, color = theme.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        modifier = modifier,
    ) { texts, room ->
        val chosen = texts.firstOrNull { it.maxIntrinsicWidth(room.maxHeight) <= room.maxWidth } ?: texts.last()
        val text = chosen.measure(room.copy(minWidth = 0, minHeight = 0))
        layout(room.maxWidth, text.height) { text.place(0, 0) }
    }
}

/** What a group of rows is, over the group: a name, how many, and what can be done to all of them. */
@Composable
public fun SectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    count: Int? = null,
    color: Color = theme.text,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 28.dp).padding(horizontal = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = color, maxLines = 1)
        if (count != null) Text(count.toString(), style = MaterialTheme.typography.labelMedium, color = theme.textFaint)
        Spacer(Modifier.weight(1f))
        trailing()
    }
}

/**
 * Wider than its place by [by] on each side: rows light up under the pointer
 * with some room around their text, and this keeps that text in line with the
 * text above and below them.
 */
public fun Modifier.outdent(by: Dp): Modifier = layout { content, room ->
    val extra = by.roundToPx()
    val placeable = content.measure(room.offset(horizontal = 2 * extra))
    layout(placeable.width - 2 * extra, placeable.height) { placeable.place(-extra, 0) }
}

/**
 * The surface everything on a page lies on: a step up in value from the page.
 * On paper that step is white on near-white, which a screen in sunlight loses,
 * so there it gets a hairline as well.
 */
@Composable
public fun Modifier.card(shape: Shape = RoundedCornerShape(Radii.lg)): Modifier {
    val filled = clip(shape).background(theme.card)
    return if (theme.isDark) filled else filled.border(1.dp, theme.border, shape)
}

/** The surface of anything that floats over a page: a menu, a dialog, a hint. */
@Composable
public fun Modifier.floating(shape: Shape = RoundedCornerShape(Radii.lg)): Modifier =
    clip(shape).background(theme.floating).border(1.dp, if (theme.isDark) theme.borderStrong.copy(alpha = 0.6f) else theme.border, shape)

/** Rows that belong together, on one card. */
@Composable
public fun CardColumn(modifier: Modifier = Modifier, padding: Dp = 0.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().card().padding(padding), content = content)
}

/** A short fact set off from the text around it: a tag, a count, a state. */
@Composable
public fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = theme.textMuted,
    leading: Glyph? = null,
) {
    Row(
        modifier
            .background(color.copy(alpha = 0.13f), RoundedCornerShape(Radii.sm + 1.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        if (leading != null) QuestIcon(leading, size = 11.dp, tint = color)
        Text(text, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
public fun HLine(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(theme.border))
}

@Composable
public fun VLine(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxHeight().width(1.dp).background(theme.border))
}

/**
 * A place with nothing in it, saying why, and how to put something there.
 * [compact] is for a card or a column; without it, for a whole page.
 */
@Composable
public fun EmptyState(
    message: String,
    modifier: Modifier = Modifier,
    glyph: Glyph = Glyph.INBOX,
    hint: String? = null,
    compact: Boolean = false,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = Space.xl, vertical = if (compact) Space.xl else 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        QuestIcon(glyph, size = if (compact) 22.dp else 32.dp, tint = theme.textFaint.copy(alpha = 0.6f))
        Text(
            message,
            style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
            color = theme.textMuted,
            textAlign = TextAlign.Center,
        )
        if (hint != null) {
            Text(
                hint,
                style = MaterialTheme.typography.bodySmall,
                color = theme.textFaint,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 360.dp),
            )
        }
        if (action != null) Box(Modifier.padding(top = Space.sm)) { action() }
    }
}

/** A key, drawn as a quiet key cap, for the manual, the hints and the pickers. */
@Composable
public fun KeyCap(label: String, modifier: Modifier = Modifier) {
    Text(
        KeyLabels.format(label),
        style = MaterialTheme.typography.labelSmall,
        color = theme.textMuted,
        maxLines = 1,
        modifier = modifier
            .background(theme.track, RoundedCornerShape(Radii.sm))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}
