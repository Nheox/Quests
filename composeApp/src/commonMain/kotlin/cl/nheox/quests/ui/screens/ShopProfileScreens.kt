package cl.nheox.quests.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.Balance
import cl.nheox.quests.domain.ConsumableEffect
import cl.nheox.quests.domain.Shop
import cl.nheox.quests.domain.ShopItem
import cl.nheox.quests.domain.Stats
import cl.nheox.quests.events.FieldPatch
import cl.nheox.quests.events.ProfileFields
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.Avatar
import cl.nheox.quests.ui.Route
import cl.nheox.quests.ui.components.CatalogueHeader
import cl.nheox.quests.ui.components.CatalogueRow
import cl.nheox.quests.ui.components.CatalogueSection
import cl.nheox.quests.ui.components.HLine
import cl.nheox.quests.ui.components.PointsBadge
import cl.nheox.quests.ui.components.ProgressBar
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.QuestTextField
import cl.nheox.quests.ui.components.ReadingPageEnd
import cl.nheox.quests.ui.components.ReadingSection
import cl.nheox.quests.ui.components.ReadingWidth
import cl.nheox.quests.ui.components.SettingRow
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/** The glyph a shop item is drawn with, here and in the inventory. */
internal fun glyphOf(item: ShopItem): Glyph = when (item.effect) {
    is ConsumableEffect.EnergyNudge -> Glyph.BOLT
    is ConsumableEffect.PointMultiplier -> Glyph.COIN
    ConsumableEffect.Reroll -> Glyph.SHUFFLE
}

/**
 * The shop: where reward points buy things the app itself provides, as the
 * catalogue. Rewards are treats the user invents and claims in real life;
 * the shop sells effects inside the app, which go to the inventory until
 * they are used. None of them can buy XP (§5.7).
 */
@Composable
public fun ShopScreen(
    app: AppState,
    state: QuestsState,
    modifier: Modifier = Modifier,
) {
    val text = strings
    val balance = state.profile.rewardPointBalance
    val now = app.clock.now()
    val active = Shop.active(state.items.values, now)

    Column(modifier.fillMaxSize()) {
        CatalogueHeader(text.navShop, text.shopSubtitle) {
            PointsBadge(balance)
        }
        HLine()

        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = Space.xl),
            contentPadding = PaddingValues(bottom = Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            if (active.isNotEmpty()) {
                item(key = "active") { CatalogueSection(text.sectionActiveNow) }
                items(active, key = { "active-" + it.first.id }) { (item, until) ->
                    CatalogueRow(
                        glyph = glyphOf(item),
                        tint = theme.progression,
                        name = item.name,
                        description = item.description,
                        available = true,
                        price = null,
                        status = text.activeUntil(until.atZone(app.clock.zone()).toLocalTime()),
                        statusWarning = false,
                        action = {},
                    )
                }
            }
            item(key = "stock") { CatalogueSection(text.sectionForSale) }
            items(Shop.catalogue, key = { it.id }) { item ->
                val affordable = balance >= item.cost
                val owned = state.items.values.firstOrNull { it.icon == item.inventoryIcon }?.quantity ?: 0
                CatalogueRow(
                    glyph = glyphOf(item),
                    tint = theme.accent,
                    name = item.name,
                    description = item.description,
                    available = affordable,
                    price = text.pointsAmount(item.cost),
                    status = when {
                        !affordable -> text.morePointsNeeded(item.cost - balance)
                        owned > 0 -> text.youHave(owned)
                        else -> null
                    },
                    statusWarning = !affordable,
                    action = {
                        QuestButton(
                            text = text.actionBuy,
                            primary = affordable,
                            enabled = affordable,
                            compact = true,
                            onClick = {
                                if (app.store.buy(item)) {
                                    app.notify(text.boughtItem(item.name))
                                } else {
                                    app.notify(text.messageNotEnoughPoints)
                                }
                            },
                        )
                    },
                )
            }
        }
    }
}

/**
 * Who is playing: the name, the overall level, and the record so far, as a
 * reading page. A quiet page on purpose — the numbers here only ever grow,
 * so it is somewhere to look back from rather than a place to work.
 */
@Composable
public fun ProfileScreen(
    app: AppState,
    state: QuestsState,
    modifier: Modifier = Modifier,
) {
    val text = strings
    val profile = state.profile
    val summary = remember(state) { Stats.summarise(state, app.clock) }
    val level = Balance.levelForXp(state.totalXp)
    val into = state.totalXp - Balance.xpForLevel(level)
    val span = Balance.xpForLevel(level + 1) - Balance.xpForLevel(level)
    var name by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    val shown = profile.displayName.ifBlank { app.store.deviceId }

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().height(Space.toolbarHeight).padding(horizontal = Space.xl),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text.navProfile, style = MaterialTheme.typography.headlineSmall, color = theme.text)
        }
        HLine()

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Space.xl)) {
            Column(Modifier.widthIn(max = ReadingWidth)) {
                Spacer(Modifier.height(Space.xl))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.lg)) {
                    Avatar(shown, size = 72.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                        Text(shown, style = MaterialTheme.typography.headlineSmall, color = theme.text, fontWeight = FontWeight.SemiBold)
                        Text(
                            text.levelShort(level) + " · " + text.xpAmount(state.totalXp.toInt()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.progression,
                        )
                        ProgressBar(if (span > 0) into.toFloat() / span else 0f, modifier = Modifier.width(260.dp))
                        Text(
                            text.xpUntilLevel(span - into, level + 1),
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textFaint,
                        )
                    }
                }

                ReadingSection(text.profileYou)
                SettingRow(text.profileName, text.profileNameBody) {
                    QuestTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = app.store.deviceId,
                        onFocusChange = { focused ->
                            app.typing = focused
                            if (!focused && name.trim() != profile.displayName) {
                                app.store.changeProfile(FieldPatch().set(ProfileFields.DISPLAY_NAME, name.trim()))
                            }
                        },
                        onImeAction = {
                            app.store.changeProfile(FieldPatch().set(ProfileFields.DISPLAY_NAME, name.trim()))
                        },
                        modifier = Modifier.width(240.dp),
                    )
                }

                ReadingSection(text.profileRecord)
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    StatTile(text.statCompleted, summary.completedCount.toString(), Modifier.weight(1f))
                    StatTile(text.statFailed, summary.failedCount.toString(), Modifier.weight(1f))
                    StatTile(text.statThisWeek, summary.completedLast7Days.toString(), Modifier.weight(1f))
                    StatTile(text.statSkills, state.skills.size.toString(), Modifier.weight(1f))
                }
                Spacer(Modifier.height(Space.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    StatTile(text.statPoints, profile.rewardPointBalance.toString(), Modifier.weight(1f))
                    StatTile(text.statClaimed, state.claims.size.toString(), Modifier.weight(1f))
                    val best = summary.skills.maxOfOrNull { it.longestStreakDays } ?: 0
                    StatTile(text.statBestStreak, text.daysCount(best), Modifier.weight(1f))
                    StatTile(text.statOpen, summary.openCount.toString(), Modifier.weight(1f))
                }
                Spacer(Modifier.height(Space.lg))
                QuestButton(text.actionSeeInsight, compact = true, glyph = Glyph.CHART, onClick = { app.go(Route.Insight) })
                ReadingPageEnd()
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(theme.card, RoundedCornerShape(Radii.lg))
            .padding(Space.md),
        verticalArrangement = Arrangement.spacedBy(Space.xxs),
    ) {
        Text(
            value,
            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
            color = theme.text,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Text(label, style = MaterialTheme.typography.labelMedium, color = theme.textMuted, maxLines = 1)
    }
}
