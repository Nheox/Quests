package cl.nheox.quests.ui.components

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Which text field has the keyboard, if any.
 *
 * Single-letter shortcuts wait while one does, because otherwise typing "d"
 * into a quest's title would duplicate the quest behind the field. Every
 * [QuestTextField] reports here by itself, and stops when it leaves the
 * screen, so no screen has to remember to say so, and no closed dialog can
 * leave the shortcuts switched off.
 */
@Stable
public class TypingFocus {
    private var holder: Any? by mutableStateOf(null)

    public val active: Boolean get() = holder != null

    internal fun gained(by: Any) {
        holder = by
    }

    /** Ignored unless [by] still has it: moving between two fields reports the new one first. */
    internal fun lost(by: Any) {
        if (holder === by) holder = null
    }
}

public val LocalTypingFocus: ProvidableCompositionLocal<TypingFocus> = staticCompositionLocalOf { TypingFocus() }
