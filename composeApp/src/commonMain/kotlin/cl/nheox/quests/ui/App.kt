package cl.nheox.quests.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.onPreviewKeyEvent
import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.i18n.Translations
import cl.nheox.quests.ui.components.FloatingAddButton
import cl.nheox.quests.ui.components.VLine
import cl.nheox.quests.ui.screens.InsightScreen
import cl.nheox.quests.ui.screens.InventoryScreen
import cl.nheox.quests.ui.screens.NewQuestPane
import cl.nheox.quests.ui.screens.PlanScreen
import cl.nheox.quests.ui.screens.QuestEditorPane
import cl.nheox.quests.ui.screens.QuestListScreen
import cl.nheox.quests.ui.screens.RewardsScreen
import cl.nheox.quests.ui.screens.ScratchpadScreen
import cl.nheox.quests.ui.screens.SettingsScreen
import cl.nheox.quests.ui.screens.ShopScreen
import cl.nheox.quests.ui.screens.ProfileScreen
import cl.nheox.quests.ui.screens.SkillsScreen
import cl.nheox.quests.ui.screens.StandingScreen
import cl.nheox.quests.ui.theme.Motion
import cl.nheox.quests.ui.theme.QuestsTheme
import cl.nheox.quests.ui.theme.Space
import androidx.compose.foundation.layout.padding
import cl.nheox.quests.ui.theme.theme

/**
 * The whole window.
 *
 * Three columns: the rail, the list, and the editor. The editor is a pane
 * rather than a dialog so that editing never hides the list — on a desktop
 * there is room for both, and a modal editor is how a phone app behaves in a
 * big window, which is the thing this app exists to stop doing.
 */
