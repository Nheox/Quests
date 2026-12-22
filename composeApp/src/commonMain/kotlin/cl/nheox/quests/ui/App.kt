package cl.nheox.quests.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import cl.nheox.quests.i18n.Translations
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.components.ContextMenuHost
import cl.nheox.quests.ui.components.ContextMenus
import cl.nheox.quests.ui.components.IconAction
import cl.nheox.quests.ui.components.LocalContextMenus
import cl.nheox.quests.ui.components.FocusArea
import cl.nheox.quests.ui.components.FocusOrigin
import cl.nheox.quests.ui.components.LocalTypingFocus
import cl.nheox.quests.ui.components.VLine
import cl.nheox.quests.ui.components.settled
import cl.nheox.quests.ui.planner.PlanDragGhost
import cl.nheox.quests.ui.planner.PlanTray
import cl.nheox.quests.ui.screens.InsightScreen
import cl.nheox.quests.ui.screens.InventoryScreen
import cl.nheox.quests.ui.screens.NewQuestPane
import cl.nheox.quests.ui.screens.ProfileScreen
import cl.nheox.quests.ui.screens.QuestInspector
import cl.nheox.quests.ui.screens.QuestsScreen
import cl.nheox.quests.ui.screens.RewardsScreen
import cl.nheox.quests.ui.screens.ScratchpadScreen
import cl.nheox.quests.ui.screens.SelectionBar
import cl.nheox.quests.ui.screens.SettingsScreen
import cl.nheox.quests.ui.screens.ShopScreen
import cl.nheox.quests.ui.screens.SideSummary
import cl.nheox.quests.ui.screens.SkillsScreen
import cl.nheox.quests.ui.screens.StandingScreen
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Motion
import cl.nheox.quests.ui.theme.QuestsTheme
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme
import kotlinx.coroutines.delay

/**
 * The whole window.
 *
 * Three columns: where to go, what is there, and the details of whatever is
 * chosen. The details are a column rather than a dialog, so that editing never
 * hides the list. On a desktop there is room for both, and a modal editor is
 * how a phone app behaves in a big window, which is the thing this app exists
 * to stop doing.
 */
@Composable
public fun QuestsApp(
    app: AppState,
    actions: AppActions,
    darkTheme: Boolean = true,
    modifier: Modifier = Modifier,
    chrome: WindowChrome = WindowChrome(),
) {
    val state by app.store.state.collectAsState()
    val text = remember(state.settings.language) { Translations.of(state.settings.language) }
    val commands = remember(app, state, actions, text) { Commands(app, state, actions, text) }
    val current by rememberUpdatedState(commands)
    val questMenu = remember(app) { { id: String -> current.questMenu(app.targets(id)) } }
    val menus = remember { ContextMenus() }

    // Keeps "today" true in a window left open past midnight.
    LaunchedEffect(app) {
        while (true) {
            delay(MINUTE - app.clock.nowMillis() % MINUTE)
            app.tick()
        }
    }

    QuestsTheme(dark = darkTheme, strings = text, clock = app.clock) {
        CompositionLocalProvider(
            LocalTypingFocus provides app.typingFocus,
            LocalContextMenus provides menus,
            LocalQuestMenu provides questMenu,
            LocalWindowChrome provides chrome.copy(leading = if (app.sidebarBeside) 0.dp else SidebarButtonRoom),
        ) {
            KeyboardHome(app, state, commands, modifier.fillMaxSize().background(theme.background)) {
                Columns(app, state, commands, actions)
                Overlays(app, state, commands)
                PlanDragGhost(app.planner.drag)
                ContextMenuHost(menus)
            }
        }
    }
}

private const val MINUTE = 60_000L
private val SidebarButtonRoom = 36.dp

/**
 * Where the keyboard is when nothing else has it.
 *
 * Every key passes through here on its way to whatever has the focus and again
 * on its way back, so shortcuts work wherever the focus is. When what had it
 * goes away — a closed dialog, a button on a quest that was just finished —
 * the focus would go nowhere and every key with it, so it comes back here.
 */
@Composable
private fun KeyboardHome(
    app: AppState,
    state: QuestsState,
    commands: Commands,
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val home = remember { FocusRequester() }
    var lost by remember { mutableStateOf(true) }
    LaunchedEffect(lost) {
        if (lost) home.requestFocus()
    }
    val origin = remember { FocusOrigin() }
    val held = remember { HeldKey() }
    // A key let go in another window is not heard here.
    val inFront = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(inFront) { held.forget() }
    FocusArea(
        modifier
            .onPreviewKeyEvent {
                held.hear(it)
                Shortcuts.before(it, app, state, commands, held.repeating, origin.clicked)
            }
            .onKeyEvent { Shortcuts.after(it, app, state, commands, held.repeating) }
            .onFocusChanged { lost = !it.hasFocus }
            .focusRequester(home)
            .focusable(),
        origin,
        content,
    )
}

