package cl.nheox.quests.platform

import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.nio.file.attribute.BasicFileAttributes
import java.nio.file.attribute.PosixFileAttributeView
import java.util.concurrent.TimeUnit

/** What installing would do. */
public data class InstallOffer(
    /** The app on the disk image. */
    val source: Path,
    /** Where it goes, its own name included. */
    val target: Path,
    val bytes: Long,
    /** There is a Quests at [target] already. */
    val replaces: Boolean,
) {
    /** In the person's own Applications folder, because this account may not change the one everybody shares. */
    val personal: Boolean get() = target.parent != SHARED

    public companion object {
        public val SHARED: Path = Path.of("/Applications")
    }
}

/** Why Quests is not where it should be. */
public sealed interface InstallFailure {
    public data class NoRoom(val free: Long) : InstallFailure

    public data object CannotWrite : InstallFailure

    /** The Quests that was open did not quit. */
    public data object StillOpen : InstallFailure
}

/**
 * Puts Quests into Applications when it is opened from its disk image, so that
 * installing is one button rather than knowing which icon to drag where.
 *
 * The new app is copied beside its place first and only then takes it, so
 * whatever goes wrong, there is a whole Quests there or none: never half of
 * one, and never none where there was one before.
 */
public object MacInstall {
    /**
     * The app, if it runs from a disk image, which is the one place it can be
     * opened from but not stay. [launcher] is the program inside it.
     */
    public fun source(launcher: String?): Path? {
        // Quests.app/Contents/MacOS/Quests
        val app = launcher?.let { Path.of(it).toAbsolutePath().parent?.parent?.parent }
        if (app?.fileName?.toString()?.endsWith(".app") != true) return null
        return app.takeIf { runCatching { Files.getFileStore(it).isReadOnly }.getOrDefault(false) }
    }

    /** The first of [folders] this account can write to is where [source] would go. */
    public fun offer(
        source: Path,
        folders: List<Path> = listOf(InstallOffer.SHARED, Path.of(System.getProperty("user.home"), "Applications")),
    ): InstallOffer {
        val target = (folders.firstOrNull { Files.isWritable(it) } ?: folders.last()).resolve(source.fileName.toString())
        val bytes = Files.walk(source).use { files ->
            files.filter { Files.isRegularFile(it, LinkOption.NOFOLLOW_LINKS) }.mapToLong { Files.size(it) }.sum()
        }
        return InstallOffer(source, target, bytes, replaces = Files.exists(target, LinkOption.NOFOLLOW_LINKS))
    }

    /**
     * Installs, telling [progress] how much is copied, from 0 to 1. Returns
     * what went wrong, or null when Quests is in place.
     *
     * [progress] may throw to stop it, which leaves everything as it was.
     */
    public fun install(offer: InstallOffer, progress: (Float) -> Unit): InstallFailure? {
        val folder = offer.target.parent
        val beside = try {
            Files.createDirectories(folder)
            clearLeftovers(folder)
            // On the same volume as its place, or taking the place would be a copy again.
            Files.createTempDirectory(folder, STAGING)
        } catch (_: IOException) {
            return InstallFailure.CannotWrite
        }
        return try {
            if (freeSpace(folder) < offer.bytes + SPARE) return InstallFailure.NoRoom(freeSpace(folder))
            // Not called an app before it is one: macOS watches over what is in those.
            val new = beside.resolve("new")
            var copied = 0L
            copyTree(offer.source, new) {
                copied += it
                progress((copied.toFloat() / offer.bytes.coerceAtLeast(1)).coerceAtMost(1f))
            }
            if (!closeRunning(offer.source.fileName.toString())) return InstallFailure.StillOpen
            takePlace(new, offer.target, beside.resolve("old"))
            null
        } catch (_: IOException) {
            if (freeSpace(folder) < SPARE) InstallFailure.NoRoom(freeSpace(folder)) else InstallFailure.CannotWrite
        } finally {
            deleteTree(beside)
        }
    }

    /**
     * Opens the installed app, or shows where it is if macOS will not. As a new
     * one, or macOS would bring this one to the front, which has the same name.
     */
    public fun open(offer: InstallOffer) {
        if (!run("/usr/bin/open", "-n", offer.target.toString())) run("/usr/bin/open", "-R", offer.target.toString())
    }

    /** The disk image's own window, with the app and the Applications folder side by side. */
    public fun showInFinder(offer: InstallOffer) {
        run("/usr/bin/open", offer.source.parent.toString())
    }

    /**
     * Puts the disk image away, as soon as this app has quit and does not need
     * it any more. macOS can be busy with it for a while longer, so this asks
     * more than once.
     */
    public fun eject(offer: InstallOffer) {
        // -m gives what waits a process group of its own: macOS ends the app's whole group with the app.
        val once = """
            set -m
            { while kill -0 "$1"; do sleep 0.2; done
              until diskutil eject "$2" || [ $((tries += 1)) = 12 ]; do sleep 5; done
            } &
        """
        runCatching {
            ProcessBuilder("/bin/sh", "-c", once, "eject", ProcessHandle.current().pid().toString(), offer.source.parent.toString())
                .redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .start()
        }
    }

