package com.muthukumar.northstar.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// The two ends of a line that is followed from top to bottom. Its rows are `NorthstarTimelineRow`s with something in front of
// them: a time, a number.

/**
 * What is behind on the line, folded into one stop above the first row: "2 done". From here the line is lit, down to what
 * comes next. Show those rows under it while it is [open].
 */
@Composable
public fun NorthstarLineBehind(text: String, open: Boolean, onOpenChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val colors = Northstar.colors
    val light = Northstar.light
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press = animateFloatAsState(if (pressed) 1f else 0f, Northstar.motion.fade(), label = "press")
    val turn = animateFloatAsState(if (open) -90f else 90f, Northstar.motion.gentle(), label = "turn")
    val times = timeWidth()
    val toggle = { onOpenChange(!open) }
    Row(
        modifier
            .fillMaxWidth()
            .focusRing(source, 4.dp)
            .clickable(source, indication = null, role = Role.Button, onClick = toggle)
            .semantics { if (open) collapse { toggle(); true } else expand { toggle(); true } }
            .drawWithCache {
                val u = 1.dp.toPx()
                val c = Offset((times + 24.dp).toPx(), size.height / 2)
                val face = Brush.radialGradient(0f to colors.litHigh, .5f to colors.lit, 1f to colors.litLow, center = c - Offset(1.3f * u, 3.3f * u), radius = 13 * u)
                val tick = Path().apply {
                    moveTo(c.x - 3 * u, c.y + .2f * u)
                    relativeLineTo(2.1f * u, 2.1f * u)
                    relativeLineTo(4 * u, -4.3f * u)
                }
                val pen = Stroke(1.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    clipRect(left = c.x) { halo(light.low, c, (size.width - c.x) * .75f, size.height / 2, press.value) }
                    drawRect(colors.accent, Offset(c.x - .75f * u, c.y), Size(1.5f * u, size.height - c.y))
                    drawCircle(colors.background, 9 * u, c)
                    drawCircle(face, 7 * u, c)
                    drawPath(tick, colors.onLit, style = pen)
                }
            }
            .heightIn(min = 48.dp)
            .padding(start = times + 48.dp, end = Northstar.space.page),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NorthstarText(text, style = Northstar.type.small, color = if (pressed) colors.accent else colors.textSecondary)
        NorthstarIcon(NorthstarIcons.Next, Modifier.graphicsLayer { rotationZ = turn.value }, colors.textTertiary, 16.dp)
    }
}

/** Where the line isn't drawn yet, under the last row: dashes, and a plus to go on with it. */
@Composable
public fun NorthstarLineAhead(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Northstar.colors
    val light = Northstar.light
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press = animateFloatAsState(if (pressed) 1f else 0f, Northstar.motion.fade(), label = "press")
    val times = timeWidth()
    Box(
        modifier
            .fillMaxWidth()
            .focusRing(source, 4.dp)
            .clickable(source, indication = null, role = Role.Button, onClick = onClick)
            .drawWithCache {
                val u = 1.dp.toPx()
                val c = Offset((times + 24.dp).toPx(), size.height / 2)
                val dashes = PathEffect.dashPathEffect(floatArrayOf(4 * u, 4 * u), 2 * u)
                onDrawBehind {
                    clipRect(left = c.x) { halo(light.low, c, (size.width - c.x) * .75f, size.height / 2, press.value) }
                    drawLine(colors.lineStrong, Offset(c.x, 0f), Offset(c.x, c.y - 11 * u), u, pathEffect = dashes)
                    val ink = if (press.value > .5f) colors.accent else colors.text
                    drawLine(ink, c - Offset(6 * u, 0f), c + Offset(6 * u, 0f), 1.75f * u, StrokeCap.Round)
                    drawLine(ink, c - Offset(0f, 6 * u), c + Offset(0f, 6 * u), 1.75f * u, StrokeCap.Round)
                }
            }
            .heightIn(min = 64.dp)
            .padding(start = times + 48.dp, end = Northstar.space.page),
        contentAlignment = Alignment.CenterStart,
    ) { NorthstarText(text, style = Northstar.type.body.copy(fontWeight = FontWeight.Medium), color = if (pressed) colors.accent else colors.textSecondary) }
}
