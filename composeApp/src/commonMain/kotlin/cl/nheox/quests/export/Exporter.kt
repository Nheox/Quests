package cl.nheox.quests.export

import cl.nheox.quests.domain.Clock
import cl.nheox.quests.domain.Settings
import cl.nheox.quests.events.Vault
import cl.nheox.quests.projection.QuestsState
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption

/**
 * Writes the generated files into the vault's `export/` folder.
 *
 * Both files are written atomically, via a temporary file and a rename. A
 * calendar client polling the feed while it is half-written would either fail to
 * parse it or — worse — import a truncated one and quietly drop the rest of the
 * user's reminders.
 */
public class Exporter(
    private val vault: Vault,
    private val clock: Clock,
) {
    /**
     * Writes the files that [settings] ask for, and returns what went wrong.
     *
     * One at a time: "Export now" can be pressed while a change is being
     * written out in the background.
     */
    @Synchronized
    public fun exportAll(state: QuestsState, settings: Settings = state.settings): List<String> {
        val errors = mutableListOf<String>()
        fun write(name: String, what: String, content: () -> String) {
            runCatching { writeAtomically(vault.exportDir.resolve(name), content()) }.onFailure { errors += "$what: ${it.message}" }
        }
        if (settings.icsExportEnabled) write(ICS_NAME, "calendar") { IcsExport.render(state, clock) }
        if (settings.markdownExportEnabled) write(MARKDOWN_NAME, "markdown") { MarkdownExport.render(state, clock) }
        return errors
    }

    /**
     * Writes an exported branch to `export/branches/` and returns the path,
     * relative to the data folder, to tell the user where it went.
     */
    public fun writeBranch(fileName: String, markdown: String): String {
        val target = vault.exportDir.resolve(BRANCHES_DIR).resolve(fileName)
        writeAtomically(target, markdown)
        return vault.root.relativize(target).toString()
    }

    private fun writeAtomically(target: Path, content: String) {
        // A data folder that has gone is not made again for this: the next
        // launch would find it, empty, and take it for the real one.
        if (!Files.isDirectory(vault.root)) throw NoSuchFileException(vault.root.toString())
        Files.createDirectories(target.parent)
        val temp = target.resolveSibling(target.fileName.toString() + ".tmp")
        Files.write(
            temp,
            content.toByteArray(StandardCharsets.UTF_8),
            StandardOpenOption.CREATE,
            StandardOpenOption.TRUNCATE_EXISTING,
            StandardOpenOption.WRITE,
        )
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING)
    }

    public companion object {
        public const val ICS_NAME: String = "quests.ics"
        public const val MARKDOWN_NAME: String = "quests.md"
        public const val BRANCHES_DIR: String = "branches"
    }
}
