package cl.nheox.quests.events

import java.io.IOException
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption.CREATE
import java.nio.file.StandardOpenOption.READ
import java.nio.file.StandardOpenOption.TRUNCATE_EXISTING
import java.nio.file.StandardOpenOption.WRITE
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.stream.IntStream
import kotlin.io.path.createDirectories
import kotlin.io.path.exists
import kotlin.io.path.name
import kotlin.io.path.readBytes

/** A line that could not be read, kept so the UI can say so instead of guessing. */
public data class SkippedLine(
    val file: String,
    val lineNumber: Int,
    val content: String,
    val reason: String,
)

public data class LoadResult(
    val events: List<Event>,
    val skipped: List<SkippedLine> = emptyList(),
    val filesRead: List<String> = emptyList(),
) {
    public val isEmpty: Boolean get() = events.isEmpty()
}

/**
 * The folder the user chose. Everything lives here as plain text, and the app
 * holds no authoritative state of its own — it replays this on launch.
 */
public class Vault(public val root: Path) {
    public val snapshotsDir: Path get() = root.resolve("snapshots")
    public val exportDir: Path get() = root.resolve("export")

    public fun logFile(device: String): Path = root.resolve(DeviceIdentity(device).logFileName)

    public fun prepare() {
        root.createDirectories()
        snapshotsDir.createDirectories()
        exportDir.createDirectories()
    }

    public companion object {
        public const val DEFAULT_FOLDER_NAME: String = "Quests"
    }
}

/**
 * Reads every log in the vault and appends only to this device's own.
 *
 * Reads are deliberately forgiving. A synced folder is a hostile environment:
 * a sync client can leave a half-written line behind, and the user is
 * encouraged to open these files in an editor. One bad line must cost one line,
 * never the whole history — so lines that cannot be read are collected and
 * reported, not thrown.
 */
public class FileEventLog(
    private val vault: Vault,
    private val device: DeviceIdentity,
) {
    public fun load(): LoadResult {
        if (!vault.root.exists()) return LoadResult(emptyList())

        val events = mutableListOf<Event>()
        val skipped = mutableListOf<SkippedLine>()
        val filesRead = mutableListOf<String>()
        // A snapshot and a not-yet-emptied log can legitimately carry the same
        // event. The clock is globally unique, so it is also what tells them apart.
        val seenClocks = HashSet<String>()
        fun add(event: Event) {
            if (seenClocks.add(event.hlc)) events += event
        }

        for ((file, snapshot) in Snapshots.newest(vault)) {
            filesRead += file.name
            snapshot.events.forEach(::add)
        }

        for (file in DeviceIdentity.logFiles(vault.root)) {
            filesRead += file.name
            try {
                for (line in read(file)) {
                    line.event?.let(::add)
                    line.problem?.let { skipped += SkippedLine(file.name, line.number, line.text.take(240), it) }
                }
            } catch (error: IOException) {
                skipped += SkippedLine(file.name, 0, "", error.message ?: "unreadable")
            }
        }

        return LoadResult(events, skipped, filesRead)
    }

    /**
     * Every line of [file] with something on it.
     *
     * Reading JSON is most of what opening a long history costs, and no line
     * needs another, so a long log is shared out between the processor's cores.
     */
    private fun read(file: Path): List<LogLine> {
        // Bytes that are not text are replaced rather than refused: refusing
        // them would cost every line after the first bad one.
        val lines = file.readBytes().decodeToString().lines()
        val numbers = IntStream.range(0, lines.size)
        return (if (lines.size < SHARED_FROM) numbers else numbers.parallel())
            .filter { lines[it].isNotBlank() }
            .mapToObj { LogLine(it + 1, lines[it].trim()) }
            .toList()
    }

    /**
     * Appends to this device's own log: all of [events], or none of them and
     * an [IOException] when the disk is full or the folder is out of reach. A
     * folder that has gone is not made again, because one with only the latest
     * changes in it would pass for the whole history at the next launch.
     *
     * The lines are with the system when this returns, so a crash of the app
     * cannot lose them. Having the drive itself confirm them takes tens of
     * milliseconds on some Macs — several frames, for every quest ticked off —
     * so that follows a moment later (see [flush]) and only a power cut in
     * between could cost a change.
     */
    public fun append(events: List<Event>) {
        if (events.isEmpty()) return
        val lines = events.joinToString("") { EventCodec.encode(it) + "\n" }
        FileChannel.open(ownLogFile(), CREATE, READ, WRITE).use { it.append(lines) }
        confirmSoon()
    }

    /** Set while a confirmation has been asked for and has not begun, so that a burst of changes costs one. */
    private val waiting = AtomicBoolean()

    @Volatile
    private var confirmed: CompletableFuture<Void> = CompletableFuture.completedFuture(null)

    private fun confirmSoon() {
        if (!waiting.compareAndSet(false, true)) return
        confirmed = confirmed.thenRunAsync {
            waiting.set(false)
            // A drive that cannot promise more than it already has is not worth
            // stopping for: the lines are written.
            runCatching { FileChannel.open(ownLogFile(), WRITE).use { it.force(false) } }
        }
    }

    /** Waits for the drive to have everything written so far, for the end of the app. */
    public fun flush() {
        runCatching { confirmed.get(2, TimeUnit.SECONDS) }
    }

    public fun ownLogFile(): Path = vault.logFile(device.id)

    /**
     * Empties this device's own log, the only file it may rewrite, once a
     * snapshot holds what was in it.
     *
     * Lines the snapshot does not have stay where they are: those that could
     * not be read, which are the user's to mend, and those another device
     * signed, which end up here when a log is copied to a new computer.
     */
    internal fun clearOwnLog() {
        val target = ownLogFile()
        if (!target.exists()) return
        val unsaved = read(target).filter { it.event?.device != device.id }
        val temp = target.resolveSibling(target.name + ".tmp")
        writeThrough(temp, unsaved.joinToString("") { it.text + "\n" })
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING)
    }

    private class LogLine(val number: Int, val text: String) {
        private val decoded: Event? = EventCodec.decodeOrNull(text)
        val problem: String? = when {
            decoded == null -> "unparseable"
            decoded.clock == null -> "bad clock"
            else -> null
        }
        val event: Event? = decoded.takeIf { problem == null }
    }

    private companion object {
        /** About what one core reads in the time it takes to wake the others. */
        const val SHARED_FROM = 500
    }
}

/** Writes [text] as the whole of [file], and returns once the drive itself has it. */
internal fun writeThrough(file: Path, text: String) {
    FileChannel.open(file, CREATE, WRITE, TRUNCATE_EXISTING).use {
        it.write(text)
        it.force(true)
    }
}

/** Adds [lines] at the end of the file, or leaves the file as it was. */
private fun FileChannel.append(lines: String) {
    val end = size()
    position(end)
    try {
        // An editor can leave the last line without its end, and what is
        // written next would then be joined to it and neither could be read.
        write(if (endsALine(end)) lines else "\n" + lines)
    } catch (error: IOException) {
        // The same goes for the half line a full disk leaves behind.
        runCatching { truncate(end) }
        throw error
    }
}

private fun FileChannel.endsALine(end: Long): Boolean {
    val last = ByteBuffer.allocate(1)
    return end == 0L || (read(last, end - 1) == 1 && last.get(0) == '\n'.code.toByte())
}

private fun FileChannel.write(text: String) {
    val bytes = ByteBuffer.wrap(text.encodeToByteArray())
    while (bytes.hasRemaining()) write(bytes)
}
