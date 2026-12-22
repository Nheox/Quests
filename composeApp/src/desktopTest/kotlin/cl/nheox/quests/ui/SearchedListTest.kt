package cl.nheox.quests.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.use
import cl.nheox.quests.i18n.StringsEn
import cl.nheox.quests.projection.WithStore
import cl.nheox.quests.ui.components.PickerOption
import cl.nheox.quests.ui.components.PickerPanel
import cl.nheox.quests.ui.theme.QuestsTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Which line Enter chooses in a list that is searched by typing, with the pointer lying over it or not. */
class SearchedListTest : WithStore() {
    private val skills = listOf(
        "Admin", "Bioinformatics", "Cooking", "Cycling", "English", "Fish health", "Guitar",
        "Histology", "Lab work", "Microscopy", "Networking", "Outreach", "Reading", "Statistics",
    )

    /** Over one of the lines, below the search field. */
    private val overAList = Offset(150f, 200f)

    private fun window(content: @Composable () -> Unit, work: ImageComposeScene.() -> Unit) = ImageComposeScene(320, 420) {
        QuestsTheme(dark = false, strings = StringsEn, clock = clock, content = content)
    }.use {
        it.settle()
        it.work()
        it.strike(Key.Enter)
    }

    private fun picked(work: ImageComposeScene.() -> Unit): String? {
        var picked: String? = null
        window(
            {
                PickerPanel(
                    options = skills.map { PickerOption(it, it) },
                    selected = emptySet(),
                    onPick = { picked = it },
                    onDismiss = {},
                    searchPlaceholder = "",
                    create = { picked = "a new one, $it" },
                )
            },
            work,
        )
        return picked
    }

    @Test
    fun `typing goes to the first match, wherever the highlight was`() {
        assertEquals("Cycling", picked { type("cy") })
        assertEquals(
            "Cycling",
            picked {
                strike(Key.DirectionDown, times = 5)
                type("cy")
            },
        )
        assertEquals("a new one, cycle", picked { type("cycle") })
    }

    @Test
    fun `a pointer at rest leaves the highlight to the keys`() {
        assertEquals(
            "Cycling",
            picked {
                pointTo(overAList)
                type("cy")
            },
        )
        assertEquals(
            skills.last(),
            picked {
                pointTo(overAList)
                strike(Key.DirectionDown, times = skills.lastIndex)
            },
        )
    }

    @Test
    fun `one that moves takes it, and the keys go on from there`() {
        fun ImageComposeScene.movePointer() {
            pointTo(overAList)
            pointTo(overAList + Offset(1f, 0f))
        }
        val under = skills.indexOf(picked { movePointer() })
        assertTrue(under > 0)
        assertEquals(
            skills[under + 1],
            picked {
                movePointer()
                strike(Key.DirectionDown)
            },
        )
    }

    @Test
    fun `the command palette works the same way`() {
        val app = AppState(store, clock)
        val commands = Commands(app, state, NoActions, StringsEn)
        repeat(3) { add("Sample tank $it", today) }
        app.overlay = Overlay.CommandPalette
        window({ Overlays(app, state, commands) }) {
            pointTo(overAList)
            type("sample tank")
            strike(Key.DirectionDown, times = 2)
        }
        assertEquals("Sample tank 2", quest(app.selectedId!!).title)
    }
}
