package cl.nheox.quests

import cl.nheox.quests.events.DeviceIdentity
import cl.nheox.quests.events.Vault
import cl.nheox.quests.export.Exporter
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createTempDirectory
import kotlin.io.path.readText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse

/** What goes on beside the windows, and what quitting does with it. */
class SessionTest {

    private val folder: Path = createTempDirectory("quests-session-test")
    private val exports: Path = Vault(folder).exportDir

    @AfterTest
    fun cleanUp() {
        folder.toFile().deleteRecursively()
    }

    private fun open(): Session = Session.open(folder, DeviceIdentity("macbook"))

    @Test
    fun `a change made just before quitting is still exported`() {
        val session = open()
        session.start {}
        session.store.createFromLine("Water the plants")
        session.close()

        assertContains(exports.resolve(Exporter.MARKDOWN_NAME).readText(), "Water the plants")
        assertContains(exports.resolve(Exporter.ICS_NAME).readText(), "BEGIN:VCALENDAR")
    }

    @Test
    fun `a session that never opened a window leaves the exports alone`() {
        open().close()
        assertFalse(Files.exists(exports.resolve(Exporter.MARKDOWN_NAME)))
    }
}
