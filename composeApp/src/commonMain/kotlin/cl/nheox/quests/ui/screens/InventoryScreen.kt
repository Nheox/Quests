package cl.nheox.quests.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import cl.nheox.quests.domain.ConsumableEffect
import cl.nheox.quests.domain.InventoryItem
import cl.nheox.quests.domain.Shop
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.Overlay
import cl.nheox.quests.ui.Route
import cl.nheox.quests.ui.components.ButtonStyle
import cl.nheox.quests.ui.components.CatalogueCard
import cl.nheox.quests.ui.components.EmptyState
import cl.nheox.quests.ui.components.MenuDivider
import cl.nheox.quests.ui.components.MenuEntry
import cl.nheox.quests.ui.components.MenuItem
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.ScreenHeader
import cl.nheox.quests.ui.components.ScrollingPage
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/**
 * The inventory: things that are had, rather than things to do. What runs out
 * as it is used comes before what stays.
 */
@Composable
public fun InventoryScreen(app: AppState, state: QuestsState, modifier: Modifier = Modifier) {
    val text = strings
    val (consumables, keepsakes) = remember(state.items) {
        state.items.values.sortedBy { it.name.lowercase() }.partition { it.consumable }
    }
    Column(modifier.fillMaxSize()) {
        ScreenHeader(text.navInventory, subtitle = text.inventorySubtitle) {
            QuestButton(
                text.actionNewItem,
                onClick = { app.overlay = Overlay.ItemForm() },
                glyph = Glyph.PLUS,
                style = ButtonStyle.PRIMARY,
                shortcut = "Ctrl+N",
            )
        }
        if (state.items.isEmpty()) {
            EmptyState(text.inventoryEmpty, glyph = Glyph.BOX, hint = text.inventoryEmptyHint) {
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    QuestButton(text.actionGoToShop, onClick = { app.go(Route.Shop) }, glyph = Glyph.BAG)
                }
            }
            return@Column
        }
        ScrollingPage(width = CatalogueWidth) {
            CatalogueSection(text.sectionConsumables, consumables) { item, place -> ItemCard(app, state, item, place) }
            CatalogueSection(text.sectionKeepsakes, keepsakes) { item, place -> ItemCard(app, state, item, place) }
        }
    }
}

@Composable
private fun ItemCard(app: AppState, state: QuestsState, item: InventoryItem, modifier: Modifier) {
    val text = strings
    // What the shop sells is what the shop says it is: there is nothing to change about it, and buying is the way to have more.
    val bought = Shop.of(item)
    val usable = !item.consumable || item.quantity > 0
    val menu: () -> List<MenuEntry> = {
        listOfNotNull(
            if (bought == null) MenuItem(text.actionEdit, Glyph.PENCIL) { app.overlay = Overlay.ItemForm(item.id) } else null,
            if (bought == null && item.consumable) MenuItem(text.actionRestock, Glyph.PLUS) { app.store.adjustItemStock(item.id, 1) } else null,
            if (bought != null) MenuItem(text.actionGoToShop, Glyph.BAG) { app.go(Route.Shop) } else null,
            MenuDivider,
            MenuItem(text.actionDeleteAsk, Glyph.TRASH, danger = true) { app.overlay = Overlay.Delete(item.id) },
        )
    }
    CatalogueCard(
        glyph = bought?.let(::glyphOf) ?: Glyph.BOX,
        name = item.name,
        description = bought?.description ?: item.notes,
        modifier = modifier,
        dimmed = !usable,
        menu = menu,
    ) {
        Text(
            when {
                !item.consumable -> ""
                item.quantity == 0 -> text.itemOutOfStock
                else -> text.itemsLeft(item.quantity)
            },
            style = MaterialTheme.typography.labelLarge,
            color = if (usable) theme.text else theme.textMuted,
            modifier = Modifier.weight(1f),
        )
        QuestButton(text.actionUse, enabled = usable, onClick = {
            app.store.useItem(item.id)
            when (bought?.effect) {
                ConsumableEffect.Reroll -> {
                    app.openSuggester()
                    app.freshDraw(state)
                }
                null -> Unit
                else -> app.confirm(text.itemWorking(item.name))
            }
        })
    }
}
