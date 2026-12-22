package cl.nheox.quests

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import cl.nheox.quests.i18n.StringsEn
import cl.nheox.quests.platform.InstallFailure
import cl.nheox.quests.platform.InstallOffer
import cl.nheox.quests.ui.Scene
import cl.nheox.quests.ui.theme.QuestsTheme
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** The installer's window, used with the keyboard and with the pointer. */
class InstallerWindowTest {
    private val offer = InstallOffer(Path.of("/Volumes/Quests/Quests.app"), Path.of("/Applications/Quests.app"), 193_000_000, replaces = false)
    private var stage: InstallStage by mutableStateOf(InstallStage.Ready)
    private val asked = mutableListOf<String>()

    private val button = Offset(280f, 358f)
    private val licence = Offset(496f, 431f)

    private fun window(use: Scene.() -> Unit) = Scene(560, 460) {
        QuestsTheme(dark = true, strings = StringsEn) {
            InstallerContent(
                offer,
                stage,
                licence = (1..200).joinToString("\n") { "Line $it" },
                onInstall = { asked += "install" },
                onOpen = { asked += "open" },
                onShowInFinder = { asked += "show" },
                onClose = { asked += "close" },
            )
        }
    }.use {
        it.settle()
        it.use()
    }

    /** What [use] asks for at each stage in turn. */
    private fun Scene.atEachStage(use: Scene.() -> Unit): List<String> = STAGES.map {
        stage = it
        settle()
        asked.clear()
        use()
        asked.joinToString()
    }

    @Test
    fun `there is one button, which stays in its place and does what comes next`() = window {
        assertEquals(listOf("install", "", "open", "install", "show"), atEachStage { click(button) })
    }

    @Test
    fun `Enter does what the button does, and Escape closes, except in the middle of copying`() = window {
        assertEquals(listOf("install", "", "open", "install", "show"), atEachStage { strike(Key.Enter) })
        assertEquals(listOf("close", "", "close", "close", "close"), atEachStage { strike(Key.Escape) })
    }

    @Test
    fun `the licence can be read with the keys, and Escape and Enter go back from it`() = window {
        val before = picture()
        listOf(Key.Escape, Key.Enter).forEach { back ->
            click(licence)
            val top = picture()
            strike(Key.PageDown)
            assertFalse(top.contentEquals(picture()))
            strike(Key.MoveHome)
            assertContentEquals(top, picture())

            strike(back)
            pointTo(Offset.Zero)
            assertContentEquals(before, picture())
        }
        assertEquals(emptyList(), asked)
    }

    private companion object {
        val STAGES = listOf(
            InstallStage.Ready,
            InstallStage.Copying(0.4f),
            InstallStage.Done,
            InstallStage.Failed(InstallFailure.StillOpen),
            InstallStage.Failed(InstallFailure.CannotWrite),
        )
    }
}
