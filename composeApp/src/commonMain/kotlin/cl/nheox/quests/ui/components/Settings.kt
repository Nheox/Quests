package cl.nheox.quests.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.theme

/** Settings that belong together, on one card under the name of what they are about. */
@Composable
public fun SettingsGroup(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().padding(top = Space.lg)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = theme.text,
            modifier = Modifier.padding(start = Space.xs, bottom = Space.sm),
        )
        CardColumn(content = content)
    }
}

/**
 * One setting: what it is, in a word or two, what it does, in a line, and
 * the control at the right, where every control on the page is found.
 * [divided] draws the line between it and the one over it.
 */
@Composable
public fun SettingRow(
    name: String,
    explanation: String? = null,
    divided: Boolean = true,
    control: @Composable RowScope.() -> Unit = {},
) {
    if (divided) HLine(Modifier.padding(start = Space.lg))
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = Space.lg, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.lg),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(name, style = MaterialTheme.typography.bodyLarge, color = theme.text)
            if (!explanation.isNullOrBlank()) Text(explanation, style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm), content = control)
    }
}
