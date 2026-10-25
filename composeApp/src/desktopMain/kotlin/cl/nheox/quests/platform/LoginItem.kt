package cl.nheox.quests.platform

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

/**
 * "Open at login": starting Quests when the user logs in, so reminders and
 * the menu bar are there without remembering to launch it.
 *
 * Done the plain way each system documents for a user's own login items —
 * a LaunchAgent on macOS, an XDG autostart entry on Linux — so the user can
 * see and remove it outside the app too. It belongs to this computer, so it
 * is never written to the synced data folder.
 *
 * Only an installed app can do this: it needs a path to launch that will
 * still be there next time, which a development run from Gradle does not
 * have, and a Flatpak needs the Background portal instead.
 */
public object LoginItem {
    private const val LABEL = "io.github.nheox.Quests"
    private val home: Path get() = Paths.get(System.getProperty("user.home"))
    private val isMac: Boolean get() = System.getProperty("os.name").orEmpty().lowercase().contains("mac")

    /** The installed launcher, as jpackage reports it; null when not installed. */
    private val launcher: String?
        get() = System.getProperty("jpackage.app-path")?.takeIf { Files.isExecutable(Paths.get(it)) }

    private val inFlatpak: Boolean get() = Files.exists(Paths.get("/.flatpak-info"))

    public val isSupported: Boolean get() = launcher != null && !inFlatpak

    private val entry: Path
        get() = if (isMac) {
            home.resolve("Library/LaunchAgents/$LABEL.plist")
        } else {
            val config = System.getenv("XDG_CONFIG_HOME")?.takeIf { it.isNotBlank() }?.let { Paths.get(it) }
                ?: home.resolve(".config")
            config.resolve("autostart/$LABEL.desktop")
        }

    public fun isEnabled(): Boolean = Files.exists(entry)

    /** Turns it on or off; true when the system now matches what was asked. */
    public fun setEnabled(enabled: Boolean): Boolean = runCatching {
        if (!enabled) {
            Files.deleteIfExists(entry)
            return true
        }
        val path = launcher ?: return false
        Files.createDirectories(entry.parent)
        Files.writeString(entry, if (isMac) plist(path) else desktopEntry(path))
        true
    }.getOrDefault(false)

    private fun plist(path: String): String = """
        |<?xml version="1.0" encoding="UTF-8"?>
        |<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
        |<plist version="1.0">
        |<dict>
        |    <key>Label</key>
        |    <string>$LABEL</string>
        |    <key>ProgramArguments</key>
        |    <array>
        |        <string>${xml(path)}</string>
        |    </array>
        |    <key>RunAtLoad</key>
        |    <true/>
        |    <key>ProcessType</key>
        |    <string>Interactive</string>
        |</dict>
        |</plist>
        |""".trimMargin()

    private fun desktopEntry(path: String): String = """
        |[Desktop Entry]
        |Type=Application
        |Name=Quests
        |Comment=Open Quests at login
        |Exec="${path.replace("\"", "\\\"")}"
        |Icon=$LABEL
        |X-GNOME-Autostart-enabled=true
        |""".trimMargin()

    private fun xml(text: String): String =
        text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
}
