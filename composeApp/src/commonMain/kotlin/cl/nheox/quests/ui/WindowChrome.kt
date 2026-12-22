package cl.nheox.quests.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * What the platform keeps of the top of the window when the app draws all the
 * way up to it, the way a Mac app does: the sidebar runs up behind the three
 * window buttons instead of starting under a grey bar.
 *
 * Zero where the system draws its own title bar above the app.
 */
@Immutable
public data class WindowChrome(
    /** The strip that still belongs to the title bar: it moves the window, so nothing in it can be clicked. */
    val titleBar: Dp = 0.dp,
    /** Room kept at the left of the bar over the page, for the button that brings the sidebar back. */
    val leading: Dp = 0.dp,
)

public val LocalWindowChrome: ProvidableCompositionLocal<WindowChrome> = staticCompositionLocalOf { WindowChrome() }
