package com.muthukumar.northstar.design

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.roundToInt

// Things set by sliding: an amount, a length, a time. Underneath, each is one of a row of whole steps.

/** Passes on each new step once and with one tick, however many moves of the finger a frame brings. */
@Composable
internal fun rememberStep(at: Int, count: Int, onStep: (Int) -> Unit): (Int) -> Unit {
    val haptics = Northstar.haptics
    val send by rememberUpdatedState(onStep)
    val sent = remember { intArrayOf(at) }
    SideEffect { sent[0] = at }
    return remember(count, haptics) {
        { step ->
            val to = step.coerceIn(0, count - 1)
            if (to != sent[0]) {
                sent[0] = to
                haptics.tick()
                send(to)
            }
        }
    }
}

/** Says what this is and what it is set to, and lets a screen reader or a keyboard's arrows change it. */
@Composable
internal fun Modifier.steps(label: String, said: String, at: Int, count: Int, enabled: Boolean, step: (Int) -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return focusRing(source, 10.dp)
        .onKeyEvent {
            val to = at + when (it.key) {
                Key.DirectionRight -> 1
                Key.DirectionLeft -> -1
                else -> return@onKeyEvent false
            }
            val can = enabled && to in 0 until count
            if (can && it.type == KeyEventType.KeyDown) step(to)
            can
        }
        .focusable(enabled, source)
        .clearAndSetSemantics {
            contentDescription = label
            stateDescription = said
            progressBarRangeInfo = ProgressBarRangeInfo(at.toFloat(), 0f..(count - 1).coerceAtLeast(1).toFloat(), (count - 2).coerceAtLeast(0))
            if (enabled) {
                setProgress {
                    step(it.roundToInt())
                    true
                }
            } else {
                disabled()
            }
        }
        .graphicsLayer { alpha = if (enabled) 1f else DISABLED }
}

/** Follows a finger from side to side, or a tap. [onWay] is told how far across it is, from 0 to 1. */
@Composable
internal fun Modifier.slides(enabled: Boolean, inset: Dp, onWay: (Float) -> Unit): Modifier {
    val to by rememberUpdatedState(onWay)
    if (!enabled) return this
    fun way(x: Float, width: Int, pad: Float) = ((x - pad) / (width - 2 * pad).coerceAtLeast(1f)).coerceIn(0f, 1f)
    return this
        .pointerInput(inset) { detectTapGestures { to(way(it.x, size.width, inset.toPx())) } }
        .pointerInput(inset) {
            detectHorizontalDragGestures { change, _ ->
                change.consume()
                to(way(change.position.x, size.width, inset.toPx()))
            }
        }
}

private val EACH = 44.dp

/**
 * A small number, picked by sliding a scale under the star. For a handful to a few dozen: "every 3 days".
 *
 * @param label what is counted: "Repeat every".
 * @param unit the word after the number, which may depend on it: "day", "days".
 */
