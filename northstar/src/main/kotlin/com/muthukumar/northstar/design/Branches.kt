package com.muthukumar.northstar.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// One line down a page, with stops on it and branches off them. For places and for answers: a list of tasks has
// `NorthstarTimelineRow`, whose line runs in the same place when it has no times.

/** What a stop is. */
public enum class NorthstarStopKind {
    /** The one the line starts from, or the one that is up now. The star stands on it. */
    Star,

    /** One that holds others: an area. */
    Main,

    /** Any other. */
    Plain,
}

private val LINE = NO_TIMES + 24.dp
private val WORDS = NO_TIMES + 48.dp

/** Where a branch's own line goes down to its twigs: from the middle of its ring. */
private val TWIG = LINE + 55.dp

/**
 * A stop on the page's line: a place to go, or one that opens to show its [NorthstarBranch]es. It is as wide as the screen.
 *
 * @param place the first one's line starts at its star, and the last one's fades out.
 * @param value how much is there: "5 to sort".
 * @param progress for a project: how much of it is done, from 0 to 1, as a small [NorthstarRing] on the line in its [color].
 * @param open for one that opens: whether it is. Null for one that leads somewhere.
 * @param onClick null for one that only says something, such as what comes later.
 */
@Composable
public fun NorthstarStop(
    title: String,
    modifier: Modifier = Modifier,
    kind: NorthstarStopKind = NorthstarStopKind.Plain,
    place: NorthstarLinePlace = NorthstarLinePlace.Middle,
    value: String? = null,
    detail: String? = null,
    progress: Float? = null,
    color: Color = Color.Unspecified,
    open: Boolean? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = Northstar.colors
    val light = Northstar.light
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press = animateFloatAsState(if (pressed) 1f else 0f, Northstar.motion.snappy(), label = "press")
    val star = kind == NorthstarStopKind.Star
    val style = when (kind) {
        NorthstarStopKind.Star -> Northstar.type.lead
        NorthstarStopKind.Main -> Northstar.type.input.copy(fontWeight = FontWeight.SemiBold)
        NorthstarStopKind.Plain -> Northstar.type.body.copy(fontWeight = FontWeight.Medium)
    }
    Row(
        modifier
            .fillMaxWidth()
            .press(source, open, onClick)
            .drawWithCache {
                val u = 1.dp.toPx()
                // Beside the title, not halfway down a long text under it.
                val c = Offset(LINE.toPx(), if (progress == null) minOf(size.height / 2, 34.sp.toPx()) else size.height / 2)
                val clear = colors.lineStrong.copy(alpha = 0f)
                val top = if (place.opens) c.y else 0f
                val rail = Brush.verticalGradient(
                    0f to if (star) colors.accent else colors.lineStrong, 1f to if (place.closes) clear else colors.lineStrong,
                    startY = if (star) c.y else top, endY = size.height,
                )
                val above = Brush.verticalGradient(listOf(if (place.opens) clear else colors.lineStrong, colors.accent), 0f, c.y)
                onDrawBehind {
                    val t = press.value.coerceIn(0f, 1f)
                    clipRect(left = c.x) { halo(light.mid, c, (size.width - c.x) * .75f, size.height / 2, t) }
                    if (star && !place.opens) drawRect(above, Offset(c.x - u / 2, 0f), Size(u, c.y))
                    val from = if (star) c.y else top
                    drawRect(rail, Offset(c.x - u / 2, from), Size(u, size.height - from))
                    if (!star) {
                        drawCircle(colors.background, (if (progress == null) 9.5f else 13f) * u, c)
                        if (progress != null) Unit // its ring stands here
                        else if (kind == NorthstarStopKind.Main) drawCircle(colors.textSecondary, 5.5f * u, c, 1f - t) else drawCircle(colors.lineStrong, 4.75f * u, c, 1f - t, Stroke(1.5f * u))
                    }
                    val on = if (star) 1f else if (progress != null) 0f else t
                    halo(light.star, c, 26 * u, alpha = on)
                    star(c, 24 * u, colors.accent, on)
                }
            }
            .heightIn(min = 48.dp)
            .padding(start = WORDS, end = Northstar.space.page, top = Northstar.space.s, bottom = Northstar.space.s),
        horizontalArrangement = Arrangement.spacedBy(Northstar.space.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).semantics { if (progress != null) stateDescription = percent(progress) }, contentAlignment = Alignment.CenterStart) {
            if (progress != null && !star) NorthstarRing(progress, "", Modifier.offset(x = LINE - WORDS - 9.dp).clearAndSetSemantics {}, size = 18.dp, color = color)
            Column {
                NorthstarText(title, style = style, color = if (onClick == null && !star) colors.textTertiary else colors.text)
                if (detail != null) NorthstarText(detail, style = Northstar.type.small, color = colors.textSecondary)
            }
        }
        if (value != null) Value(value, pressed)
    }
}

