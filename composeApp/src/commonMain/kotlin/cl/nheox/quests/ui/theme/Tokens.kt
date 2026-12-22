package cl.nheox.quests.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The design system's raw values.
 *
 * Dark-first, and built for a desktop window rather than a scaled-up phone
 * screen — which is the stated reason this app exists at all (§7.6). Nothing
 * here is Material's default palette: the point was to stop looking like an
 * action-bar-era Android app.
 *
 * The ramps for difficulty, fear and urgency are the load-bearing part. Three
 * independent ratings on one row will turn into mush unless each has its own
 * visual language, so: difficulty is weight (a cool grey-to-violet ramp), fear
 * is temperature (cool to hot), and urgency is saturation (muted to alarming).
 * They stay distinguishable even side by side, and they stay distinguishable in
 * greyscale, which is the cheap test for whether a colour-blind user can read
 * them.
 *
 * Every ramp comes twice, for ink and for paper. A colour that glows on a dark
 * card is a pale smear on a white one, so the paper values are darker rather
 * than the same; [QuestColors] picks the right set, and screens ask it.
 */
public object Palette {
    // Ink: the dark theme, from the window up to whatever floats over it.
    public val ink: Color = Color(0xFF0F1317)
    public val inkRaised: Color = Color(0xFF14191F)
    public val inkCard: Color = Color(0xFF1A2027)
    public val inkFloating: Color = Color(0xFF232B34)
    public val inkThumb: Color = Color(0xFF47535F)
    public val inkHover: Color = Color(0xFF212932)
    public val inkBorder: Color = Color(0xFF252D36)
    public val inkBorderStrong: Color = Color(0xFF45525F)

    // Paper: the light theme, the other way round — cards are the brightest.
    public val paper: Color = Color(0xFFF6F7F9)
    public val paperRaised: Color = Color(0xFFECEEF2)
    public val paperCard: Color = Color(0xFFFFFFFF)
    public val paperFloating: Color = Color(0xFFFFFFFF)
    public val paperHover: Color = Color(0xFFE6E9EE)
    public val paperBorder: Color = Color(0xFFE0E4E9)
    public val paperBorderStrong: Color = Color(0xFFABB6C1)

    public val textOnInk: Color = Color(0xFFE8EDF2)
    public val textOnInkMuted: Color = Color(0xFFA6B3C0)
    public val textOnInkFaint: Color = Color(0xFF8492A1)
    public val textOnPaper: Color = Color(0xFF161C23)
    public val textOnPaperMuted: Color = Color(0xFF4A5764)
    public val textOnPaperFaint: Color = Color(0xFF5D6976)

    /** Progression: the colour of XP, levels and anything earned. */
    public val gold: Color = Color(0xFFE2B05A)
    public val goldOnPaper: Color = Color(0xFF8A5E10)

    /** Action: the colour of anything the user can set in motion. */
    public val teal: Color = Color(0xFF45BDB4)
    public val tealOnPaper: Color = Color(0xFF12776F)

    public val success: Color = Color(0xFF4DB277)
    public val successOnPaper: Color = Color(0xFF2B7A4D)
    public val danger: Color = Color(0xFFE5645F)
    public val dangerOnPaper: Color = Color(0xFFB8373A)
    public val warning: Color = Color(0xFFE09A4B)
    public val warningOnPaper: Color = Color(0xFF9B5A12)

    /** Difficulty reads as weight: seven steps, cool grey through violet. */
    public val difficultyRamp: List<Color> = listOf(
        Color(0xFF7F8E9D),
        Color(0xFF6B93B3),
        Color(0xFF5B9BC9),
        Color(0xFF7895DE),
        Color(0xFF9A88EE),
        Color(0xFFB57AE8),
        Color(0xFFD16EDB),
    )

    public val difficultyRampOnPaper: List<Color> = listOf(
        Color(0xFF64717E),
        Color(0xFF45708F),
        Color(0xFF2F74A3),
        Color(0xFF4766BD),
        Color(0xFF6550CC),
        Color(0xFF8443BE),
        Color(0xFFA0359F),
    )

