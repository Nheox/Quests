package cl.nheox.quests.domain

import java.time.Duration
import java.time.Instant

/**
 * What a shop item does when it is used (§5.7). None of them touches XP:
 * XP is the record of what was done, and a record that can be bought is not
 * a record.
 */
public sealed interface ConsumableEffect {
    /** Adds to energy for a while: a hint to the suggester, not a record. */
    public data class EnergyNudge(val delta: Int, val minutes: Int) : ConsumableEffect

    /** Multiplies the reward points of quests completed for a while. */
    public data class PointMultiplier(val factor: Int, val minutes: Int) : ConsumableEffect

    /** A fresh set of "What now?" suggestions. */
    public data object Reroll : ConsumableEffect
}

/** Something the shop sells for reward points. Built in, so it needs no event to exist. */
public data class ShopItem(
    val id: String,
    val name: String,
    val description: String,
    val cost: Int,
    val effect: ConsumableEffect,
) {
    /** How the inventory recognises a bought item as this one. */
    public val inventoryIcon: String get() = ICON_PREFIX + id

    public companion object {
        public const val ICON_PREFIX: String = "shop:"
    }
}

/**
 * The shop's stock and the effects of what has been used.
 *
 * Prices are set against §5.5: a moderate half-hour quest pays about 3
 * points, so a coffee is a few quests' worth and the booster a good day's.
 */
public object Shop {
    public val COFFEE: ShopItem = ShopItem(
        id = "coffee",
        name = "Coffee",
        description = "Energy +20 for two hours, so the suggester offers something bolder.",
        cost = 12,
        effect = ConsumableEffect.EnergyNudge(delta = 20, minutes = 120),
    )

    public val BOOSTER: ShopItem = ShopItem(
        id = "booster",
        name = "Point booster",
        description = "Double reward points for two hours. XP is never affected.",
        cost = 40,
        effect = ConsumableEffect.PointMultiplier(factor = 2, minutes = 120),
    )

    public val FRESH_DRAW: ShopItem = ShopItem(
        id = "fresh-draw",
        name = "Fresh draw",
        description = "Three new suggestions from What now?, chosen afresh.",
        cost = 5,
        effect = ConsumableEffect.Reroll,
    )

    public val catalogue: List<ShopItem> = listOf(COFFEE, BOOSTER, FRESH_DRAW)

    /** The shop item an inventory item was bought as, if it was bought. */
    public fun of(item: InventoryItem): ShopItem? =
        item.icon.removePrefix(ShopItem.ICON_PREFIX)
            .takeIf { item.icon.startsWith(ShopItem.ICON_PREFIX) }
            ?.let { id -> catalogue.firstOrNull { it.id == id } }

    /** When an item's effect, used at [usedAt], runs out; null for an effect with no duration. */
    public fun activeUntil(item: ShopItem, usedAt: Instant): Instant? = when (val effect = item.effect) {
        is ConsumableEffect.EnergyNudge -> usedAt.plus(Duration.ofMinutes(effect.minutes.toLong()))
        is ConsumableEffect.PointMultiplier -> usedAt.plus(Duration.ofMinutes(effect.minutes.toLong()))
        ConsumableEffect.Reroll -> null
    }

    /** Items whose timed effect is still running at [now], with when each ends. */
    public fun active(items: Collection<InventoryItem>, now: Instant): List<Pair<ShopItem, Instant>> =
        items.mapNotNull { item ->
            val shopItem = of(item) ?: return@mapNotNull null
            val used = item.lastUsedAt ?: return@mapNotNull null
            val until = activeUntil(shopItem, used) ?: return@mapNotNull null
            if (now.isBefore(until) && !now.isBefore(used)) shopItem to until else null
        }

    /** The energy added by whatever is active. */
    public fun energyBonus(items: Collection<InventoryItem>, now: Instant): Int =
        active(items, now).sumOf { (item, _) -> (item.effect as? ConsumableEffect.EnergyNudge)?.delta ?: 0 }

    /** What completed quests' points are multiplied by right now. */
    public fun pointFactor(items: Collection<InventoryItem>, now: Instant): Int =
        active(items, now).maxOfOrNull { (item, _) -> (item.effect as? ConsumableEffect.PointMultiplier)?.factor ?: 1 } ?: 1
}
