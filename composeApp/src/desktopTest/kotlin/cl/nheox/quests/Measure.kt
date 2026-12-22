package cl.nheox.quests

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import cl.nheox.quests.domain.Clock
import cl.nheox.quests.domain.Difficulty
import cl.nheox.quests.domain.Fear
import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.domain.Urgency
import cl.nheox.quests.events.DeviceIdentity
import cl.nheox.quests.events.Event
import cl.nheox.quests.events.FieldPatch
import cl.nheox.quests.events.FileEventLog
import cl.nheox.quests.events.HlcGenerator
import cl.nheox.quests.events.QuestFields
import cl.nheox.quests.events.Vault
import cl.nheox.quests.projection.QuestStore
import cl.nheox.quests.ui.AppActions
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.QuestsApp
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.random.Random
import kotlin.test.Test

/**
 * Times the things a person waits for, on a history long enough to show
 * what grows with it.
 *
 * Off unless `QUESTS_MEASURE` names a folder, like [Screenshots], so the
 * ordinary test run stays fast. Prints one `measure: name value` line each
 * and leaves the data folders behind, for timing the packaged app against:
 *
 *     QUESTS_MEASURE=/tmp/measure ./gradlew :composeApp:desktopTest --tests '*Measure*' --info
 */
class Measure {
    private val today: LocalDate = LocalDate.now(ZoneOffset.UTC)

    @Test
    fun `time what a person waits for`() {
        val out = System.getenv("QUESTS_MEASURE")?.let { Paths.get(it) } ?: return
        val small = history(out.resolve("small"), days = 14)
        val large = history(out.resolve("large"), days = 730)
        if (System.getenv("QUESTS_MEASURE_ONLY") == "data") return

        report("load two years, first time, ms", listOf(millis { open(large) }))
        report("load two years, warm, ms", List(5) { millis { open(large) } })
        report("load two weeks, warm, ms", List(5) { millis { open(small) } })

        actions(large)
        screens(large)
    }

    /** What pressing Space on a quest costs. The exports wait for a quiet moment and nobody waits for them. */
    private fun actions(root: Path) {
        val store = open(root)
        val open = store.state.value.openQuests.take(40)
        report("complete a quest, ms", open.map { millis { store.completeAll(listOf(it.id)) } })
        report("take it back, ms", open.map { millis { store.reopenAll(listOf(it.id)) } })
    }

    private fun screens(root: Path) {
        val store = open(root)
        val app = AppState(store, Clock.System)
        val actions = AppActions(
            exportNow = {},
            compact = { null },
            installHotkey = null,
            openFolder = {},
            chooseFolder = {},
            exportBranch = {},
            copyText = { true },
        )
        app.goToView(QuestView.ALL)
        var time = 0L
        val start = System.nanoTime()
        ImageComposeScene(2880, 1800, Density(2f)) { QuestsApp(app, actions) }.use { scene ->
            fun frame() = millis { scene.render(time); time += 16_000_000L }
            frame()
            report("build and draw All the first time, ms", listOf((System.nanoTime() - start) / 1_000_000.0))
            repeat(60) { frame() }
            val list = app.visibleQuests(store.state.value)
            app.selectedId = list.first().id
            repeat(60) { frame() }
            report("move the cursor one row, ms", List(60) { app.moveCursor(list, 1); frame() }.drop(20))
            report("an idle frame, ms", List(40) { frame() })
        }
    }

    private fun open(root: Path): QuestStore {
        val vault = Vault(root)
        val device = DeviceIdentity("macbook")
        return QuestStore(vault, device, FileEventLog(vault, device)).also { it.load() }
    }

    /**
     * Eight quests a day, each created, edited once and finished, plus open
     * work ahead. Written straight into a log, as the app would have left it.
     */
    private fun history(root: Path, days: Int): Path {
        val vault = Vault(root)
        vault.prepare()
        val device = DeviceIdentity("macbook")
        val log = FileEventLog(vault, device)
        if (Files.exists(log.ownLogFile())) return root
        val rng = Random(11)
        var at = today.minusDays(days.toLong()).atTime(9, 0).toInstant(ZoneOffset.UTC)
        val clock = HlcGenerator(device.id, { at.toEpochMilli() })
        val events = mutableListOf<Event>()
        fun stamp() = clock.next().encode()

        val skills = listOf("Writing", "Bioinformatics", "Lab work", "Fitness", "Reading", "Teaching").mapIndexed { n, name ->
            "skill-$n".also { events += Event.SkillCreated(at, stamp(), device.id, it, name) }
        }
        fun quest(id: String, title: String, due: LocalDate?, parent: String? = null) {
            events += Event.QuestCreated(
                ts = at, hlc = stamp(), device = device.id, id = id, title = title,
                difficulty = Difficulty.entries[rng.nextInt(0, 7)],
                fear = Fear.entries[rng.nextInt(0, 4)],
                urgency = Urgency.entries[rng.nextInt(1, 5)],
                estimatedMinutes = listOf(null, 15, 30, 60, 90)[rng.nextInt(5)],
                dueDate = due, parentId = parent, skillIds = setOf(skills[rng.nextInt(skills.size)]),
            )
        }
        for (day in 0 until days) {
            val date = today.minusDays((days - day).toLong())
            repeat(8) { n ->
                at = date.atTime(9 + n, 0).toInstant(ZoneOffset.UTC)
                val id = "q-$day-$n"
                quest(id, "${Titles[(day + n) % Titles.size]} $day", date)
                at = at.plusSeconds(600)
                events += Event.QuestChanged(at, stamp(), device.id, id, FieldPatch().set(QuestFields.NOTES, "Notes for day $day").build())
                at = at.plusSeconds(1800)
                events += Event.QuestCompleted(at, stamp(), device.id, id, at, xp = 15, points = 5, skillXp = mapOf(skills[n % skills.size] to 15))
            }
        }
        at = Instant.now().minusSeconds(3600)
        val open = if (days > 100) 240 else 24
        repeat(open) { n ->
            val due = if (n % 3 == 0) null else today.plusDays((n % 40 - 3).toLong())
            quest("open-$n", "${Titles[n % Titles.size]} ahead $n", due, parent = if (n % 6 == 5) "open-${n - 5}" else null)
        }
        log.append(events)
        println("measure: ${root.fileName} events ${events.size}")
        return root
    }

    private fun millis(block: () -> Unit): Double {
        val start = System.nanoTime()
        block()
        return (System.nanoTime() - start) / 1_000_000.0
    }

    private fun report(name: String, values: List<Double>) {
        val sorted = values.sorted()
        val median = sorted[sorted.size / 2]
        val worst = sorted[(sorted.size * 95 / 100).coerceAtMost(sorted.lastIndex)]
        println("measure: $name ${"%.1f".format(java.util.Locale.ROOT, median)} (worst ${"%.1f".format(java.util.Locale.ROOT, worst)})")
    }

    private companion object {
        val Titles = listOf(
            "Run FastQC on the new batch", "Draft the introduction", "Calibrate the pipettes", "Morning run",
            "Fix the Snakemake rule", "Read two papers", "Gym: legs", "Annotate the variants",
            "Reply to the supervisor", "Clean the bench", "Order primers", "Prepare the lab meeting slides",
        )
    }
}
