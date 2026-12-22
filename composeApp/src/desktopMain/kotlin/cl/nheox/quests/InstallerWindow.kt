package cl.nheox.quests

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import cl.nheox.quests.domain.Language
import cl.nheox.quests.i18n.Strings
import cl.nheox.quests.i18n.Translations
import cl.nheox.quests.platform.InstallFailure
import cl.nheox.quests.platform.InstallOffer
import cl.nheox.quests.platform.MacInstall
import cl.nheox.quests.platform.MacIntegration
import cl.nheox.quests.ui.components.ButtonStyle
import cl.nheox.quests.ui.components.EdgeScrollbar
import cl.nheox.quests.ui.components.FocusArea
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.card
import cl.nheox.quests.ui.theme.Motion
import cl.nheox.quests.ui.theme.QuestsTheme
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.nio.file.Path
import kotlin.system.exitProcess

/**
 * Runs in place of the app when Quests is opened from its disk image. It does
 * not return: opening the installed app starts another process.
 */
internal fun runInstaller(source: Path) {
    val installer = Installer(MacInstall.offer(source))
    MacIntegration.install(MacIntegration.Handlers(quit = installer::leave))
    application(exitProcessOnExit = false) { InstallerWindow(installer) }
    installer.finish()
    MacIntegration.finishQuit()
    exitProcess(0)
}

/** How far an installation has come. */
internal sealed interface InstallStage {
    data object Ready : InstallStage

    /** [done] of the app is copied, from 0 to 1. */
    data class Copying(val done: Float) : InstallStage

    data object Done : InstallStage

    data class Failed(val why: InstallFailure) : InstallStage
}

/** The work behind the window's one button, off the windows' thread. */
private class Installer(val offer: InstallOffer) {
    var stage: InstallStage by mutableStateOf(InstallStage.Ready)
        private set
    var leaving by mutableStateOf(false)
        private set

    private val scope = CoroutineScope(Dispatchers.IO)
    private var work: Job? = null

    fun install() = start {
        stage = InstallStage.Copying(0f)
        val failure = MacInstall.install(offer) { done ->
            // Where it stops when the window is closed in the middle.
            ensureActive()
            stage = InstallStage.Copying(done)
        }
        stage = failure?.let(InstallStage::Failed) ?: InstallStage.Done
    }

    fun open() = start {
        MacInstall.open(offer)
        leave()
    }

    fun showInFinder() = start { MacInstall.showInFinder(offer) }

    fun leave() {
        leaving = true
    }

    /** Leaves nothing half done, and nothing open that is not needed any more. */
    fun finish() {
        runBlocking { work?.cancelAndJoin() }
        if (stage == InstallStage.Done) MacInstall.eject(offer)
    }

    /** One thing at a time, however often the button is pressed. */
    private fun start(what: suspend CoroutineScope.() -> Unit) {
        if (work?.isActive != true) work = scope.launch(block = what)
    }
}

@Composable
private fun ApplicationScope.InstallerWindow(installer: Installer) {
    val text = remember { Translations.of(Language.EN) }
    val frame = rememberWindowState(size = DpSize(560.dp, 460.dp), position = WindowPosition(Alignment.Center))
    LaunchedEffect(installer.leaving) { if (installer.leaving) exitApplication() }
    Window(onCloseRequest = ::exitApplication, title = text.installerTitle, resizable = false, state = frame) {
        LaunchedEffect(window) { MacIntegration.drawBehindTitleBar(window.rootPane) }
        QuestsTheme(dark = isSystemInDarkTheme(), strings = text) {
            InstallerContent(
                installer.offer,
                installer.stage,
                licence = remember { bundledText("LICENSE") },
                onInstall = installer::install,
                onOpen = installer::open,
                onShowInFinder = installer::showInFinder,
                onClose = ::exitApplication,
            )
        }
    }
}

/**
 * One window and one button. The mark above it is the app's own icon, a Q whose
 * bowl is the ring that shows progress everywhere in Quests, so here it is the
 * progress: the ring runs round as the app is copied, and the tail crosses it
 * when the app is in place.
 *
 * Every line has its room whether or not there is something to say, so nothing
 * moves under the pointer from one stage to the next.
 */
