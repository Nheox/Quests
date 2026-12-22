package cl.nheox.quests

import cl.nheox.quests.projection.QuestStore
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.io.path.extension
import kotlin.io.path.readBytes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Quests has no network code (§8.2), and this is the check that it stays so.
 *
 * It reads the compiled classes rather than the source, so it also sees what
 * is only reached through another name. Even asking what this computer is
 * called counts: on a Mac that one call held every launch up for half a
 * minute, and had macOS ask whether Quests may look for devices nearby.
 */
class NoNetworkTest {

    /** What two copies of Quests on one computer talk through: a socket that is a file. Going any further takes an Inet address. */
    private val local = listOf("ProtocolFamily", "StandardProtocolFamily", "SocketAddress", "UnixDomainSocketAddress").map { "java/net/$it" }.toSet()

    @Test
    fun `nothing in the app can reach the network`() {
        val classes = Paths.get(QuestStore::class.java.protectionDomain.codeSource.location.toURI())
        val ours = Files.walk(classes).use { files -> files.filter { it.extension == "class" }.toList() }
        assertTrue(ours.size > 200, "only ${ours.size} classes in $classes")
        assertEquals(emptyMap(), ours.associate { classes.relativize(it).toString() to networkUseOf(it) }.filterValues { it.isNotEmpty() })
    }

    private fun networkUseOf(file: Path): Set<String> =
        Regex("""(java/net|javax/net|java/rmi|io/ktor|okhttp3)/[\w$/]+""")
            .findAll(String(file.readBytes(), StandardCharsets.ISO_8859_1))
            .map { it.value }
            .toSet() - local
}