@Composable
private fun Columns(app: AppState, state: QuestsState, commands: Commands, actions: AppActions) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // With room to spare the manual has a column of its own. Without it,
        // it takes the place of the details rather than squeezing the page.
        val roomForManual = maxWidth >= 1560.dp
        val roomForSummary = maxWidth >= 1160.dp
        // From here on the week keeps three days side by side with it.
        val roomForSidebar = maxWidth >= 1104.dp
        LaunchedEffect(roomForSidebar) { app.fitSidebar(roomForSidebar) }
        Row(Modifier.fillMaxSize()) {
            if (app.sidebarBeside) {
                Sidebar(app, state)
                VLine()
            }
            Box(Modifier.weight(1f).fillMaxHeight()) {
                // The lists of quests are one page, so moving between them
                // keeps the bar at the top, and the search being typed in it.
                Arriving(if (app.route is Route.Quests) Route.Planner else app.route) { Page(app, state, commands, actions) }
                if (!app.sidebarBeside) SidebarButton(app)
                Column(
                    Modifier.align(Alignment.BottomCenter).padding(Space.lg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Space.sm),
                ) {
                    Toasts(app)
                    if (app.route is Route.Quests && app.marked.isNotEmpty()) SelectionBar(app, commands)
                }
            }
            val manualInstead = app.manualOpen && !roomForManual
            if (manualInstead) SideColumn { ManualPane(app, commands) } else Details(app, state, roomForSummary)
            if (app.manualOpen && roomForManual) SideColumn { ManualPane(app, commands) }
        }
        if (app.sidebarOpen && app.sidebarFloats) FloatingSidebar(app, state)
    }
}

/** The sidebar where there is no column for it: over the page, until something is chosen in it or clicked beside it. */
@Composable
private fun FloatingSidebar(app: AppState, state: QuestsState) {
    Box(Modifier.fillMaxSize().pointerInput(app) { detectTapGestures(onPress = { app.toggleSidebar() }) })
    Row(Modifier.shadow(24.dp)) {
        Sidebar(app, state)
        VLine()
    }
}

/** The column at the right: a new quest, the chosen one, or what is useful while there is neither. */
@Composable
private fun Details(app: AppState, state: QuestsState, roomForSummary: Boolean) {
    if (app.route !is Route.Quests) return
    val quest = state.quest(app.selectedId)
    when {
        app.quickAddOpen -> SideColumn { NewQuestPane(app, state) }
        quest != null && (!app.planning || app.planner.inspecting) -> {
            val shown = state.quest(settled(quest.id)) ?: quest
            SideColumn { QuestInspector(app, state, shown) }
        }
        app.planning -> if (app.planner.trayOpen) SideColumn { PlanTray(app, state) }
        roomForSummary -> SideColumn { SideSummary(app, state) }
    }
}

@Composable
private fun SideColumn(content: @Composable () -> Unit) {
    VLine()
    Box(Modifier.width(Space.detailWidth).fillMaxHeight().background(theme.surface)) { content() }
}

@Composable
private fun Page(app: AppState, state: QuestsState, commands: Commands, actions: AppActions) {
    when (app.route) {
        is Route.Quests -> QuestsScreen(app, state, commands)
        Route.Standing -> StandingScreen(app, state)
        Route.Skills -> SkillsScreen(app, state)
        Route.Rewards -> RewardsScreen(app, state)
        Route.Inventory -> InventoryScreen(app, state)
        Route.Shop -> ShopScreen(app, state)
        Route.Profile -> ProfileScreen(app, state)
        Route.Scratchpad -> ScratchpadScreen(app, state, onCopy = actions.copyText)
        Route.Insight -> InsightScreen(app, state)
        Route.Settings -> SettingsScreen(app, state, actions)
    }
}

/** What brings the sidebar back, in the corner it left. */
@Composable
private fun BoxScope.SidebarButton(app: AppState) {
    Box(
        Modifier
            .align(Alignment.TopStart)
            .padding(top = LocalWindowChrome.current.titleBar, start = Space.lg)
            .height(Space.toolbarHeight),
        contentAlignment = Alignment.Center,
    ) {
        IconAction(Glyph.SIDEBAR, strings.actionSidebar, onClick = { app.toggleSidebar() }, shortcut = "Ctrl+B")
    }
}

/**
 * Fades a page in (§7.6) when [page] changes, rather than swapping it in
 * between two frames.
 *
 * The page before it is not kept on screen to fade out against, because pages
 * read the live state: during the fade it would already be showing the new
 * page's content in the old page's frame. Starting afresh also gives every
 * page its top, instead of the scroll position of whichever was open before.
 */
@Composable
internal fun Arriving(page: Any, content: @Composable () -> Unit) {
    key(page) {
        val alpha = remember { Animatable(0f) }
        LaunchedEffect(Unit) { alpha.animateTo(1f, Motion.tween(Motion.MEDIUM)) }
        Box(Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha.value }) { content() }
    }
}
