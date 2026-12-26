package com.muthukumar.northstar.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Two things and the line between them. The line takes what they leave, and never less than a short stretch. */
@Composable
internal fun Led(modifier: Modifier, start: @Composable () -> Unit, line: @Composable () -> Unit, end: (@Composable () -> Unit)?) {
    Layout(
        contents = listOf(start, line, end ?: {}),
        modifier = modifier,
    ) { (starts, lines, ends), box ->
        val gap = 12.dp.roundToPx()
        val short = 28.dp.roundToPx()
        val width = box.maxWidth
        val last = ends.firstOrNull()?.measure(Constraints(maxWidth = ((width - short - 2 * gap) / 2).coerceAtLeast(0)))
        val taken = short + gap + if (last == null) 0 else last.width + gap
        val first = starts.first().measure(Constraints(maxWidth = (width - taken).coerceAtLeast(0)))
        val rest = (width - taken + short - first.width).coerceAtLeast(0)
        val between = lines.first().measure(Constraints.fixedWidth(rest))
        val height = maxOf(box.minHeight, first.height, last?.height ?: 0)
        layout(width, height) {
            first.placeRelative(0, (height - first.height) / 2)
            between.placeRelative(first.width + gap, (height - between.height) / 2)
            last?.placeRelative(width - last.width, (height - last.height) / 2)
        }
    }
}

/** From 0 to 1 while pressed. A tap always gets there before it returns; a press that turns into a scroll does not. */
@Composable
private fun rememberReach(source: InteractionSource): Animatable<Float, AnimationVector1D> {
    val reach = remember { Animatable(0f) }
    LaunchedEffect(source) {
        var run: Job? = null
        source.interactions.collect {
            when (it) {
                is PressInteraction.Press -> {
                    run?.cancel()
                    run = launch { reach.animateTo(1f, NorthstarMotion.snappy()) }
                }
                is PressInteraction.Release -> {
                    run?.cancel()
                    run = launch {
                        reach.animateTo(1f, NorthstarMotion.snappy())
                        reach.animateTo(0f, NorthstarMotion.gentle())
                    }
                }
                is PressInteraction.Cancel -> {
                    run?.cancel()
                    run = launch { reach.animateTo(0f, NorthstarMotion.gentle()) }
                }
            }
        }
    }
    return reach
}

/**
 * A row without a time: a line leads from its name to its value, as in a book's contents. Pressing sends the star
 * along it. For settings, projects and anything else that is not on the day's line.
 *
 * @param progress how much of it is done, from 0 to 1, as a small [NorthstarRing] before the value.
 * @param color the ring's, if it belongs to something that has one: a project.
 */
@Composable
public fun NorthstarRow(
    title: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    progress: Float? = null,
    color: Color = Color.Unspecified,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val colors = Northstar.colors
    val light = Northstar.light
    val source = remember { MutableInteractionSource() }
    val reach = rememberReach(source)
    val pressed by source.collectIsPressedAsState()
    val ink by animateColorAsState(if (pressed) colors.accent else colors.textSecondary, Northstar.motion.fade(), label = "ink")
    val around = LocalRowActions.current
    val action = if (onClick == null) {
        Modifier.semantics(mergeDescendants = true) {}
    } else {
        Modifier.focusRing(source, 4.dp).clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
    }
    Led(
        modifier
            .fillMaxWidth()
            .then(action)
            .semantics {
                if (progress != null) stateDescription = percent(progress)
                if (around.isNotEmpty()) customActions = around
            }
            .graphicsLayer { alpha = if (enabled) 1f else DISABLED }
            .padding(vertical = Northstar.space.s)
            .heightIn(min = 36.dp),
        start = { NorthstarText(title) },
        line = {
            Spacer(
                Modifier.height(16.dp).drawWithCache {
                    val u = 1.dp.toPx()
                    val y = size.height / 2
                    val rest = Brush.horizontalGradient(
                        0f to colors.lineStrong.copy(alpha = 0f), .2f to colors.lineStrong, .8f to colors.lineStrong,
                        1f to colors.lineStrong.copy(alpha = 0f),
                    )
                    val lit = Brush.horizontalGradient(listOf(colors.accent.copy(alpha = 0f), colors.accent))
                    onDrawBehind {
                        val t = reach.value.coerceIn(0f, 1f)
                        line(rest, y + u / 2, u, alpha = .6f * (1f - t))
                        line(lit, y + u, 2 * u, width = size.width * t)
                        val at = Offset(size.width * t, y)
                        halo(light.star, at, 20 * u, alpha = t)
                        star(at, 16 * u, colors.accent, t)
                    }
                },
            )
        },
        end = if (value == null && progress == null) null else {
            {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (progress != null) NorthstarRing(progress, "", Modifier.clearAndSetSemantics {}, size = 22.dp, color = color)
                    if (value != null) NorthstarText(value, style = Northstar.type.mono.copy(fontSize = Northstar.type.small.fontSize, textAlign = TextAlign.End), color = ink)
                }
            }
        },
    )
}

/**
 * The name of a section, with its line running out to the right.
 *
 * @param now true for the section that holds what is happening now. Give that to one section on a screen.
 * @param count how much is in it. Not shown while there is an [action].
 * @param action one thing to do to the whole section: "Move to today".
 */
