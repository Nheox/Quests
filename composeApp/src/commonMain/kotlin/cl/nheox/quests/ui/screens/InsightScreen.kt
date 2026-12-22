package cl.nheox.quests.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.FearStat
import cl.nheox.quests.domain.SkillGrowth
import cl.nheox.quests.domain.Stats
import cl.nheox.quests.domain.StatsSummary
import cl.nheox.quests.domain.WeekBucket
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.charts.ChartColumn
import cl.nheox.quests.ui.charts.ColumnChart
import cl.nheox.quests.ui.charts.ProgressBar
import cl.nheox.quests.ui.charts.RateChart
import cl.nheox.quests.ui.charts.RatePoint
import cl.nheox.quests.ui.components.EmptyState
import cl.nheox.quests.ui.components.FigureTile
import cl.nheox.quests.ui.components.Panel
import cl.nheox.quests.ui.components.PanelRow
import cl.nheox.quests.ui.components.Pill
import cl.nheox.quests.ui.components.ScreenHeader
import cl.nheox.quests.ui.components.ScrollingPage
import cl.nheox.quests.ui.components.Split
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/** From this width on, the two charts stand side by side. */
private val SideBySide = 720.dp

/**
 * Insight: the fear log, and how the last weeks have gone.
 *
 * The fear log is the reason this page exists. The rest are charts of the
 * kind any tracker has; "you finish 80% of the quests that do not frighten
 * you and 22% of those that do" is something no list of things to do can say,
 * and it is the one that changes what is done.
 */
@Composable
public fun InsightScreen(app: AppState, state: QuestsState, modifier: Modifier = Modifier) {
    val text = strings
    val summary = remember(state, app.now) { Stats.summarise(state, app.clock) }
    Column(modifier.fillMaxSize()) {
        ScreenHeader(text.navStats, subtitle = text.insightSubtitle)
        ScrollingPage(width = 1040.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                Figures(summary)
                FearLog(summary.fearLog)
                Split(SideBySide) { place ->
                    XpPerWeek(summary.weeks, place(1f))
                    CompletionRate(summary.weeks, place(1f))
                }
                Growth(app, summary.skills)
            }
        }
    }
}

@Composable
private fun Figures(summary: StatsSummary) {
    val text = strings
    Split(SideBySide) { place ->
        FigureTile(text.statOpen, summary.openCount.toString(), place(1f))
        FigureTile(text.statsOverdue, summary.overdueCount.toString(), place(1f))
        FigureTile(text.completedLast7Days, summary.completedLast7Days.toString(), place(1f))
        FigureTile(text.xpLast7Days, summary.xpLast7Days.toString(), place(1f))
    }
}

/** How many of the quests of each fear were finished, one meter for each, all of one length so they can be compared. */
@Composable
private fun FearLog(log: List<FearStat>) {
    val text = strings
    Panel(text.statsFearLog, subtitle = text.statsFearLogBody) {
        if (log.all { it.total == 0 }) {
            EmptyState(text.statsNotEnoughData, glyph = Glyph.CHART, compact = true)
            return@Panel
        }
        log.forEach { FearRow(it) }
    }
}

@Composable
private fun FearRow(stat: FearStat) {
    val text = strings
    // Out of every quest ever added at this level, and not only of those that
    // came to an end. Avoiding something does not show as failing it. It shows
    // as never getting to it, so a rate over the ended ones would say 100% of a
    // level whose quests are nearly all still there: exactly the pattern this
    // is here to bring out.
    val rate = stat.throughputRate
    Row(
        Modifier.fillMaxWidth().heightIn(min = 32.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md),
    ) {
        Text(text.fear(stat.fear), style = MaterialTheme.typography.bodyMedium, color = theme.text, maxLines = 1, modifier = Modifier.width(84.dp))
        ProgressBar(rate ?: 0f, Modifier.weight(1f), color = theme.of(stat.fear), height = 8.dp)
        Text(
            rate?.let(text::percent) ?: "—",
            style = MaterialTheme.typography.labelLarge,
            color = if (rate == null) theme.textFaint else theme.text,
            textAlign = TextAlign.End,
            modifier = Modifier.width(40.dp),
        )
        // All of one quest and all of forty are not the same claim.
        Text(
            if (stat.total == 0) "" else text.outOf(stat.completed, stat.total),
            style = MaterialTheme.typography.bodySmall,
            color = theme.textMuted,
            maxLines = 1,
            modifier = Modifier.width(64.dp),
        )
        Box(Modifier.width(96.dp)) {
            when {
                stat.openOverdue > 0 -> Pill(text.overdueCount(stat.openOverdue), color = theme.danger)
                stat.open > 0 -> Pill(text.stillOpen(stat.open))
            }
        }
    }
}

