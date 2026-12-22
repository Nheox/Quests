package cl.nheox.quests.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.Balance
import cl.nheox.quests.domain.Clock
import cl.nheox.quests.domain.Energy
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.domain.Standing
import cl.nheox.quests.domain.TodayProgress
import cl.nheox.quests.domain.Views
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.charts.EnergyBar
import cl.nheox.quests.ui.charts.LevelRing
import cl.nheox.quests.ui.charts.ProgressRing
import cl.nheox.quests.ui.components.HLine
import cl.nheox.quests.ui.components.Hinted
import cl.nheox.quests.ui.components.IconAction
import cl.nheox.quests.ui.components.clickableRow
import cl.nheox.quests.ui.components.contextMenu
import cl.nheox.quests.ui.components.focusRing
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/**
 * The sidebar: every place in the app, and how today is going.
 *
 * Each entry answers a different question, so nothing is listed twice: the
 * Planner is what goes on which day, Today what to do now, All everything
 * there is, the Logbook what already happened. Under them, the work in
 * flight and the skills it trains.
 *
 * Counts hide at zero rather than showing it, because a column of zeroes
 * reads as failure.
 */
@Composable
public fun Sidebar(app: AppState, state: QuestsState, modifier: Modifier = Modifier) {
    val text = strings
    val view = app.currentView
    val counts = remember(state.quests, app.now) { SidebarCounts(state, app.clock) }

    Column(modifier.width(Space.railWidth).fillMaxHeight().background(theme.surface).padding(top = LocalWindowChrome.current.titleBar)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 10.dp).padding(top = Space.sm, bottom = Space.md)) {
            TodayCard(app, state, counts.today)
            Spacer(Modifier.height(Space.md))

            Entry(
                text.view(QuestView.WEEK),
                Glyph.WEEK,
                selected = view == QuestView.WEEK || view == QuestView.UPCOMING,
                shortcut = "Ctrl+1",
            ) { app.go(Route.Planner) }
            Entry(text.navToday, Glyph.SUN, view == QuestView.TODAY, counts.today.open, late = counts.late > 0, shortcut = "Ctrl+2") {
                app.goToView(QuestView.TODAY)
            }
            Entry(
                text.view(QuestView.ALL),
                Glyph.LIST,
                selected = (view == QuestView.ALL || view == QuestView.PLAN) && app.skillFilter == null,
                count = state.openQuests.size,
                shortcut = "Ctrl+3",
            ) { app.goToView(QuestView.ALL) }
            Entry(text.view(QuestView.REMINDERS), Glyph.BELL, view == QuestView.REMINDERS, counts.reminders, shortcut = "Ctrl+4") {
                app.goToView(QuestView.REMINDERS)
            }
            Entry(text.navLogbook, Glyph.ARCHIVE, view == QuestView.COMPLETED || view == QuestView.FAILED, shortcut = "Ctrl+5") {
                app.goToView(QuestView.COMPLETED)
            }

            if (counts.projects.isNotEmpty()) {
                Section(text.sectionProjects)
                counts.projects.forEach { ProjectEntry(app, state, it) }
            }

            Section(text.sectionProgress)
            Entry(text.navSkills, Glyph.SPARK, app.route == Route.Skills, shortcut = "Ctrl+8") { app.go(Route.Skills) }
            state.skills.values.sortedByDescending { it.totalXp }.take(SkillsShown).forEach { skill ->
                Line(selected = app.skillFilter == skill.id, onClick = { app.showSkill(skill.id) }, indent = Indent) { ink ->
                    LevelRing(skill.level, skill.progressToNextLevel, diameter = 20.dp, color = theme.skill(skill.id))
                    Label(skill.name, ink)
                }
            }
            Entry(text.navStats, Glyph.CHART, app.route == Route.Insight, shortcut = "Ctrl+9") { app.go(Route.Insight) }
            Entry(text.navScratchpad, Glyph.PENCIL, app.route == Route.Scratchpad) { app.go(Route.Scratchpad) }

            Section(text.sectionRewards)
            Entry(text.navRewards, Glyph.GIFT, app.route == Route.Rewards) { app.go(Route.Rewards) }
            Entry(text.navShop, Glyph.BAG, app.route == Route.Shop, shortcut = "Ctrl+7") { app.go(Route.Shop) }
            Entry(text.navInventory, Glyph.BOX, app.route == Route.Inventory, state.items.values.sumOf { it.quantity }) { app.go(Route.Inventory) }
        }
        HLine()
        Footer(app, state)
    }
}

/** How many skills are listed under Skills; the rest are a click away. */
private const val SkillsShown = 4
private val Indent = 14.dp

/** What the entries count, worked out once for all of them. */
private class SidebarCounts(state: QuestsState, clock: Clock) {
    val today: TodayProgress = Standing.todayProgress(state, clock)
    val late: Int = Views.filter(QuestView.OVERDUE, state.openQuests, clock).size
    val reminders: Int = Views.filter(QuestView.REMINDERS, state.openQuests, clock).size

    /** What a piece of work, a course or a side project looks like here: an open quest at the top level with others under it. */
    val projects: List<Quest> = state.openQuests
        .filter { state.quest(it.parentId) == null && state.children(it.id).isNotEmpty() }
        .sortedBy { it.title.lowercase() }
}

