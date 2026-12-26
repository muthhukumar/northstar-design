package com.muthukumar.northstar.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp

internal const val DISABLED = .4f

/** What a button is for. */
public enum class NorthstarButtonKind {
    /** The screen's one main action. */
    Main,

    /** Anything else. */
    Quiet,

    /** Destroys something. */
    Danger,
}

/**
 * A button without a box: its line throws light upwards, and more of it while pressed.
 *
 * @param working true while its action runs. The light breathes, taps are ignored and the width never changes.
 */
@Composable
public fun NorthstarButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: NorthstarButtonKind = NorthstarButtonKind.Main,
    enabled: Boolean = true,
    working: Boolean = false,
) {
    val colors = Northstar.colors
    val light = Northstar.light
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press = animateFloatAsState(if (pressed) 1f else 0f, Northstar.motion.snappy(), label = "press")
    val breath = if (working) {
        rememberInfiniteTransition(label = "working")
            .animateFloat(0f, 1f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "breath")
    } else {
        null
    }
    val ink = when (kind) {
        NorthstarButtonKind.Main -> colors.text
        NorthstarButtonKind.Quiet -> colors.textSecondary
        NorthstarButtonKind.Danger -> colors.danger
    }
    Box(
        modifier
            .focusRing(source, 4.dp)
            .clickable(source, indication = null, enabled = enabled && !working, role = Role.Button, onClick = onClick)
            .graphicsLayer { alpha = if (enabled) 1f else DISABLED }
            .drawWithCache {
                val beam = beam(
                    when (kind) {
                        NorthstarButtonKind.Main -> colors.accent
                        NorthstarButtonKind.Quiet -> colors.lineStrong
                        NorthstarButtonKind.Danger -> colors.danger
                    },
                    size.width,
                )
                val resting = if (kind == NorthstarButtonKind.Main) 1f else 0f
                val (rest, lit) = if (kind == NorthstarButtonKind.Danger) light.danger to light.danger else light.mid to light.high
                onDrawBehind {
                    val more = maxOf(press.value, breath?.value ?: 0f)
                    val foot = Offset(size.width / 2, size.height)
                    val rise = size.height * lerp(.8f, 1f, more)
                    pool(rest, foot, size.width / 2, rise, resting * (1f - more))
                    pool(lit, foot, size.width / 2, rise, more)
                    line(beam, size.height, (if (kind == NorthstarButtonKind.Main) 2.dp else 1.dp).toPx())
                }
            }
            .heightIn(min = 50.dp)
            .padding(horizontal = 18.dp, vertical = Northstar.space.s),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = Northstar.type.label.copy(textAlign = TextAlign.Center), color = { ink })
    }
}

/** A word you can press, where a button's own line would be one line too many. */
@Composable
internal fun Word(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ink: Color = Northstar.colors.textSecondary,
    style: TextStyle = Northstar.type.label.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    enabled: Boolean = true,
    align: Alignment = Alignment.Center,
) {
    val accent = Northstar.colors.accent
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(
        modifier
            .focusRing(source, 4.dp)
            .clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .graphicsLayer { alpha = if (enabled) 1f else DISABLED }
            .heightIn(min = 48.dp),
        contentAlignment = align,
    ) { NorthstarText(text, style = style, color = if (pressed) accent else ink) }
}

/** How much something matters. A check shows it as how high its light already stands. */
public enum class NorthstarPriority(internal val dawn: Float) { High(10f), Medium(14f), Low(18f), None(24f) }

/**
 * A check. Light sits low in the circle, higher with [priority], and rises to fill it when done.
 *
 * @param label what it completes, for a screen reader.
 */
