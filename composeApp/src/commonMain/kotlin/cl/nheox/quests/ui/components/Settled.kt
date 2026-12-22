package cl.nheox.quests.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/**
 * [value], but not every one of a quick run of them: the first, and then the
 * one it stops at.
 *
 * For what takes longer to draw than a held arrow key takes to move on. The
 * cursor goes ahead without it, and it catches up when the cursor stops.
 */
@Composable
public fun <T> settled(value: T): T {
    val run = remember { Run(value) }
    run.moveOn(value)
    LaunchedEffect(value) {
        run.going = true
        delay(PauseMillis)
        run.going = false
        run.shown = value
    }
    return run.shown
}

private class Run<T>(private var latest: T) {
    /** Whether the last change was only just now, so that another is part of the same run. */
    var going = false
    var shown: T by mutableStateOf(latest)

    fun moveOn(value: T) {
        if (value == latest) return
        latest = value
        if (!going) shown = value
    }
}

/** Longer than a held key takes to repeat, and too short to be noticed as a wait. */
private const val PauseMillis = 110L
