package cl.nheox.quests.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Motion
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/** How much of a box a [QuestTextField] has. */
public enum class FieldLook {
    /** The usual: something to fill in. */
    BOX,

    /** Text that happens to be editable, like a quest's title over its details: no box until it is pointed at or in use. */
    QUIET,

    /** None ever, for a field that is the top of something with an edge of its own. */
    OPEN,
}

/**
 * A text field built on [BasicTextField] rather than Material's `TextField`.
 *
 * Material's text fields bring a 56dp minimum height and a floating label,
 * which in a dense desktop form wastes about a third of the window. The trade
 * is that focus, border and placeholder are ours to draw — which they had to be
 * anyway, to match the rest of the design system.
 *
 * [look] is how much of a box it has: see [FieldLook].
 *
 * It tells [LocalTypingFocus] while it has the keyboard, which is what keeps
 * the single-letter shortcuts out of the way; [onFocusChange] is only for a
 * caller with something of its own to do, like saving.
 */
@Composable
public fun QuestTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    numeric: Boolean = false,
    /** Whether going into it selects all of it, for a value that is typed anew rather than edited. */
    selectAll: Boolean = false,
    look: FieldLook = FieldLook.BOX,
    leading: Glyph? = null,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    onFocusChange: (Boolean) -> Unit = {},
    onImeAction: (() -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val typing = LocalTypingFocus.current
    val field = remember { Any() }
    DisposableEffect(typing) { onDispose { typing.lost(field) } }
    // Held with where the cursor is, to have it start behind the text: whoever
    // opens a field to change what it says is there to add to it or erase it.
    var edited by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val shown = if (edited.text == value) edited else edited.copy(text = value)
    // After the click that went into it, which puts the cursor where it landed.
    LaunchedEffect(focused) { if (focused && selectAll) edited = TextFieldValue(value, TextRange(0, value.length)) }
    // It also reports a cursor that moved, and more than once between two frames: only new text is passed on.
    var reported by remember(value) { mutableStateOf(value) }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(Radii.md)
    val fill = when {
        look == FieldLook.OPEN -> Color.Transparent
        look == FieldLook.QUIET && !focused -> if (hovered) theme.track else Color.Transparent
        theme.isDark -> theme.background
        else -> theme.card
    }
    val edge = when {
        look == FieldLook.OPEN -> Color.Transparent
        focused -> theme.accent
        look == FieldLook.QUIET -> Color.Transparent
        else -> if (theme.isDark) theme.border else theme.borderStrong.copy(alpha = 0.6f)
    }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 30.dp)
            .background(fill, shape)
            .border(if (focused) 1.5.dp else 1.dp, edge, shape)
            .padding(horizontal = Space.sm, vertical = 6.dp),
        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        if (leading != null) QuestIcon(leading, size = 13.dp, tint = if (focused) theme.accent else theme.textFaint)
        BasicTextField(
            value = shown,
            onValueChange = { next ->
                edited = next
                if (next.text != reported) {
                    reported = next.text
                    onValueChange(next.text)
                }
            },
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            textStyle = textStyle.copy(color = theme.text),
            cursorBrush = SolidColor(theme.accent),
            interactionSource = interaction,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text,
                imeAction = if (onImeAction != null) ImeAction.Done else ImeAction.Default,
            ),
            keyboardActions = KeyboardActions(onDone = { onImeAction?.invoke() }),
            decorationBox = { innerField ->
                Box {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(placeholder, style = textStyle, color = theme.textFaint, maxLines = maxLines)
                    }
                    innerField()
                }
            },
            modifier = Modifier
                .weight(1f)
                .onFocusChanged {
                    if (it.isFocused != focused) {
                        focused = it.isFocused
                        if (focused) typing.gained(field) else typing.lost(field)
                        onFocusChange(focused)
                    }
                },
        )
    }
}

/**
 * Text that is written when it is left: by clicking or tabbing away, pressing
 * Return where that does not start a new line, or closing what it is in. A
 * change from elsewhere — undo, or another computer — shows at once unless it
 * is being typed in.
 */
