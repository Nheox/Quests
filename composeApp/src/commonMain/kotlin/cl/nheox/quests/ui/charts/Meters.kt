package cl.nheox.quests.ui.charts

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.Energy
import cl.nheox.quests.domain.EnergyBand
import cl.nheox.quests.ui.theme.Motion
import cl.nheox.quests.ui.theme.theme

/** How much of something there is, out of all there could be. It moves to a new value rather than jumping there (§7.6). */
@Composable
public fun ProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = theme.progression,
    height: Dp = 6.dp,
    /** The whole it is a part of. Transparent for an amount that is not a part of anything. */
    track: Color = theme.track,
) {
    val shown = animateFloatAsState(fraction.coerceIn(0f, 1f), Motion.tween(Motion.MEDIUM))
    Canvas(modifier.fillMaxWidth().height(height)) {
        val round = CornerRadius(size.height / 2f)
        drawRoundRect(track, cornerRadius = round)
        val width = size.width * shown.value
        // However little there is, it is drawn as a whole dot and not as a sliver of one.
        if (width > 0f) drawRoundRect(color, size = Size(maxOf(width, size.height), size.height), cornerRadius = round)
    }
}

/**
 * How much energy is left.
 *
 * In four colours rather than a gradient, because four is how many ways it is
 * used: by the suggester, and by whoever glances at it.
 */
@Composable
public fun EnergyBar(energy: Int, modifier: Modifier = Modifier) {
    val colour = when (Energy.band(energy)) {
        EnergyBand.HIGH -> theme.success
        EnergyBand.MEDIUM -> theme.accent
        EnergyBand.LOW -> theme.warning
        EnergyBand.SPENT -> theme.danger
    }
    ProgressBar(energy / 100f, modifier, colour)
}