@Composable
public fun NorthstarSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    now: Boolean = false,
    count: String? = null,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    val colors = Northstar.colors
    val ink = if (now) colors.accent else colors.textSecondary
    Led(
        modifier.fillMaxWidth().heightIn(min = 48.dp),
        start = { NorthstarText(title.uppercase(), Modifier.semantics { heading() }, Northstar.type.overline, ink) },
        line = {
            Spacer(
                Modifier.height(2.dp).drawWithCache {
                    val from = if (now) colors.accent else colors.lineStrong
                    val out = Brush.horizontalGradient(listOf(from, from.copy(alpha = 0f)))
                    onDrawBehind { line(out, size.height, (if (now) 2.dp else 1.dp).toPx()) }
                },
            )
        },
        end = when {
            action != null -> {
                {
                    Word(action, onAction, style = Northstar.type.small.copy(fontWeight = FontWeight.Medium, textAlign = TextAlign.End), align = Alignment.CenterEnd)
                }
            }
            count != null -> {
                { NorthstarText(count, style = Northstar.type.mono, color = if (now) colors.accent else colors.textTertiary) }
            }
            else -> null
        },
    )
}

/** One of a few answers, in a sheet. The star marks the one that is chosen. Put them in a `selectableGroup`. */
@Composable
public fun NorthstarChoice(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    val colors = Northstar.colors
    val light = Northstar.light
    val haptics = Northstar.haptics
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val on = animateFloatAsState(if (selected) 1f else 0f, Northstar.motion.snappy(), label = "star")
    val touch = animateFloatAsState(if (pressed) 1f else 0f, Northstar.motion.fade(), label = "press")
    val ink by animateColorAsState(if (selected) colors.text else colors.textSecondary, Northstar.motion.fade(), label = "ink")
    Row(
        modifier
            .fillMaxWidth()
            .focusRing(source, 4.dp)
            .selectable(selected, source, indication = null, role = Role.RadioButton) {
                haptics.tick()
                onClick()
            }
            .drawBehind {
                val at = Offset(10.dp.toPx(), size.height / 2)
                halo(light.star, at, 22.dp.toPx(), alpha = maxOf(on.value, touch.value))
                star(at, 20.dp.toPx(), colors.accent, on.value)
            }
            .heightIn(min = 48.dp)
            .padding(start = 30.dp, top = Northstar.space.s, bottom = Northstar.space.s),
        horizontalArrangement = Arrangement.spacedBy(Northstar.space.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NorthstarText(text, Modifier.weight(1f), color = ink)
        if (detail != null) NorthstarText(detail, style = Northstar.type.mono, color = if (selected) colors.accent else colors.textSecondary)
    }
}

private val Widths = floatArrayOf(.72f, .54f, .84f, .60f, .46f)

/**
 * A list on its way: the shape of [NorthstarTimelineRow]s, with light running down their line. It takes the space the
 * rows will take, so nothing jumps when they come.
 *
 * @param label what is loading, for a screen reader.
 * @param times false for rows that have no times.
 */
@Composable
public fun NorthstarLoadingRows(label: String, modifier: Modifier = Modifier, rows: Int = 5, times: Boolean = true) {
    val colors = Northstar.colors
    val light = Northstar.light
    val before = if (times) timeWidth() else NO_TIMES
    val fall = if (NorthstarMotion.reduced) remember { mutableFloatStateOf(.5f) } else rememberInfiniteTransition(label = "loading")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = CubicBezierEasing(.4f, 0f, .6f, 1f))), label = "fall")
    Spacer(
        modifier
            .fillMaxWidth()
            .height(56.dp * rows)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            }
            .clipToBounds()
            .drawWithCache {
                val u = 1.dp.toPx()
                val x = (before + 24.dp).toPx()
                val from = x + 24 * u
                val clear = colors.lineStrong.copy(alpha = 0f)
                val rail = Brush.verticalGradient(0f to clear, .14f to colors.lineStrong, .86f to colors.lineStrong, 1f to clear)
                val bar = Brush.horizontalGradient(listOf(colors.line, colors.line.copy(alpha = .4f)), 0f, size.width)
                val round = CornerRadius(3 * u)
                onDrawBehind {
                    val y = -31 * u + (size.height + 62 * u) * fall.value
                    drawRect(rail, Offset(x - u / 2, 0f), Size(u, size.height))
                    for (i in 0 until rows) {
                        val mid = (i * 56 + 19) * u
                        // A row is brightest as the light passes it.
                        val near = (1f - abs(y - mid) / (90 * u)).coerceIn(0f, 1f)
                        val alpha = .6f + .4f * near
                        val wide = (size.width - from) * Widths[i % Widths.size]
                        if (times) drawRoundRect(bar, Offset(x - 60 * u, mid - 4.5f * u), Size(34 * u, 9 * u), round, alpha = alpha)
                        drawRoundRect(bar, Offset(from, mid - 5.5f * u), Size(wide, 11 * u), round, alpha = alpha)
                        drawRoundRect(bar, Offset(from, mid + 14 * u), Size(wide * .42f, 8 * u), round, alpha = alpha)
                        drawCircle(colors.background, 10.5f * u, Offset(x, mid))
                        drawCircle(colors.lineStrong, 10.5f * u, Offset(x, mid), alpha, Stroke(1.5f * u))
                    }
                    halo(light.star, Offset(x, y), 31 * u)
                }
            },
    )
}
