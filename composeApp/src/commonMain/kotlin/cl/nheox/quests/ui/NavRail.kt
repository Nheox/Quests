package cl.nheox.quests.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.nheox.quests.domain.Energy
import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.domain.Views
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.charts.ProgressRing
import cl.nheox.quests.ui.components.EnergyBar
import cl.nheox.quests.ui.components.HLine
import cl.nheox.quests.ui.components.Hinted
import cl.nheox.quests.ui.components.IconAction
import cl.nheox.quests.ui.components.Pill
import cl.nheox.quests.ui.components.ProgressBar
import cl.nheox.quests.ui.components.clickableRow
import cl.nheox.quests.ui.components.focusRing
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Motion
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/**
 * The sidebar: the app's home ground.
 *
 * Every entry answers a different question, so nothing is listed twice:
 * Today is what to do now (late things included, under their own heading),
 * Upcoming the days ahead, All everything, Logbook what already happened.
 * The rest of the column is spent on what a list of views cannot show — how
 * today is going, the projects in flight, the skills growing — so the
 * sidebar is a dashboard as much as a menu.
 *
 * Counts hide at zero rather than showing it, because a column of zeroes
 * reads as failure.
 */
@Composable
public fun NavRail(
    app: AppState,
    state: QuestsState,
    modifier: Modifier = Modifier,
) {
    val text = strings

    Column(
        modifier
            .width(Space.railWidth)
            .fillMaxHeight()
            .background(theme.surface),
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.sm)
                .padding(top = Space.md, bottom = Space.sm),
        ) {
            StandingCard(app, state)

            RailSection(text.sectionQuests)
            val today = Views.filter(QuestView.TODAY, state.quests.values, app.clock)
            val overdue = Views.filter(QuestView.OVERDUE, state.quests.values, app.clock).size
            RailItem(
                label = text.navToday,
                glyph = Glyph.SUN,
                selected = app.currentView == QuestView.TODAY,
                count = today.size,
                alert = overdue > 0,
                shortcut = "Ctrl+1",
                onClick = { app.goToView(QuestView.TODAY) },
            )
            RailItem(
                label = text.view(QuestView.UPCOMING),
                glyph = Glyph.UPCOMING,
                selected = app.currentView == QuestView.UPCOMING,
                count = Views.filter(QuestView.UPCOMING, state.quests.values, app.clock).size,
                shortcut = "Ctrl+2",
                onClick = { app.goToView(QuestView.UPCOMING) },
            )
            RailItem(
                label = text.view(QuestView.ALL),
                glyph = Glyph.LIST,
                selected = (app.currentView == QuestView.ALL || app.currentView == QuestView.PLAN) && app.skillFilter == null,
                count = state.openQuests.size,
                shortcut = "Ctrl+3",
                onClick = { app.goToView(QuestView.ALL) },
            )
            RailItem(
                label = text.view(QuestView.REMINDERS),
                glyph = Glyph.BELL,
                selected = app.currentView == QuestView.REMINDERS,
                count = Views.filter(QuestView.REMINDERS, state.quests.values, app.clock).size,
                shortcut = "Ctrl+4",
                onClick = { app.goToView(QuestView.REMINDERS) },
            )
            RailItem(
                label = text.navLogbook,
                glyph = Glyph.ARCHIVE,
                selected = app.currentView == QuestView.COMPLETED || app.currentView == QuestView.FAILED,
                count = null,
                shortcut = "Ctrl+5",
                onClick = { app.goToView(QuestView.COMPLETED) },
            )

            // Projects: every open quest with open sub-quests, the shape a
            // piece of work, a course or a side project takes here.
            val projects = state.openQuests
                .filter { quest -> state.quest(quest.parentId) == null && state.children(quest.id).isNotEmpty() }
                .sortedBy { it.title.lowercase() }
            if (projects.isNotEmpty()) {
                RailSection(text.sectionProjects)
                projects.forEach { project ->
                    val branch = state.branch(project.id).drop(1)
                    val done = branch.count { it.isDone }
                    ProjectItem(
                        title = project.title,
                        done = done,
                        total = branch.size,
                        selected = app.currentView == QuestView.PLAN && app.selectedId == project.id,
                        onClick = { app.showInPlan(project.id, state) },
                    )
                }
            }

            RailSection(text.sectionProgress)
            RailItem(text.navSkills, Glyph.SPARK, app.route == Route.Skills, null, shortcut = "Ctrl+8") { app.go(Route.Skills) }
            state.skills.values
                .sortedByDescending { it.totalXp }
                .take(MaxSkillsShown)
                .forEach { skill ->
                    SkillItem(
                        name = skill.name,
                        level = skill.level,
                        fraction = if (skill.xpForNextLevel > 0) skill.xpIntoLevel.toFloat() / skill.xpForNextLevel else 0f,
                        selected = app.skillFilter == skill.id,
                        onClick = { app.showSkill(skill.id) },
                    )
                }
            RailItem(text.navStats, Glyph.CHART, app.route == Route.Insight, null, shortcut = "Ctrl+9") { app.go(Route.Insight) }
            RailItem(text.navScratchpad, Glyph.PENCIL, app.route == Route.Scratchpad, null) { app.go(Route.Scratchpad) }

            RailSection(text.sectionRewards)
            RailItem(text.navRewards, Glyph.GIFT, app.route == Route.Rewards, null) { app.go(Route.Rewards) }
            RailItem(text.navShop, Glyph.BAG, app.route == Route.Shop, null) { app.go(Route.Shop) }
            RailItem(
                text.navInventory,
                Glyph.BOX,
                app.route == Route.Inventory,
                state.items.values.sumOf { it.quantity }.takeIf { it > 0 },
            ) { app.go(Route.Inventory) }
        }

        HLine()
        RailFooter(app, state)
    }
}

