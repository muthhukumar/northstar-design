package com.muthukumar.northstar.design

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * Northstar's colours. Colour is only for meaning: everything is ink on the ground, [accent] is what is on, done or next,
 * and [danger] is what destroys or is wrong. The `internal` ones are the two materials, light and glass.
 */
@Immutable
public class NorthstarColors internal constructor(
    public val isDark: Boolean,
    public val background: Color,
    public val line: Color,
    public val lineStrong: Color,
    public val text: Color,
    public val textSecondary: Color,
    public val textTertiary: Color,
    public val accent: Color,
    public val danger: Color,
    /** The lit face of something done, from its brightest point to its edge, and the ink on it. */
    public val lit: Color,
    public val litHigh: Color,
    public val litLow: Color,
    public val onLit: Color,
    /** Light, faint to bright. */
    internal val glowLow: Color,
    internal val glowMid: Color,
    internal val glowHigh: Color,
    /** Glass you touch: a body and a one-pixel edge, both top to bottom. */
    internal val glassTop: Color,
    internal val glassBottom: Color,
    internal val edgeTop: Color,
    internal val edgeBottom: Color,
    /** Glass that floats over content: dense enough to read through a list. */
    internal val floatTop: Color,
    internal val floatBottom: Color,
)

/** Old gold: the star, and every light that comes off it. */
private val Gold = Color(0xFFD69A2D)
private val GoldHigh = Color(0xFFF6D48A)
private val GoldLow = Color(0xFFB57D20)

/** The theme's colours, for a place without a composition: a home screen widget, a notification. Everywhere else use `Northstar.colors`. */
public fun northstarColors(dark: Boolean): NorthstarColors = if (dark) {
    NorthstarColors(
        isDark = true,
        background = Color.Black,
        line = Color(0xFF262626),
        lineStrong = Color(0xFF6B6B6B),
        text = Color(0xFFEDEDED),
        textSecondary = Color(0xFFAAAAAA),
        textTertiary = Color(0xFF8F8F8F),
        accent = Gold,
        danger = Color(0xFFFF6166),
        lit = Gold,
        litHigh = GoldHigh,
        litLow = GoldLow,
        onLit = Color(0xFF0A0A0A),
        glowLow = Gold.copy(alpha = .11f),
        glowMid = Gold.copy(alpha = .28f),
        glowHigh = Gold.copy(alpha = .58f),
        glassTop = Color.White.copy(alpha = .13f),
        glassBottom = Color.White.copy(alpha = .045f),
        edgeTop = Color.White.copy(alpha = .36f),
        edgeBottom = Color.White.copy(alpha = .07f),
        floatTop = Color(0xFF2C2C2F).copy(alpha = .80f),
        floatBottom = Color(0xFF141416).copy(alpha = .86f),
    )
} else {
    NorthstarColors(
        isDark = false,
        background = Color(0xFFF7F7F7),
        line = Color(0xFFDCDCDC),
        lineStrong = Color(0xFF858585),
        text = Color(0xFF171717),
        textSecondary = Color(0xFF4A4A4A),
        textTertiary = Color(0xFF636363),
        accent = Color(0xFF996608), // the same gold, deep enough to read as text
        danger = Color(0xFFCB2A2F),
        lit = Gold,
        litHigh = GoldHigh,
        litLow = GoldLow,
        onLit = Color(0xFF0A0A0A),
        glowLow = Gold.copy(alpha = .16f),
        glowMid = Gold.copy(alpha = .38f),
        glowHigh = Gold.copy(alpha = .72f),
        glassTop = Color.White.copy(alpha = .86f),
        glassBottom = Color.White.copy(alpha = .50f),
        edgeTop = Color.Black.copy(alpha = .07f),
        edgeBottom = Color.Black.copy(alpha = .20f),
        floatTop = Color.White.copy(alpha = .84f),
        floatBottom = Color(0xFFF6F6F7).copy(alpha = .88f),
    )
}

/** Northstar's type: Geist, and Geist Mono for times and counts. */
@Immutable
public class NorthstarType internal constructor(
    public val display: TextStyle,
    public val title: TextStyle,
    public val heading: TextStyle,
    public val lead: TextStyle,
    public val input: TextStyle,
    public val body: TextStyle,
    public val label: TextStyle,
    public val small: TextStyle,
    public val overline: TextStyle,
    public val mono: TextStyle,
)

private fun variable(id: Int, vararg weights: Int) = FontFamily(
    weights.map { Font(id, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it))) },
)

private val Geist = variable(R.font.geist_variable, 400, 500, 600)
private val GeistMono = variable(R.font.geist_mono_variable, 500)

