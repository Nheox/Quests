package cl.nheox.quests.ui

import cl.nheox.quests.domain.LaunchView
import cl.nheox.quests.domain.QuestView

/** Which top-level screen is showing. */
public sealed interface Route {
    /** Where things stand, at a glance (§7.5). */
    public data object Standing : Route

    public data class Quests(val view: QuestView) : Route

    public data object Skills : Route

    public data object Rewards : Route

    public data object Inventory : Route

    /** Things to buy with reward points, kept apart from the rewards the user invents. */
    public data object Shop : Route

    public data object Profile : Route

    public data object Scratchpad : Route

    public data object Insight : Route

    public data object Settings : Route

    public companion object {
        public val Planner: Route = Quests(QuestView.WEEK)
    }
}

/** The screen a [LaunchView] setting opens the app on. */
public fun launchRoute(view: LaunchView): Route = when (view) {
    LaunchView.PLANNER -> Route.Planner
    LaunchView.STANDING -> Route.Standing
    LaunchView.TODAY -> Route.Quests(QuestView.TODAY)
    LaunchView.ALL -> Route.Quests(QuestView.ALL)
    LaunchView.PLAN -> Route.Quests(QuestView.PLAN)
}

/** A modal layer over whatever is showing. */
public sealed interface Overlay {
    public data object CommandPalette : Overlay

    public data object Suggester : Overlay

    public data class Reschedule(val questIds: List<String>) : Overlay

    public data class SkillPicker(val questIds: List<String>) : Overlay

    /** "Move under…": a new parent for these quests, chosen in the picker. */
    public data class MoveUnder(val questIds: List<String>) : Overlay

    /** A skill being added, with no [id], or changed. */
    public data class SkillForm(val id: String? = null) : Overlay

    /** A reward being added or changed. */
    public data class RewardForm(val id: String? = null) : Overlay

    /** Something in the inventory being added or changed. */
    public data class ItemForm(val id: String? = null) : Overlay

    /** "Delete this?", for a skill, a reward or an item: unlike a quest, none of them can be brought back. */
    public data class Delete(val id: String) : Overlay
}
