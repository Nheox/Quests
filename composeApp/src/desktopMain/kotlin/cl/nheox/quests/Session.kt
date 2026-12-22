package cl.nheox.quests

import cl.nheox.quests.domain.Clock
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.events.DeviceIdentity
import cl.nheox.quests.events.FileEventLog
import cl.nheox.quests.events.Vault
import cl.nheox.quests.export.Exporter
import cl.nheox.quests.platform.AppPaths
import cl.nheox.quests.platform.ReminderScheduler
import cl.nheox.quests.projection.QuestStore
import cl.nheox.quests.projection.QuestsState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.nio.file.Path

/**
 * An opened data folder and everything that works on it, built once and
 * handed on (§8.3). There is one of each of these for as long as the app runs,
 * so a framework to wire them up would be machinery in place of these lines.
 */
internal class Session private constructor(
    val clock: Clock,
    val device: DeviceIdentity,
    val vault: Vault,
    val log: FileEventLog,
    val store: QuestStore,
    val exporter: Exporter,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var started = false

    /** What the exported files were last written from. */
    @Volatile
    private var exported: QuestsState? = null

    /** Starts what goes on beside the windows. */
    fun start(onReminder: (Quest) -> Unit) {
        started = true
        // Not after every change but a moment after the last one, and away
        // from the windows. Finishing a quest should not wait for the whole
        // history to be written out for a calendar.
        scope.launch(Dispatchers.IO) {
            store.state.collectLatest { state ->
                delay(EXPORT_DELAY_MILLIS)
                exporter.exportAll(state)
                exported = state
            }
        }
        ReminderScheduler(scope, clock, state = { store.state.value }, onReminder).start()
    }

    /** Stops it, and gives what was still waiting for its moment that moment now. */
    fun close() {
        scope.cancel()
        log.flush()
        val state = store.state.value
        if (started && exported !== state) exporter.exportAll(state)
    }

    companion object {
        private const val EXPORT_DELAY_MILLIS = 1_000L

        /**
         * Opens a data folder and replays it, as this [device]: asking which
         * that is also writes its name to the config directory the first time
         * (§1.2).
         */
        fun open(
            folder: Path,
            device: DeviceIdentity = DeviceIdentity.loadOrCreate(AppPaths.deviceFile(), AppPaths::hostname),
        ): Session {
            val clock = Clock.System
            val vault = Vault(folder)
            vault.prepare()
            val log = FileEventLog(vault, device)
            val store = QuestStore(vault, device, log, clock)
            store.load()
            return Session(clock, device, vault, log, store, Exporter(vault, clock))
        }
    }
}
