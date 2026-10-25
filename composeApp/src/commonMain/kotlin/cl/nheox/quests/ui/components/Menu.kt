package cl.nheox.quests.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.theme

/** What a menu row needs to close its menu after it acts. */
public class MenuScope internal constructor(private val close: () -> Unit, internal val column: ColumnScope) {
    @Composable
    public fun Item(
        label: String,
        glyph: Glyph? = null,
        shortcut: String? = null,
        danger: Boolean = false,
        enabled: Boolean = true,
        onClick: () -> Unit,
    ) {
        MenuRow(label, glyph, shortcut, danger, enabled) {
            close()
            onClick()
        }
    }

    @Composable
    public fun Separator() {
        HLine(Modifier.padding(vertical = Space.xs))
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
    content: @Composable MenuScope.() -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        IconAction(glyph, description, onClick = { open = true })
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = theme.card,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(Radii.lg),
        ) {
            MenuScope({ open = false }, this).content()
        }
    }
}

/**
 * A menu row the way desktop menus draw one: icon, label, and the key for it
 * dimmed at the far right, where a menu teaches its shortcuts (§7.4).
 */
@Composable
public fun MenuRow(
    label: String,
    glyph: Glyph?,
    shortcut: String?,
    danger: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val tint = if (danger) theme.danger else theme.text
    DropdownMenuItem(
        enabled = enabled,
        modifier = Modifier.widthIn(min = 220.dp),
        text = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                if (glyph != null) {
                    QuestIcon(glyph, size = 14.dp, tint = if (danger) theme.danger else theme.textMuted)
                } else {
                    Spacer(Modifier.width(14.dp))
                }
                Text(label, style = MaterialTheme.typography.bodyMedium, color = tint, modifier = Modifier.weight(1f))
                if (shortcut != null) {
                    Text(
                        KeyLabels.format(shortcut),
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.textFaint,
                    )
                }
            }
        },
        onClick = onClick,
    )
}
