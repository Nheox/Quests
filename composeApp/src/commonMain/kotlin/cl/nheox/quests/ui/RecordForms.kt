package cl.nheox.quests.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.InventoryItem
import cl.nheox.quests.domain.Reward
import cl.nheox.quests.domain.Skill
import cl.nheox.quests.events.FieldPatch
import cl.nheox.quests.events.ItemFields
import cl.nheox.quests.events.RewardFields
import cl.nheox.quests.events.SkillFields
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.components.ButtonStyle
import cl.nheox.quests.ui.components.ChoiceChip
import cl.nheox.quests.ui.components.NumberField
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.QuestSwitch
import cl.nheox.quests.ui.components.QuestTextField
import cl.nheox.quests.ui.screens.Property
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/*
 * The dialogs in which a skill, a reward or something in the inventory is
 * added, changed and deleted. Each has a few fields and no more, so they are
 * asked for at once, over the page the thing belongs to.
 *
 * Nothing is written before the button at the foot, and then only the fields
 * that differ: writing one that does not would undo a change made to it on
 * another computer in the meantime.
 */

/** A skill to add, or [skill] to change. */
@Composable
internal fun SkillForm(app: AppState, state: QuestsState, skill: Skill?) {
    val text = strings
    var name by remember { mutableStateOf(skill?.name.orEmpty()) }
    var category by remember { mutableStateOf(skill?.category.orEmpty()) }
    var notes by remember { mutableStateOf(skill?.notes.orEmpty()) }
    val categories = remember(state.skills) {
        state.skills.values.mapNotNull { it.category?.trim()?.ifEmpty { null } }.distinct().sortedBy { it.lowercase() }
    }
    RecordForm(
        app = app,
        title = if (skill == null) text.actionNewSkill else text.editSkill,
        adding = skill == null,
        ready = name.isNotBlank(),
        write = {
            val grouped = category.trim().ifEmpty { null }
            if (skill == null) {
                app.store.createSkill(name, category = grouped, notes = notes.trim())
            } else {
                app.store.changeSkill(
                    skill.id,
                    FieldPatch().apply {
                        if (name.trim() != skill.name) set(SkillFields.NAME, name.trim())
                        if (grouped != skill.category) setStringOrNull(SkillFields.CATEGORY, grouped)
                        if (notes.trim() != skill.notes) set(SkillFields.NOTES, notes.trim())
                    },
                )
            }
        },
    ) { save ->
        NameField(name, onValueChange = { name = it }, onEnter = save)
        Property(text.fieldCategory) {
            QuestTextField(category, onValueChange = { category = it }, placeholder = text.categoryPlaceholder, onImeAction = save)
        }
        Categories(categories, chosen = category.trim(), onChoose = { category = if (category.trim() == it) "" else it })
        Property(text.notesPlaceholder, alignment = Alignment.Top) {
            QuestTextField(notes, onValueChange = { notes = it }, singleLine = false, minLines = 3, maxLines = 8)
        }
    }
}

/** The categories there are already, so that "Lab" and "lab work" do not end up as two. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Categories(categories: List<String>, chosen: String, onChoose: (String) -> Unit) {
    if (categories.isEmpty()) return
    Property("") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.xs), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            categories.forEach { ChoiceChip(it, selected = it == chosen, onClick = { onChoose(it) }) }
        }
    }
}

/** A reward to add, or [reward] to change. */
@Composable
internal fun RewardForm(app: AppState, reward: Reward?) {
    val text = strings
    var name by remember { mutableStateOf(reward?.name.orEmpty()) }
    var cost by remember { mutableStateOf<Int?>(reward?.cost ?: DEFAULT_COST) }
    var rise by remember { mutableStateOf(reward?.costIncrement?.takeIf { it > 0 }) }
    var every by remember { mutableIntStateOf(reward?.incrementEvery ?: 1) }
    var notes by remember { mutableStateOf(reward?.notes.orEmpty()) }
    RecordForm(
        app = app,
        title = if (reward == null) text.actionNewReward else text.editReward,
        adding = reward == null,
        ready = name.isNotBlank() && (cost ?: 0) > 0,
        write = {
            val price = cost ?: DEFAULT_COST
            // A rise says nothing without how often, so they are written, and cleared, together.
            val risesEvery = every.takeIf { rise != null }
            if (reward == null) {
                app.store.createReward(name, cost = price, notes = notes.trim(), costIncrement = rise, incrementEvery = risesEvery)
            } else {
                app.store.changeReward(
                    reward.id,
                    FieldPatch().apply {
                        if (name.trim() != reward.name) set(RewardFields.NAME, name.trim())
                        if (price != reward.cost) set(RewardFields.COST, price)
                        if (rise != reward.costIncrement) setIntOrNull(RewardFields.COST_INCREMENT, rise)
                        if (risesEvery != reward.incrementEvery) setIntOrNull(RewardFields.INCREMENT_EVERY, risesEvery)
                        if (notes.trim() != reward.notes) set(RewardFields.NOTES, notes.trim())
                    },
                )
            }
        },
    ) { save ->
        NameField(name, onValueChange = { name = it }, onEnter = save)
        Property(text.fieldCost) { NumberField(cost, onValueChange = { cost = it }, step = 5, minimum = 1, suffix = text.fieldPoints) }
        Property(text.fieldCostIncrement) { NumberField(rise, onValueChange = { rise = it }, step = 1, suffix = text.fieldPoints) }
        if (rise != null) {
            Property(text.fieldIncrementEvery) {
                NumberField(every, onValueChange = { every = it ?: 1 }, step = 1, minimum = 1, suffix = text.fieldClaims)
            }
        }
        Property(text.notesPlaceholder, alignment = Alignment.Top) {
            QuestTextField(notes, onValueChange = { notes = it }, singleLine = false, minLines = 2, maxLines = 6)
        }
    }
}