/** How many skills the sidebar lists under Skills; the rest are a click away. */
private const val MaxSkillsShown = 4

/**
 * Today at a glance, and the way to Standing: how much of today is done,
 * the energy left for the rest of it, and the purse.
 */
@Composable
private fun StandingCard(app: AppState, state: QuestsState) {
    val text = strings
    val energy = app.energy(state)
    val selected = app.route == Route.Standing
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(Radii.lg)
    val edge by animateColorAsState(
        if (selected) theme.accent.copy(alpha = 0.6f) else Color.Transparent,
        Motion.tween(Motion.SHORT),
    )

    val today = app.clock.today()
    val open = Views.filter(QuestView.TODAY, state.quests.values, app.clock).size
    val done = state.quests.values.count { quest ->
        quest.isDone && quest.completedAt?.atZone(app.clock.zone())?.toLocalDate() == today
    }
    val total = open + done

    Hinted(text.navStanding, "Ctrl+0") {
        Column(
            Modifier
                .fillMaxWidth()
                .background(if (hovered) theme.hover else theme.card, shape)
                .border(BorderStroke(1.dp, edge), shape)
                .focusRing(shape)
                .clickableRow(interaction = interaction, onClick = { app.go(Route.Standing) })
                .padding(Space.md),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                ProgressRing(
                    fraction = if (total == 0) 0f else done.toFloat() / total,
                    diameter = 38.dp,
                    stroke = 4.dp,
                    color = theme.accent,
                ) {
                    Text(
                        "$done",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = theme.text,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(text.navToday, style = MaterialTheme.typography.labelLarge, color = theme.text, fontWeight = FontWeight.SemiBold)
                    Text(
                        text.todayProgress(done, total),
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.textMuted,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(Space.md))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text.energy, style = MaterialTheme.typography.labelMedium, color = theme.textMuted)
                Spacer(Modifier.weight(1f))
                Text(
                    "$energy · ${text.energyBand(Energy.band(energy))}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = theme.textMuted,
                )
            }
            Spacer(Modifier.height(Space.xs))
            EnergyBar(energy)
            Spacer(Modifier.height(Space.sm))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                QuestIcon(Glyph.COIN, size = 12.dp, tint = theme.accent)
                Text(
                    text.pointsAmount(state.profile.rewardPointBalance),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = theme.textMuted,
                )
                Spacer(Modifier.weight(1f))
                QuestIcon(Glyph.SPARK, size = 12.dp, tint = theme.progression)
                Text(
                    text.xpAmount(state.totalXp.toInt()),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = theme.textMuted,
                )
            }
        }
    }
}

/**
 * The bottom of the sidebar: who this is, and the two places visited
 * least — settings and the manual — kept in reach without taking a row each.
 */