@Composable
public fun NorthstarStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    label: String,
    modifier: Modifier = Modifier,
    unit: (Int) -> String = { "" },
    enabled: Boolean = true,
) {
    require(!range.isEmpty()) { "A stepper needs at least one number to stand on." }
    val colors = Northstar.colors
    val light = Northstar.light
    val count = range.last - range.first + 1
    val at = value.coerceIn(range) - range.first
    val step = rememberStep(at, count) { onValueChange(range.first + it) }
    var x by remember { mutableFloatStateOf(at.toFloat()) }
    var held by remember { mutableStateOf(false) }
    LaunchedEffect(at, held) { if (!held) animate(x, at.toFloat(), animationSpec = NorthstarMotion.gentle()) { way, _ -> x = way } }
    val each = with(LocalDensity.current) { EACH.toPx() }
    val drag = rememberDraggableState {
        val give = 14f / EACH.value
        x = (x - it / each).coerceIn(-give, count - 1 + give)
        step(x.roundToInt())
    }
    val tap by rememberUpdatedState { by: Float -> step((x + by / each).roundToInt()) }
    val measurer = rememberTextMeasurer(cacheSize = 24)
    val small = Northstar.type.mono.copy(fontSize = 11.sp, lineHeight = 16.sp, color = colors.textTertiary)
    val tall = with(LocalDensity.current) { 60.dp + 16.sp.toDp() }
    val number = "${range.first + at}"
    Column(
        modifier.fillMaxWidth().steps(label, "$number ${unit(range.first + at)}".trim(), at, count, enabled, step),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NorthstarText(label, style = Northstar.type.small.copy(textAlign = TextAlign.Center), color = colors.textSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(Northstar.space.s)) {
            NorthstarText(number, Modifier.alignByBaseline(), Northstar.type.mono.copy(fontSize = 40.sp, lineHeight = 48.sp, letterSpacing = (-.04).em), maxLines = 1)
            val word = unit(range.first + at)
            if (word.isNotEmpty()) NorthstarText(word, Modifier.alignByBaseline().weight(1f, fill = false), Northstar.type.input, colors.textSecondary, maxLines = 1)
        }
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(tall)
                .then(if (enabled) Modifier.pointerInput(Unit) { detectTapGestures { tap(it.x - size.width / 2f) } } else Modifier)
                .draggable(drag, Orientation.Horizontal, enabled, onDragStarted = { held = true }, onDragStopped = { held = false })
                .drawWithCache {
                    val u = 1.dp.toPx()
                    val mid = size.width / 2
                    val star = Offset(mid, 24 * u)
                    val stem = Brush.verticalGradient(listOf(colors.accent, colors.accent.copy(alpha = 0f)), 30 * u, 58 * u)
                    onDrawBehind {
                        // Four marks to a step, and only those that can be seen.
                        val reach = mid / each
                        val from = ceil((x - reach) * 4).toInt().coerceAtLeast(0)
                        val to = floor((x + reach) * 4).toInt().coerceAtMost((count - 1) * 4)
                        for (i in from..to) {
                            val left = mid + (i / 4f - x) * each
                            val seen = (minOf(left, size.width - left) / (size.width * .26f)).coerceIn(0f, 1f)
                            if (i % 4 != 0) {
                                drawRect(colors.lineStrong, Offset(left - u / 2, 34 * u), Size(u, 12 * u), seen)
                            } else {
                                drawRect(colors.textSecondary, Offset(left - .75f * u, 34 * u), Size(1.5f * u, 20 * u), seen)
                                val text = measurer.measure("${range.first + i / 4}", small, maxLines = 1)
                                drawText(text, alpha = seen, topLeft = Offset(left - text.size.width / 2f, 56 * u))
                            }
                        }
                        halo(light.star, star, 24 * u)
                        drawRect(stem, Offset(mid - u, 30 * u), Size(2 * u, 28 * u))
                        star(star, 24 * u, colors.accent)
                    }
                },
        )
    }
}

private const val MARKS = 35

/**
 * An amount on a row of marks that rise where the finger is. For a range too long to count through: 5 to 90 minutes.
 *
 * @param range what it can be, with its step: `5..90 step 5`.
 * @param text how a value reads: "25 min".
 */
@Composable
public fun NorthstarSlider(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntProgression,
    label: String,
    modifier: Modifier = Modifier,
    text: (Int) -> String = { "$it" },
    enabled: Boolean = true,
) {
    require(!range.isEmpty() && range.step > 0) { "A slider goes up from its first value to its last." }
    val colors = Northstar.colors
    val light = Northstar.light
    val count = (range.last - range.first) / range.step + 1
    val near = ((value - range.first) / range.step.toFloat()).roundToInt().coerceIn(0, count - 1)
    // -1 for a value that is between two steps, so that sliding to either of them counts as a change.
    val step = rememberStep(if (range.first + near * range.step == value) near else -1, count) { onValueChange(range.first + it * range.step) }
    val far = (range.last - range.first).coerceAtLeast(1).toFloat()
    val way = animateFloatAsState(((value - range.first) / far).coerceIn(0f, 1f), Northstar.motion.snappy(), label = "way")
    Column(modifier.fillMaxWidth().steps(label, text(value), near, count, enabled, step)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Northstar.space.m), verticalAlignment = Alignment.CenterVertically) {
            NorthstarText(label, Modifier.weight(1f))
            NorthstarText(text(value), style = Northstar.type.mono.copy(fontSize = 17.sp, lineHeight = 24.sp), maxLines = 1)
        }
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .slides(enabled, inset = 3.dp) { step((it * (count - 1)).roundToInt()) }
                .drawWithCache {
                    val u = 1.dp.toPx()
                    val foot = size.height - 8 * u
                    val gap = (size.width - 6 * u) / (MARKS - 1)
                    val high = 44 * u
                    val gone = Brush.verticalGradient(listOf(colors.accent, colors.accent.copy(alpha = .35f)), foot - high, foot)
                    val round = CornerRadius(u)
                    onDrawBehind {
                        val at = way.value * (MARKS - 1)
                        val here = at.roundToInt()
                        halo(light.mid, Offset(3 * u + gap * at, foot - 20 * u), 20 * u, 34 * u)
                        for (i in 0 until MARKS) {
                            val d = i - at
                            val tall = 10 * u + 34 * u * exp(-d * d / 14)
                            // One mark, stretched: its light runs its whole height however tall it is.
                            scale(1f, tall / high, Offset(0f, foot)) {
                                val from = Offset(2 * u + gap * i, foot - high)
                                val mark = Size(2 * u, high)
                                if (i < here) drawRoundRect(gone, from, mark, round) else drawRoundRect(if (i == here) colors.accent else colors.lineStrong, from, mark, round)
                            }
                        }
                    }
                },
        )
    }
}
