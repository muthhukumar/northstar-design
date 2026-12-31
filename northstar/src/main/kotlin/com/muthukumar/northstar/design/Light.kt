package com.muthukumar.northstar.design

import android.os.Build
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// The two materials. Light only ever comes off a line or the star. Glass is only for things you touch, or that float
// over content.

private const val UNIT = 100f

/** Every light in the theme, made once: [pool] and [halo] stretch these to size, so drawing allocates nothing. */
@Immutable
internal class NorthstarLight(colors: NorthstarColors) {
    val low = ball(0f to colors.glowLow, 1f to colors.glowLow.copy(alpha = 0f))
    val mid = ball(0f to colors.glowMid, 1f to colors.glowMid.copy(alpha = 0f))
    val high = ball(0f to colors.glowHigh, 1f to colors.glowHigh.copy(alpha = 0f))
    val danger = ball(0f to colors.danger.copy(alpha = .28f), 1f to colors.danger.copy(alpha = 0f))

    /** Around a star. */
    val star = ball(0f to colors.glowMid, .36f to colors.glowLow, 1f to colors.glowLow.copy(alpha = 0f))

    /** The end of a line, with no star on it: a bright point that falls off fast. */
    val spark = ball(0f to colors.glowHigh, .42f to colors.glowLow, 1f to colors.glowLow.copy(alpha = 0f))

    /** Around something lit: even behind it, then falling off. */
    val rim = ball(.45f to colors.glowHigh, 1f to colors.glowHigh.copy(alpha = 0f))

    /** Not gold: for what is only put off. */
    val plain = ball(0f to colors.text.copy(alpha = .26f), 1f to colors.text.copy(alpha = 0f))

    /** No light at all: clears the ground around a star that stands over words. */
    val clear = ball(.5f to colors.background, 1f to colors.background.copy(alpha = 0f))

    private fun ball(vararg stops: Pair<Float, Color>) = Brush.radialGradient(*stops, center = Offset.Zero, radius = UNIT)
}

/** Light rising off a line: half an ellipse, [rx] to each side of [foot] and [ry] high, cut at the line. */
internal fun DrawScope.pool(light: Brush, foot: Offset, rx: Float, ry: Float, alpha: Float = 1f) {
    if (alpha <= 0f) return
    clipRect(left = foot.x - rx, top = foot.y - ry, right = foot.x + rx, bottom = foot.y) { halo(light, foot, rx, ry, alpha) }
}

/** Light on all sides of [center]. */
internal fun DrawScope.halo(light: Brush, center: Offset, rx: Float, ry: Float = rx, alpha: Float = 1f) {
    if (alpha <= 0f || rx <= 0f || ry <= 0f) return
    withTransform({
        translate(center.x, center.y)
        scale(rx / UNIT, ry / UNIT, Offset.Zero)
    }) { drawCircle(light, UNIT, Offset.Zero, alpha.coerceAtMost(1f)) }
}

/** The star. Its side points sit on [STAR_AXIS], so a line through its centre meets both of them. */
private val Star = PathParser().parsePathString(
    "M12 1.5C12.6 8.6 14 10.6 19.5 12.6 14 14.4 12.6 16 12 21 11.4 16 10 14.4 4.5 12.6 10 10.6 11.4 8.6 12 1.5Z",
).toPath()
private val STAR_AXIS = Offset(12f, 12.6f)

/** The star at [center], [size] across. Over other ink, [ground] cuts a clean edge around it. */
internal fun DrawScope.star(center: Offset, size: Float, color: Color, scale: Float = 1f, ground: Color = Color.Unspecified) {
    if (scale <= 0f) return
    withTransform({
        translate(center.x - STAR_AXIS.x, center.y - STAR_AXIS.y)
        scale(size / 24f * scale, size / 24f * scale, STAR_AXIS)
    }) {
        if (ground.isSpecified) drawPath(Star, ground, style = Stroke(5f, join = StrokeJoin.Round))
        drawPath(Star, color)
    }
}

/** A star that is not lit yet: only its edge, over [ground]. */
internal fun DrawScope.starOutline(center: Offset, size: Float, color: Color, ground: Color) {
    withTransform({
        translate(center.x - STAR_AXIS.x, center.y - STAR_AXIS.y)
        scale(size / 24f, size / 24f, STAR_AXIS)
    }) {
        drawPath(Star, ground)
        drawPath(Star, color, style = Stroke(2f, join = StrokeJoin.Round))
    }
}

/**
 * The horizon: a curve from ([left], [foot]) to ([right], [foot]). [handle] is the height its middle is pulled towards.
 * Everything is asked for by how far across it is, from 0 to 1, so what is on it stays under the finger.
 */
@Immutable
internal class Horizon(val left: Float, val right: Float, val foot: Float, val handle: Float) {
    fun y(t: Float): Float = foot * ((1 - t) * (1 - t) + t * t) + handle * 2 * t * (1 - t)
    fun at(t: Float): Offset = Offset(left + (right - left) * t, y(t))

    /** The curve as far as [t]. */
    fun path(t: Float = 1f, into: Path = Path()): Path = into.apply {
        rewind()
        moveTo(left, foot)
        val end = at(t)
        quadraticTo(left + (right - left) / 2 * t, foot + (handle - foot) * t, end.x, end.y)
    }
}

/**
 * The ground under a horizon as wide as the screen, with the star over [at]. What scrolls above it fades into it rather
 * than being cut by it.
 */
