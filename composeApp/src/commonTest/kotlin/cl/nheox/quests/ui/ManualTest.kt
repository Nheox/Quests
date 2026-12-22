package cl.nheox.quests.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class ManualTest {

    @Test
    fun `the manual parses into titled sections`() {
        val sections = Manual.parse(
            """
            # Quests

            Intro line.

            ## First
            A **bold** paragraph
            over two lines.

            - one
            - two
            """.trimIndent(),
        )
        assertEquals(listOf("", "First"), sections.map { it.title })
        assertEquals(3, sections[1].blocks.size)
        assertEquals("A **bold** paragraph over two lines.", sections[1].blocks.first().text)
    }

    @Test
    fun `a quotation is for whoever reads the file, and not shown in the app`() {
        val sections = Manual.parse("# Quests\n\n> Press F1 in the app.\n\nIntro line.")
        assertEquals(listOf("Intro line."), sections.single().blocks.map { it.text })
    }
}
