package com.muthukumar.weave2

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Where a row sits on its list's line, so the line fades in at the first row and out at the last. */
public enum class WeaveLinePlace {
    First, Middle, Last, Only;

    internal val opens get() = this == First || this == Only
    internal val closes get() = this == Last || this == Only

    /** The same place with something more below it. */
    internal fun goingOn() = when (this) {
        Last -> Middle
        Only -> First
        else -> this
    }

    public companion object {
        /** The place of row [index] of [count]. */
        public fun of(index: Int, count: Int): WeaveLinePlace = when {
            count <= 1 -> Only
            index == 0 -> First
            index == count - 1 -> Last
            else -> Middle
        }
    }
}

/**
 * A row on the list's line: time, check, what it is. The line is brightest at what comes [next], and its light falls
 * on that row.
 *
 * @param detail the quiet second line: a project, a repeat.
 * @param next true for the one row that comes next.
 * @param actions what else can be done to it. Holding the row opens them on the line under it, and a screen reader
 * offers them on the row itself.
 * @param open whether they are open. Keep one row open at a time.
 */
@Composable
public fun WeaveTimelineRow(
    title: String,
    time: String,
    done: Boolean,
    onDoneChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    priority: WeavePriority = WeavePriority.None,
    next: Boolean = false,
    place: WeaveLinePlace = WeaveLinePlace.Middle,
    onClick: (() -> Unit)? = null,
    actions: List<WeaveMenuItem> = emptyList(),
    open: Boolean = false,
    onOpenChange: (Boolean) -> Unit = {},
    actionsLabel: String = "Show actions",
) {
    val colors = Weave.colors
    val haptics = Weave.haptics
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shine = animateFloatAsState(if (next) 1f else 0f, Weave.motion.gentle(), label = "next")
    val touch = animateFloatAsState(if (pressed || open) 1f else 0f, Weave.motion.fade(), label = "press")
    val drop = animateFloatAsState(if (open) 1f else 0f, Weave.motion.gentle(), label = "actions")
    val change by rememberUpdatedState(onOpenChange)
    BackHandler(open) { change(false) }
    val struck = animateFloatAsState(if (done) 1f else 0f, tween(WeaveMotion.BASE, if (done) 120 else 0), label = "strike")
    val ink = animateColorAsState(if (done) colors.textTertiary else colors.text, tween(WeaveMotion.BASE), label = "ink")
    val swipes = LocalSwipes.current
    val action = if (onClick == null && actions.isEmpty()) {
        if (swipes.isEmpty()) Modifier else Modifier.semantics(mergeDescendants = true) { customActions = swipes.map { it.asAction() } }
    } else {
        Modifier.focusRing(source, 4.dp).combinedClickable(
            source, indication = null,
            onLongClickLabel = actionsLabel,
            onLongClick = if (actions.isEmpty()) null else ({ haptics.longPress(); change(!open) }),
            hapticFeedbackEnabled = false,
            onClick = { if (open) change(false) else onClick?.invoke() },
        ).semantics {
            customActions = swipes.map { it.asAction() } + actions.map { CustomAccessibilityAction(it.text) { it.onClick(); true } }
        }
    }
    val view = remember { BringIntoViewRequester() }
    var height by remember { mutableIntStateOf(0) }
    Column(modifier.bringIntoViewRequester(view).onSizeChanged { height = it.height }) {
        OnLine(
            time = time,
            timeColor = if (next) colors.accent else colors.textTertiary,
            place = if (open) place.goingOn() else place,
            shine = shine,
            touch = touch,
            drop = drop,
            modifier = action,
            node = { WeaveCheck(done, onDoneChange, title, priority = priority) },
        ) {
            Column(Modifier.weight(1f).padding(vertical = Weave.space.s)) {
                var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
                BasicText(
                    title,
                    Modifier.drawWithContent {
                        drawContent()
                        layout?.let { strike(it, struck.value, colors.textTertiary) }
                    },
                    style = lerp(Weave.type.body, Weave.type.lead, shine.value),
                    onTextLayout = { layout = it },
                    color = { ink.value },
                )
                if (detail != null) WeaveText(detail, style = Weave.type.small, color = colors.textSecondary)
            }
        }
        if (actions.isNotEmpty()) {
            val shown = remember { MutableTransitionState(open) }
            shown.targetState = open
            AnimatedVisibility(
                shown,
                enter = expandVertically(Weave.motion.gentle(), Alignment.Top) + fadeIn(Weave.motion.fade()),
                exit = shrinkVertically(Weave.motion.gentle(), Alignment.Top) + fadeOut(Weave.motion.fade()),
            ) { RowActions(actions, place, drop) { change(false); it.onClick() } }
            // Near the bottom of the screen they would open out of sight, or behind a nav bar.
            val covered = with(LocalDensity.current) { LocalCoveredBelow.current.toPx() }
            val settled = open && shown.isIdle
            LaunchedEffect(settled) {
                if (!settled) return@LaunchedEffect
                // This frame is not laid out yet. If the phone was busy it may be the only one since the row was closed,
                // and scrolling by that height would leave the last actions behind the bar.
                withFrameNanos {}
                view.bringIntoView(Rect(0f, 0f, 1f, height + covered))
            }
        }
    }
}

/** How much of a page's bottom something covers, such as a nav bar. */
internal val LocalCoveredBelow = compositionLocalOf { 0.dp }