@Composable
private fun Value(text: String, pressed: Boolean) {
    val ink by animateColorAsState(if (pressed) Northstar.colors.accent else Northstar.colors.textTertiary, Northstar.motion.fade(), label = "ink")
    NorthstarText(text, style = Northstar.type.mono, color = ink)
}

@Composable
private fun Modifier.press(source: MutableInteractionSource, open: Boolean?, onClick: (() -> Unit)?): Modifier {
    if (onClick == null) return semantics(mergeDescendants = true) {}
    return focusRing(source, 4.dp)
        .clickable(source, indication = null, role = Role.Button, onClick = onClick)
        .semantics {
            if (open == true) collapse { onClick(); true }
            if (open == false) expand { onClick(); true }
        }
}

/**
 * One thing that branches off the stop above it: a project off its area.
 *
 * @param last true if nothing follows it on the line.
 * @param progress how much of it is done, from 0 to 1, as a small [NorthstarRing] in its [color].
 * @param selected where a choice is made: whether this is the one now. The star then stands at the end of its bend. Null
 *   for one that only leads somewhere.
 */
@Composable
public fun NorthstarBranch(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    progress: Float? = null,
    color: Color = Color.Unspecified,
    last: Boolean = false,
    selected: Boolean? = null,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press = animateFloatAsState(if (pressed) 1f else 0f, Northstar.motion.snappy(), label = "press")
    Row(
        modifier
            .fillMaxWidth()
            .press(source, null, onClick)
            .semantics {
                if (progress != null) stateDescription = percent(progress)
                if (selected != null) this.selected = selected
            }
            .elbow(36.dp, last, press)
            .standing(LINE + 36.dp, selected == true)
            .heightIn(min = 48.dp)
            .padding(start = LINE + 46.dp, end = Northstar.space.page, top = Northstar.space.s, bottom = Northstar.space.s),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (progress != null) NorthstarRing(progress, "", Modifier.clearAndSetSemantics {}, size = 18.dp, color = color)
        NorthstarText(title, Modifier.weight(1f), if (selected == true) Northstar.type.label else Northstar.type.body)
        if (value != null) Value(value, pressed)
    }
}

/**
 * One thing inside a [NorthstarBranch]: a section of its project.
 *
 * @param last true if it is the last one in its branch.
 * @param closes true if the page's own line has ended with that branch, so it no longer goes by.
 * @param selected as for a branch.
 */
@Composable
public fun NorthstarTwig(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    last: Boolean = false,
    closes: Boolean = false,
    selected: Boolean? = null,
) {
    val colors = Northstar.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press = animateFloatAsState(if (pressed) 1f else 0f, Northstar.motion.snappy(), label = "press")
    Row(
        modifier
            .fillMaxWidth()
            .press(source, null, onClick)
            .semantics { if (selected != null) this.selected = selected }
            .drawBehind {
                val u = 1.dp.toPx()
                if (!closes) drawRect(colors.lineStrong, Offset(LINE.toPx() - u / 2, 0f), Size(u, size.height))
            }
            .elbow(22.dp, last, press, from = TWIG)
            .standing(TWIG + 22.dp, selected == true)
            .heightIn(min = 44.dp)
            .padding(start = TWIG + 32.dp, end = Northstar.space.page, top = Northstar.space.s, bottom = Northstar.space.s),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NorthstarText(title, Modifier.weight(1f), if (selected == true) Northstar.type.label else Northstar.type.body, if (selected == true) colors.text else colors.textSecondary)
        if (value != null) Value(value, pressed)
    }
}

