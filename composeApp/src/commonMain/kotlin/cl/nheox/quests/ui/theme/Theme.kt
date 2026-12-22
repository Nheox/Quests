package cl.nheox.quests.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import cl.nheox.quests.domain.Clock
import cl.nheox.quests.domain.Difficulty
import cl.nheox.quests.domain.Fear
import cl.nheox.quests.domain.Urgency
import cl.nheox.quests.i18n.Strings
import cl.nheox.quests.i18n.StringsEn

/**
 * The semantic colours the UI actually names.
 *
 * The screens never reach into [Palette] for a raw value; they ask for the
 * thing's role. That is what lets a light theme exist at all without auditing
 * every call site, and it is what keeps a "muted label" the same grey
 * everywhere.
 *
 * Depth is a step in value, not a line (§7.6): [background] is the page,
 * [surface] the columns beside it, [card] what lies on the page, and
 * [floating] whatever lies on top of all of them — a menu, a dialog, the
 * quest under the pointer while it is being dragged.
 */
@Immutable
public data class QuestColors(
    val background: Color,
    val surface: Color,
    val card: Color,
    val floating: Color,
    val hover: Color,
    val border: Color,
    val borderStrong: Color,
    val text: Color,
    val textMuted: Color,
    val textFaint: Color,
    val accent: Color,
    val progression: Color,
    val success: Color,
    val danger: Color,
    val warning: Color,
    val isDark: Boolean,
) {
    public val onAccent: Color get() = if (isDark) Palette.ink else Color.White

    /** The fill behind anything chosen: a sidebar entry, a row, a chip. */
    public val selection: Color get() = accent.copy(alpha = if (isDark) 0.16f else 0.12f)

    /** The groove a segmented control, a meter or a progress bar runs in. */
    public val track: Color get() = text.copy(alpha = if (isDark) 0.09f else 0.08f)

    /** The chosen part of a control that sits in a [track]. */
    public val thumb: Color get() = if (isDark) Palette.inkThumb else Palette.paperFloating

    public fun of(difficulty: Difficulty): Color =
        (if (isDark) Palette.difficultyRamp else Palette.difficultyRampOnPaper)[difficulty.index]

    public fun of(fear: Fear): Color = (if (isDark) Palette.fearRamp else Palette.fearRampOnPaper)[fear.index]

    public fun of(urgency: Urgency): Color =
        (if (isDark) Palette.urgencyRamp else Palette.urgencyRampOnPaper)[urgency.index]

    /** The colour a skill is drawn in, everywhere it is drawn. */
    public fun skill(id: String): Color =
        (if (isDark) Palette.skillWheel else Palette.skillWheelOnPaper)[Palette.skillSpoke(id)]
}

public val DarkColors: QuestColors = QuestColors(
    background = Palette.ink,
    surface = Palette.inkRaised,
    card = Palette.inkCard,
    floating = Palette.inkFloating,
    hover = Palette.inkHover,
    border = Palette.inkBorder,
    borderStrong = Palette.inkBorderStrong,
    text = Palette.textOnInk,
    textMuted = Palette.textOnInkMuted,
    textFaint = Palette.textOnInkFaint,
    accent = Palette.teal,
    progression = Palette.gold,
    success = Palette.success,
    danger = Palette.danger,
    warning = Palette.warning,
    isDark = true,
)

public val LightColors: QuestColors = QuestColors(
    background = Palette.paper,
    surface = Palette.paperRaised,
    card = Palette.paperCard,
    floating = Palette.paperFloating,
    hover = Palette.paperHover,
    border = Palette.paperBorder,
    borderStrong = Palette.paperBorderStrong,
    text = Palette.textOnPaper,
    textMuted = Palette.textOnPaperMuted,
    textFaint = Palette.textOnPaperFaint,
    accent = Palette.tealOnPaper,
    progression = Palette.goldOnPaper,
    success = Palette.successOnPaper,
    danger = Palette.dangerOnPaper,
    warning = Palette.warningOnPaper,
    isDark = false,
)