@Composable
internal fun Modifier.horizonGround(at: () -> Float): Modifier {
    val colors = Northstar.colors
    val light = Northstar.light
    return drawWithCache {
        val u = 1.dp.toPx()
        val horizon = Horizon(0f, size.width, 23 * u, -21 * u) // it peaks one unit from the top
        val arc = horizon.path()
        val ground = Path().apply {
            addPath(arc)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        val sky = Brush.verticalGradient(listOf(colors.glowMid, colors.glowMid.copy(alpha = 0f)), u, 62 * u)
        onDrawBehind {
            for (i in 8 downTo 1) translate(top = -i * 2.5f * u) { drawPath(ground, colors.background, alpha = .24f) }
            drawPath(ground, colors.background)
            drawPath(ground, sky, alpha = .7f)
            drawPath(arc, colors.lineStrong, style = Stroke(1.25f * u))
            val star = horizon.at(at())
            halo(light.star, star, 26 * u)
            star(star, 22 * u, colors.accent)
        }
    }
}

/** A line that fades at both ends, across [width]. */
internal fun beam(color: Color, width: Float): Brush = Brush.horizontalGradient(
    0f to color.copy(alpha = 0f),
    .28f to color,
    .72f to color,
    1f to color.copy(alpha = 0f),
    endX = width,
)

/** Draws [brush] as a line [thickness] high whose lower edge is [bottom]. */
internal fun DrawScope.line(brush: Brush, bottom: Float, thickness: Float, left: Float = 0f, width: Float = size.width, alpha: Float = 1f) {
    if (width > 0f && alpha > 0f) drawRect(brush, Offset(left, bottom - thickness), Size(width, thickness), alpha)
}

/** The one-pixel edge of a piece of glass, brighter at the top. Square glass fills the screen's width, so only its top shows. */
internal fun DrawScope.glassEdge(brush: Brush, radius: Float) {
    val w = 1.dp.toPx()
    if (radius == 0f) return drawRect(brush, size = Size(size.width, w))
    drawRoundRect(brush, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(radius - w / 2), style = Stroke(w))
}

/** The ring a keyboard or switch-control user sees. Touch never shows it. */
@Composable
internal fun Modifier.focusRing(source: InteractionSource, radius: Dp): Modifier {
    val focused by source.collectIsFocusedAsState()
    if (!focused || LocalInputModeManager.current.inputMode != InputMode.Keyboard) return this
    val color = Northstar.colors.accent
    return drawWithContent {
        drawContent()
        drawRoundRect(color, cornerRadius = CornerRadius(radius.toPx()), style = Stroke(2.dp.toPx()))
    }
}

/** What floating glass blurs: mark the content behind it with [northstarBackdrop] and give the same one to the glass. */
@Stable
public class NorthstarBackdrop internal constructor(internal val layer: GraphicsLayer) {
    internal var origin by mutableStateOf(Offset.Zero)

    /** How many sheets and dialogs are open over it. While there are any, a screen reader skips what is behind them. */
    internal var covers by mutableIntStateOf(0)
}

/** A [NorthstarBackdrop] for one screen. */
@Composable
public fun rememberNorthstarBackdrop(): NorthstarBackdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { NorthstarBackdrop(layer) }
}

/** The content floating glass blurs, and that sheets and dialogs cover. Those must sit outside it. */
@Composable
public fun Modifier.northstarBackdrop(backdrop: NorthstarBackdrop): Modifier = this
    .onGloballyPositioned { backdrop.origin = it.positionInRoot() }
    .drawWithContent {
        backdrop.layer.record { this@drawWithContent.drawContent() }
        drawLayer(backdrop.layer)
    }
    .then(if (backdrop.covers > 0) Modifier.clearAndSetSemantics {} else Modifier)

/**
 * Glass that floats over content: a notice, a bar. It blurs what is behind it from Android 12. Older phones have no
 * blur, and neither has glass without a [backdrop]: there it is solid, or words behind it would show through sharp.
 */
@Composable
public fun Modifier.northstarFloatingGlass(backdrop: NorthstarBackdrop?, radius: Dp = 14.dp): Modifier = floatingGlass(
    backdrop,
    outline = { Path().apply { addRoundRect(RoundRect(size.toRect(), CornerRadius(radius.toPx()))) } },
    edge = { glassEdge(it, radius.toPx()) },
)

/**
 * Floating glass cut to any [outline]. [edge] draws its lit rim with the brush it is given. [dim] is how far the screen
 * behind it is dimmed, so that what shows through is dimmed as well.
 */
@Composable
internal fun Modifier.floatingGlass(
    backdrop: NorthstarBackdrop?,
    outline: CacheDrawScope.() -> Path,
    dim: Float = 0f,
    edge: DrawScope.(Brush) -> Unit,
): Modifier {
    val colors = Northstar.colors
    val blurs = backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val blurred = rememberGraphicsLayer()
    var here by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { here = it.positionInRoot() }
        .drawWithCache {
            val shape = outline()
            val top = if (blurs) colors.floatTop else colors.floatTop.copy(alpha = SOLID)
            val bottom = if (blurs) colors.floatBottom else colors.floatBottom.copy(alpha = SOLID)
            val body = Brush.verticalGradient(listOf(top, bottom))
            val rim = Brush.verticalGradient(listOf(colors.edgeTop, colors.edgeBottom))
            if (blurs) blurred.renderEffect = BlurEffect(BLUR.toPx(), BLUR.toPx(), TileMode.Clamp)
            onDrawBehind {
                clipPath(shape) {
                    if (blurs) {
                        val by = backdrop.origin - here
                        blurred.record {
                            drawRect(colors.background)
                            translate(by.x, by.y) { drawLayer(backdrop.layer) }
                            if (dim > 0f) drawRect(colors.background, alpha = dim)
                        }
                        drawLayer(blurred)
                    }
                    drawRect(body)
                }
                edge(rim)
            }
        }
}

private const val SOLID = 1f
private val BLUR = 16.dp
