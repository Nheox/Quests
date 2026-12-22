package cl.nheox.quests.platform

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.util.concurrent.CancellationException
import kotlin.io.path.createDirectories
import kotlin.io.path.createSymbolicLinkPointingTo
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readSymbolicLink
import kotlin.io.path.readText
import kotlin.io.path.setPosixFilePermissions
import kotlin.io.path.writeBytes
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Installing from the disk image, with folders standing in for the image and for Applications. */
class MacInstallTest {
    private val root: Path = Files.createTempDirectory("quests-install")
    private val image = root.resolve("Quests").createDirectories()
    private val applications = root.resolve("Applications").createDirectories()

    @AfterTest
    fun cleanUp() {
        Files.walk(root).use { all -> all.sorted(Comparator.reverseOrder()).forEach { Files.deleteIfExists(it) } }
    }

    private fun app(at: Path, says: String): Path {
        val contents = at.resolve("Quests.app/Contents").createDirectories()
        contents.resolve("MacOS").createDirectories().resolve("Quests").run {
            writeText(says)
            setPosixFilePermissions(PosixFilePermissions.fromString("rwxr-xr-x"))
        }
        contents.resolve("app").createDirectories().resolve("classes").writeBytes(ByteArray(3_000_000) { it.toByte() })
        contents.resolve("current").createSymbolicLinkPointingTo(Path.of("app"))
        return at.resolve("Quests.app")
    }

    private fun Path.program() = resolve("Contents/MacOS/Quests")

    private fun offer() = MacInstall.offer(image.resolve("Quests.app"), listOf(applications))

    @Test
    fun `the app is copied as it is, and the progress ends where the copying does`() {
        val offer = app(image, "new").let { offer() }
        assertFalse(offer.replaces)

        val progress = mutableListOf<Float>()
        assertNull(MacInstall.install(offer, progress::add))

        assertEquals("new", offer.target.program().readText())
        assertTrue(Files.isExecutable(offer.target.program()))
        assertEquals(-1, Files.mismatch(offer.source.resolve("Contents/app/classes"), offer.target.resolve("Contents/app/classes")))
        assertEquals(Path.of("app"), offer.target.resolve("Contents/current").readSymbolicLink())
        assertEquals(progress.sorted(), progress)
        assertEquals(1f, progress.last())
        assertTrue(progress.size > 3, "a large file is more than one step: $progress")
        assertEquals(listOf("Quests.app"), applications.listDirectoryEntries().map { it.name })
    }

    @Test
    fun `an older one is replaced whole`() {
        app(applications, "old").resolve("Contents/app/only in the old one").writeText("")
        val offer = app(image, "new").let { offer() }
        assertTrue(offer.replaces)

        assertNull(MacInstall.install(offer) {})

        assertEquals("new", offer.target.program().readText())
        assertFalse(Files.exists(offer.target.resolve("Contents/app/only in the old one")))
        assertEquals(listOf("Quests.app"), applications.listDirectoryEntries().map { it.name })
    }

    @Test
    fun `stopped in the middle, it leaves the older one and nothing else`() {
        app(applications, "old")
        val offer = app(image, "new").let { offer() }

        assertFailsWith<CancellationException> { MacInstall.install(offer) { if (it > 0.5f) throw CancellationException() } }

        assertEquals("old", offer.target.program().readText())
        assertEquals(listOf("Quests.app"), applications.listDirectoryEntries().map { it.name })
    }

    @Test
    fun `an app that cannot be read through leaves the older one`() {
        app(applications, "old")
        val offer = app(image, "new").let { offer() }
        // Gone between the offer and the button: someone pulled the image out.
        Files.walk(offer.source).use { all -> all.sorted(Comparator.reverseOrder()).forEach { Files.delete(it) } }

        assertEquals(InstallFailure.CannotWrite, MacInstall.install(offer) {})

        assertEquals("old", offer.target.program().readText())
        assertEquals(listOf("Quests.app"), applications.listDirectoryEntries().map { it.name })
    }

    @Test
    fun `without enough room nothing is copied`() {
        val offer = app(image, "new").let { offer() }.copy(bytes = Long.MAX_VALUE / 2)

        assertTrue(MacInstall.install(offer) {} is InstallFailure.NoRoom)

        assertEquals(emptyList(), applications.listDirectoryEntries())
    }

    @Test
    fun `what an installer that was killed left behind goes with the next one`() {
        app(applications.resolve(".quests-123"), "half")
        val offer = app(image, "new").let { offer() }

        assertNull(MacInstall.install(offer) {})

        assertEquals(listOf("Quests.app"), applications.listDirectoryEntries().map { it.name })
    }

    @Test
    fun `it goes to the first folder this account can write to`() {
        app(image, "new")
        val own = root.resolve("home/Applications")
        val offer = MacInstall.offer(image.resolve("Quests.app"), listOf(root.resolve("not there"), own))
        assertEquals(own.resolve("Quests.app"), offer.target)
        assertTrue(offer.personal)

        // Which need not be there yet.
        assertNull(MacInstall.install(offer) {})
        assertEquals("new", offer.target.program().readText())
        assertFalse(offer.copy(target = Path.of("/Applications/Quests.app")).personal)
    }

    @Test
    fun `an app that can stay where it is is not installed`() {
        val installed = app(applications, "installed")
        assertNull(MacInstall.source(installed.program().toString()))
        assertNull(MacInstall.source(null))
        assertNull(MacInstall.source("/usr/bin/quests"))
    }

    @Test
    fun `it knows another Quests by its program, wherever that was opened from`() {
        assertTrue(MacInstall.isFrom("Quests.app", "/Applications/Quests.app/Contents/MacOS/Quests"))
        assertTrue(MacInstall.isFrom("Quests.app", "/Volumes/Quests 1/Quests.app/Contents/MacOS/Quests"))
        assertFalse(MacInstall.isFrom("Quests.app", "/Applications/Side Quests.app/Contents/MacOS/Side Quests"))
        assertFalse(MacInstall.isFrom("Quests.app", "/Applications/Quests.app.old/Contents/MacOS/Quests"))
        assertFalse(MacInstall.isFrom("Quests.app", ""))
    }
}