public val LocalQuestColors: ProvidableCompositionLocal<QuestColors> = staticCompositionLocalOf { DarkColors }
public val LocalStrings: ProvidableCompositionLocal<Strings> = staticCompositionLocalOf<Strings> { StringsEn }
public val LocalClock: ProvidableCompositionLocal<Clock> = staticCompositionLocalOf { Clock.System }

/**
 * Type scale.
 *
 * Deliberately kept to a system font stack rather than a bundled typeface: a
 * 40 MB JVM package does not need to carry a webfont to look deliberate, and
 * the platform's own UI font — San Francisco on a Mac — is the one the user's
 * accessibility settings already know how to scale.
 *
 * One family throughout. Labels carry most of the app's numbers, so they use
 * tabular figures: a column of minutes or points lines up without a monospaced
 * font, which is how a level ended up looking like source code.
 */
public val QuestTypography: Typography = Typography(
    displaySmall = textStyle(28, 34, FontWeight.SemiBold, spacing = -0.4f),
    headlineMedium = textStyle(22, 28, FontWeight.SemiBold, spacing = -0.2f),
    headlineSmall = textStyle(17, 22, FontWeight.SemiBold),
    titleMedium = textStyle(15, 20, FontWeight.SemiBold),
    titleSmall = textStyle(13, 18, FontWeight.SemiBold),
    bodyLarge = textStyle(14, 20, FontWeight.Normal),
    bodyMedium = textStyle(13, 18, FontWeight.Normal),
    bodySmall = textStyle(12, 16, FontWeight.Normal),
    labelLarge = textStyle(13, 16, FontWeight.Medium, figures = TabularFigures),
    labelMedium = textStyle(12, 16, FontWeight.Medium, figures = TabularFigures),
    labelSmall = textStyle(11, 14, FontWeight.Medium, figures = TabularFigures),
)

/** Figures of one width, so numbers in a column line up and a changing one stays put. */
private const val TabularFigures = "tnum"

private fun textStyle(
    size: Int,
    line: Int,
    weight: FontWeight,
    spacing: Float = 0f,
    figures: String? = null,
): TextStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing.sp,
    fontFeatureSettings = figures,
)

public val QuestShapes: Shapes = Shapes(
    extraSmall = RoundedCornerShape(Radii.sm),
    small = RoundedCornerShape(Radii.md),
    medium = RoundedCornerShape(Radii.md),
    large = RoundedCornerShape(Radii.lg),
    extraLarge = RoundedCornerShape(Radii.lg),
)

@Composable
public fun QuestsTheme(
    dark: Boolean = isSystemInDarkTheme(),
    strings: Strings = StringsEn,
    clock: Clock = Clock.System,
    content: @Composable () -> Unit,
) {
    val colors = if (dark) DarkColors else LightColors
    val scheme = if (dark) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            secondary = colors.progression,
            onSecondary = Palette.ink,
            background = colors.background,
            onBackground = colors.text,
            surface = colors.surface,
            onSurface = colors.text,
            surfaceVariant = colors.card,
            onSurfaceVariant = colors.textMuted,
            outline = colors.border,
            outlineVariant = colors.border,
            error = colors.danger,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = Color.White,
            secondary = colors.progression,
            onSecondary = Color.White,
            background = colors.background,
            onBackground = colors.text,
            surface = colors.surface,
            onSurface = colors.text,
            surfaceVariant = colors.card,
            onSurfaceVariant = colors.textMuted,
            outline = colors.border,
            outlineVariant = colors.border,
            error = colors.danger,
            onError = Color.White,
        )
    }

    CompositionLocalProvider(
        LocalQuestColors provides colors,
        LocalStrings provides strings,
        LocalClock provides clock,
    ) {
        MaterialTheme(colorScheme = scheme, typography = QuestTypography, shapes = QuestShapes, content = content)
    }
}

/** Shorthand so screens read `theme.textMuted` rather than a composition local. */
public val theme: QuestColors
    @Composable get() = LocalQuestColors.current

public val strings: Strings
    @Composable get() = LocalStrings.current