@Composable
private fun RailFooter(app: AppState, state: QuestsState) {
    val text = strings
    val name = state.profile.displayName.ifBlank { app.store.deviceId }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.sm, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        Row(
            Modifier
                .weight(1f)
                .background(
                    when {
                        app.route == Route.Profile -> theme.accent.copy(alpha = 0.16f)
                        hovered -> theme.hover
                        else -> Color.Transparent
                    },
                    RoundedCornerShape(Radii.md),
                )
                .focusRing()
                .clickableRow(interaction = interaction, onClick = { app.go(Route.Profile) })
                .padding(Space.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            Avatar(name, size = 26.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    style = MaterialTheme.typography.labelLarge,
                    color = theme.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text.levelShort(cl.nheox.quests.domain.Balance.levelForXp(state.totalXp)),
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textFaint,
                )
            }
        }
        IconAction(
            Glyph.GEAR,
            text.navSettings,
            shortcut = "Ctrl+,",
            tint = if (app.route == Route.Settings) theme.accent else theme.textMuted,
            onClick = { app.go(Route.Settings) },
        )
        IconAction(
            Glyph.BOOK,
            text.navManual,
            shortcut = "F1",
            tint = if (app.manualOpen) theme.accent else theme.textMuted,
            onClick = { app.toggleManual() },
        )
    }
}

/** A round initial, the profile's face until there is an avatar to draw. */
@Composable
public fun Avatar(name: String, size: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .background(theme.progression.copy(alpha = 0.22f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            name.trim().firstOrNull()?.uppercase() ?: "?",
            style = MaterialTheme.typography.labelLarge.copy(fontSize = (size.value * 0.46f).sp),
            color = theme.progression,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * A section's name in the rail. Plain, without the rule the reading pages
 * draw after theirs: in a column this narrow the rule would only repeat the
 * gap the section already has.
 */
@Composable
private fun RailSection(title: String) {
    Text(
        title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = theme.textFaint,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = Space.sm, top = Space.lg, bottom = Space.xs),
    )
}

@Composable
private fun RailRow(
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.RowScope.(hovered: Boolean) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val fill by animateColorAsState(
        when {
            selected -> theme.accent.copy(alpha = 0.16f)
            hovered -> theme.hover
            else -> Color.Transparent
        },
        Motion.tween(Motion.SHORT),
    )
    Row(
        Modifier
            .fillMaxWidth()
            .background(fill, RoundedCornerShape(Radii.md))
            .focusRing()
            .clickableRow(interaction = interaction, onClick = onClick)
            .padding(horizontal = Space.sm, vertical = Space.xs + 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        content(hovered)
    }
}

@Composable
private fun RailItem(
    label: String,
    glyph: Glyph,
    selected: Boolean,
    count: Int?,
    alert: Boolean = false,
    shortcut: String? = null,
    onClick: () -> Unit,
) {
    val body: @Composable () -> Unit = {
        RailRow(selected, onClick) {
            QuestIcon(glyph, size = 15.dp, tint = if (selected) theme.accent else theme.textMuted)
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) theme.accent else theme.text,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            if (count != null && count > 0) {
                // Something late turns Today's count red: the one number in
                // the sidebar worth noticing from across the room.
                if (alert) {
                    Pill(count.toString(), color = theme.danger, bold = true)
                } else {
                    Text(
                        count.toString(),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = theme.textFaint,
                    )
                }
            }
        }
    }
    if (shortcut != null) Hinted(label, shortcut) { body() } else body()
}

@Composable
private fun ProjectItem(title: String, done: Int, total: Int, selected: Boolean, onClick: () -> Unit) {
    RailRow(selected, onClick) {
        ProgressRing(
            fraction = if (total == 0) 0f else done.toFloat() / total,
            diameter = 15.dp,
            stroke = 2.dp,
            color = theme.accent,
        )
        Text(
            title,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) theme.accent else theme.text,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            "$done/$total",
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = theme.textFaint,
        )
    }
}

/** A skill under Skills: its level, and how far into the next one. Click to see its quests. */
@Composable
private fun SkillItem(name: String, level: Int, fraction: Float, selected: Boolean, onClick: () -> Unit) {
    RailRow(selected, onClick) {
        Spacer(Modifier.width(Space.md))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) theme.accent else theme.textMuted,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    strings.levelShort(level),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = theme.progression,
                )
            }
            ProgressBar(fraction, height = 3.dp)
        }
    }
}
