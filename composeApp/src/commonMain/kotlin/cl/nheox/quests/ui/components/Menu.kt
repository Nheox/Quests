package cl.nheox.quests.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import cl.nheox.quests.Os
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.theme

/**
 * One line of a menu.
 *
 * Menus are data rather than layout so that one list of them can be drawn in
 * the window, by the Mac's own menu bar, and as lines of the command palette.
 */
public sealed interface MenuEntry

public data class MenuItem(
    val label: String,
    val glyph: Glyph? = null,
    /** The key that does the same, spelled PC-style; [KeyLabels] writes it the platform's way. */
    val shortcut: String? = null,
    val enabled: Boolean = true,
    val danger: Boolean = false,
    /** Whether this is the current choice, for an item that is one; null when it is not a choice. */
    val checked: Boolean? = null,
    /** Other keys that do the same, not worth a line in a menu. */
    val alsoOn: List<String> = emptyList(),
    val run: () -> Unit,
) : MenuEntry

public data class Submenu(val label: String, val glyph: Glyph? = null, val entries: List<MenuEntry>) : MenuEntry

public data object MenuDivider : MenuEntry

/** Drops dividers that would divide nothing: at either end, or next to each other. */
public fun List<MenuEntry>.tidied(): List<MenuEntry> {
    val out = mutableListOf<MenuEntry>()
    forEach { if (it != MenuDivider || (out.isNotEmpty() && out.last() != MenuDivider)) out += it }
    return if (out.lastOrNull() == MenuDivider) out.dropLast(1) else out
}

/**
 * A menu the way desktops draw them: dense rows, the key for each at the
 * right, where a menu teaches its shortcuts (§7.4).
 *
 * Works from the keyboard as well as the pointer: arrows move, Enter chooses,
 * right opens a submenu, and left or Esc backs out of it.
 */
@Composable
public fun MenuPopup(entries: List<MenuEntry>, position: PopupPositionProvider, onDismiss: () -> Unit) {
    MenuLevel(entries, position, onClose = onDismiss, onDone = onDismiss)
}

@Composable
private fun MenuLevel(
    entries: List<MenuEntry>,
    position: PopupPositionProvider,
    /** Closes this menu only. */
    onClose: () -> Unit,
    /** Closes this menu and every one it came from, once something is chosen. */
    onDone: () -> Unit,
) {
    Popup(popupPositionProvider = position, onDismissRequest = onClose, properties = PopupProperties(focusable = true)) {
        val lines = remember(entries) { entries.tidied() }
        val stops = remember(lines) { lines.indices.filter { canStop(lines[it]) } }
        var at by remember(lines) { mutableIntStateOf(-1) }
        var opened by remember(lines) { mutableIntStateOf(-1) }
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.requestFocus() }

        fun choose(index: Int) {
            when (val entry = lines.getOrNull(index)) {
                is MenuItem -> if (entry.enabled) {
                    onDone()
                    entry.run()
                }

                is Submenu -> opened = index
                else -> Unit
            }
        }

        Column(
            Modifier
                .padding(Space.sm)
                .shadow(12.dp, RoundedCornerShape(Radii.lg))
                .floating()
                .widthIn(min = 196.dp, max = 340.dp)
                .width(IntrinsicSize.Max)
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(5.dp)
                .focusRequester(focus)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val here = stops.indexOf(at)
                    when (event.key) {
                        Key.DirectionDown -> stops.getOrNull(if (here < 0) 0 else (here + 1) % stops.size)?.let { at = it }
                        Key.DirectionUp -> stops.getOrNull(if (here <= 0) stops.lastIndex else here - 1)?.let { at = it }
                        Key.DirectionRight -> if (lines.getOrNull(at) is Submenu) opened = at
                        Key.DirectionLeft, Key.Escape -> onClose()
                        Key.Enter, Key.NumPadEnter, Key.Spacebar -> choose(at)
                        else -> return@onPreviewKeyEvent false
                    }
                    true
                },
        ) {
            lines.forEachIndexed { index, entry ->
                if (entry == MenuDivider) {
                    HLine(Modifier.padding(vertical = 5.dp, horizontal = Space.sm))
                    return@forEachIndexed
                }
                Box {
                    MenuRow(
                        entry = entry,
                        highlighted = index == at,
                        onHover = {
                            at = if (canStop(entry)) index else -1
                            opened = if (entry is Submenu) index else -1
                        },
                        onClick = { choose(index) },
                    )
                    if (opened == index && entry is Submenu) {
                        MenuLevel(
                            entries = entry.entries,
                            position = remember { BesideAnchor() },
                            onClose = { opened = -1 },
                            onDone = onDone,
                        )
                    }
                }
            }
        }
    }
}

private fun canStop(entry: MenuEntry): Boolean = (entry is MenuItem && entry.enabled) || entry is Submenu

