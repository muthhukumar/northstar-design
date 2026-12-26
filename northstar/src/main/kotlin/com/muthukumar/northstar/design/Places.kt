package com.muthukumar.northstar.design

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import kotlin.math.abs
import kotlin.math.roundToInt

// A horizon you choose from: the days of a week, the stages of a project, the steps of a review.

private const val FOOT = 60f
private const val HANDLE = -20f

/** How far down the horizon is at [t] of its width. */
internal fun skyLine(t: Float): Dp = Horizon(0f, 1f, FOOT, HANDLE).y(t).dp

/** The horizon and the light under it. Both are gone before the sides, so it looks whole in a sheet and across a screen. */
internal class Sky(scope: CacheDrawScope, colors: NorthstarColors, private val light: NorthstarLight) {
    private val u = scope.density
    private val wide = scope.size.width
    val horizon = Horizon(0f, wide, FOOT * u, HANDLE * u)
    private val arc = horizon.path()
    private val ground = Path().apply {
        addPath(arc)
        lineTo(wide, 130 * u)
        lineTo(0f, 130 * u)
        close()
    }
    private val clear = colors.lineStrong.copy(alpha = 0f)
    private val edge = Brush.horizontalGradient(0f to clear, .16f to colors.lineStrong, .84f to colors.lineStrong, 1f to clear, endX = wide)

    fun draw(scope: DrawScope) = with(scope) {
        clipPath(ground) { halo(light.mid, Offset(wide / 2, 20 * u), wide / 2, 110 * u) }
        drawPath(arc, edge, style = Stroke(1.25f * u))
    }
}

/** Where each place is. As many as fit share the width; more than that pass under the star, and the ends stay at the sides. */
internal class Spread(private val count: Int, private val wide: Float, least: Float) {
    val each: Float = maxOf(wide / count, least)

    /** The middle of place [i] while [at] is the chosen one. */
    fun middle(i: Float, at: Float): Float {
        val past = (each * (at + .5f) - wide / 2).coerceIn(0f, (each * count - wide).coerceAtLeast(0f))
        return each * (i + .5f) - past
    }

    /**
     * How clear place [i] is. One at a side fades only while there are more beyond it, which is what says so. One that
     * reaches past the side is gone before its word is cut.
     */
    fun clear(i: Int, at: Float): Float {
        val here = middle(i.toFloat(), at)
        val before = (.5f - middle(0f, at) / each).coerceIn(0f, 1f)
        val after = ((middle(count - 1f, at) - wide) / each + .5f).coerceIn(0f, 1f)
        val room = minOf(here, wide - here) / each // half of it is just enough
        val faint = (minOf(here, wide - here) / wide * 6f).coerceIn(0f, 1f)
        return minOf(1f - (if (here < wide / 2) before else after) * (1f - faint), ((room - .3f) * 5f).coerceIn(0f, 1f))
    }
}

/** The largest size, up to this one, at which no word of [text] is broken to fit [width]. */
@Composable
internal fun TextStyle.fitting(text: String, width: Dp): TextStyle {
    val measurer = rememberTextMeasurer(cacheSize = 1)
    val room = with(LocalDensity.current) { width.toPx() }
    return remember(text, this, room, measurer) {
        val longest = text.split(' ').maxOf { measurer.measure(it, this, softWrap = false, maxLines = 1).size.width }
        if (longest <= room) this else copy(fontSize = (fontSize.value * room / longest * .98f).coerceAtLeast(8f).sp)
    }
}

/**
 * Two to about nine places on one horizon, with the star over the one you are in: the stages of a project, the steps of
 * a review. Tap one, or slide the horizon to the next. For views of the same thing, use a [NorthstarViewSwitcher].
 */
@Composable
public fun NorthstarPlaces(
    names: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Northstar.colors
    val light = Northstar.light
    val haptics = Northstar.haptics
    val density = LocalDensity.current
    val at = animateFloatAsState(selected.toFloat(), Northstar.motion.gentle(), label = "place")
    val least = 64.dp * density.fontScale.coerceIn(1f, 1.5f)
    val go by rememberUpdatedState { to: Int ->
        if (to in names.indices && to != selected) {
            haptics.tick()
            onSelect(to)
        }
    }
    val pull = remember { mutableFloatStateOf(0f) }
    val far = with(density) { 40.dp.toPx() }
    Layout(
        content = { names.forEachIndexed { i, name -> Place(name, i == selected, least) { go(i) } } },
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup()
            .draggable(
                rememberDraggableState { pull.floatValue += it }, Orientation.Horizontal,
                onDragStarted = { pull.floatValue = 0f },
                onDragStopped = { if (abs(pull.floatValue) > far) go(if (pull.floatValue < 0) selected + 1 else selected - 1) },
            )
            .drawWithCache {
                val u = density.density
                val sky = Sky(this, colors, light)
                val spread = Spread(names.size, size.width, least.toPx())
                onDrawBehind {
                    sky.draw(this)
                    val star = sky.horizon.at(spread.middle(at.value, at.value) / size.width)
                    halo(light.star, star, 26 * u)
                    star(star, 24 * u, colors.accent)
                }
            },
    ) { places, box ->
        val wide = box.maxWidth
        val spread = Spread(names.size, wide.toFloat(), least.toPx())
        val laid = places.map { it.measure(Constraints.fixedWidth(spread.each.roundToInt())) }
        // As high as it is with a place at the very side, so it keeps its height while they pass.
        val high = (skyLine(.5f / maxOf(1f, wide / spread.each)) - 20.dp).roundToPx() + laid.maxOf { it.height }
        layout(wide, high) {
            laid.forEachIndexed { i, place ->
                val middle = spread.middle(i.toFloat(), at.value)
                val t = middle / wide
                if (t < -.2f || t > 1.2f) return@forEachIndexed
                place.placeWithLayer((middle - place.width / 2).roundToInt(), (skyLine(t.coerceIn(0f, 1f)) - 20.dp).roundToPx()) {
                    alpha = spread.clear(i, at.value)
                }
            }
        }
    }
}