@Composable
public fun NorthstarCheck(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    priority: NorthstarPriority = NorthstarPriority.None,
    enabled: Boolean = true,
) {
    val colors = Northstar.colors
    val light = Northstar.light
    val haptics = Northstar.haptics
    val source = remember { MutableInteractionSource() }
    val rise = animateFloatAsState(if (checked) 1f else 0f, Northstar.motion.gentle(), label = "rise")
    val stroke = animateFloatAsState(if (checked) 1f else 0f, tween(NorthstarMotion.FAST, if (checked) 80 else 0), label = "tick")
    val swell = remember { Animatable(1f) }
    var seen by remember { mutableStateOf(checked) }
    LaunchedEffect(checked) {
        if (checked && !seen) {
            seen = true
            swell.snapTo(.6f)
            swell.animateTo(1.4f, tween(NorthstarMotion.BASE))
            swell.animateTo(1f, NorthstarMotion.gentle())
        } else {
            seen = checked
            swell.snapTo(1f)
        }
    }
    Spacer(
        modifier
            .size(48.dp)
            .focusRing(source, 24.dp)
            .toggleable(checked, source, indication = null, enabled = enabled, role = Role.Checkbox) {
                if (it) haptics.confirm() else haptics.toggle(false)
                onCheckedChange(it)
            }
            .semantics { contentDescription = label }
            .graphicsLayer { alpha = if (enabled) 1f else DISABLED }
            .drawWithCache {
                val u = 1.dp.toPx()
                val c = Offset(size.width / 2, size.height / 2)
                val r = 10.5f * u
                val disc = Path().apply { addOval(Rect(c, r)) }
                val body = Brush.verticalGradient(listOf(colors.glassTop, colors.glassBottom), c.y - r, c.y + r)
                val rim = Brush.verticalGradient(listOf(colors.textSecondary, colors.lineStrong.copy(alpha = .55f)), c.y - r, c.y + r)
                val dawn = Brush.verticalGradient(
                    0f to colors.lit.copy(alpha = .1f), .75f to colors.lit, startY = c.y - 11 * u, endY = c.y + 11 * u,
                )
                val full = Brush.radialGradient(
                    0f to colors.litHigh, .5f to colors.lit, 1f to colors.litLow, center = c + Offset(-2 * u, -5 * u), radius = 20 * u,
                )
                val tick = Path().apply {
                    moveTo(c.x - 4.6f * u, c.y + .3f * u)
                    relativeLineTo(3.2f * u, 3.2f * u)
                    relativeLineTo(6.2f * u, -6.6f * u)
                }
                val measure = PathMeasure().apply { setPath(tick, false) }
                val drawn = Path()
                val pen = Stroke(2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    val done = rise.value.coerceIn(0f, 1f)
                    val glow = if (priority == NorthstarPriority.High) lerp(.55f, 1f, done) else done
                    halo(light.rim, c, 19 * u * swell.value, alpha = glow)
                    drawCircle(colors.background, r, c) // nothing behind it shows through
                    drawCircle(body, r, c)
                    clipPath(disc) {
                        translate(top = lerp(priority.dawn, 0f, done) * u) {
                            val sky = Size(2 * r, 2 * r + u)
                            if (done > 0f || priority != NorthstarPriority.None) drawRect(dawn, c - Offset(r, r), sky)
                            drawRect(full, c - Offset(r, r), sky, alpha = done)
                        }
                    }
                    when (priority) {
                        NorthstarPriority.High -> drawCircle(colors.accent, r, c, style = Stroke(1.75f * u))
                        NorthstarPriority.Medium -> drawCircle(colors.text, r, c, style = Stroke(1.75f * u))
                        else -> drawCircle(rim, r, c, style = Stroke(1.5f * u))
                    }
                    if (stroke.value > 0f) {
                        drawn.rewind()
                        measure.getSegment(0f, measure.length * stroke.value, drawn, true)
                        drawPath(drawn, colors.onLit, style = pen)
                    }
                }
            },
    )
}

/** A setting that is on or off. The whole row is the target; a dim point crosses the line and becomes the star. */
@Composable
public fun NorthstarSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    enabled: Boolean = true,
) {
    val haptics = Northstar.haptics
    val source = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .focusRing(source, 4.dp)
            .toggleable(checked, source, indication = null, enabled = enabled, role = Role.Switch) {
                haptics.toggle(it)
                onCheckedChange(it)
            }
            .graphicsLayer { alpha = if (enabled) 1f else DISABLED }
            .heightIn(min = 60.dp)
            .padding(vertical = Northstar.space.s),
        horizontalArrangement = Arrangement.spacedBy(Northstar.space.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            NorthstarText(title)
            if (detail != null) NorthstarText(detail, style = Northstar.type.small, color = Northstar.colors.textSecondary)
        }
        Travel(checked)
    }
}