/** The star at the end of a bend: this is the one. */
@Composable
private fun Modifier.standing(x: Dp, here: Boolean): Modifier {
    val colors = Northstar.colors
    val light = Northstar.light
    val on = animateFloatAsState(if (here) 1f else 0f, Northstar.motion.snappy(), label = "star")
    return drawBehind {
        if (on.value <= 0f) return@drawBehind
        val at = Offset(x.toPx() - 2.dp.toPx(), size.height / 2)
        halo(light.star, at, 20.dp.toPx(), alpha = on.value)
        star(at, 18.dp.toPx(), colors.accent, on.value)
    }
}

/**
 * Answers that branch off the stop above them: what could happen to the task on it. One, or two short ones side by side.
 *
 * @param strong true for the likely ones.
 * @param last true if nothing follows it on the line.
 */
@Composable
public fun NorthstarFork(
    answers: List<NorthstarMenuItem>,
    modifier: Modifier = Modifier,
    strong: Boolean = false,
    last: Boolean = false,
) {
    val colors = Northstar.colors
    val sources = remember(answers.size) { List(answers.size) { MutableInteractionSource() } }
    val pressed = sources.map { it.collectIsPressedAsState().value }
    val press = animateFloatAsState(if (pressed.any { it }) 1f else 0f, Northstar.motion.snappy(), label = "press")
    Row(
        modifier.fillMaxWidth().elbow(20.dp, last, press).padding(start = LINE + 18.dp, end = Northstar.space.page),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        answers.forEachIndexed { i, item -> Answer(item, strong, sources[i], pressed[i], colors) }
    }
}

@Composable
private fun RowScope.Answer(item: NorthstarMenuItem, strong: Boolean, source: MutableInteractionSource, pressed: Boolean, colors: NorthstarColors) {
    val ink by animateColorAsState(
        if (item.danger) colors.danger else if (pressed) colors.accent else if (strong) colors.text else colors.textSecondary, Northstar.motion.fade(), label = "ink",
    )
    Box(
        Modifier
            .weight(1f)
            .focusRing(source, 4.dp)
            .clickable(source, indication = null, role = Role.Button, onClick = item.onClick)
            .heightIn(min = 48.dp)
            .padding(start = 6.dp, end = 6.dp, top = Northstar.space.s, bottom = Northstar.space.s),
        contentAlignment = Alignment.CenterStart,
    ) { NorthstarText(item.text, style = Northstar.type.body.copy(fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Medium), color = ink) }
}

/** The page's line going by, and the bend that leaves it. Pressed, light runs out along the bend. */
@Composable
private fun Modifier.elbow(reach: Dp, last: Boolean, press: State<Float>, from: Dp = LINE): Modifier {
    val colors = Northstar.colors
    val light = Northstar.light
    return drawWithCache {
        val u = 1.dp.toPx()
        val x = from.toPx()
        val mid = size.height / 2
        val end = x + reach.toPx()
        val bend = Path().apply {
            moveTo(x, 0f)
            lineTo(x, mid - 12 * u)
            quadraticTo(x, mid, x + 12 * u, mid)
            lineTo(end, mid)
        }
        onDrawBehind {
            val t = press.value.coerceIn(0f, 1f)
            clipRect(left = end) { halo(light.mid, Offset(end, mid), (size.width - end) * .75f, mid, t) }
            if (!last) drawRect(colors.lineStrong, Offset(x - u / 2, 0f), Size(u, size.height))
            drawPath(bend, colors.lineStrong, style = Stroke(u))
            drawPath(bend, colors.accent, t, Stroke(1.5f * u))
        }
    }
}
