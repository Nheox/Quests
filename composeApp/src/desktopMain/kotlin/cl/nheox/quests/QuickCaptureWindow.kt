package cl.nheox.quests

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import cl.nheox.quests.platform.MacIntegration
import cl.nheox.quests.projection.QuestStore
import cl.nheox.quests.ui.FolderTrouble
import cl.nheox.quests.ui.components.FieldLook
import cl.nheox.quests.ui.components.QuestTextField
import cl.nheox.quests.ui.components.QuickAddPreview
import cl.nheox.quests.ui.components.floating
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Motion
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme
import java.time.LocalDate

/**
 * Quick capture (§7.4): one line over whatever else is on the screen. Type,
 * Return, gone.
 *
 * A thought that has to wait for an app to be found, focused and navigated is
 * a thought that gets lost, so it never shows the rest of the app, and what is
 * open in the main window is left as it was.
 */
@Composable
internal fun QuickCaptureWindow(shell: Shell, icon: Painter?, title: String, content: @Composable () -> Unit) {
    Window(
        onCloseRequest = shell::hideCapture,
        title = title,
        icon = icon,
        undecorated = true,
        transparent = true,
        alwaysOnTop = true,
        resizable = false,
        // Above the middle of the screen, where the eye is and Spotlight has taught it to look.
        state = rememberWindowState(size = DpSize(680.dp, 220.dp), position = WindowPosition(BiasAlignment(0f, -0.4f))),
    ) {
        LaunchedEffect(shell.captures) {
            window.toFront()
            MacIntegration.takeKeyboard()
            window.requestFocus()
        }
        content()
    }
}

@Composable
internal fun QuickCaptureContent(store: QuestStore, today: LocalDate, onDismiss: () -> Unit) {
    val text = strings
    var line by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    // Clicking on something else puts an empty box away. One with words in it
    // stays: they may be what the person went to look up.
    val inUse = LocalWindowInfo.current.isWindowFocused
    var wasInUse by remember { mutableStateOf(false) }
    LaunchedEffect(inUse) {
        if (wasInUse && !inUse && line.isBlank()) onDismiss()
        wasInUse = inUse
    }

    // Straight to the store and not through the main window's state: nobody is
    // looking at that window, and it may have a quest half written in it.
    fun submit() {
        if (line.isBlank() || store.createFromLine(line) != null) onDismiss()
    }

    // The window is larger than the box, by the room its shadow and the line under the field need.
    Box(Modifier.fillMaxSize().padding(horizontal = Space.xl, vertical = Space.xl)) {
        Column(
            Modifier
                .fillMaxWidth()
                .shadow(16.dp, Corners)
                .floating(Corners)
                .animateContentSize(Motion.tween(Motion.SHORT))
                .padding(horizontal = Space.lg, vertical = Space.md)
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.Escape -> onDismiss()
                        Key.Enter, Key.NumPadEnter -> submit()
                        else -> return@onPreviewKeyEvent false
                    }
                    true
                },
            verticalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                QuestIcon(Glyph.PLUS, size = 18.dp, tint = theme.accent)
                QuestTextField(
                    value = line,
                    onValueChange = { line = it },
                    placeholder = text.messageQuickAddPlaceholder,
                    look = FieldLook.OPEN,
                    textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Normal),
                    modifier = Modifier.focusRequester(focus),
                )
            }
            if (line.isNotBlank()) {
                QuickAddPreview(line, today, Modifier.padding(start = 34.dp, bottom = Space.xs))
                FolderTrouble(store, Modifier.padding(start = 34.dp, bottom = Space.xs))
            }
        }
    }
}

private val Corners = RoundedCornerShape(16.dp)