@Composable
internal fun InstallerContent(
    offer: InstallOffer,
    stage: InstallStage,
    licence: String,
    onInstall: () -> Unit,
    onOpen: () -> Unit,
    onShowInFinder: () -> Unit,
    onClose: () -> Unit,
) {
    val text = strings
    val scope = rememberCoroutineScope()
    val rootFocus = remember { FocusRequester() }
    val pages = rememberScrollState()
    var reading by remember { mutableStateOf(false) }
    val act = when {
        reading -> { { reading = false } }
        stage is InstallStage.Copying -> { {} }
        stage == InstallStage.Done -> onOpen
        stage is InstallStage.Failed && stage.why == InstallFailure.CannotWrite -> onShowInFinder
        else -> onInstall
    }

    FocusArea(
        Modifier
            .fillMaxSize()
            .background(theme.background)
            // After the focused button, so that Enter presses that one first.
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.Enter, Key.NumPadEnter -> act()
                    Key.Escape -> if (reading) reading = false else if (stage !is InstallStage.Copying) onClose()
                    else -> {
                        val lines = if (reading) SCROLLING[event.key] ?: return@onKeyEvent false else return@onKeyEvent false
                        scope.launch { pages.animateScrollTo((pages.value + lines * pages.viewportSize).toInt(), Motion.tween(Motion.MEDIUM)) }
                    }
                }
                true
            }
            .focusRequester(rootFocus)
            .focusable(),
    ) {
        val copied = when (stage) {
            is InstallStage.Copying -> stage.done
            is InstallStage.Failed -> 0f
            else -> 1f
        }
        val ring by animateFloatAsState(copied, Motion.tween(Motion.MEDIUM))
        val colors = theme
        Canvas(Modifier.fillMaxSize()) { drawWeekBehind(colors, ring) }
        Column(
            Modifier.fillMaxSize().padding(horizontal = Space.xxl).padding(top = 52.dp, bottom = Space.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (reading) {
                LicencePage(licence, pages, onBack = { reading = false })
            } else {
                InstallPage(offer, stage, ring, act, onLicence = { reading = true })
            }
        }
    }

    // Off the button that has just gone, or the keyboard would be nowhere.
    LaunchedEffect(reading) { rootFocus.requestFocus() }
}

@Composable
private fun ColumnScope.InstallPage(offer: InstallOffer, stage: InstallStage, ring: Float, onAct: () -> Unit, onLicence: () -> Unit) {
    val text = strings
    val folder = text.installerFolder(own = offer.personal)
    InstallMark(stage, ring, Modifier.size(MARK))
    Spacer(Modifier.height(Space.xl))
    Text(
        when {
            stage == InstallStage.Done -> text.installerDone
            offer.replaces -> text.installerReplace
            else -> text.installerTitle
        },
        style = MaterialTheme.typography.displaySmall,
        color = theme.text,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(Space.sm))
    Box(Modifier.heightIn(min = 40.dp).widthIn(max = 400.dp), contentAlignment = Alignment.TopCenter) {
        Text(
            when (stage) {
                is InstallStage.Failed -> failureText(stage.why, offer, text)
                InstallStage.Done -> text.installerDoneBody(folder)
                else -> if (offer.replaces) text.installerReplaceBody else text.installerBody
            },
            style = MaterialTheme.typography.bodyLarge,
            color = if (stage is InstallStage.Failed) theme.text else theme.textMuted,
            textAlign = TextAlign.Center,
        )
    }
    Spacer(Modifier.height(Space.lg))
    QuestButton(
        when (stage) {
            InstallStage.Ready -> if (offer.replaces) text.installerReplaceAction else text.installerAction
            is InstallStage.Copying -> text.installerInstalling
            InstallStage.Done -> text.installerOpen
            is InstallStage.Failed -> if (stage.why == InstallFailure.CannotWrite) text.installerShowInFinder else text.installerAgain
        },
        onClick = onAct,
        modifier = Modifier.height(36.dp).widthIn(min = 184.dp),
        style = ButtonStyle.PRIMARY,
        enabled = stage !is InstallStage.Copying,
    )
    Spacer(Modifier.height(Space.md))
    Text(
        when (stage) {
            InstallStage.Ready -> text.installerWhere(folder, megabytes(offer.bytes))
            is InstallStage.Copying -> text.installerCopying(folder)
            else -> ""
        },
        style = MaterialTheme.typography.bodySmall,
        color = theme.textFaint,
    )
    Spacer(Modifier.weight(1f))
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text.installerVersion(BuildInfo.VERSION), style = MaterialTheme.typography.labelMedium, color = theme.textFaint)
        QuestButton(text.installerLicence, onClick = onLicence, style = ButtonStyle.QUIET, compact = true)
    }
}

