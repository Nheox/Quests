package cl.nheox.quests

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.MenuScope
import cl.nheox.quests.domain.Energy
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.domain.Views
import cl.nheox.quests.i18n.Strings
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState

/**
 * The menu-bar (or tray) menu: a small dashboard rather than a way to
 * reopen the window (§7.4).
 *
 * From the top: how today is going, what to do next for the energy left —
 * the same suggestions as What now?, so the menu and the app never disagree
 * — anything late, then the ways in. Each quest opens a submenu to finish it
 * or open it, so the usual thing takes two clicks and no window.
 *
 * It is the system's own menu, drawn by the system, so it looks at home
 * beside every other app's; its information lines are disabled items, the
 * way the system's own status menus show what is not a command.
 */
@Composable
internal fun MenuScope.TrayMenu(
    app: AppState,
    state: QuestsState,
    text: Strings,
    shell: Shell,
    onQuit: () -> Unit,
) {
    val clock = app.clock
    val today = clock.today()
    val open = Views.filter(QuestView.TODAY, state.quests.values, clock)
    val done = state.quests.values.count { quest ->
        quest.isDone && quest.completedAt?.atZone(clock.zone())?.toLocalDate() == today
    }
    val energy = app.energy(state)
    val overdue = Views.filter(QuestView.OVERDUE, state.quests.values, clock)
        .sortedBy { it.dueDate }

    fun openQuest(quest: Quest) {
        app.goToView(Views.home(quest, clock))
        app.selectedId = quest.id
        shell.showMain()
    }

    Item(text.trayToday(done, done + open.size), enabled = false, onClick = {})
    Item(
        text.trayEnergy(energy, text.energyBand(Energy.band(energy)), state.profile.rewardPointBalance),
        enabled = false,
        onClick = {},
    )
    Separator()

    val picks = app.suggestions(state)
    if (picks.isEmpty()) {
        Item(text.trayNothingToSuggest, enabled = false, onClick = {})
    } else {
        Item(text.trayNextUp, enabled = false, onClick = {})
        picks.forEach { pick ->
            QuestMenu(pick.quest, text, onOpen = { openQuest(pick.quest) }, app = app)
        }
    }

    if (overdue.isNotEmpty()) {
        Separator()
        Menu(text.trayOverdue(overdue.size)) {
            overdue.take(MaxListed).forEach { quest ->
                QuestMenu(quest, text, onOpen = { openQuest(quest) }, app = app)
            }
            if (overdue.size > MaxListed) {
                Separator()
                Item(text.moreCount(overdue.size - MaxListed), onClick = {
                    app.goToView(QuestView.TODAY)
                    shell.showMain()
                })
            }
        }
    }

    Separator()
    Item(text.trayNewQuest, onClick = { shell.showCapture() })
    Item(text.actionWhatNow, onClick = {
        shell.showMain()
        app.openSuggester()
    })
    Item(text.trayOpen, onClick = { shell.showMain() })
    Separator()
    Item(text.trayQuit, onClick = onQuit)
}

/** One quest as a submenu: finish it here, or open it in the app. */
@Composable
private fun MenuScope.QuestMenu(quest: Quest, text: Strings, onOpen: () -> Unit, app: AppState) {
    Menu(trim(quest.title)) {
        Item(text.actionComplete, onClick = { app.store.completeQuest(quest.id) })
        Item(text.actionMarkWorked, onClick = { app.store.markWorked(quest.id) })
        Separator()
        Item(text.trayOpenQuest, onClick = onOpen)
    }
}

/** Menu rows have no ellipsis of their own; a long title would stretch the whole menu. */
private fun trim(title: String): String = if (title.length <= MaxTitle) title else title.take(MaxTitle - 1).trimEnd() + "…"

private const val MaxTitle = 44
private const val MaxListed = 8