/** One place. It reaches up to where the star stands over it, so the star can be tapped too. */
@Composable
private fun Place(name: String, here: Boolean, width: Dp, onClick: () -> Unit) {
    val colors = Northstar.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val ink by animateColorAsState(if (pressed) colors.accent else if (here) colors.text else colors.textTertiary, Northstar.motion.fade(), label = "ink")
    Box(
        Modifier
            .focusRing(source, 10.dp)
            .selectable(here, source, indication = null, role = Role.Tab, onClick = onClick)
            .padding(start = 3.dp, end = 3.dp, top = 40.dp)
            .heightIn(min = 40.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        val style = Northstar.type.small.copy(fontWeight = if (here) FontWeight.SemiBold else FontWeight.Medium, textAlign = TextAlign.Center)
        NorthstarText(name, style = style.fitting(name, width - 6.dp), color = ink, maxLines = 3)
    }
}

/**
 * Days of the week, lit on a horizon: the days a repeat comes back on. Any number of them can be on.
 *
 * @param firstDay the day the reader's week starts with.
 */
@Composable
public fun NorthstarWeekdays(
    selected: Set<DayOfWeek>,
    onSelectedChange: (Set<DayOfWeek>) -> Unit,
    modifier: Modifier = Modifier,
    firstDay: DayOfWeek = DayOfWeek.MONDAY,
) {
    val colors = Northstar.colors
    val light = Northstar.light
    val haptics = Northstar.haptics
    val locale = LocalConfiguration.current.locales[0]
    Row(
        modifier.fillMaxWidth().drawWithCache {
            val sky = Sky(this, colors, light)
            onDrawBehind { sky.draw(this) }
        },
    ) {
        for (i in 0..6) {
            val day = firstDay.plus(i.toLong())
            val on = day in selected
            val source = remember { MutableInteractionSource() }
            val lit = animateFloatAsState(if (on) 1f else 0f, Northstar.motion.snappy(), label = "star")
            val ink by animateColorAsState(if (on) colors.text else colors.textTertiary, Northstar.motion.fade(), label = "ink")
            Box(
                Modifier
                    .weight(1f)
                    .padding(top = skyLine((i + .5f) / 7) - 20.dp)
                    .focusRing(source, 10.dp)
                    .toggleable(on, source, indication = null, role = Role.Checkbox) {
                        haptics.tick()
                        onSelectedChange(if (it) selected + day else selected - day)
                    }
                    .semantics { contentDescription = day.getDisplayName(java.time.format.TextStyle.FULL, locale) }
                    .drawBehind {
                        val at = Offset(size.width / 2, 20.dp.toPx())
                        halo(light.star, at, 22.dp.toPx(), alpha = lit.value)
                        star(at, 20.dp.toPx(), colors.accent, lit.value)
                    }
                    .padding(start = 2.dp, end = 2.dp, top = 40.dp)
                    .heightIn(min = 40.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                val name = day.getDisplayName(java.time.format.TextStyle.SHORT, locale)
                val style = Northstar.type.small.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, textAlign = TextAlign.Center)
                NorthstarText(name, Modifier.clearAndSetSemantics {}, style.fitting(name, 36.dp), ink, maxLines = 1)
            }
        }
    }
}

/**
 * One thing to ask, in [NorthstarQuestions].
 *
 * @param name the place it has on the horizon: "When".
 * @param answers its [NorthstarAnswer]s, the most likely first.
 */
@OptIn(ExperimentalLayoutApi::class)
public class NorthstarQuestion(internal val name: String, internal val answers: @Composable FlowRowScope.() -> Unit)

/**
 * A few things to ask, one at a time: the answers as words, and under them a horizon with a place for each question.
 * Move [at] on once one is answered, so a short form is a few taps in one spot, near the thumb.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun NorthstarQuestions(
    questions: List<NorthstarQuestion>,
    at: Int,
    onAtChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        AnimatedContent(
            at,
            Modifier.fillMaxWidth(),
            transitionSpec = { fadeIn(Northstar.motion.fade()) togetherWith fadeOut(Northstar.motion.fade()) },
            contentAlignment = Alignment.BottomStart,
            label = "answers",
        ) { now ->
            FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = Northstar.space.page),
                horizontalArrangement = Arrangement.spacedBy(Northstar.space.page),
            ) { questions[now].answers(this) }
        }
        NorthstarPlaces(questions.map { it.name }, at, onAtChange, Modifier.padding(top = Northstar.space.s))
    }
}