private fun style(size: Int, line: Int, weight: Int, spacing: TextUnit = 0.em, family: FontFamily = Geist) = TextStyle(
    fontFamily = family,
    fontWeight = FontWeight(weight),
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

private val Type = NorthstarType(
    display = style(34, 40, 600, (-.02).em),
    title = style(22, 28, 600, (-.015).em),
    heading = style(18, 24, 600, (-.01).em),
    lead = style(20, 26, 600, (-.015).em),
    input = style(17, 24, 400),
    body = style(15, 22, 400),
    label = style(15, 22, 600),
    small = style(13, 18, 400),
    overline = style(11, 14, 600, .08.em),
    mono = style(12, 18, 500, family = GeistMono),
)

/** The distances everything sits on. */
@Immutable
public object NorthstarSpace {
    public val xs: Dp = 4.dp
    public val s: Dp = 8.dp
    public val m: Dp = 12.dp
    public val l: Dp = 16.dp
    public val xl: Dp = 24.dp
    public val xxl: Dp = 40.dp

    /** The space between the screen's edge and its content. */
    public val page: Dp = 20.dp
}

/** Northstar's motion. Nothing swings past where it stops, and nothing loops unless something is working. */
@Stable
public object NorthstarMotion {
    /** True if the reader wants less of it: nothing travels, and only colour and light still fade. Set by [NorthstarTheme]. */
    public var reduced: Boolean by mutableStateOf(false)
        internal set

    /** Small things under the finger: a tab, a tag, a switch. */
    public fun <T> snappy(): FiniteAnimationSpec<T> = if (reduced) snap() else spring(dampingRatio = .9f, stiffness = 700f)

    /** Things that arrive, grow or travel. */
    public fun <T> gentle(): FiniteAnimationSpec<T> = if (reduced) snap() else spring(dampingRatio = 1f, stiffness = 380f)

    /** Colour and opacity. */
    public fun <T> fade(): FiniteAnimationSpec<T> = tween(FAST)

    /** How long one [page] takes to give way to another, in milliseconds. */
    public const val PageMillis: Int = 240

    /** One page giving way to the next or, if not [forward], to the one it was opened from. For pages that fill the screen. */
    public fun page(forward: Boolean): ContentTransform {
        val side = if (forward) 1 else -1
        val travel: FiniteAnimationSpec<IntOffset> = if (reduced) snap() else tween(PageMillis, easing = Settle)
        return ContentTransform(
            targetContentEnter = slideInHorizontally(travel) { side * it / 6 } + fadeIn(tween(FAST)),
            initialContentExit = slideOutHorizontally(travel) { -side * it / 6 } + fadeOut(tween(FAST)),
            targetContentZIndex = side.toFloat(),
            sizeTransform = null,
        )
    }

    private val Settle = CubicBezierEasing(.2f, 0f, 0f, 1f)

    internal const val FAST = 150
    internal const val BASE = 220
}

/** What the phone says to the hand. Components play their own; never add a second one. */
@Stable
internal class Haptics(private val feedback: HapticFeedback?) {
    fun confirm() = play(HapticFeedbackType.Confirm)
    fun tick() = play(HapticFeedbackType.SegmentTick)
    fun toggle(on: Boolean) = play(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
    fun threshold() = play(HapticFeedbackType.GestureThresholdActivate)
    fun longPress() = play(HapticFeedbackType.LongPress)
    private fun play(type: HapticFeedbackType) {
        feedback?.performHapticFeedback(type)
    }
}

private val LocalColors = staticCompositionLocalOf { northstarColors(dark = true) }
private val LocalLight = staticCompositionLocalOf { NorthstarLight(northstarColors(dark = true)) }
private val LocalHaptics = staticCompositionLocalOf { Haptics(null) }

/** The current theme. */
public object Northstar {
    public val colors: NorthstarColors @Composable @ReadOnlyComposable get() = LocalColors.current
    public val type: NorthstarType get() = Type
    public val space: NorthstarSpace get() = NorthstarSpace
    public val motion: NorthstarMotion get() = NorthstarMotion
    internal val light: NorthstarLight @Composable @ReadOnlyComposable get() = LocalLight.current
    internal val haptics: Haptics @Composable @ReadOnlyComposable get() = LocalHaptics.current
}

/**
 * The theme every Northstar screen sits in.
 *
 * @param dark true black, or light.
 * @param haptics false silences every component. The phone's own touch-feedback setting always wins.
 * @param reduceMotion true keeps things from travelling. The phone's own animation setting always wins.
 */
@Composable
public fun NorthstarTheme(
    dark: Boolean = isSystemInDarkTheme(),
    haptics: Boolean = true,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = remember(dark) { northstarColors(dark) }
    val light = remember(colors) { NorthstarLight(colors) }
    val feedback = LocalHapticFeedback.current
    SideEffect { NorthstarMotion.reduced = reduceMotion }
    CompositionLocalProvider(
        LocalColors provides colors,
        LocalLight provides light,
        LocalHaptics provides remember(feedback, haptics) { Haptics(feedback.takeIf { haptics }) },
        LocalTextSelectionColors provides remember(colors) { TextSelectionColors(colors.accent, colors.glowMid) },
        content = content,
    )
}

/** Text in one of [Northstar.type]'s styles. */
@Composable
public fun NorthstarText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Northstar.type.body,
    color: Color = Northstar.colors.text,
    maxLines: Int = Int.MAX_VALUE,
) {
    NorthstarText(remember(text) { AnnotatedString(text) }, modifier, style, color, maxLines)
}

/** The same, for text with something in it: a bold word, a link. */
@Composable
public fun NorthstarText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = Northstar.type.body,
    color: Color = Northstar.colors.text,
    maxLines: Int = Int.MAX_VALUE,
) {
    BasicText(text, modifier, style, maxLines = maxLines, overflow = TextOverflow.Ellipsis, color = { color })
}
