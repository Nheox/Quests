package cl.nheox.quests.export

import cl.nheox.quests.domain.Difficulty
import cl.nheox.quests.domain.Fear
import cl.nheox.quests.i18n.StringsEn
import cl.nheox.quests.projection.QuestDraft
import cl.nheox.quests.projection.WithStore
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class QuestTextTest : WithStore() {

    private fun text(draft: QuestDraft) = QuestText.render(quest(store.createQuest(draft)), state, StringsEn)

    @Test
    fun `a quest reads on its own once it is pasted somewhere else`() {
        val skills = listOf("Writing", "Bioinformatics").map { store.createSkill(it) }.toSet()
        assertEquals(
            """
            Write the methods
            Date: Friday 23 October, 14:30
            Duration: 1h 30m
            Difficulty: High
            Fear: Mild
            Skills: Bioinformatics, Writing

            Ask about the read depth.
            """.trimIndent(),
            text(
                QuestDraft(
                    title = "Write the methods",
                    notes = "Ask about the read depth.\n",
                    difficulty = Difficulty.HIGH,
                    fear = Fear.MILD,
                    estimatedMinutes = 90,
                    dueDate = today.plusDays(1),
                    dueTime = LocalTime.of(14, 30),
                    skillIds = skills,
                ),
            ),
        )
    }

    @Test
    fun `what is not set is not mentioned`() {
        assertEquals("Buy gloves\nDifficulty: Moderate", text(QuestDraft("Buy gloves")))
    }
}
