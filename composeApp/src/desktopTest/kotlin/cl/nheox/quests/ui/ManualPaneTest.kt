package cl.nheox.quests.ui

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.use
import cl.nheox.quests.i18n.StringsEn
import cl.nheox.quests.projection.WithStore
import cl.nheox.quests.ui.theme.QuestsTheme
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse

/** The manual beside the app, used as a reader would. */
class ManualPaneTest : WithStore() {
    private val search = Offset(150f, 68f)
    private val firstFound = Offset(100f, 111f)

    @Test
    fun `a topic that a search unfolded folds with a click, and unfolds with the next`() {
        val app = AppState(store, clock)
        ImageComposeScene(344, 700) {
            QuestsTheme(dark = false, strings = StringsEn) { ManualPane(app, Commands(app, state, NoActions, StringsEn)) }
        }.use {
            it.settle()
            it.click(search)
            it.type("energy")

            it.click(firstFound)
            val folded = it.picture()
            it.click(firstFound)
            assertFalse(folded.contentEquals(it.picture()))
            it.click(firstFound)
            assertContentEquals(folded, it.picture())
        }
    }
}