private const val DEFAULT_COST = 10

/** Something to put in the inventory, or [item] to change. */
@Composable
internal fun ItemForm(app: AppState, item: InventoryItem?) {
    val text = strings
    var name by remember { mutableStateOf(item?.name.orEmpty()) }
    var consumable by remember { mutableStateOf(item?.consumable ?: true) }
    var quantity by remember { mutableIntStateOf(item?.quantity ?: 1) }
    var notes by remember { mutableStateOf(item?.notes.orEmpty()) }
    RecordForm(
        app = app,
        title = if (item == null) text.actionNewItem else text.editItem,
        adding = item == null,
        ready = name.isNotBlank(),
        write = {
            if (item == null) {
                app.store.createItem(name, quantity = quantity, consumable = consumable, notes = notes.trim())
            } else {
                app.store.changeItem(
                    item.id,
                    FieldPatch().apply {
                        if (name.trim() != item.name) set(ItemFields.NAME, name.trim())
                        if (consumable != item.consumable) set(ItemFields.CONSUMABLE, consumable)
                        if (notes.trim() != item.notes) set(ItemFields.NOTES, notes.trim())
                    },
                )
                // Stock is kept as what came in and went out, so two computers can both use one and neither is lost.
                app.store.adjustItemStock(item.id, quantity - item.quantity)
            }
        },
    ) { save ->
        NameField(name, onValueChange = { name = it }, onEnter = save)
        Property(text.fieldConsumable) {
            QuestSwitch(consumable, onCheckedChange = { consumable = it })
            Text(
                if (consumable) text.consumableBody else text.keepsakeBody,
                style = MaterialTheme.typography.bodySmall,
                color = theme.textMuted,
                modifier = Modifier.padding(start = Space.sm),
            )
        }
        if (consumable) {
            Property(text.fieldQuantity) { NumberField(quantity, onValueChange = { quantity = it ?: 0 }, step = 1, placeholder = "0") }
        }
        Property(text.notesPlaceholder, alignment = Alignment.Top) {
            QuestTextField(notes, onValueChange = { notes = it }, singleLine = false, minLines = 2, maxLines = 6)
        }
    }
}

/**
 * What the three forms share: a title, the fields one under the other, and
 * the two buttons. Return in a field of one line does what the button does.
 */
@Composable
private fun RecordForm(
    app: AppState,
    title: String,
    adding: Boolean,
    ready: Boolean,
    write: () -> Unit,
    fields: @Composable ColumnScope.(save: () -> Unit) -> Unit,
) {
    val text = strings
    val close = { app.overlay = null }
    val save = {
        if (ready) {
            write()
            // What was typed stays when it could not be written.
            if (app.store.saved) close()
        }
    }
    DialogCard(FormWidth) {
        DialogTitle(title, onClose = close)
        Column(Modifier.padding(horizontal = Space.lg), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            fields(save)
            FolderTrouble(app.store)
        }
        DialogButtons {
            QuestButton(text.actionCancel, onClick = close)
            QuestButton(if (adding) text.actionAdd else text.actionSave, onClick = save, style = ButtonStyle.PRIMARY, enabled = ready)
        }
    }
}

/** The first field of every form, which has the keyboard as soon as it opens. */
@Composable
private fun NameField(value: String, onValueChange: (String) -> Unit, onEnter: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Property(strings.fieldName) {
        QuestTextField(value, onValueChange = onValueChange, modifier = Modifier.focusRequester(focus), onImeAction = onEnter)
    }
}

/**
 * "Delete “Cooking”?" The other things that are deleted here can be brought
 * back with one key, so they go at once. These cannot, so they are asked
 * about, with what goes along with them.
 */
@Composable
internal fun DeleteRecord(app: AppState, state: QuestsState, id: String) {
    val text = strings
    val skill = state.skills[id]
    val reward = state.rewards[id]
    val item = state.items[id]
    val close = { app.overlay = null }
    DialogCard(FormWidth) {
        DialogTitle(text.deleteAsk((skill?.name ?: reward?.name ?: item?.name).orEmpty()), onClose = close)
        Text(
            when {
                skill != null -> text.deleteSkillBody(skill.totalXp)
                reward != null -> text.deleteRewardBody
                else -> text.deleteItemBody
            },
            style = MaterialTheme.typography.bodyMedium,
            color = theme.textMuted,
            modifier = Modifier.padding(horizontal = Space.lg),
        )
        DialogButtons {
            QuestButton(text.actionCancel, onClick = close)
            QuestButton(
                text.actionDelete,
                style = ButtonStyle.DANGER,
                onClick = {
                    close()
                    when {
                        skill != null -> app.store.deleteSkill(id)
                        reward != null -> app.store.deleteReward(id)
                        item != null -> app.store.deleteItem(id)
                    }
                },
            )
        }
    }
}

/** The foot of a dialog: its buttons, at the right. */
@Composable
private fun DialogButtons(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(Space.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        Spacer(Modifier.weight(1f))
        content()
    }
}

private val FormWidth = 420.dp
