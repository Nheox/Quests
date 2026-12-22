package cl.nheox.quests.ui

import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.i18n.StringsEn
import cl.nheox.quests.projection.WithStore
import cl.nheox.quests.ui.components.KeyLabels
import cl.nheox.quests.ui.components.MenuDivider
import cl.nheox.quests.ui.components.MenuEntry
import cl.nheox.quests.ui.components.MenuItem
import cl.nheox.quests.ui.components.Submenu
import cl.nheox.quests.ui.components.tidied
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The one list of commands that the menus, the palette, the keyboard and the manual are all made from. */
class CommandsTest : WithStore() {

    private val app by lazy { AppState(store, clock) }
    private val text = StringsEn
    private var exports = 0

    private val actions = AppActions(
        exportNow = { exports++ },
        compact = { null },
        installHotkey = null,
        openFolder = {},
        chooseFolder = {},
        exportBranch = {},
        copyText = { true },
        openCapture = {},
        closeWindow = {},
        toggleFullScreen = {},
        minimise = {},
        zoom = {},
        quit = {},
    )

    private val commands get() = Commands(app, state, actions, text)

    private val routes = QuestView.entries.map { Route.Quests(it) } +
        listOf(Route.Standing, Route.Skills, Route.Rewards, Route.Shop, Route.Inventory, Route.Scratchpad, Route.Insight, Route.Profile, Route.Settings)

    private val Command.keys get() = listOfNotNull(item.shortcut) + item.alsoOn

    @Test
    fun `no key means two things, whatever is showing`() {
        routes.forEach { route ->
            app.go(route)
            val shared = commands.all.flatMap { command -> command.keys.map { it to command.item.label } }
                .groupBy({ it.first }, { it.second }).filterValues { it.size > 1 }
            assertEquals(emptyMap(), shared, "on $route")
        }
    }

    @Test
    fun `every key is spelled the way a press is read`() {
        val spelling = Regex("""(Ctrl\+)?(Meta\+)?(Shift\+)?([A-Z0-9,/?\[\]\\]|F1|F11|Space|Enter|Del|Home|PageUp|PageDown|Left|Right|Up|Down)""")
        commands.all.flatMap { it.keys }.forEach { assertTrue(spelling.matches(it), it) }
    }

    @Test
    fun `typing the whole name of a command finds it first`() {
        app.go(Route.Planner)
        app.selectedId = add("Report", today)
        val all = commands.all
        assertTrue(all.size > 80, "only ${all.size} commands")
        all.filter { it.item.enabled }.forEach { command ->
            assertEquals(command.item.label, matching(all, command.item.label).first().item.label)
        }
    }

    @Test
    fun `a name counts before the menu it is in, and what cannot be done is not offered`() {
        val all = commands.all
        assertEquals(listOf(text.menuGo), matching(all, "today").first().path)
        assertTrue(matching(all, "zzz").isEmpty())
        // Nothing is chosen, so there is nothing to complete.
        assertFalse(matching(all, text.actionComplete).any { it.item.label == text.actionComplete })
    }

    @Test
    fun `a key does nothing while its command would mean nothing`() {
        app.go(Route.Planner)
        assertNull(commands.forKey("X"))
        app.selectedId = add("Report", today)
        assertEquals(text.actionFail, assertNotNull(commands.forKey("X")).label)
        assertNull(commands.forKey("Ctrl+Shift+Q"))
    }

    @Test
    fun `new is whatever the page holds`() {
        val expected = mapOf(
            Route.Planner to text.actionNewQuest,
            Route.Skills to text.actionNewSkill,
            Route.Rewards to text.actionNewReward,
            Route.Inventory to text.actionNewItem,
            Route.Scratchpad to text.actionNewNote,
            Route.Settings to text.actionNewQuest,
        )
        expected.forEach { (route, label) ->
            app.go(route)
            assertEquals(label, commands.forKey("Ctrl+N")?.label, "on $route")
        }
    }

    @Test
    fun `a right-click offers only what can be done, and divides nothing from nothing`() {
        val open = add("Open", today)
        val done = add("Done")
        store.completeAll(listOf(done))

        fun labels(id: String) = commands.questMenu(listOf(id)).filterIsInstance<MenuItem>().map { it.label }
        assertTrue(text.actionComplete in labels(open) && text.actionReopen !in labels(open))
        assertTrue(text.actionReopen in labels(done) && text.actionComplete !in labels(done))

        fun check(entries: List<MenuEntry>) {
            assertEquals(entries.tidied(), entries)
            entries.forEach { entry ->
                if (entry is MenuItem) assertTrue(entry.enabled, entry.label)
                if (entry is Submenu) check(entry.entries.also { assertTrue(it.isNotEmpty(), entry.label) })
            }
        }
        listOf(open, done).forEach { check(commands.questMenu(listOf(it))) }
    }

    @Test
    fun `what the system does not have is not in the menus`() {
        val bare = Commands(
            app, state,
            AppActions(exportNow = {}, compact = { null }, installHotkey = null, openFolder = {}, chooseFolder = {}, exportBranch = {}, copyText = { true }),
            text,
        )
        assertFalse(bare.all.any { it.item.label == text.actionQuit })
        assertFalse(bare.menus.any { it.label == text.menuWindow }, "an empty menu is left out")
        assertNull(bare.forKey("Ctrl+W"))
    }

    @Test
    fun `the manual's table has every command with a key`() {
        val rows = Shortcuts.reference(commands, text).flatMap { it.rows }.map { it.first }
        commands.all.mapNotNull { it.item.shortcut }.forEach { assertTrue(it in rows, it) }
    }

    @Test
    fun `every key the manual names does something`() {
        val named = Manual.sections.flatMap { it.blocks }
            .flatMap { block -> Regex("`([^`]+)`").findAll(block.text).map { it.groupValues[1] } }
            .filter(KeyLabels::isKey)
        assertTrue(named.size > 20, "only $named")
        val held = listOf("Ctrl", "Shift")
        val moving = text.keysMovingRows.flatMap { it.first.split(' ') }
        val known = routes.flatMap { route -> app.go(route); commands.all.flatMap { it.keys } } + moving + held
        assertEquals(emptyList(), named - known.toSet())
    }

    @Test
    fun `dividers at the ends or side by side are dropped`() {
        val item = MenuItem("One") {}
        assertEquals(listOf(item, MenuDivider, item), listOf(MenuDivider, item, MenuDivider, MenuDivider, item, MenuDivider).tidied())
        assertEquals(emptyList(), listOf(MenuDivider).tidied())
    }
}