@Composable
public fun CommitField(
    saved: String,
    onCommit: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    /** Whether Return starts a new line, as in notes, rather than finishing, as in a title. */
    newLines: Boolean = false,
    look: FieldLook = FieldLook.BOX,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
) {
    var value by remember { mutableStateOf(saved) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(saved) { if (!focused) value = saved }
    val commit by rememberUpdatedState { if (value != saved) onCommit(value) }
    DisposableEffect(Unit) { onDispose { if (focused) commit() } }
    QuestTextField(
        value = value,
        onValueChange = { typed ->
            if (newLines || '\n' !in typed) {
                value = typed
            } else {
                value = typed.replace("\n", " ").trim()
                commit()
            }
        },
        modifier = modifier,
        placeholder = placeholder,
        singleLine = false,
        look = look,
        textStyle = textStyle,
        onFocusChange = {
            focused = it
            if (!it) commit()
        },
    )
}

/**
 * A share of a hundred, set by dragging along it or with the arrow keys.
 * [onSet] hears where it was left, and not every step on the way there.
 */
@Composable
public fun PercentSlider(value: Int, onSet: (Int) -> Unit, description: String, modifier: Modifier = Modifier) {
    var at by remember(value) { mutableIntStateOf(value) }
    val set by rememberUpdatedState(onSet)
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val groove = theme.track
    val filled = theme.accent
    val edge = theme.border
    fun move(by: Int) {
        at = (at + by).coerceIn(0, 100)
        set(at)
    }
    Canvas(
        modifier
            .fillMaxWidth()
            .height(20.dp)
            .focusRing(RoundedCornerShape(Radii.pill))
            .semantics {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(at.toFloat(), 0f..100f)
                setProgress {
                    set(it.roundToInt().coerceIn(0, 100))
                    true
                }
            }
            .onKeyEvent {
                when {
                    it.type != KeyEventType.KeyDown -> return@onKeyEvent false
                    it.key == Key.DirectionLeft || it.key == Key.DirectionDown -> move(-5)
                    it.key == Key.DirectionRight || it.key == Key.DirectionUp -> move(5)
                    else -> return@onKeyEvent false
                }
                true
            }
            .hoverable(interaction)
            .focusable(interactionSource = interaction)
            .pointerInput(Unit) {
                val inset = SliderThumb.toPx()
                fun take(x: Float) {
                    at = ((x - inset) / (size.width - 2 * inset) * 100).roundToInt().coerceIn(0, 100)
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    take(down.position.x)
                    drag(down.id) {
                        take(it.position.x)
                        it.consume()
                    }
                    set(at)
                }
            },
    ) {
        val thumb = SliderThumb.toPx()
        val line = 4.dp.toPx()
        val middle = size.height / 2
        val x = thumb + (size.width - 2 * thumb) * at / 100f
        val round = CornerRadius(line / 2)
        drawRoundRect(groove, Offset(0f, middle - line / 2), Size(size.width, line), round)
        drawRoundRect(filled, Offset(0f, middle - line / 2), Size(x, line), round)
        drawCircle(edge, radius = thumb + 1.dp.toPx(), center = Offset(x, middle))
        drawCircle(Color.White, radius = if (hovered) thumb else thumb - 1.dp.toPx(), center = Offset(x, middle))
    }
}

private val SliderThumb = 8.dp

/** The app's switch, the size a desktop draws one: on is the accent, off is the empty groove. */
@Composable
public fun QuestSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val travel by animateDpAsState(if (checked) 14.dp else 0.dp, Motion.tween(Motion.SHORT))
    val shape = RoundedCornerShape(Radii.pill)
    Box(
        modifier
            .size(width = 34.dp, height = 20.dp)
            .background(if (checked) theme.accent else theme.text.copy(alpha = if (theme.isDark) 0.2f else 0.18f), shape)
            .focusRing(shape)
            .toggleable(
                value = checked,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = onCheckedChange,
            )
            .padding(2.dp),
    ) {
        Box(Modifier.offset(x = travel).size(16.dp).shadow(1.dp, shape).background(Color.White, shape))
    }
}

