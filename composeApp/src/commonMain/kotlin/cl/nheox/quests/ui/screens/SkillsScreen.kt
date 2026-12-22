package cl.nheox.quests.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.Skill
import cl.nheox.quests.domain.SkillGrowth
import cl.nheox.quests.domain.Stats
import cl.nheox.quests.i18n.Strings
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.Overlay
import cl.nheox.quests.ui.charts.LevelRing
import cl.nheox.quests.ui.charts.RADAR_MIN
import cl.nheox.quests.ui.charts.RadarAxis
import cl.nheox.quests.ui.charts.RadarChart
import cl.nheox.quests.ui.components.ButtonStyle
import cl.nheox.quests.ui.components.CardColumn
import cl.nheox.quests.ui.components.CardRow
import cl.nheox.quests.ui.components.EmptyState
import cl.nheox.quests.ui.components.MenuButton
import cl.nheox.quests.ui.components.MenuDivider
import cl.nheox.quests.ui.components.MenuEntry
import cl.nheox.quests.ui.components.MenuItem
import cl.nheox.quests.ui.components.Panel
import cl.nheox.quests.ui.components.PickerOption
import cl.nheox.quests.ui.components.PickerPanel
import cl.nheox.quests.ui.components.PickerPopup
import cl.nheox.quests.ui.components.Pill
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.ScreenHeader
import cl.nheox.quests.ui.components.ScrollingPage
import cl.nheox.quests.ui.components.Split
import cl.nheox.quests.ui.components.clickableRow
import cl.nheox.quests.ui.components.contextMenu
import cl.nheox.quests.ui.components.focusRing
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme
import java.time.LocalDate

/** How the skills are ordered within each category. */
internal enum class SkillSort { LEVEL, NAME, RECENT }

/** More corners than this read as noise, so the balance starts with the strongest few. */
private const val RADAR_DEFAULT = 8

/** From this width on, the balance stands beside the list. */
private val SideBySide = 760.dp

private val PageWidth = 1040.dp

/**
 * Skills: every one with its level and how far it is into it, by category,
 * and beside them the shape they make together.
 *
 * Levels are worked out from the XP on record and never the other way round
 * (§4). The figures are those of the level it is in, "31 / 340 XP", so they
 * always say what the ring shows. A click on a skill shows what there is to
 * do in it.
 */
@Composable
public fun SkillsScreen(app: AppState, state: QuestsState, modifier: Modifier = Modifier) {
    val text = strings
    var sort by remember { mutableStateOf(SkillSort.LEVEL) }
    var folded by remember { mutableStateOf(emptySet<String?>()) }
    val growth = remember(state, app.today) { Stats.skillGrowth(state, app.clock).associateBy { it.skillId } }
    val categories = remember(state.skills, sort, growth) {
        byCategory(state.skills.values, sort) { growth[it.id]?.lastActive }
    }

    Column(modifier.fillMaxSize()) {
        ScreenHeader(text.navSkills, subtitle = if (state.skills.isEmpty()) null else text.countSkills(state.skills.size)) {
            if (state.skills.size > 1) {
                MenuButton(Glyph.SORT, text.sortedBy(text.skillSort(sort))) {
                    SkillSort.entries.map { MenuItem(text.skillSort(it), checked = it == sort) { sort = it } }
                }
            }
            QuestButton(
                text.actionNewSkill,
                onClick = { app.overlay = Overlay.SkillForm() },
                glyph = Glyph.PLUS,
                style = ButtonStyle.PRIMARY,
                shortcut = "Ctrl+N",
            )
        }
        if (state.skills.isEmpty()) {
            EmptyState(text.skillsEmpty, glyph = Glyph.SPARK, hint = text.skillsEmptyHint)
            return@Column
        }
        ScrollingPage(width = PageWidth) {
            Split(SideBySide, level = false) { place ->
                Column(place(1.7f), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    categories.forEach { (category, skills) ->
                        // A single unnamed group needs no name: it is all of them.
                        if (categories.size > 1 || category != null) {
                            CategoryHeading(category ?: text.skillsUncategorised, skills.size, folded = category in folded) {
                                folded = if (category in folded) folded - category else folded + category
                            }
                        }
                        if (category !in folded) {
                            CardColumn {
                                skills.forEachIndexed { index, skill -> SkillRow(app, skill, growth[skill.id], first = index == 0) }
                            }
                        }
                    }
                }
                BalancePanel(app, state, place(1f))
            }
        }
    }
}

/**
 * Skills by category, those by name and the unnamed one last, and in each by
 * the chosen order. Whatever ties is ordered by name.
 */
internal fun byCategory(
    skills: Collection<Skill>,
    sort: SkillSort,
    lastWorked: (Skill) -> LocalDate?,
): List<Pair<String?, List<Skill>>> {
    val name = compareBy<Skill> { it.name.lowercase() }
    val order = when (sort) {
        SkillSort.LEVEL -> compareByDescending<Skill> { it.totalXp }.then(name)
        SkillSort.NAME -> name
        SkillSort.RECENT -> compareByDescending<Skill> { lastWorked(it) ?: LocalDate.MIN }.then(name)
    }
    return skills
        .groupBy { it.category?.trim()?.ifEmpty { null } }
        .toList()
        .sortedWith(compareBy({ it.first == null }, { it.first?.lowercase() }))
        .map { (category, members) -> category to members.sortedWith(order) }
}

