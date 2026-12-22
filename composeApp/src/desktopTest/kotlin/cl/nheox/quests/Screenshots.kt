package cl.nheox.quests

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerButtons
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import cl.nheox.quests.domain.Clock
import cl.nheox.quests.domain.Difficulty
import cl.nheox.quests.domain.Fear
import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.domain.RepeatUnit
import cl.nheox.quests.domain.Repetition
import cl.nheox.quests.domain.Shop
import cl.nheox.quests.domain.Urgency
import cl.nheox.quests.events.DeviceIdentity
import cl.nheox.quests.events.FieldPatch
import cl.nheox.quests.events.FileEventLog
import cl.nheox.quests.events.ProfileFields
import cl.nheox.quests.events.Vault
import cl.nheox.quests.projection.QuestDraft
import cl.nheox.quests.projection.QuestStore
import cl.nheox.quests.ui.AppActions
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.Overlay
import cl.nheox.quests.ui.QuestsApp
import cl.nheox.quests.ui.Route
import cl.nheox.quests.ui.planner.PlanSlot
import cl.nheox.quests.ui.planner.planSelect
import java.nio.file.Files
import java.nio.file.Paths
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.io.path.createTempDirectory
import kotlin.random.Random
import kotlin.test.Test

/**
 * Renders every screen to a PNG, for review rather than for assertion.
 *
 * Off unless `QUESTS_SCREENSHOTS` names a folder, so the ordinary test run
 * stays fast and writes nothing:
 *
 *     QUESTS_SCREENSHOTS=/tmp/shots ./gradlew :composeApp:desktopTest --tests '*Screenshots*'
 */
class Screenshots {

    private class MovableClock(var at: Instant) : Clock {
        override fun now(): Instant = at

        override fun zone(): ZoneId = ZoneId.of("UTC")
    }

