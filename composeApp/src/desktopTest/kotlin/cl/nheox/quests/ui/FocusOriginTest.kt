package cl.nheox.quests.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.use
import cl.nheox.quests.i18n.StringsEn
import cl.nheox.quests.ui.components.FocusArea
import cl.nheox.quests.ui.components.FocusOrigin
import cl.nheox.quests.ui.components.IconAction
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.QuestsTheme
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What a button shows of having the keyboard, which depends on how it came to have it. */
class FocusOriginTest {
    private val origin = FocusOrigin()
    private var clicks = 0

    private val first = Offset(14f, 14f)
    private val second = Offset(14f, 40f)
    private val beside = Offset(190f, 110f)

    /** Two buttons, one under the other. */
    private fun window(work: ImageComposeScene.() -> Unit) = ImageComposeScene(200, 120) {
        QuestsTheme(dark = false, strings = StringsEn) {
            FocusArea(origin = origin) {
                Column {
                    IconAction(Glyph.SEARCH, "Search", { clicks++ })
                    QuestButton("New quest", { clicks++ })
                }
            }
        }
    }.use {
        it.settle()
        it.work()
    }

    @Test
    fun `one that was clicked looks as it did before, once the pointer has left`() = window {
        val before = picture()
        listOf(first, second).forEach {
            click(it)
            pointTo(beside)
            assertContentEquals(before, picture())
        }
        assertEquals(2, clicks)
        assertTrue(origin.clicked)
    }

    @Test
    fun `one that Tab went to shows it, also after another was clicked`() = window {
        val before = picture()
        click(first)
        pointTo(beside)
        strike(Key.Tab)
        assertFalse(origin.clicked)
        assertFalse(before.contentEquals(picture()))
    }
}
