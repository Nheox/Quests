package cl.nheox.quests.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.Balance
import cl.nheox.quests.domain.Stats
import cl.nheox.quests.events.FieldPatch
import cl.nheox.quests.events.ProfileFields
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.Route
import cl.nheox.quests.ui.charts.LevelRing
import cl.nheox.quests.ui.charts.ProgressBar
import cl.nheox.quests.ui.components.CommitField
import cl.nheox.quests.ui.components.FigureTile
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.ScreenHeader
import cl.nheox.quests.ui.components.ScrollingPage
import cl.nheox.quests.ui.components.SettingRow
import cl.nheox.quests.ui.components.SettingsGroup
import cl.nheox.quests.ui.components.card
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/**
 * Who is playing: a name, the level all the skills add up to, and what has
 * been done so far. A quiet page on purpose. Nearly every figure on it only
 * grows, so it is somewhere to look back from and not a place to work in.
 */
@Composable
public fun ProfileScreen(app: AppState, state: QuestsState, modifier: Modifier = Modifier) {
    val text = strings
    val profile = state.profile
    Column(modifier.fillMaxSize()) {
        ScreenHeader(text.navProfile, subtitle = text.profileSubtitle) {
            QuestButton(text.actionSeeInsight, onClick = { app.go(Route.Insight) }, glyph = Glyph.CHART, shortcut = "Ctrl+9")
        }
        ScrollingPage(width = 720.dp) {
            LevelCard(profile.displayName.ifBlank { app.store.deviceId }, state.totalXp)
            SettingsGroup(text.profileYou) {
                SettingRow(text.profileName, text.profileNameBody, divided = false) {
                    CommitField(
                        saved = profile.displayName,
                        onCommit = { app.store.changeProfile(FieldPatch().set(ProfileFields.DISPLAY_NAME, it.trim())) },
                        placeholder = app.store.deviceId,
                        modifier = Modifier.width(220.dp),
                    )
                }
            }
            Record(app, state)
        }
    }
}

@Composable
private fun LevelCard(name: String, xp: Long) {
    val text = strings
    val level = Balance.levelForXp(xp)
    val progress = Balance.progressToNextLevel(xp)
    Row(
        Modifier.fillMaxWidth().card().padding(Space.xl),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xl),
    ) {
        LevelRing(level, progress, diameter = 84.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Text(name, style = MaterialTheme.typography.headlineMedium, color = theme.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text.levelAndXp(level, xp), style = MaterialTheme.typography.bodyLarge, color = theme.textMuted)
            ProgressBar(progress, Modifier.padding(top = Space.sm).widthIn(max = 320.dp))
            Text(
                text.xpUntilLevel(Balance.xpForLevel(level + 1) - xp, level + 1),
                style = MaterialTheme.typography.bodySmall,
                color = theme.textMuted,
            )
        }
    }
}

/** The record: eight figures, four to a line. */
@Composable
private fun Record(app: AppState, state: QuestsState) {
    val text = strings
    val summary = remember(state, app.today) { Stats.summarise(state, app.clock) }
    val figures = listOf(
        text.statCompleted to summary.completedCount.toString(),
        text.completedLast7Days to summary.completedLast7Days.toString(),
        text.statBestStreak to text.daysCount(summary.skills.maxOfOrNull { it.longestStreakDays } ?: 0),
        text.statSkills to state.skills.size.toString(),
        text.statOpen to summary.openCount.toString(),
        text.statFailed to summary.failedCount.toString(),
        text.statPoints to summary.pointBalance.toString(),
        text.statClaimed to state.claims.size.toString(),
    )
    Column(Modifier.padding(top = Space.lg), verticalArrangement = Arrangement.spacedBy(Space.md)) {
        Text(
            text.profileRecord,
            style = MaterialTheme.typography.titleSmall,
            color = theme.text,
            modifier = Modifier.padding(start = Space.xs),
        )
        figures.chunked(4).forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                line.forEach { (label, value) -> FigureTile(label, value, Modifier.weight(1f)) }
            }
        }
    }
}