    /** Fear reads as temperature: calm slate through alarm red. */
    public val fearRamp: List<Color> = listOf(
        Color(0xFF7F8E9D),
        Color(0xFF559FD0),
        Color(0xFFD3AE38),
        Color(0xFFE58A3E),
        Color(0xFFE5645F),
    )

    public val fearRampOnPaper: List<Color> = listOf(
        Color(0xFF64717E),
        Color(0xFF2A73A3),
        Color(0xFF846A05),
        Color(0xFFA9530F),
        Color(0xFFB8373A),
    )

    /** Urgency reads as saturation: barely there through unmissable. */
    public val urgencyRamp: List<Color> = listOf(
        Color(0xFF7F8E9D),
        Color(0xFF7D96A9),
        Color(0xFF559FD0),
        Color(0xFFE09A4B),
        Color(0xFFE5645F),
    )

    public val urgencyRampOnPaper: List<Color> = listOf(
        Color(0xFF64717E),
        Color(0xFF50697C),
        Color(0xFF2A73A3),
        Color(0xFF9B5A12),
        Color(0xFFB8373A),
    )

    /** A stable colour per skill, so a skill looks the same in every chart. */
    public val skillWheel: List<Color> = listOf(
        Color(0xFF47CDD4),
        Color(0xFFDDC267),
        Color(0xFF9191FE),
        Color(0xFF5591AA),
        Color(0xFFEB801C),
        Color(0xFF57B164),
        Color(0xFFE662D2),
        Color(0xFFD04A53),
    )

    public val skillWheelOnPaper: List<Color> = listOf(
        Color(0xFF2E6B74),
        Color(0xFFA27302),
        Color(0xFF6C4EDB),
        Color(0xFF1E87D2),
        Color(0xFFE06261),
        Color(0xFF059D7E),
        Color(0xFFB344A2),
        Color(0xFFB32631),
    )

    /** Which spoke of the wheel a skill has: the same on every device, since it comes from the id. */
    internal fun skillSpoke(id: String): Int = kotlin.math.abs(id.hashCode() % skillWheel.size)
}

/** A four-pixel rhythm. Everything is a multiple of it, so nothing drifts. */
public object Space {
    public val xxs: Dp = 2.dp
    public val xs: Dp = 4.dp
    public val sm: Dp = 8.dp
    public val md: Dp = 12.dp
    public val lg: Dp = 16.dp
    public val xl: Dp = 24.dp
    public val xxl: Dp = 32.dp
    public val xxxl: Dp = 48.dp

    /** Width of the sidebar, wide enough for a label and a count. */
    public val railWidth: Dp = 224.dp

    /**
     * The column at the right: the selected quest, a new one, or the planner's
     * unscheduled quests. One width for all three, so switching between them
     * never moves anything else in the window.
     */
    public val detailWidth: Dp = 344.dp
    public val toolbarHeight: Dp = 52.dp

    /** The width a page of rows stops growing at, so an eye can still cross it. */
    public val pageWidth: Dp = 880.dp
}

public object Radii {
    public val sm: Dp = 4.dp
    public val md: Dp = 7.dp
    public val lg: Dp = 10.dp
    public val pill: Dp = 999.dp
}

/**
 * Motion (§7.6): two durations and one curve, for every state change.
 *
 * Small things — hover, focus, a checkbox — take [SHORT]; larger ones — a
 * screen arriving, a bar filling — take [MEDIUM]. One easing curve everywhere,
 * so nothing in the app moves with a different accent from the rest: a quick
 * start that settles gently, which reads as responsive without ever looking
 * like it overshot.
 */
public object Motion {
    public const val SHORT: Int = 150
    public const val MEDIUM: Int = 220

    public val easing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    public fun <T> tween(durationMillis: Int): TweenSpec<T> =
        androidx.compose.animation.core.tween(durationMillis, easing = easing)
}
