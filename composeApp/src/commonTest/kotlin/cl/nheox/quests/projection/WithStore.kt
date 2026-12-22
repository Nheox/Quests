package cl.nheox.quests.projection

import cl.nheox.quests.domain.Clock
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.events.DeviceIdentity
import cl.nheox.quests.events.FileEventLog
import cl.nheox.quests.events.Vault
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.io.path.createTempDirectory
import kotlin.random.Random
import kotlin.test.AfterTest

/** A test with a store of its own, over a real folder, at noon on Thursday 22 October 2026. */
abstract class WithStore {
    private val root: Path = createTempDirectory("quests-test")
    private val device = DeviceIdentity("macbook")
    protected val vault: Vault = Vault(root)

    protected val clock: Clock = Clock.fixed(Instant.parse("2026-10-22T12:00:00Z"), ZoneId.of("UTC"))
    protected val today: LocalDate = LocalDate.of(2026, 10, 22)
    protected val store: QuestStore = QuestStore(vault, device, FileEventLog(vault, device), clock, Random(1)).also { it.load() }
    protected val state: QuestsState get() = store.state.value

    /** The lines of this device's log, as they are on disk. */
    protected val log: List<String> get() = Files.readAllLines(vault.logFile(device.id))

    @AfterTest
    fun deleteFolder() {
        root.toFile().deleteRecursively()
    }

    protected fun add(title: String, due: LocalDate? = null, at: LocalTime? = null, parent: String? = null): String =
        store.createQuest(QuestDraft(title = title, dueDate = due, dueTime = at, parentId = parent))

    protected fun quest(id: String): Quest = state.quests.getValue(id)
}
