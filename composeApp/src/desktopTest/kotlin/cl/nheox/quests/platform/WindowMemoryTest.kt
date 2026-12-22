package cl.nheox.quests.platform

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createTempDirectory
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WindowMemoryTest {

    private val config: Path = createTempDirectory("quests-window-test")

    @AfterTest
    fun cleanUp() {
        config.toFile().deleteRecursively()
    }

    @Test
    fun `the window opens where it was left`() {
        val bounds = WindowBounds(x = 40, y = 30, width = 1200, height = 800)
        WindowMemory.save(bounds, config)
        assertEquals(bounds, WindowMemory.load(config))
    }

    @Test
    fun `a size from before is grown to one everything still fits in`() {
        WindowMemory.save(WindowBounds(x = 0, y = 0, width = 300, height = 200), config)
        assertEquals(WindowBounds(0, 0, WindowMemory.MIN_WIDTH, WindowMemory.MIN_HEIGHT), WindowMemory.load(config))
    }

    @Test
    fun `nothing saved, or nothing that makes sense, is no memory at all`() {
        assertNull(WindowMemory.load(config))
        config.resolve("window.properties").writeText("width=wide\n")
        assertNull(WindowMemory.load(config))
    }

    @Test
    fun `it is kept with the settings of this computer and not with the quests`() {
        WindowMemory.save(WindowBounds(0, 0, 1000, 700), config)
        assertEquals(listOf("window.properties"), Files.list(config).use { files -> files.map { it.fileName.toString() }.toList() })
    }
}
