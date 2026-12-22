package cl.nheox.quests.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.Energy
import cl.nheox.quests.domain.Shop
import cl.nheox.quests.domain.Suggestion
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.charts.EnergyBar
import cl.nheox.quests.ui.components.ButtonStyle
import cl.nheox.quests.ui.components.ChoiceChip
import cl.nheox.quests.ui.components.DifficultyMeter
import cl.nheox.quests.ui.components.FearMark
import cl.nheox.quests.ui.components.IconAction
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.XpLabel
import cl.nheox.quests.ui.components.clickableRow
import cl.nheox.quests.ui.components.contextMenu
import cl.nheox.quests.ui.components.focusRing
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/**
 * "What now?" — the three quests that best fit the energy and the time there
 * is, each with the reason it was chosen.
 *
 * The reasons are not decoration. A suggester that cannot say why gets
 * second-guessed and then ignored; one that says "your energy is high enough
 * for the scary one" makes an argument that can be agreed with or not.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WhatNow(app: AppState, state: QuestsState, modifier: Modifier = Modifier, showEnergy: Boolean = true) {
    val text = strings
    val energy = app.energy(state)
    val suggestions = remember(state, energy, app.suggesterMinutes, app.suggesterSkip, app.today) { app.suggestions(state) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.md)) {
        if (showEnergy) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                Text(text.energy, style = MaterialTheme.typography.bodyMedium, color = theme.textMuted, modifier = Modifier.width(LabelWidth))
                EnergyBar(energy, Modifier.weight(1f))
                Text(text.energyBand(Energy.band(energy)), style = MaterialTheme.typography.labelMedium, color = theme.textMuted)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            Text(text.suggesterTime, style = MaterialTheme.typography.bodyMedium, color = theme.textMuted, modifier = Modifier.width(LabelWidth))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.xs), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Windows.forEach { minutes ->
                    ChoiceChip(text.durationShort(minutes), selected = app.suggesterMinutes == minutes, onClick = { app.suggesterMinutes = minutes })
                }
            }
        }
        if (suggestions.isEmpty()) {
            Text(text.suggesterNoCandidates, style = MaterialTheme.typography.bodyMedium, color = theme.textMuted)
        }
        suggestions.forEach { SuggestionCard(app, it) }

        // Only for someone who bought one: without it the picks are the best there are, and asking again changes nothing.
        val draw = state.items.values.firstOrNull { Shop.of(it) == Shop.FRESH_DRAW && it.quantity > 0 }
        if (draw != null && suggestions.isNotEmpty()) {
            QuestButton(
                text.useFreshDraw(draw.quantity),
                onClick = {
                    app.store.useItem(draw.id)
                    app.freshDraw(state)
                },
                glyph = Glyph.SHUFFLE,
                style = ButtonStyle.QUIET,
            )
        }
    }
}

private val LabelWidth = 48.dp

/** The gaps in a day people have to fill, in minutes. */
private val Windows = listOf(10, 30, 60, 120)

@Composable
private fun SuggestionCard(app: AppState, suggestion: Suggestion) {
    val text = strings
    val quest = suggestion.quest
    val menu = LocalQuestMenu.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(Radii.lg)
    Column(
        Modifier
            .fillMaxWidth()
            .background(theme.text.copy(alpha = if (hovered) 0.08f else 0.05f), shape)
            .focusRing(shape)
            .clickableRow(interaction = interaction) {
                app.overlay = null
                app.open(quest)
            }
            .contextMenu { menu(quest.id) }
            .padding(Space.md),
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            Text(
                quest.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = theme.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            XpLabel(quest.projectedXp())
        }
        if (suggestion.reasons.isNotEmpty()) {
            Text(
                suggestion.reasons.joinToString(" · ") { text.suggestionReason(it) }.replaceFirstChar(Char::uppercase),
                style = MaterialTheme.typography.bodySmall,
                color = theme.accent,
            )
        }
        Row(
            Modifier.padding(top = Space.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            quest.estimatedMinutes?.let { Text(text.durationShort(it), style = MaterialTheme.typography.labelMedium, color = theme.textMuted) }
            DifficultyMeter(quest.difficulty)
            FearMark(quest.fear)
            Spacer(Modifier.weight(1f))
            if (quest.dueDate != app.today) {
                IconAction(Glyph.SUN, text.actionMoveToToday, onClick = { app.moveToDay(listOf(quest.id), app.today) })
            }
            QuestButton(text.actionComplete, onClick = { app.complete(listOf(quest.id)) }, glyph = Glyph.CHECK, compact = true)
        }
    }
}
