package com.muthukumar.northstar.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import java.text.NumberFormat

/** The star on its way across the sky, and the way it has come. [sky] fills the air under the curve. */
@Composable
internal fun Modifier.horizon(sky: Boolean, progress: () -> Float): Modifier {
    val colors = Northstar.colors
    val light = Northstar.light
    return height(78.dp).drawWithCache {
        val u = 1.dp.toPx()
        val horizon = Horizon(4 * u, size.width - 4 * u, 60 * u, -14 * u)
        val arc = horizon.path()
        val air = Path().apply {
            addPath(arc)
            close()
        }
        val glow = Brush.verticalGradient(listOf(colors.glowMid, colors.glowMid.copy(alpha = 0f)), 23 * u, 60 * u)
        val lit = Brush.horizontalGradient(0f to colors.accent.copy(alpha = 0f), .3f to colors.accent, 1f to colors.accent)
        val gone = Path()
        val pen = Stroke(2.25f * u, cap = StrokeCap.Round)
        onDrawBehind {
            val t = progress().coerceIn(0f, 1f)
            if (sky) drawPath(air, glow)
            drawPath(arc, colors.line, style = Stroke(1.5f * u))
            drawPath(horizon.path(t, gone), lit, style = pen)
            halo(light.star, horizon.at(t), 26 * u)
            star(horizon.at(t), 26 * u, colors.accent)
        }
    }
}

/** How far along something is: the star travels the horizon, and the sky under it glows. */
@Composable
public fun NorthstarHorizon(progress: Float, label: String, modifier: Modifier = Modifier) {
    val way = animateFloatAsState(progress.coerceIn(0f, 1f), Northstar.motion.gentle(), label = "progress")
    Spacer(modifier.fillMaxWidth().widthIn(max = 420.dp).progressOf(progress, label).horizon(sky = true) { way.value })
}

private fun Modifier.progressOf(progress: Float, label: String) = semantics {
    contentDescription = label
    progressBarRangeInfo = ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f)
}

internal fun percent(progress: Float): String = NumberFormat.getPercentInstance().format(progress.coerceIn(0f, 1f))

/**
 * How far along something is, in a circle: light rises in it as it does in a check. Large for a timer, or small beside a
 * name.
 *
 * @param size under 64 dp there is no room for words, so [title] and [detail] are left out.
 * @param title the time or count that is left: "10:00".
 * @param detail what that is: "left of 25 minutes".
 * @param color what it belongs to, for a small one: a project's [hue]. Gold if it belongs to nothing.
 */
@Composable
public fun NorthstarRing(
    progress: Float,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 176.dp,
    title: String? = null,
    detail: String? = null,
    color: Color = Color.Unspecified,
) {
    val colors = Northstar.colors
    val rise = animateFloatAsState(progress.coerceIn(0f, 1f), Northstar.motion.gentle(), label = "rise")
    val small = size < 64.dp
    if (small && color.isSpecified) return HueRing(rise, color, modifier.size(size).progressOf(progress, label))
    Box(
        modifier.size(size).progressOf(progress, label).drawWithCache {
            val u = 1.dp.toPx()
            val c = Offset(this.size.width / 2, this.size.height / 2)
            val r = c.x - u
            val disc = Path().apply { addOval(Rect(c, r)) }
            val body = Brush.verticalGradient(listOf(colors.glassTop, colors.glassBottom), c.y - r, c.y + r)
            val dawn = Brush.verticalGradient(0f to colors.glowHigh, .42f to colors.glowLow, 1f to colors.glowLow.copy(alpha = 0f), startY = 0f, endY = 2 * r)
            val full = Brush.radialGradient(
                0f to colors.litHigh, .5f to colors.lit, 1f to colors.litLow, center = c - Offset(r * .2f, r * .5f), radius = r * 1.9f,
            )
            onDrawBehind {
                val t = rise.value.coerceIn(0f, 1f)
                val y = c.y + r - 2 * r * t
                drawPath(disc, body)
                clipPath(disc) {
                    if (t > 0f) translate(top = y) { drawRect(dawn, Offset(c.x - r, 0f), Size(2 * r, 2 * r)) }
                    if (t > 0f && t < 1f) drawRect(colors.accent, Offset(c.x - r, y - .75f * u), Size(2 * r, 1.5f * u))
                }
                // A small one that is done looks like a finished check. A large one still has words to carry.
                if (small) drawPath(disc, full, ((t - .96f) / .04f).coerceIn(0f, 1f))
                drawCircle(colors.lineStrong, r, c, style = Stroke(if (small) 1.25f * u else u))
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        if (small) return@Box
        // The words cross the light's edge, so they carry a little of the ground with them.
        val ground = with(LocalDensity.current) { Shadow(colors.background, blurRadius = 7.dp.toPx()) }
        Column(Modifier.padding(horizontal = Northstar.space.l).clearAndSetSemantics {}, horizontalAlignment = Alignment.CenterHorizontally) {
            if (title != null) {
                BasicText(
                    title,
                    style = Northstar.type.mono.copy(fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = (-.04).em, shadow = ground),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 36.sp),
                    color = { colors.text },
                )
            }
            if (detail != null) NorthstarText(detail, style = Northstar.type.small.copy(textAlign = TextAlign.Center, shadow = ground), maxLines = 2)
        }
    }
}

/** How much of a hue its ring takes: every one of them still stands out from the ground. */
internal const val HUE_RING = .85f

/** The same in one flat colour. It stands beside a name, so it is ink, and gives no light. */
@Composable
private fun HueRing(rise: State<Float>, color: Color, modifier: Modifier) {
    Spacer(
        modifier.drawWithCache {
            val w = (size.width * .075f).coerceAtLeast(1.25.dp.toPx())
            val c = Offset(size.width / 2, size.height / 2)
            val r = c.x - w / 2
            val disc = Path().apply { addOval(Rect(c, r)) }
            onDrawBehind {
                val y = c.y + r - 2 * r * rise.value.coerceIn(0f, 1f)
                clipPath(disc) { drawRect(color, Offset(c.x - r, y), Size(2 * r, 2 * r), alpha = .8f) }
                drawCircle(color, r, c, alpha = HUE_RING, style = Stroke(w))
            }
        },
    )
}