/** Today at a glance, and the way to Standing: how much of it is done, and the energy left for the rest. */
@Composable
private fun TodayCard(app: AppState, state: QuestsState, today: TodayProgress) {
    val text = strings
    val energy = app.energy(state)
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(Radii.lg)
    Hinted(text.navStanding, "Ctrl+0") {
        Column(
            Modifier
                .fillMaxWidth()
                .background(if (app.route == Route.Standing) theme.selection else theme.text.copy(alpha = if (hovered) 0.08f else 0.045f), shape)
                .focusRing(shape)
                .clickableRow(interaction = interaction) { app.go(Route.Standing) }
                .padding(Space.md),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                ProgressRing(today.fraction, diameter = 36.dp, stroke = 4.dp, color = theme.accent) {
                    if (today.total > 0 && today.open == 0) {
                        QuestIcon(Glyph.CHECK, size = 15.dp, tint = theme.accent)
                    } else {
                        Text(today.done.toString(), style = MaterialTheme.typography.labelLarge, color = theme.text, fontWeight = FontWeight.SemiBold)
                    }
                }
                Column {
                    Text(text.navToday, style = MaterialTheme.typography.titleSmall, color = theme.text)
                    Text(text.todayProgress(today.done, today.total), style = MaterialTheme.typography.labelMedium, color = theme.textMuted, maxLines = 1)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                Text(text.energy, style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                EnergyBar(energy, Modifier.weight(1f))
                Text(text.energyBand(Energy.band(energy)), style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
            }
        }
    }
}

/** Who this is and how far they have come, and the two places visited least, kept in reach without a row each. */
@Composable
private fun Footer(app: AppState, state: QuestsState) {
    val text = strings
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xxs),
    ) {
        val interaction = remember { MutableInteractionSource() }
        val hovered by interaction.collectIsHoveredAsState()
        val shape = RoundedCornerShape(Radii.md)
        Row(
            Modifier
                .weight(1f)
                .background(
                    when {
                        app.route == Route.Profile -> theme.selection
                        hovered -> theme.track
                        else -> Color.Transparent
                    },
                    shape,
                )
                .focusRing(shape)
                .clickableRow(interaction = interaction) { app.go(Route.Profile) }
                .padding(Space.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            LevelRing(Balance.levelForXp(state.totalXp), Balance.progressToNextLevel(state.totalXp), diameter = 28.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    state.profile.displayName.ifBlank { text.navProfile },
                    style = MaterialTheme.typography.labelLarge,
                    color = theme.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text.pointsAmount(state.profile.rewardPointBalance),
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textMuted,
                    maxLines = 1,
                )
            }
        }
        IconAction(Glyph.GEAR, text.navSettings, onClick = { app.go(Route.Settings) }, active = app.route == Route.Settings, shortcut = "Ctrl+,")
        IconAction(Glyph.BOOK, text.navManual, onClick = { app.toggleManual() }, active = app.manualOpen, shortcut = "F1")
    }
}

@Composable
private fun Section(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelMedium,
        color = theme.textFaint,
        modifier = Modifier.padding(start = Space.sm, top = Space.lg, bottom = Space.xs),
    )
}

/** One row of the sidebar; [content] is given the colour its words are in. */
@Composable
private fun Line(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    indent: Dp = 0.dp,
    content: @Composable RowScope.(ink: Color) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(Radii.md)
    Row(
        modifier
            .fillMaxWidth()
            .height(30.dp)
            .background(if (selected) theme.selection else if (hovered) theme.track else Color.Transparent, shape)
            .focusRing(shape)
            .clickableRow(interaction = interaction, onClick = onClick)
            .padding(start = Space.sm + indent, end = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        content(if (selected) theme.accent else theme.text)
    }
}

@Composable
private fun RowScope.Label(words: String, ink: Color) {
    Text(
        words,
        style = MaterialTheme.typography.labelLarge,
        color = ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
    )
}

@Composable
private fun Entry(
    label: String,
    glyph: Glyph,
    selected: Boolean,
    count: Int = 0,
    late: Boolean = false,
    shortcut: String? = null,
    onClick: () -> Unit,
) {
    val row: @Composable () -> Unit = {
        Line(selected, onClick) { ink ->
            Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                QuestIcon(glyph, size = 15.dp, tint = if (selected) theme.accent else theme.textMuted)
            }
            Label(label, ink)
            // Something late turns Today's count red: the one number in the
            // sidebar worth noticing from across the room.
            if (count > 0) Text(count.toString(), style = MaterialTheme.typography.labelMedium, color = if (late) theme.danger else theme.textFaint)
        }
    }
    if (shortcut != null) Hinted(label, shortcut) { row() } else row()
}

@Composable
private fun ProjectEntry(app: AppState, state: QuestsState, project: Quest) {
    val menu = LocalQuestMenu.current
    val parts = remember(state.quests, project.id) { state.branch(project.id).drop(1) }
    val done = parts.count { it.isDone }
    Line(
        selected = app.currentView == QuestView.PLAN && app.selectedId == project.id,
        onClick = { app.showInTree(project.id, state) },
        modifier = Modifier.contextMenu { menu(project.id) },
    ) { ink ->
        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            ProgressRing(if (parts.isEmpty()) 0f else done.toFloat() / parts.size, diameter = 15.dp, stroke = 2.5.dp, color = theme.accent)
        }
        Label(project.title, ink)
        Text(text = "$done/${parts.size}", style = MaterialTheme.typography.labelMedium, color = theme.textFaint)
    }
}