    private fun run(vararg command: String): Boolean = runCatching {
        val builder = ProcessBuilder(*command).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD)
        // This app's launcher sets it, to the disk image. The installed app would inherit it and take its libraries from there.
        builder.environment().remove("DYLD_LIBRARY_PATH")
        val process = builder.start()
        process.waitFor(OPEN_SECONDS, TimeUnit.SECONDS) && process.exitValue() == 0
    }.getOrDefault(false)

    private fun freeSpace(folder: Path): Long = runCatching { Files.getFileStore(folder).usableSpace }.getOrDefault(Long.MAX_VALUE)

    /** What an installer that was killed could not take away itself. */
    private fun clearLeftovers(folder: Path) {
        Files.newDirectoryStream(folder, "$STAGING[0-9]*").use { it.forEach(::deleteTree) }
    }

    private fun takePlace(new: Path, place: Path, old: Path) {
        val replaces = Files.exists(place, LinkOption.NOFOLLOW_LINKS)
        if (replaces) Files.move(place, old, StandardCopyOption.ATOMIC_MOVE)
        try {
            Files.move(new, place, StandardCopyOption.ATOMIC_MOVE)
        } catch (failure: IOException) {
            if (replaces) Files.move(old, place, StandardCopyOption.ATOMIC_MOVE)
            throw failure
        }
    }

    /**
     * Quits any other Quests, wherever it was opened from: only one can run at
     * a time, and it would be the old one. Its log is written as things
     * happen, so nothing is lost.
     */
    private fun closeRunning(app: String): Boolean {
        val running = ProcessHandle.allProcesses()
            .filter { it != ProcessHandle.current() && isFrom(app, it.info().command().orElse("")) }
            .toList()
        running.forEach { it.destroy() }
        return running.all { process -> runCatching { process.onExit().get(QUIT_SECONDS, TimeUnit.SECONDS) }.isSuccess }
    }

    /** Whether [command], the program of some process, is that of an app called [app]. */
    internal fun isFrom(app: String, command: String): Boolean = "/$app/Contents/MacOS/" in command

    private fun copyTree(from: Path, to: Path, copied: (Long) -> Unit) {
        fun Path.there() = if (this == from) to else to.resolve(from.relativize(this).toString())
        Files.walkFileTree(
            from,
            object : SimpleFileVisitor<Path>() {
                override fun preVisitDirectory(dir: Path, attributes: BasicFileAttributes): FileVisitResult {
                    Files.createDirectory(dir.there())
                    return FileVisitResult.CONTINUE
                }

                override fun visitFile(file: Path, attributes: BasicFileAttributes): FileVisitResult {
                    if (attributes.isSymbolicLink) {
                        Files.createSymbolicLink(file.there(), Files.readSymbolicLink(file))
                    } else {
                        copyFile(file, file.there(), copied)
                    }
                    return FileVisitResult.CONTINUE
                }

                override fun postVisitDirectory(dir: Path, failure: IOException?): FileVisitResult {
                    failure?.let { throw it }
                    copyAttributes(dir, dir.there())
                    return FileVisitResult.CONTINUE
                }
            },
        )
    }

    /** A piece at a time: a third of the app is a single file, and the ring should not stand still for it. */
    private fun copyFile(from: Path, to: Path, copied: (Long) -> Unit) {
        FileChannel.open(from, StandardOpenOption.READ).use { input ->
            FileChannel.open(to, StandardOpenOption.WRITE, StandardOpenOption.CREATE_NEW).use { output ->
                val size = input.size()
                var at = 0L
                while (at < size) {
                    val piece = input.transferTo(at, PIECE, output)
                    if (piece <= 0) throw IOException("$from ended early")
                    at += piece
                    copied(piece)
                }
            }
        }
        copyAttributes(from, to)
    }

    private fun copyAttributes(from: Path, to: Path) {
        Files.getFileAttributeView(from, PosixFileAttributeView::class.java)?.let { Files.setPosixFilePermissions(to, it.readAttributes().permissions()) }
        Files.setLastModifiedTime(to, Files.getLastModifiedTime(from))
    }

    private fun deleteTree(folder: Path) {
        runCatching {
            Files.walk(folder).use { files -> files.sorted(Comparator.reverseOrder()).forEach { Files.deleteIfExists(it) } }
        }
    }

    private const val STAGING = ".quests-"
    private const val PIECE = 1L shl 20
    private const val SPARE = 50L shl 20
    private const val OPEN_SECONDS = 20L
    private const val QUIT_SECONDS = 10L
}