/** A row's actions, each a stop on the list's own line. */
@Composable
private fun RowActions(actions: List<WeaveMenuItem>, place: WeaveLinePlace, drop: State<Float>, choose: (WeaveMenuItem) -> Unit) {
    val colors = Weave.colors
    val light = Weave.light
    val times = timeWidth()
    Column(
        Modifier.fillMaxWidth().drawWithCache {
            val u = 1.dp.toPx()
            val x = (times + 24.dp).toPx()
            val each = size.height / actions.size
            val last = size.height - each / 2
            val clear = colors.lineStrong.copy(alpha = 0f)
            val after = Brush.verticalGradient(listOf(colors.lineStrong, if (place.closes) clear else colors.lineStrong), last, size.height)
            onDrawBehind {
                drawRect(after, Offset(x - u / 2, 0f), Size(u, size.height))
                drawRect(colors.accent, Offset(x - .75f * u, 0f), Size(1.5f * u, last * drop.value.coerceIn(0f, 1f)))
            }
        },
    ) {
        actions.forEach { item ->
            val source = remember { MutableInteractionSource() }
            val pressed by source.collectIsPressedAsState()
            val press = animateFloatAsState(if (pressed) 1f else 0f, Weave.motion.snappy(), label = "press")
            val ink = if (item.danger) colors.danger else colors.text
            Box(
                Modifier
                    .fillMaxWidth()
                    .focusRing(source, 4.dp)
                    .clickable(source, indication = null, role = Role.Button) { choose(item) }
                    .drawBehind {
                        val u = 1.dp.toPx()
                        val c = Offset((times + 24.dp).toPx(), size.height / 2)
                        clipRect(left = c.x) { halo(light.mid, c, (size.width - c.x) * .75f, size.height / 2, press.value) }
                        drawCircle(colors.background, 8.5f * u, c)
                        drawCircle(if (item.danger) colors.danger else colors.accent, 4.25f * u, c, 1f - press.value.coerceIn(0f, 1f), Stroke(1.5f * u))
                        halo(light.star, c, 24 * u, alpha = press.value)
                        star(c, 24 * u, colors.accent, press.value)
                    }
                    .heightIn(min = 48.dp)
                    .padding(start = times + 48.dp, top = Weave.space.s, bottom = Weave.space.s),
                contentAlignment = Alignment.CenterStart,
            ) { WeaveText(item.text, style = Weave.type.body.copy(fontWeight = FontWeight.Medium), color = ink) }
        }
    }
}

/** Strikes the text through line by line, as a pen would. */
private fun DrawScope.strike(text: TextLayoutResult, progress: Float, color: Color) {
    if (progress <= 0f) return
    var left = progress * (0 until text.lineCount).sumOf { (text.getLineRight(it) - text.getLineLeft(it)).toDouble() }.toFloat()
    for (i in 0 until text.lineCount) {
        val start = text.getLineLeft(i)
        val length = minOf(left, text.getLineRight(i) - start)
        if (length <= 0f) return
        val y = (text.getLineTop(i) + text.getLineBottom(i)) / 2 + 1.dp.toPx()
        drawRect(color, Offset(start, y), Size(length, 1.dp.toPx()))
        left -= length
    }
}

/** The width of the time, which grows with the reader's text size. */
@Composable
internal fun timeWidth(): Dp = with(LocalDensity.current) { (12.sp.toDp() * 4).coerceAtLeast(48.dp) }

/** The shared skeleton of everything that hangs on the line. */
@Composable
internal fun OnLine(
    time: String,
    timeColor: Color,
    place: WeaveLinePlace,
    shine: State<Float>,
    modifier: Modifier = Modifier,
    touch: State<Float>? = null,
    drop: State<Float>? = null,
    node: @Composable () -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = Weave.colors
    val light = Weave.light
    val times = timeWidth()
    // The middle of the title's first line, at any text size: the time and the node both sit on it.
    val first = with(LocalDensity.current) { Weave.space.s + Weave.type.body.lineHeight.toDp() / 2 }
    val timeTop = with(LocalDensity.current) { first - Weave.type.mono.lineHeight.toDp() / 2 }
    Row(
        modifier
            .fillMaxWidth()
            .drawWithCache {
                val x = (times + 24.dp).toPx()
                val hair = 1.dp.toPx()
                val clear = colors.lineStrong.copy(alpha = 0f)
                val top = if (place.opens) clear else colors.lineStrong
                val bottom = if (place.closes) clear else colors.lineStrong
                val rest = Brush.verticalGradient(0f to top, .35f to colors.lineStrong, .65f to colors.lineStrong, 1f to bottom)
                val lit = Brush.verticalGradient(0f to top, .35f to colors.accent, .65f to colors.accent, 1f to bottom)
                onDrawBehind {
                    val on = shine.value.coerceIn(0f, 1f)
                    val reach = (size.width - x) * .75f
                    clipRect(left = x) {
                        halo(light.low, Offset(x, size.height / 2), reach, size.height / 2, touch?.value ?: 0f)
                        halo(light.mid, Offset(x, size.height / 2), reach, size.height / 2, on)
                    }
                    drawRect(rest, Offset(x - hair / 2, 0f), Size(hair, size.height), 1f - on)
                    drawRect(lit, Offset(x - hair / 2, 0f), Size(hair, size.height), on)
                    // To what hangs below: from the node down.
                    val from = first.toPx()
                    if (drop != null) drawRect(colors.accent, Offset(x - .75f * hair, from), Size(1.5f * hair, (size.height - from) * drop.value.coerceIn(0f, 1f)), (drop.value * 3).coerceIn(0f, 1f))
                }
            }
            .heightIn(min = 56.dp),
    ) {
        WeaveText(
            time,
            Modifier.width(times).padding(top = timeTop),
            Weave.type.mono.copy(textAlign = TextAlign.End),
            timeColor,
            maxLines = 1,
        )
        Box(Modifier.offset(y = first - 24.dp)) { node() }
        content()
    }
}