    @Test
    fun `render every screen`() {
        val out = System.getenv("QUESTS_SCREENSHOTS")?.let { Paths.get(it) } ?: return
        Files.createDirectories(out)
        val root = createTempDirectory("quests-shots")
        val clock = MovableClock(Instant.parse("2026-10-25T10:30:00Z"))
        val vault = Vault(root)
        vault.prepare()
        val device = DeviceIdentity("macbook")
        val store = QuestStore(vault, device, FileEventLog(vault, device), clock, Random(7)).also { it.load() }
        seed(store, clock)
        store.clearLevelUps()
        store.clearUndo()

        val app = AppState(store, clock)
        val actions = AppActions(
            exportNow = {},
            compact = { null },
            // As on a Mac, where the person sets the key up.
            installHotkey = null,
            captureCommand = "/Applications/Quests.app/Contents/MacOS/Quests --capture",
            openFolder = {},
            chooseFolder = {},
            exportBranch = {},
            copyText = { true },
            openCapture = {},
            closeWindow = {},
        )
        val only = System.getenv("QUESTS_SHOTS_ONLY")?.toRegex()

        fun shot(name: String, width: Int = 1440, height: Int = 900, then: ImageComposeScene.() -> Unit = {}, setUp: () -> Unit) {
            app.overlay = null
            app.closeQuickAdd()
            app.dismissMessage()
            setUp()
            if (only != null && !only.containsMatchIn(name)) return
            ImageComposeScene(width * 3 / 2, height * 3 / 2, Density(1.5f)) {
                QuestsApp(app = app, actions = actions, darkTheme = System.getenv("QUESTS_LIGHT") == null)
            }.use { scene ->
                var time = 0L
                fun settle() = repeat(8) {
                    scene.render(time)
                    time += 200_000_000L
                }
                settle()
                scene.then()
                settle()
                val image = scene.render(time)
                val data = requireNotNull(image.encodeToData()) { "could not encode $name" }
                Files.write(out.resolve("$name.png"), data.bytes)
            }
        }

        fun quest(title: String) = store.state.value.quests.values.first { it.title == title && it.isOpen }

        shot("00-standing") { app.go(Route.Standing) }
        shot("01-planner") { app.goToView(QuestView.WEEK) }
        shot("01b-planner-details") { app.planSelect(quest("Finish the RNA-seq methods section").id, store.state.value) }
        shot("01c-planner-seven-days") {
            app.goToView(QuestView.WEEK)
            app.planner.showTray(false)
        }
        shot("01d-planner-small-window", width = 1024, height = 700) { app.planner.showTray(true) }
        shot("01e-planner-large-window", width = 1920, height = 1080) {
            app.goToView(QuestView.WEEK)
            app.planner.startAdding(PlanSlot(app.today.plusDays(1)))
        }
        // The smallest window the app is meant for, with the sidebar brought back over the week.
        shot("01f-planner-sidebar-over", width = 900, height = 620, then = { app.toggleSidebar() }) { app.goToView(QuestView.WEEK) }
        shot("02-today") { app.goToView(QuestView.TODAY) }
        shot("02b-upcoming") { app.goToView(QuestView.UPCOMING) }
        shot("03-all-detail") {
            app.goToView(QuestView.ALL)
            app.selectedId = quest("Finish the RNA-seq methods section").id
        }
        shot("03b-all-marked") {
            app.goToView(QuestView.ALL)
            app.markAll(app.visibleQuests(store.state.value).drop(1).take(3).map { it.id })
        }
        shot("04-new-quest") {
            app.goToView(QuestView.WEEK)
            app.openQuickAdd()
            app.quickAddText = "Prepare the poster friday 3pm #Writing ~2h"
        }
        shot("05-tree") { app.goToView(QuestView.PLAN) }
        fun skill(name: String) = store.state.value.skills.values.first { it.name == name }.id
        shot("06-skills") { app.go(Route.Skills) }
        shot("06b-skill-form") { app.overlay = Overlay.SkillForm(skill("Writing")) }
        shot("06c-delete-skill") { app.overlay = Overlay.Delete(skill("Writing")) }
        shot("07-rewards") { app.go(Route.Rewards) }
        shot("07b-reward-form") { app.overlay = Overlay.RewardForm(store.state.value.rewards.values.first { it.costIncrement != null }.id) }
        shot("08-inventory") { app.go(Route.Inventory) }
        shot("08a-item-form") { app.overlay = Overlay.ItemForm() }
        shot("08b-shop") { app.go(Route.Shop) }
        shot("08c-profile") { app.go(Route.Profile) }
        shot("08d-logbook") { app.goToView(QuestView.COMPLETED) }
        shot("08e-skill-filter") { app.showSkill(skill("Writing")) }
        shot("08f-scratchpad") { app.go(Route.Scratchpad) }
        shot("09-insight") { app.go(Route.Insight) }
        shot("10-settings") { app.go(Route.Settings) }
        shot("10b-settings-to-the-end", height = 1900) { app.go(Route.Settings) }
        shot("11-manual") {
            app.goToView(QuestView.TODAY)
            app.toggleManual()
        }
        shot("12-palette") {
            app.toggleManual()
            app.goToView(QuestView.WEEK)
            app.overlay = Overlay.CommandPalette
        }
        shot("13-what-now") { app.openSuggester() }
        shot("14-plan-for") { app.overlay = Overlay.Reschedule(listOf(quest("Order primers").id)) }
        shot("15-search") {
            app.goToView(QuestView.WEEK)
            app.openSearch()
            app.searchQuery = "the"
        }
        shot("16-menu", then = {
            val at = Offset(560f, 420f)
            sendPointerEvent(PointerEventType.Move, at)
            sendPointerEvent(PointerEventType.Press, at, buttons = PointerButtons(isSecondaryPressed = true), button = PointerButton.Secondary)
            sendPointerEvent(PointerEventType.Release, at, button = PointerButton.Secondary)
        }) { app.goToView(QuestView.WEEK) }
        shot("17-undo", then = { app.complete(listOf(quest("Order primers").id)) }) { app.goToView(QuestView.WEEK) }
        // The smallest window the app is meant for.
        for ((name, route) in listOf("standing" to Route.Standing, "skills" to Route.Skills, "rewards" to Route.Rewards, "insight" to Route.Insight, "settings" to Route.Settings, "profile" to Route.Profile)) {
            shot("20-small-$name", width = 900, height = 620) { app.go(route) }
        }
        // Last, because nothing can be written with a folder in the log's place.
        Files.delete(vault.logFile(device.id))
        Files.createDirectory(vault.logFile(device.id))
        shot("30-not-saved", then = { app.complete(listOf(quest("Quantify the RNA").id)) }) { app.goToView(QuestView.WEEK) }
        shot("30b-not-saved-form") {
            app.go(Route.Skills)
            app.overlay = Overlay.SkillForm(skill("Writing"))
        }
        root.toFile().deleteRecursively()
    }

