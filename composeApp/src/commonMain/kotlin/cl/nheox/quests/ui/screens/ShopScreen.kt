package cl.nheox.quests.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import cl.nheox.quests.domain.ConsumableEffect
import cl.nheox.quests.domain.Shop
import cl.nheox.quests.domain.ShopItem
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.charts.ProgressBar
import cl.nheox.quests.ui.components.CatalogueCard
import cl.nheox.quests.ui.components.Pill
import cl.nheox.quests.ui.components.PointsBadge
import cl.nheox.quests.ui.components.Price
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.ScreenHeader
import cl.nheox.quests.ui.components.ScrollingPage
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme
import java.time.Instant

/** What a shop item is drawn with, here and in the inventory. */
internal fun glyphOf(item: ShopItem): Glyph = when (item.effect) {
    is ConsumableEffect.EnergyNudge -> Glyph.BOLT
    is ConsumableEffect.PointMultiplier -> Glyph.COIN
    ConsumableEffect.Reroll -> Glyph.SHUFFLE
}

/**
 * The shop, where points buy what the app itself provides. Rewards are treats
 * the user thinks of and claims in the world; these are effects inside the
 * app, which wait in the inventory until they are used. None of them can buy
 * XP (§5.7).
 */
@Composable
public fun ShopScreen(app: AppState, state: QuestsState, modifier: Modifier = Modifier) {
    val text = strings
    val points = state.profile.rewardPointBalance
    val active = remember(state.items, app.now) { Shop.active(state.items.values, app.clock.now()) }
    Column(modifier.fillMaxSize()) {
        ScreenHeader(text.navShop, subtitle = text.shopSubtitle) { PointsBadge(points) }
        ScrollingPage(width = CatalogueWidth) {
            CatalogueSection(text.sectionActiveNow, active) { (item, until), place -> ActiveCard(app, item, until, place) }
            CatalogueSection(text.sectionForSale, Shop.catalogue) { item, place ->
                ForSaleCard(app, item, points, owned = state.items.values.firstOrNull { it.icon == item.inventoryIcon }?.quantity ?: 0, place)
            }
        }
    }
}

@Composable
private fun ActiveCard(app: AppState, item: ShopItem, until: Instant, modifier: Modifier) {
    CatalogueCard(glyphOf(item), item.name, item.description, modifier, tint = theme.success) {
        Pill(strings.activeUntil(until.atZone(app.clock.zone()).toLocalTime()), color = theme.success, leading = Glyph.CLOCK)
    }
}

@Composable
private fun ForSaleCard(app: AppState, item: ShopItem, points: Int, owned: Int, modifier: Modifier) {
    val text = strings
    val affordable = points >= item.cost
    CatalogueCard(
        glyph = glyphOf(item),
        name = item.name,
        description = item.description,
        modifier = modifier,
        between = {
            if (!affordable) {
                ProgressBar(points.toFloat() / item.cost, color = theme.accent)
                Text(text.morePointsNeeded(item.cost - points), style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
            } else if (owned > 0) {
                Text(text.youHave(owned), style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
            }
        },
    ) {
        Price(item.cost, affordable)
        QuestButton(text.actionBuy, enabled = affordable, onClick = {
            if (app.store.buy(item)) app.confirm(text.boughtItem(item.name)) else app.notify(text.messageNotEnoughPoints)
        })
    }
}