@Composable
private fun Travel(on: Boolean) {
    val colors = Northstar.colors
    val light = Northstar.light
    val way = animateFloatAsState(if (on) 1f else 0f, Northstar.motion.snappy(), label = "travel")
    Spacer(
        Modifier.size(56.dp, 32.dp).drawWithCache {
            val u = 1.dp.toPx()
            val off = Brush.horizontalGradient(listOf(colors.lineStrong, colors.line))
            val point = Brush.verticalGradient(listOf(colors.lineStrong, colors.line), 9 * u, 23 * u)
            onDrawBehind {
                val t = way.value.coerceIn(0f, 1f)
                val at = Offset(lerp(7f, 42f, way.value) * u, size.height / 2)
                line(off, at.y + u, 2 * u, alpha = 1f - t)
                // The star's tail: as long as the way it has come.
                if (t > 0f) {
                    drawRect(
                        Brush.horizontalGradient(listOf(colors.accent.copy(alpha = 0f), colors.accent), endX = at.x),
                        Offset(0f, at.y - u), Size(at.x, 2 * u), alpha = t,
                    )
                }
                halo(light.star, at, 22 * u, alpha = t)
                if (t < 1f) {
                    drawCircle(colors.background, 7 * u * (1f - t), at)
                    drawCircle(point, 7 * u * (1f - t), at)
                }
                star(at, 28 * u, colors.accent, t)
            }
        },
    )
}

/** Views of the same thing, side by side on one line. The lit part slides to the one you are on. */
@Composable
public fun NorthstarViewSwitcher(
    views: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Northstar.colors
    val light = Northstar.light
    val haptics = Northstar.haptics
    val at = animateFloatAsState(selected.toFloat(), Northstar.motion.snappy(), label = "view")
    Row(
        modifier
            .fillMaxWidth()
            .selectableGroup()
            .drawWithCache {
                val each = size.width / views.size
                val lit = beam(colors.accent, each)
                val base = Brush.horizontalGradient(
                    0f to colors.lineStrong.copy(alpha = 0f), .15f to colors.lineStrong, .85f to colors.lineStrong,
                    1f to colors.lineStrong.copy(alpha = 0f),
                )
                onDrawBehind {
                    line(base, size.height, 1.dp.toPx(), alpha = .55f)
                    translate(left = at.value * each) {
                        pool(light.mid, Offset(each / 2, size.height), each / 2, 34.dp.toPx())
                        line(lit, size.height, 2.dp.toPx(), width = each)
                    }
                }
            },
    ) {
        views.forEachIndexed { i, name ->
            val source = remember { MutableInteractionSource() }
            val ink = animateColorAsState(if (i == selected) colors.text else colors.textTertiary, Northstar.motion.fade(), label = "ink")
            Box(
                Modifier
                    .weight(1f)
                    .focusRing(source, 4.dp)
                    .selectable(i == selected, source, indication = null, role = Role.Tab) {
                        if (i != selected) haptics.tick()
                        onSelect(i)
                    }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = Northstar.space.xs, vertical = Northstar.space.s),
                contentAlignment = Alignment.Center,
            ) {
                // Shrinks rather than cuts: every name stays whole at any text size.
                BasicText(
                    name,
                    style = Northstar.type.label.copy(textAlign = TextAlign.Center),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = Northstar.type.label.fontSize),
                    color = { ink.value },
                )
            }
        }
    }
}

/** One thing to narrow a list by: small squared glass that lights from below. More than one can be on. */
@Composable
public fun NorthstarFilterTag(
    text: String,
    selected: Boolean,
    onSelectedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Northstar.colors
    val light = Northstar.light
    val haptics = Northstar.haptics
    val source = remember { MutableInteractionSource() }
    val on = animateFloatAsState(if (selected) 1f else 0f, Northstar.motion.snappy(), label = "lit")
    val ink = animateColorAsState(if (selected) colors.text else colors.textSecondary, Northstar.motion.fade(), label = "ink")
    Box(
        modifier
            .focusRing(source, 9.dp)
            .toggleable(selected, source, indication = null, role = Role.Checkbox) {
                haptics.tick()
                onSelectedChange(it)
            }
            .padding(vertical = 7.dp)
            .drawWithCache {
                val r = 9.dp.toPx()
                val shape = Path().apply { addRoundRect(RoundRect(size.toRect(), CornerRadius(r))) }
                val body = Brush.verticalGradient(listOf(colors.glassTop, colors.glassBottom))
                val edge = Brush.verticalGradient(listOf(colors.edgeTop, colors.edgeBottom))
                val foot = beam(colors.accent, size.width * .72f)
                onDrawBehind {
                    clipPath(shape) {
                        drawRect(body)
                        halo(light.high, Offset(size.width / 2, size.height * 1.18f), size.width * .7f, size.height, on.value)
                        translate(left = size.width * .14f) {
                            line(foot, size.height, 1.5.dp.toPx(), width = size.width * .72f, alpha = on.value.coerceIn(0f, 1f))
                        }
                    }
                    glassEdge(edge, r)
                }
            }
            .heightIn(min = 34.dp)
            .padding(horizontal = 13.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = Northstar.type.label.copy(fontSize = 14.sp, lineHeight = 20.sp), maxLines = 1, color = { ink.value })
    }
}