private fun Strings.skillSort(value: SkillSort): String = when (value) {
    SkillSort.LEVEL -> skillSortLevel
    SkillSort.NAME -> skillSortName
    SkillSort.RECENT -> skillSortRecent
}

/** The name of a category, which folds it away and brings it back. */
@Composable
private fun CategoryHeading(name: String, count: Int, folded: Boolean, onToggle: () -> Unit) {
    val shape = RoundedCornerShape(Radii.sm)
    Row(
        Modifier.heightIn(min = 28.dp).focusRing(shape).clickableRow(onClick = onToggle).padding(horizontal = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        QuestIcon(if (folded) Glyph.CHEVRON_RIGHT else Glyph.CHEVRON_DOWN, size = 11.dp, tint = theme.textFaint)
        Text(name, style = MaterialTheme.typography.titleSmall, color = theme.text, maxLines = 1)
        Text(count.toString(), style = MaterialTheme.typography.labelMedium, color = theme.textFaint)
    }
}

@Composable
private fun SkillRow(app: AppState, skill: Skill, growth: SkillGrowth?, first: Boolean) {
    val text = strings
    val menu: () -> List<MenuEntry> = {
        listOf(
            MenuItem(text.actionShowSkillQuests, Glyph.LIST) { app.showSkill(skill.id) },
            MenuItem(text.actionEdit, Glyph.PENCIL) { app.overlay = Overlay.SkillForm(skill.id) },
            MenuDivider,
            MenuItem(text.actionDeleteAsk, Glyph.TRASH, danger = true) { app.overlay = Overlay.Delete(skill.id) },
        )
    }
    CardRow(first, Modifier.contextMenu(menu), inset = 64.dp, height = 60.dp, onClick = { app.showSkill(skill.id) }) {
        LevelRing(skill.level, skill.progressToNextLevel, diameter = 36.dp, color = theme.skill(skill.id))
        Column(Modifier.weight(1f)) {
            Text(skill.name, style = MaterialTheme.typography.titleMedium, color = theme.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val worked = growth?.lastActive?.let { text.lastWorkedOn(it, app.today) } ?: text.skillNotStarted
            Text(
                listOf(worked, skill.notes.lineSequence().first()).filter(String::isNotBlank).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = theme.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val streak = growth?.currentStreakDays ?: 0
        if (streak > 1) Pill(text.daysCount(streak), color = theme.success, leading = Glyph.BOLT)
        Text(
            if (skill.totalXp == 0L) text.skillNoXp else text.xpProgress(skill.xpIntoLevel, skill.xpForNextLevel),
            style = MaterialTheme.typography.labelMedium,
            color = theme.textMuted,
            maxLines = 1,
        )
        MenuButton(Glyph.DOTS, text.actionMore, size = 26.dp, entries = menu)
    }
}

/**
 * Which skills the work goes to: each one's XP against that of the strongest
 * among them, so the shape says where the effort leans and not how much XP is
 * a lot. They keep their corners as they grow, being in order of name.
 */
@Composable
private fun BalancePanel(app: AppState, state: QuestsState, modifier: Modifier) {
    val text = strings
    val skills = remember(state.skills) { state.skills.values.sortedBy { it.name.lowercase() } }
    val chosen = app.radarSkills ?: remember(skills) { skills.sortedByDescending { it.totalXp }.take(RADAR_DEFAULT).map { it.id }.toSet() }
    val shown = skills.filter { it.id in chosen }
    Panel(
        text.skillsBalance,
        modifier,
        trailing = { if (skills.size > RADAR_MIN) ChooseSkills(skills, chosen, onChange = { app.radarSkills = it }) },
    ) {
        if (shown.size < RADAR_MIN) {
            Text(text.skillsBalanceNeedsMore, style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
            return@Panel
        }
        val most = shown.maxOf { it.totalXp }.coerceAtLeast(1)
        RadarChart(
            axes = shown.map {
                RadarAxis(it.name, it.totalXp.toFloat() / most, theme.skill(it.id), note = text.skillStanding(it.name, it.totalXp, it.level))
            },
            description = shown.joinToString { text.skillStanding(it.name, it.totalXp, it.level) },
            surface = theme.card,
        )
        Text(
            text.skillsBalanceCaption,
            style = MaterialTheme.typography.bodySmall,
            color = theme.textMuted,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = Space.sm),
        )
    }
}

@Composable
private fun ChooseSkills(skills: List<Skill>, chosen: Set<String>, onChange: (Set<String>) -> Unit) {
    val text = strings
    var open by remember { mutableStateOf(false) }
    Box {
        QuestButton(text.skillsChoose, onClick = { open = true }, compact = true, style = ButtonStyle.QUIET)
        PickerPopup(open, onDismiss = { open = false }) {
            PickerPanel(
                options = skills.map { PickerOption(it.id, it.name, ring = theme.skill(it.id)) },
                selected = chosen,
                onPick = { id -> onChange(if (id in chosen) chosen - id else chosen + id) },
                onDismiss = { open = false },
                searchPlaceholder = text.pickerSearchSkills,
                closeOnPick = false,
            )
        }
    }
}