/** The licence, to read for whoever wants to. It asks nothing of someone who only uses the app, so neither does this. */
@Composable
private fun ColumnScope.LicencePage(licence: String, pages: ScrollState, onBack: () -> Unit) {
    val text = strings
    Text(text.installerLicence, style = MaterialTheme.typography.headlineMedium, color = theme.text)
    Spacer(Modifier.height(Space.xs))
    Text(text.settingsLicence, style = MaterialTheme.typography.bodyMedium, color = theme.textMuted)
    Spacer(Modifier.height(Space.lg))
    Box(Modifier.fillMaxWidth().weight(1f).card()) {
        Text(
            licence,
            Modifier.fillMaxSize().verticalScroll(pages).padding(Space.md),
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 9.5.sp, lineHeight = 14.sp),
            color = theme.textMuted,
        )
        EdgeScrollbar(pages)
    }
    Spacer(Modifier.height(Space.md))
    QuestButton(text.installerBack, onClick = onBack, style = ButtonStyle.PLAIN, modifier = Modifier.widthIn(min = 96.dp))
}

private fun failureText(why: InstallFailure, offer: InstallOffer, text: Strings): String = when (why) {
    is InstallFailure.NoRoom -> text.installerNoRoom(megabytes(offer.bytes), megabytes(why.free))
    InstallFailure.CannotWrite -> text.installerCannotWrite(text.installerFolder(own = offer.personal))
    InstallFailure.StillOpen -> text.installerStillOpen
}

/** As the Finder counts them: a thousand thousands. */
private fun megabytes(bytes: Long): Int = (bytes / 1_000_000).toInt()

/** The app's mark, whole while nothing is happening and drawn by the copying itself. */
@Composable
private fun InstallMark(stage: InstallStage, ring: Float, modifier: Modifier) {
    val copying = stage is InstallStage.Copying
    // The tail waits for the ring, as in writing it.
    val whole = !copying && stage !is InstallStage.Failed && ring == 1f
    val tail by animateFloatAsState(if (whole) 1f else 0f, Motion.tween(Motion.MEDIUM))
    val counting by animateFloatAsState(if (copying) 1f else 0f, Motion.tween(Motion.SHORT))
    // What a finished quest deserves: one burst, and then it is quiet again.
    val burst = remember { Animatable(1f) }
    LaunchedEffect(whole && stage == InstallStage.Done) {
        if (whole && stage == InstallStage.Done) {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(BURST_MILLIS, easing = Motion.easing))
        }
    }
    val colors = theme
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { drawMark(colors, ring, tail, burst.value) }
        Text(
            "${(ring * 100).toInt()}%",
            Modifier.alpha(counting),
            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
            color = theme.text,
        )
    }
}

private val MARK = 168.dp
private const val BURST_MILLIS = 900

/** How far each key goes in the licence, in heights of what can be seen of it. */
private val SCROLLING = mapOf(
    Key.DirectionDown to 0.2f,
    Key.DirectionUp to -0.2f,
    Key.PageDown to 0.9f,
    Key.Spacebar to 0.9f,
    Key.PageUp to -0.9f,
    Key.MoveHome to -1000f,
    Key.MoveEnd to 1000f,
)