/** A numeric stepper for minutes, costs and quantities. */
@Composable
public fun NumberField(
    value: Int?,
    onValueChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    suffix: String = "",
    step: Int = 5,
    minimum: Int = 0,
    placeholder: String = "—",
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xxs)) {
        IconAction(Glyph.MINUS, "−", size = 24.dp, onClick = {
            val next = ((value ?: 0) - step).coerceAtLeast(minimum)
            onValueChange(if (next <= 0 && minimum <= 0) null else next)
        })
        QuestTextField(
            value = value?.toString() ?: "",
            onValueChange = { text ->
                val digits = text.filter { it.isDigit() }.take(6)
                onValueChange(digits.toIntOrNull()?.coerceAtLeast(minimum))
            },
            placeholder = placeholder,
            numeric = true,
            selectAll = true,
            modifier = Modifier.width(64.dp),
        )
        IconAction(Glyph.PLUS, "+", size = 24.dp, onClick = {
            onValueChange(((value ?: 0) + step).coerceAtLeast(minimum))
        })
        if (suffix.isNotEmpty()) {
            Text(suffix, style = MaterialTheme.typography.bodySmall, color = theme.textFaint, modifier = Modifier.padding(start = Space.xs))
        }
    }
}

/**
 * A time of day. A whole one counts as soon as it is typed, and the start of
 * one, such as "9" or "9:3", when the field is left. What is no time at all
 * leaves it as it was.
 */
@Composable
public fun TimeField(
    value: LocalTime?,
    onValueChange: (LocalTime?) -> Unit,
    modifier: Modifier = Modifier,
    /** Whether there can be no time at all, and so a way to take it away. */
    clearable: Boolean = true,
) {
    val saved = value?.format(timeOnly).orEmpty()
    var text by remember { mutableStateOf(saved) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(saved) { if (!focused) text = saved }
    fun take(time: LocalTime?) {
        if (time != value && (time != null || clearable)) onValueChange(time)
    }

    fun finish() {
        val time = parseTime(text)
        if (time != null || text.isEmpty()) take(time)
        text = if (time != null) time.format(timeOnly) else saved
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
        QuestTextField(
            value = text,
            onValueChange = { typed ->
                text = typed.filter { it.isDigit() || it == ':' }.take(5)
                if (text.isEmpty()) take(null) else wholeTime(text)?.let(::take)
            },
            placeholder = "--:--",
            selectAll = true,
            onFocusChange = {
                focused = it
                if (!it) finish()
            },
            onImeAction = ::finish,
            modifier = Modifier.width(72.dp),
        )
        if (value != null && clearable) {
            IconAction(Glyph.CROSS, strings.actionClear, size = 22.dp, onClick = {
                text = ""
                take(null)
            })
        }
    }
}

/** The time [text] is, once no more of it can follow: "9:30" and "0930", but not yet "9:3". */
internal fun wholeTime(text: String): LocalTime? {
    val minutes = text.substringAfter(':', "")
    return if (minutes.length == 2 || (':' !in text && text.length == 4)) parseTime(text) else null
}

/** The time that "9", "930", "0930" or "9:30" says, or null for what is no time of day. */
internal fun parseTime(text: String): LocalTime? {
    val (hours, minutes) = when {
        ':' in text -> text.substringBefore(':') to text.substringAfter(':').ifEmpty { "0" }
        text.length <= 2 -> text to "0"
        else -> text.dropLast(2) to text.takeLast(2)
    }
    val hour = hours.toIntOrNull()?.takeIf { it in 0..23 } ?: return null
    val minute = minutes.toIntOrNull()?.takeIf { it in 0..59 } ?: return null
    return LocalTime.of(hour, minute)
}

private val timeOnly: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
