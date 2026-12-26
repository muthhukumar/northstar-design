package com.muthukumar.northstar.design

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** Where a row sits on its list's line, so the line fades in at the first row and out at the last. */
public enum class NorthstarLinePlace {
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
        public fun of(index: Int, count: Int): NorthstarLinePlace = when {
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
 * @param time when it is, "" for one without a time, or null in a list that has no times at all: its line then runs
 * closer to the side.
 * @param detail the quiet second line: a project, a repeat.
 * @param progress how much is done of what it belongs to, from 0 to 1, as a small ring before [detail].
 * @param color the ring's: its project's.
 * @param alert what is wrong with it, in red at the start of that line: "2 days ago".
 * @param next true for the one row that comes next.
 * @param actions what else can be done to it. Holding the row opens them on the line under it, and a screen reader
 * offers them on the row itself.
 * @param open whether they are open. Keep one row open at a time.
 * @param selected whether it is one of several being picked, or null while nothing is. The star then marks it in place
 * of the check, and the whole row is one button: [onClick] picks it.
 * @param rank for picking in an order: which one this is, or null while it isn't picked. It stands where the star would.
 */
@Composable
public fun NorthstarTimelineRow(
    title: String,
    time: String?,
    done: Boolean,
    onDoneChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    alert: String? = null,
    progress: Float? = null,
    color: Color = Color.Unspecified,
    priority: NorthstarPriority = NorthstarPriority.None,
    next: Boolean = false,
    place: NorthstarLinePlace = NorthstarLinePlace.Middle,
    onClick: (() -> Unit)? = null,
    actions: List<NorthstarMenuItem> = emptyList(),
    open: Boolean = false,
    onOpenChange: (Boolean) -> Unit = {},
    actionsLabel: String = "Show actions",
    selected: Boolean? = null,
    rank: Int? = null,
) {
    val colors = Northstar.colors
    val haptics = Northstar.haptics
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shine = animateFloatAsState(if (next) 1f else 0f, Northstar.motion.gentle(), label = "next")
    val touch = animateFloatAsState(if (pressed || open) 1f else 0f, Northstar.motion.fade(), label = "press")
    val drop = animateFloatAsState(if (open) 1f else 0f, Northstar.motion.gentle(), label = "actions")
    val change by rememberUpdatedState(onOpenChange)
    BackHandler(open) { change(false) }
    val pickedUp = LocalPickedUp.current
    LaunchedEffect(pickedUp) { if (pickedUp) change(false) }
    val struck = animateFloatAsState(if (done) 1f else 0f, tween(NorthstarMotion.BASE, if (done) 120 else 0), label = "strike")
    val ink = animateColorAsState(if (done) colors.textTertiary else colors.text, tween(NorthstarMotion.BASE), label = "ink")
    val around = LocalRowActions.current
    val action = if (selected != null) {
        Modifier.focusRing(source, 4.dp).toggleable(selected, source, indication = null, role = Role.Checkbox) {
            haptics.tick()
            onClick?.invoke()
        }.semantics { if (rank != null) stateDescription = "$rank" }
    } else if (onClick == null && actions.isEmpty()) {
        if (around.isEmpty()) Modifier else Modifier.semantics(mergeDescendants = true) { customActions = around }
    } else {
        Modifier.focusRing(source, 4.dp).combinedClickable(
            source, indication = null, role = Role.Button,
            onLongClickLabel = actionsLabel,
            onLongClick = if (actions.isEmpty()) null else ({ haptics.longPress(); change(!open) }),
            hapticFeedbackEnabled = false,
            onClick = { if (open) change(false) else onClick?.invoke() },
        ).semantics {
            customActions = around + actions.map { CustomAccessibilityAction(it.text) { it.onClick(); true } }
        }
    }
    val view = remember { BringIntoViewRequester() }
    var head by remember { mutableIntStateOf(0) }
    var below by remember { mutableIntStateOf(0) }
    Column(modifier.bringIntoViewRequester(view)) {
        OnLine(
            time = time,
            timeColor = if (next) colors.accent else colors.textTertiary,
            place = if (open) place.goingOn() else place,
            shine = shine,
            touch = touch,
            drop = drop,
            modifier = action.onSizeChanged { head = it.height },
            node = { if (selected == null) NorthstarCheck(done, onDoneChange, title, priority = priority) else Pick(selected, rank) },
        ) {
            Column(Modifier.weight(1f).padding(vertical = Northstar.space.s)) {
                var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
                BasicText(
                    title,
                    Modifier.drawWithContent {
                        drawContent()
                        layout?.let { strike(it, struck.value, colors.textTertiary) }
                    },
                    style = lerp(Northstar.type.body, Northstar.type.lead, shine.value),
                    onTextLayout = { layout = it },
                    color = { ink.value },
                )
                if (detail != null || alert != null) {
                    BasicText(
                        buildAnnotatedString {
                            if (alert != null) withStyle(SpanStyle(if (done) colors.textTertiary else colors.danger)) { append(alert) }
                            if (alert != null && detail != null) append("  ·  ")
                            if (detail != null && progress != null) {
                                appendInlineContent(RING_SLOT, "\u00A0") // nothing to read out, and no line may break after it
                                append("\u202F")
                            }
                            if (detail != null) append(detail)
                        },
                        style = Northstar.type.small,
                        inlineContent = if (progress == null) emptyMap() else mapOf(
                            RING_SLOT to InlineTextContent(Placeholder(1.25.em, 1.em, PlaceholderVerticalAlign.TextCenter)) {
                                // As large as the letters, however large those are.
                                val size = with(LocalDensity.current) { 12.sp.toDp() }
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) { NorthstarRing(progress, "", Modifier.clearAndSetSemantics {}, size = size, color = color) }
                            },
                        ),
                        color = { colors.textSecondary },
                    )
                }
            }
            if (selected == null) LocalGrip.current?.let { GripMark(it) }
        }
        if (actions.isNotEmpty()) {
            val shown = remember { MutableTransitionState(open) }
            shown.targetState = open
            AnimatedVisibility(
                shown,
                enter = expandVertically(Northstar.motion.gentle(), Alignment.Top) + fadeIn(Northstar.motion.fade()),
                exit = shrinkVertically(Northstar.motion.gentle(), Alignment.Top) + fadeOut(Northstar.motion.fade()),
            ) { RowActions(actions, timeWidth(time), place, drop, Modifier.onSizeChanged { below = it.height }) { change(false); it.onClick() } }
            // Near the bottom of the screen they would open out of sight, or behind a nav bar.
            val page = LocalPageView.current
            val (barAbove, barBelow) = with(LocalDensity.current) { page.above.toPx() to page.below.toPx() }
            // The list moves while they open, not after: by then a finger is on its way to one of them. At the end of a
            // list there is no room to move into until they are open, so it is done once more then.
            LaunchedEffect(open, shown.isIdle) {
                if (!open) return@LaunchedEffect
                withFrameNanos {} // they are laid out in the frame that follows
                // If they are more than fits, the title stays: it says what they are for.
                view.bringIntoView(Rect(0f, -barAbove, 1f, minOf(head + below + barBelow, page.height() - barAbove)))
            }
        }
    }
}

/** Where the check was: a stop on the line that the star takes when the row is picked, or its number where there is a [rank]. */
@Composable
private fun Pick(picked: Boolean, rank: Int?) {
    val colors = Northstar.colors
    val light = Northstar.light
    val on = animateFloatAsState(if (picked) 1f else 0f, Northstar.motion.snappy(), label = "star")
    // The number stays while it goes.
    var last by remember { mutableStateOf(rank) }
    if (rank != null) last = rank
    Box(
        Modifier.size(48.dp).drawBehind {
            val u = 1.dp.toPx()
            halo(light.star, center, 26 * u, alpha = on.value)
            drawCircle(colors.background, 10.5f * u)
            drawCircle(colors.textSecondary, 4.25f * u, alpha = 1f - on.value.coerceIn(0f, 1f), style = Stroke(1.5f * u))
            if (last == null) star(center, 24 * u, colors.accent, on.value)
        },
        contentAlignment = Alignment.Center,
    ) {
        val number = last ?: return@Box
        Box(
            Modifier
                .clearAndSetSemantics {} // the row says it
                .graphicsLayer {
                    scaleX = on.value
                    scaleY = on.value
                    alpha = on.value.coerceIn(0f, 1f)
                }
                .drawWithCache {
                    val face = Brush.radialGradient(
                        0f to colors.litHigh, .5f to colors.lit, 1f to colors.litLow, center = Offset(size.width * .42f, size.height * .28f), radius = size.width * .85f,
                    )
                    onDrawBehind { drawRoundRect(face, cornerRadius = CornerRadius(size.height / 2)) }
                }
                .defaultMinSize(24.dp, 24.dp)
                .padding(horizontal = 5.dp),
            contentAlignment = Alignment.Center,
        ) { NorthstarText("$number", style = Northstar.type.mono.copy(fontWeight = FontWeight.SemiBold), color = colors.onLit, maxLines = 1) }
    }
}

/**
 * What a page shows of its list: how high it is, and how much of that is covered at the top and the bottom. [edge] is
 * where its top bar ends on the screen.
 */
internal class PageView(val above: Dp, val below: Dp, val edge: FloatState, val height: () -> Float)

internal val LocalPageView = compositionLocalOf { PageView(0.dp, 0.dp, mutableFloatStateOf(0f)) { Float.MAX_VALUE } }

/** A row's actions, each a stop on the list's own line. */
@Composable
private fun RowActions(actions: List<NorthstarMenuItem>, times: Dp, place: NorthstarLinePlace, drop: State<Float>, modifier: Modifier, choose: (NorthstarMenuItem) -> Unit) {
    val colors = Northstar.colors
    val light = Northstar.light
    Column(
        modifier.fillMaxWidth().drawWithCache {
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
            val press = animateFloatAsState(if (pressed) 1f else 0f, Northstar.motion.snappy(), label = "press")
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
                    .padding(start = times + 48.dp, top = Northstar.space.s, bottom = Northstar.space.s),
                contentAlignment = Alignment.CenterStart,
            ) { NorthstarText(item.text, style = Northstar.type.body.copy(fontWeight = FontWeight.Medium), color = ink) }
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

/** The room that is left where a list has no times, so its checks stand at the page's edge. */
internal val NO_TIMES = 8.dp

@Composable
internal fun timeWidth(time: String?): Dp = if (time == null) NO_TIMES else timeWidth()

/** The middle of a row's first line of words, at any text size: its time, its node and its grip all sit on it. */
@Composable
internal fun firstLine(): Dp = with(LocalDensity.current) { Northstar.space.s + Northstar.type.body.lineHeight.toDp() / 2 }

private const val RING_SLOT = "ring"

/** The shared skeleton of everything that hangs on the line. */
@Composable
internal fun OnLine(
    time: String?,
    timeColor: Color,
    place: NorthstarLinePlace,
    shine: State<Float>,
    modifier: Modifier = Modifier,
    touch: State<Float>? = null,
    drop: State<Float>? = null,
    node: @Composable () -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = Northstar.colors
    val light = Northstar.light
    val times = timeWidth(time)
    val first = firstLine()
    val timeTop = with(LocalDensity.current) { first - Northstar.type.mono.lineHeight.toDp() / 2 }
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
        if (time == null) Spacer(Modifier.width(times)) else NorthstarText(
            time,
            Modifier.width(times).padding(top = timeTop),
            Northstar.type.mono.copy(textAlign = TextAlign.End),
            timeColor,
            maxLines = 1,
        )
        Box(Modifier.offset(y = first - 24.dp)) { node() }
        content()
    }
}
