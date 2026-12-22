package cl.nheox.quests.ui.screens

import cl.nheox.quests.projection.WithStore
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class ListsTest : WithStore() {

    @Test
    fun `skills go by category, the ones without last, and ties by name`() {
        store.createSkill("Writing", category = "Thesis")
        store.createSkill("Guitar")
        store.createSkill("Statistics", category = "Thesis ")
        store.createSkill("Pipetting", category = "Lab")

        fun names(sort: SkillSort, worked: Map<String, LocalDate> = emptyMap()) =
            byCategory(state.skills.values, sort) { worked[it.name] }.map { (category, skills) -> category to skills.map { it.name } }

        val byName = listOf("Lab" to listOf("Pipetting"), "Thesis" to listOf("Statistics", "Writing"), null to listOf("Guitar"))
        assertEquals(byName, names(SkillSort.NAME))
        assertEquals(byName, names(SkillSort.LEVEL), "all at nought, so by name")
        assertEquals(listOf("Writing", "Statistics"), names(SkillSort.RECENT, mapOf("Writing" to today))[1].second)
    }

    @Test
    fun `the scratchpad is copied as a checklist`() {
        store.addNote("Order more agar")
        store.toggleNote(store.addNote("Email the facility"))
        store.promoteNote(store.addNote("Book the room"))
        assertEquals(
            setOf("- [ ] Order more agar", "- [x] Email the facility", "- [x] Book the room"),
            checklist(state.globalNotes()).lines().toSet(),
        )
    }
}
