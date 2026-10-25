package cl.nheox.quests.platform

import java.awt.GraphicsEnvironment
import java.nio.file.Files
import java.nio.file.Path
import java.util.Properties

/** Where and how big the main window was, in the toolkit's own units (points on a Mac). */
public data class WindowBounds(val x: Int, val y: Int, val width: Int, val height: Int)

/**
 * Remembers the main window's size and place between launches.
 *
 * Kept in the config directory, beside the device's identity, and never in
 * the data folder: a window's size belongs to this screen, and syncing it
 * would open a laptop's window at a desktop monitor's size.
 *
 * The first launch has nothing to remember, and fills the screen's usable
 * area instead — the menu bar, Dock and panels left alone, which is a
 * window filling the screen rather than full screen.
 */
public object WindowMemory {
    private const val FILE = "window.properties"

    public fun load(dir: Path = AppPaths.configDir()): WindowBounds? = runCatching {
        val file = dir.resolve(FILE)
        if (!Files.isRegularFile(file)) return null
        val props = Properties().apply { Files.newInputStream(file).use { load(it) } }
        val bounds = WindowBounds(
            props.getProperty("x").toInt(),
            props.getProperty("y").toInt(),
            props.getProperty("width").toInt(),
            props.getProperty("height").toInt(),
        )
        bounds.takeIf { it.width >= MIN_WIDTH && it.height >= MIN_HEIGHT && onAScreen(it) }
    }.getOrNull()

    public fun save(bounds: WindowBounds, dir: Path = AppPaths.configDir()) {
        runCatching {
            Files.createDirectories(dir)
            val props = Properties().apply {
                setProperty("x", bounds.x.toString())
                setProperty("y", bounds.y.toString())
                setProperty("width", bounds.width.toString())
                setProperty("height", bounds.height.toString())
            }
            Files.newOutputStream(dir.resolve(FILE)).use { props.store(it, "Quests main window, this device only") }
        }
    }

    /** The usable area of the main screen: everything but the menu bar, Dock and panels. */
    public fun filledScreen(): WindowBounds? = runCatching {
        val area = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
        WindowBounds(area.x, area.y, area.width, area.height)
    }.getOrNull()

    /**
     * Whether a remembered window would still be seen: a monitor that has
     * since been unplugged must not leave the window opening off every screen.
     */
    private fun onAScreen(bounds: WindowBounds): Boolean = runCatching {
        val title = java.awt.Rectangle(bounds.x, bounds.y, bounds.width, 40)
        GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices.any { device ->
            device.defaultConfiguration.bounds.intersects(title)
        }
    }.getOrDefault(true)

    private const val MIN_WIDTH = 640
    private const val MIN_HEIGHT = 420
}