@Composable
private fun XpPerWeek(weeks: List<WeekBucket>, modifier: Modifier) {
    val text = strings
    val columns = remember(weeks, text) {
        weeks.mapIndexed { index, week ->
            ChartColumn(
                label = text.dayDate(week.weekStart),
                value = week.xp,
                note = text.weekNote(week.weekStart, week.xp, week.completed),
                current = index == weeks.lastIndex,
            )
        }
    }
    Panel(text.statsXpPerWeek, modifier) { ColumnChart(columns, description = columns.joinToString { it.note }) }
}

@Composable
private fun CompletionRate(weeks: List<WeekBucket>, modifier: Modifier) {
    val text = strings
    val points = remember(weeks, text) {
        weeks.map { RatePoint(text.dayDate(it.weekStart), it.completionRate, text.weekRate(it.weekStart, it.completed, it.resolved)) }
    }
    Panel(text.statsCompletionRate, modifier) {
        RateChart(points, description = points.joinToString { it.note }, percent = text::percent)
    }
}

/** What the last thirty days have added to each skill, most first. */
@Composable
private fun Growth(app: AppState, skills: List<SkillGrowth>) {
    val text = strings
    val ranked = remember(skills) { skills.sortedWith(compareByDescending<SkillGrowth> { it.xpLast30Days }.thenBy { it.name.lowercase() }) }
    Panel(text.statsSkillGrowth, subtitle = text.statsOf30Days) {
        if (ranked.isEmpty()) {
            EmptyState(text.skillsEmpty, glyph = Glyph.SPARK, compact = true)
            return@Panel
        }
        val most = ranked.first().xpLast30Days.coerceAtLeast(1)
        ranked.forEach { GrowthRow(it, most, onClick = { app.showSkill(it.skillId) }) }
    }
}

@Composable
private fun GrowthRow(skill: SkillGrowth, most: Int, onClick: () -> Unit) {
    val text = strings
    PanelRow(onClick, height = 34.dp) {
        Box(Modifier.size(8.dp).background(theme.skill(skill.skillId), CircleShape))
        Text(
            skill.name,
            style = MaterialTheme.typography.bodyMedium,
            color = theme.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(148.dp),
        )
        Text(text.levelShort(skill.level), style = MaterialTheme.typography.bodySmall, color = theme.textMuted, maxLines = 1, modifier = Modifier.width(56.dp))
        // One colour for all: which skill it is, the name and the dot have said, and the length says how much.
        ProgressBar(skill.xpLast30Days.toFloat() / most, Modifier.weight(1f), height = 8.dp, track = Color.Transparent)
        Text(
            text.xpGained(skill.xpLast30Days),
            style = MaterialTheme.typography.labelLarge,
            color = theme.text,
            maxLines = 1,
            textAlign = TextAlign.End,
            modifier = Modifier.width(72.dp),
        )
        Box(Modifier.width(96.dp).padding(start = Space.xs)) {
            when {
                skill.currentStreakDays > 0 -> Pill(text.daysCount(skill.currentStreakDays), color = theme.success, leading = Glyph.BOLT)
                skill.longestStreakDays > 1 -> Pill(text.bestStreak(skill.longestStreakDays))
            }
        }
    }
}