@Composable
private fun MenuRow(entry: MenuEntry, highlighted: Boolean, onHover: () -> Unit, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    LaunchedEffect(hovered) { if (hovered) onHover() }

    val item = entry as? MenuItem
    val glyph = item?.glyph ?: (entry as? Submenu)?.glyph
    val label = item?.label ?: (entry as? Submenu)?.label.orEmpty()
    val enabled = item?.enabled ?: true
    val ink = when {
        !enabled -> theme.textFaint.copy(alpha = 0.7f)
        highlighted -> if (item?.danger == true) theme.danger else theme.text
        item?.danger == true -> theme.danger
        else -> theme.text
    }
    Row(
        Modifier
            .fillMaxWidth()
            .height(26.dp)
            .background(if (highlighted) theme.accent.copy(alpha = 0.22f) else Color.Transparent, RoundedCornerShape(5.dp))
            .clickableRow(enabled = enabled, interaction = interaction, onClick = onClick)
            .padding(horizontal = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        // One slot for the icon or the tick, kept even when empty, so labels line up.
        Box(Modifier.size(14.dp), contentAlignment = Alignment.Center) {
            when {
                item?.checked == true -> QuestIcon(Glyph.CHECK, size = 13.dp, tint = theme.accent)
                glyph != null -> QuestIcon(glyph, size = 13.dp, tint = if (item?.danger == true) theme.danger else theme.textMuted)
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = Space.lg),
        )
        when {
            entry is Submenu -> QuestIcon(Glyph.CHEVRON_RIGHT, size = 10.dp, tint = theme.textFaint)
            item?.shortcut != null -> Text(
                KeyLabels.format(item.shortcut),
                style = MaterialTheme.typography.labelMedium,
                color = theme.textFaint,
                maxLines = 1,
            )
        }
    }
}

/**
 * An icon button that opens a menu under itself — the "•••" of a toolbar,
 * where the less frequent actions wait without crowding the frequent ones.
 */
@Composable
public fun MenuButton(
    glyph: Glyph,
    description: String,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    entries: () -> List<MenuEntry>,
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        IconAction(glyph, description, onClick = { open = true }, size = size, active = open)
        if (open) MenuPopup(entries(), remember { BelowAnchorEnd() }, onDismiss = { open = false })
    }
}

/**
 * A choice among a few named values: the current one, and a menu of the rest.
 */
@Composable
public fun <T> ChoiceButton(
    value: T,
    options: List<T>,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(Radii.md)
    Box(modifier) {
        Row(
            Modifier
                .height(28.dp)
                .background(theme.text.copy(alpha = if (hovered || open) 0.13f else 0.08f), shape)
                .focusRing(shape)
                .clickableRow(interaction = interaction, onClick = { open = true })
                .padding(start = 11.dp, end = Space.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            Text(label(value), style = MaterialTheme.typography.labelLarge, color = theme.text, maxLines = 1)
            QuestIcon(Glyph.CHEVRON_DOWN, size = 10.dp, tint = theme.textMuted)
        }
        if (open) {
            MenuPopup(
                entries = options.map { option -> MenuItem(label(option), checked = option == value) { onSelect(option) } },
                position = remember { BelowAnchorEnd() },
                onDismiss = { open = false },
            )
        }
    }
}

/**
 * The one menu a right-click opens, wherever it happens.
 *
 * Held once for the window instead of once per row: a list of two hundred
 * quests would otherwise carry two hundred menus that are never opened.
 */
@Stable
public class ContextMenus {
    internal var entries: List<MenuEntry> by mutableStateOf(emptyList())
        private set
    internal var at: IntOffset by mutableStateOf(IntOffset.Zero)
        private set

    /** Opens [entries] at a point given in the window's own pixels. */
    public fun open(entries: List<MenuEntry>, at: Offset) {
        this.entries = entries
        this.at = at.round()
    }

    public fun close() {
        entries = emptyList()
    }
}

public val LocalContextMenus: ProvidableCompositionLocal<ContextMenus> = staticCompositionLocalOf { ContextMenus() }

/** Draws whatever [ContextMenus] has open. Goes in the window once. */
@Composable
public fun ContextMenuHost(menus: ContextMenus) {
    if (menus.entries.isEmpty()) return
    MenuPopup(menus.entries, remember(menus.at) { AtPoint(menus.at) }, onDismiss = menus::close)
}

/**
 * Opens a menu on a right-click, or a Control-click, which on a Mac is the
 * same thing. [entries] is asked for at the click, so it describes the quest
 * as it is then.
 */
public fun Modifier.contextMenu(entries: () -> List<MenuEntry>): Modifier = composed {
    val menus = LocalContextMenus.current
    val current by rememberUpdatedState(entries)
    val coordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }
    onGloballyPositioned { coordinates[0] = it }.pointerInput(menus) {
        awaitEachGesture {
            val event = awaitPointerEvent()
            val controlClick = Os.isMac && event.buttons.isPrimaryPressed && event.keyboardModifiers.isCtrlPressed
            if (event.type != PointerEventType.Press || !(event.buttons.isSecondaryPressed || controlClick)) return@awaitEachGesture
            val change = event.changes.first()
            change.consume()
            val origin = coordinates[0]?.takeIf { it.isAttached }?.positionInWindow() ?: Offset.Zero
            menus.open(current(), origin + change.position)
        }
    }
}

/** Below a control and flush with its right edge, or above it when there is no room below. */
internal class BelowAnchorEnd : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val x = (anchorBounds.right - popupContentSize.width + SHADOW).coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val below = anchorBounds.bottom - SHADOW / 2
        val fits = below + popupContentSize.height <= windowSize.height
        return IntOffset(x, if (fits) below else (anchorBounds.top - popupContentSize.height + SHADOW / 2).coerceAtLeast(0))
    }
}

/** To the right of a row, or to its left when the window ends there. */
private class BesideAnchor : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val right = anchorBounds.right - SHADOW / 2
        val x = if (right + popupContentSize.width <= windowSize.width) right else (anchorBounds.left - popupContentSize.width + SHADOW / 2).coerceAtLeast(0)
        val y = (anchorBounds.top - SHADOW).coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0))
        return IntOffset(x, y)
    }
}

/** With its corner at the pointer, moved only as far as it takes to stay in the window. */
private class AtPoint(private val point: IntOffset) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset =
        IntOffset(
            (point.x - SHADOW / 2).coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
            (point.y - SHADOW / 2).coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0)),
        )
}

/** Roughly the margin a menu keeps for its shadow, in pixels, which its position allows for. */
private const val SHADOW = 12