@Composable
public fun QuestsApp(
    app: AppState,
    actions: AppActions,
    darkTheme: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val state by app.store.state.collectAsState()
    val undoable by app.store.undoable.collectAsState()
    val levelUps by app.store.levelUps.collectAsState()
    val strings = remember(state.settings.language) { Translations.of(state.settings.language) }
    val keyboardFocus = remember { FocusRequester() }

    QuestsTheme(dark = darkTheme, strings = strings, clock = app.clock) {
        // The whole window is one key handler. Compose routes a preview key
        // event to the focused subtree first, so a text field still wins for
        // ordinary typing, and `app.typing` suppresses the bare-letter commands.
        Box(
            modifier
                .fillMaxSize()
                .background(theme.background)
                .focusRequester(keyboardFocus)
                .focusable()
                .onPreviewKeyEvent { event -> Shortcuts.handle(event, app, state, actions) },
        ) {
            Row(Modifier.fillMaxSize()) {
                NavRail(app, state)
                VLine()

                Box(Modifier.weight(1f)) {
                    ViewTransition(app.route) { route ->
                        when (route) {
                            Route.Standing -> StandingScreen(app, state, onQuickAdd = actions.quickAdd)
                            is Route.Quests -> if (route.view == QuestView.PLAN) {
                                PlanScreen(app, state)
                            } else {
                                QuestListScreen(
                                    app = app,
                                    state = state,
                                    quests = app.visibleQuests(state),
                                )
                            }

                            Route.Skills -> SkillsScreen(app, state)
                            Route.Rewards -> RewardsScreen(app, state)
                            Route.Inventory -> InventoryScreen(app, state)
                            Route.Shop -> ShopScreen(app, state)
                            Route.Profile -> ProfileScreen(app, state)
                            Route.Scratchpad -> ScratchpadScreen(app, state, onCopy = actions.copyText)
                            Route.Insight -> InsightScreen(app, state)
                            Route.Settings -> SettingsScreen(
                                app = app,
                                state = state,
                                onExportNow = actions.exportNow,
                                onInstallHotkey = actions.installHotkey,
                                onOpenFolder = actions.openFolder,
                                onChooseFolder = actions.chooseFolder,
                                onCompact = actions.compact,
                                openAtLogin = actions.openAtLogin,
                                setOpenAtLogin = actions.setOpenAtLogin,
                            )
                        }
                    }

                    // The same "+" in the same corner of every screen that
                    // has something to add, adding whatever that screen holds.
                    // Lists of finished quests, and pages with nothing to
                    // create, go without.
                    addAction(app, strings)?.let { (label, shortcut, onAdd) ->
                        FloatingAddButton(
                            description = label,
                            shortcut = shortcut,
                            onClick = onAdd,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(Space.xl),
                        )
                    }
                }

                // The detail column only takes its place when there is
                // something in it: a quest, or one being started.
                if (app.route is Route.Quests && (app.quickAddOpen || app.selectedId != null)) {
                    VLine()
                    if (app.quickAddOpen) {
                        NewQuestPane(app, state)
                    } else {
                        QuestEditorPane(app, state, actions)
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = app.manualOpen,
                    enter = androidx.compose.animation.expandHorizontally(Motion.tween(Motion.MEDIUM), expandFrom = Alignment.Start) +
                        androidx.compose.animation.fadeIn(Motion.tween(Motion.MEDIUM)),
                    exit = androidx.compose.animation.shrinkHorizontally(Motion.tween(Motion.MEDIUM), shrinkTowards = Alignment.Start) +
                        androidx.compose.animation.fadeOut(Motion.tween(Motion.SHORT)),
                ) {
                    Row {
                        VLine()
                        ManualPanel(app)
                    }
                }
            }

            Column(Modifier.align(Alignment.BottomStart)) {
                LevelUpBar(levelUps, onDismiss = { app.store.consumeLevelUps() })
                MessageBar(app.message, onDismiss = { app.dismissMessage() })
                UndoBar(
                    undoable = undoable,
                    onUndo = { app.store.undo() },
                    onDismiss = { app.store.clearUndo() },
                )
            }

            when (val overlay = app.overlay) {
                null -> Unit
                Overlay.CommandPalette -> CommandPaletteOverlay(app, state, actions)
                Overlay.Suggester -> SuggesterOverlay(app, state)
                is Overlay.Reschedule -> RescheduleOverlay(app, state, overlay.questIds)
                is Overlay.SkillPicker -> SkillPickerOverlay(app, state, overlay.questIds)
                is Overlay.MoveUnder -> MoveUnderOverlay(app, state, overlay.questIds)
            }
        }

        // Without this the window opens with nothing focused, and the first
        // keystroke is swallowed establishing focus instead of doing something.
        LaunchedEffect(Unit) {
            keyboardFocus.requestFocus()
        }

        // Focus has to come *back* when an overlay closes. An overlay's text
        // field takes focus away from this Box, and when the overlay leaves the
        // composition the focus goes nowhere — so the root stops receiving key
        // events and every shortcut silently stops working until something is
        // clicked. Re-requesting it is the whole of "keyboard first" surviving
        // contact with a dialog.
        LaunchedEffect(app.overlay, app.quickAddOpen, app.searchOpen) {
            if (app.overlay == null && !app.quickAddOpen && !app.searchOpen) {
                app.typing = false
                keyboardFocus.requestFocus()
            }
        }
    }
}

/** What the floating "+" adds on the current screen, or null where it has nothing to add. */
private fun addAction(app: AppState, text: cl.nheox.quests.i18n.Strings): Triple<String, String, () -> Unit>? {
    val newQuest = Triple(text.actionNewQuest, "Ctrl+N", { app.openQuickAdd() })
    val newHere: (String) -> Triple<String, String, () -> Unit> = { label -> Triple(label, "Ctrl+N", { app.adding = true }) }
    return when (val route = app.route) {
        is Route.Quests -> newQuest.takeIf { route.view != QuestView.COMPLETED && route.view != QuestView.FAILED }
        Route.Standing -> newQuest
        Route.Skills -> newHere(text.actionNewSkill)
        Route.Rewards -> newHere(text.actionNewReward)
        Route.Inventory -> newHere(text.actionNewItem)
        Route.Scratchpad -> newHere(text.actionNewNote)
        Route.Shop, Route.Profile, Route.Insight, Route.Settings -> null
    }
}

/**
 * Switching views fades the new one in (§7.6: 220 ms, the one easing curve)
 * rather than swapping it in on a single frame.
 *
 * The outgoing view is not kept on screen to cross-fade against, because
 * screens read the live app state: during the fade it would already be showing
 * the new view's content under the old view's frame. Keying on the route also
 * gives every view a fresh start, scrolled to the top, instead of inheriting
 * the scroll position of whichever list was open before.
 */
@Composable
private fun ViewTransition(route: Route, content: @Composable (Route) -> Unit) {
    key(route) {
        val alpha = remember { Animatable(0f) }
        LaunchedEffect(Unit) { alpha.animateTo(1f, Motion.tween(Motion.MEDIUM)) }
        Box(Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha.value }) {
            content(route)
        }
    }
}
