package cl.nheox.quests.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Whether everything can be read, by the measure the accessibility guidelines (WCAG 2.2) use. */
class PaletteTest {

    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    private fun check(least: Float, colours: Map<String, Color>, surfaces: Map<String, Color>) = colours.forEach { (name, colour) ->
        surfaces.forEach { (surface, behind) ->
            val measured = contrast(colour, behind)
            assertTrue(measured >= least, "$name on $surface: $measured, and it needs $least")
        }
    }

    private val themes = listOf(DarkColors, LightColors)

    private fun QuestColors.surfaces() = mapOf("background" to background, "surface" to surface, "card" to card)

    @Test
    fun `words can be read on everything they are written on`() = themes.forEach {
        check(4.5f, mapOf("text" to it.text, "muted" to it.textMuted, "faint" to it.textFaint), it.surfaces())
        check(4.5f, mapOf("on the accent" to it.onAccent), mapOf("accent" to it.accent))
    }

    @Test
    fun `colours that say something stand out from the card they are on`() = themes.forEach {
        val said = mapOf("accent" to it.accent, "earned" to it.progression, "done" to it.success, "late" to it.danger, "over" to it.warning)
        check(4.5f, said, mapOf("card" to it.card))
    }

    @Test
    fun `every rating and every skill can be made out on a card`() {
        fun List<Color>.named(name: String) = withIndex().associate { (index, colour) -> "$name $index" to colour }
        with(Palette) {
            check(3f, difficultyRamp.named("difficulty") + fearRamp.named("fear") + urgencyRamp.named("urgency") + skillWheel.named("skill"), mapOf("card" to inkCard))
            check(
                3f,
                difficultyRampOnPaper.named("difficulty") + fearRampOnPaper.named("fear") + urgencyRampOnPaper.named("urgency") +
                    skillWheelOnPaper.named("skill"),
                mapOf("card" to paperCard),
            )
        }
    }

    @Test
    fun `a skill keeps its place on the wheel in both themes`() {
        assertEquals(Palette.skillWheel.size, Palette.skillWheelOnPaper.size)
        listOf("s_1", "s_2", "s_01MAE81VXZXD4E3A7M3MQXW6YG").forEach { id ->
            val spoke = Palette.skillSpoke(id)
            assertTrue(spoke in Palette.skillWheel.indices)
            assertEquals(Palette.skillWheel[spoke], DarkColors.skill(id))
            assertEquals(Palette.skillWheelOnPaper[spoke], LightColors.skill(id))
        }
    }
}