    /** A believable few weeks of use: history first, then today's list. */
    private fun seed(store: QuestStore, clock: MovableClock) {
        val now = clock.at
        val bio = store.createSkill("Bioinformatics", category = "Science", notes = "R, Snakemake, and the cluster")
        val writing = store.createSkill("Writing", category = "Science")
        val lab = store.createSkill("Lab work", category = "Science")
        val fitness = store.createSkill("Fitness", category = "Body")
        val skills = listOf(bio, writing, lab, fitness, store.createSkill("Cooking", category = "Home"), store.createSkill("Guitar"))

        val past = listOf(
            "Run FastQC on the new batch", "Draft the introduction", "Calibrate the pipettes",
            "Morning run", "Fix the Snakemake rule", "Read two papers", "Gym: legs",
            "Annotate the variants", "Reply to the supervisor", "Clean the bench",
        )
        val rng = Random(3)
        for (daysAgo in 60 downTo 1) {
            clock.at = now.minusSeconds(daysAgo * 86_400L)
            repeat(rng.nextInt(0, 5)) { n ->
                val id = store.createQuest(
                    QuestDraft(
                        title = past[(daysAgo + n) % past.size],
                        difficulty = Difficulty.entries[rng.nextInt(1, 5)],
                        fear = Fear.entries[rng.nextInt(0, 3)],
                        estimatedMinutes = listOf(15, 30, 60, 90)[rng.nextInt(4)],
                        skillIds = setOf(skills[rng.nextInt(skills.size)]),
                    ),
                )
                if (rng.nextInt(10) == 0) store.failAll(listOf(id)) else store.completeAll(listOf(id))
            }
        }
        clock.at = now
        val today = LocalDate.of(2026, 10, 25)

        val thesis = store.createQuest(
            QuestDraft(
                "Finish the RNA-seq methods section", difficulty = Difficulty.HIGH, fear = Fear.MODERATE,
                urgency = Urgency.HIGH, estimatedMinutes = 90, dueDate = today, skillIds = setOf(bio, writing),
            ),
        )
        store.createQuest(QuestDraft("Describe the alignment step", parentId = thesis, dueDate = today, skillIds = setOf(writing)))
        store.createQuest(QuestDraft("Add the DESeq2 parameters", parentId = thesis, skillIds = setOf(bio)))
        store.createQuest(
            QuestDraft(
                "Email the committee about the defence", fear = Fear.STRONG, estimatedMinutes = 15,
                dueDate = today.minusDays(2), skillIds = setOf(writing),
            ),
        )
        store.createQuest(QuestDraft("Morning run", difficulty = Difficulty.LOW, estimatedMinutes = 30, dueDate = today, skillIds = setOf(fitness)))
        store.createQuest(QuestDraft("Order primers", urgency = Urgency.HIGH, estimatedMinutes = 10, dueDate = today.plusDays(1), skillIds = setOf(lab)))
        store.createQuest(QuestDraft("Re-run the alignment with the new reference", difficulty = Difficulty.VERY_HIGH, estimatedMinutes = 180, dueDate = today.plusDays(4), skillIds = setOf(bio)))
        store.createQuest(QuestDraft("Read the DESeq2 vignette", estimatedMinutes = 45, skillIds = setOf(bio)))
        store.createQuest(QuestDraft("Tidy the reference list", difficulty = Difficulty.VERY_LOW, skillIds = setOf(writing)))
        store.createQuest(QuestDraft("Book the room for the lab meeting", dueDate = today.plusDays(2)))
        fun on(day: Long, title: String, at: String? = null, minutes: Int? = null, skill: String? = null, every: Repetition? = null, set: QuestDraft.() -> QuestDraft = { this }) =
            store.createQuest(
                QuestDraft(
                    title,
                    dueDate = today.plusDays(day),
                    dueTime = at?.let(LocalTime::parse),
                    estimatedMinutes = minutes,
                    skillIds = setOfNotNull(skill),
                    repetition = every,
                ).set(),
            )
        on(1, "Lab meeting", at = "10:00", minutes = 60, skill = lab, every = Repetition(RepeatUnit.WEEK))
        on(1, "Prepare the libraries for sequencing", at = "13:30", minutes = 240, skill = lab) { copy(difficulty = Difficulty.HIGH) }
        on(1, "Answer the reviewers' second comment", minutes = 90, skill = writing) { copy(fear = Fear.STRONG, urgency = Urgency.HIGH) }
        on(1, "Quantify the RNA", minutes = 120, skill = lab)
        on(2, "Strength training", at = "18:30", minutes = 60, skill = fitness, every = Repetition(RepeatUnit.DAY, 2))
        on(2, "Draw the volcano plot", minutes = 60, skill = bio)
        on(3, "Call the sequencing facility", at = "09:30", minutes = 15, skill = lab) { copy(fear = Fear.MODERATE) }
        on(3, "Outline the discussion", minutes = 90, skill = writing)
        on(5, "Long run", at = "08:00", minutes = 90, skill = fitness)
        on(6, "Plan next week", minutes = 20)
        store.completeAll(listOf(on(0, "Water the lab plants", minutes = 5, skill = lab)))
        store.createQuest(QuestDraft("Learn to make a Sankey diagram", skillIds = setOf(bio)))
        store.createQuest(QuestDraft("Ask about the statistics workshop"))

        store.buy(Shop.COFFEE)
        store.buy(Shop.FRESH_DRAW)
        val coffee = store.state.value.items.values.first().id
        store.useItem(coffee)
        store.buy(Shop.COFFEE)
        store.changeProfile(FieldPatch().set(ProfileFields.DISPLAY_NAME, "Nicolás"))
        val course = store.createQuest(QuestDraft("Genomics course", skillIds = setOf(bio)))
        store.createQuest(QuestDraft("Problem set 4", parentId = course, dueDate = today.plusDays(3)))
        store.createQuest(QuestDraft("Watch lecture 9", parentId = course, estimatedMinutes = 90))
        store.completeAll(listOf(store.createQuest(QuestDraft("Problem set 3", parentId = course))))
        store.createReward("An episode of a series", cost = 20)
        store.createReward("Coffee at the good place", cost = 35, costIncrement = 5, incrementEvery = 2)
        store.createReward("A free evening", cost = 120, notes = "No laptop, no phone")
        store.createReward("A weekend by the sea", cost = 1500)
        store.createItem("Chocolate bars", quantity = 3, notes = "For the long afternoons")
        store.createItem("Concert ticket", consumable = false, notes = "14 November")
        store.createItem("Cinema vouchers", quantity = 0)
        store.addNote("Compare the two aligners on the same sample")
        store.addNote("Ask whether the freezer log is still kept on paper")
        store.toggleNote(store.addNote("Return the borrowed centrifuge tubes"))
        store.promoteNote(store.addNote("Write to the editor about the figure format"))
    }
}
