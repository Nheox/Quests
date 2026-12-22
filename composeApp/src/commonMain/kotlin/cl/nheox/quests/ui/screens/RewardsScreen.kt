package cl.nheox.quests.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.Reward
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.Overlay
import cl.nheox.quests.ui.charts.ProgressBar
import cl.nheox.quests.ui.components.ButtonStyle
import cl.nheox.quests.ui.components.CardGrid
import cl.nheox.quests.ui.components.CatalogueCard
import cl.nheox.quests.ui.components.EmptyState
import cl.nheox.quests.ui.components.MenuDivider
import cl.nheox.quests.ui.components.MenuEntry
import cl.nheox.quests.ui.components.MenuItem
import cl.nheox.quests.ui.components.PointsBadge
import cl.nheox.quests.ui.components.Price
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.ScreenHeader
import cl.nheox.quests.ui.components.ScrollingPage
import cl.nheox.quests.ui.components.SectionHeading
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/**
 * The reward shelf: things to look forward to, paid for with what quests
 * earn. What there are points enough for comes before what is still being
 * saved up for, cheapest first in each, and one out of reach says how far.
 */
@Composable
public fun RewardsScreen(app: AppState, state: QuestsState, modifier: Modifier = Modifier) {
    val text = strings
    val points = state.profile.rewardPointBalance
    val (ready, saving) = remember(state.rewards, points) {
        state.rewards.values
            .sortedWith(compareBy({ it.currentCost }, { it.name.lowercase() }))
            .partition { points >= it.currentCost }
    }
    Column(modifier.fillMaxSize()) {
        ScreenHeader(text.navRewards, subtitle = text.rewardsSubtitle) {
            PointsBadge(points)
            QuestButton(
                text.actionNewReward,
                onClick = { app.overlay = Overlay.RewardForm() },
                glyph = Glyph.PLUS,
                style = ButtonStyle.PRIMARY,
                shortcut = "Ctrl+N",
            )
        }
        if (state.rewards.isEmpty()) {
            EmptyState(text.rewardsEmpty, glyph = Glyph.GIFT, hint = text.rewardsEmptyHint)
            return@Column
        }
        ScrollingPage(width = CatalogueWidth) {
            CatalogueSection(text.sectionReadyToClaim, ready) { reward, place -> RewardCard(app, reward, points, place) }
            CatalogueSection(text.sectionSavingUp, saving) { reward, place -> RewardCard(app, reward, points, place) }
        }
    }
}

@Composable
private fun RewardCard(app: AppState, reward: Reward, points: Int, modifier: Modifier) {
    val text = strings
    val cost = reward.currentCost
    val affordable = points >= cost
    val menu: () -> List<MenuEntry> = {
        listOf(
            MenuItem(text.actionEdit, Glyph.PENCIL) { app.overlay = Overlay.RewardForm(reward.id) },
            MenuDivider,
            MenuItem(text.actionDeleteAsk, Glyph.TRASH, danger = true) { app.overlay = Overlay.Delete(reward.id) },
        )
    }
    CatalogueCard(
        glyph = Glyph.GIFT,
        name = reward.name,
        description = listOf(reward.notes, text.rewardDescription(reward.claimCount, reward.costIncrement, reward.incrementEvery))
            .filter(String::isNotBlank)
            .joinToString("\n"),
        modifier = modifier,
        tint = theme.progression,
        menu = menu,
        between = {
            if (!affordable) {
                ProgressBar(points.toFloat() / cost, color = theme.accent)
                Text(text.morePointsNeeded(cost - points), style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
            }
        },
    ) {
        Price(cost, affordable)
        QuestButton(text.actionClaim, enabled = affordable, onClick = {
            if (!app.store.claimReward(reward.id)) app.notify(text.messageNotEnoughPoints)
        })
    }
}

/** One part of a catalogue under its name; nothing at all while there is nothing in it. */
@Composable
internal fun <T> ColumnScope.CatalogueSection(title: String, items: List<T>, card: @Composable (item: T, modifier: Modifier) -> Unit) {
    if (items.isEmpty()) return
    SectionHeading(title, Modifier.padding(bottom = Space.xs), count = items.size)
    CardGrid(items, Modifier.padding(bottom = Space.lg), card = card)
}

/** As wide as three or four cards. */
internal val CatalogueWidth = 1040.dp
