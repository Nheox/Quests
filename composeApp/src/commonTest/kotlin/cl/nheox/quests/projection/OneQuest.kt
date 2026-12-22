package cl.nheox.quests.projection

// The commands take any number of quests. Most tests have one.

internal fun QuestStore.completeQuest(id: String): Unit = completeAll(listOf(id))

internal fun QuestStore.failQuest(id: String): Unit = failAll(listOf(id))

internal fun QuestStore.reopenQuest(id: String): Unit = reopenAll(listOf(id))

internal fun QuestStore.deleteQuest(id: String): Unit = deleteAll(listOf(id))
