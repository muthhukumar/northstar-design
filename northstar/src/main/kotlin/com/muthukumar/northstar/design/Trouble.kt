package com.muthukumar.northstar.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

/**
 * Something that is true for now, such as being offline. It reads like a section header and stays until it is no longer
 * true. For something that just happened, use a notice.
 *
 * @param title one or two words: "Offline".
 * @param detail what that means for the person, not for the app.
 * @param action the one thing that may fix it.
 * @param serious true if they have to do something about it.
 */
@Composable
public fun NorthstarBanner(
    visible: Boolean,
    title: String,
    detail: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    serious: Boolean = false,
    onAction: () -> Unit = {},
) {
    val colors = Northstar.colors
    val ink = if (serious) colors.danger else colors.accent
    AnimatedVisibility(
        visible,
        modifier,
        enter = expandVertically(Northstar.motion.gentle()) + fadeIn(Northstar.motion.fade()),
        exit = shrinkVertically(Northstar.motion.gentle()) + fadeOut(Northstar.motion.fade()),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Led(
                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                start = { NorthstarText(title.uppercase(), Modifier.semantics { contentDescription = title }, Northstar.type.overline, ink) },
                line = {
                    Spacer(
                        Modifier.height(2.dp).drawWithCache {
                            val out = Brush.horizontalGradient(listOf(ink, ink.copy(alpha = 0f)))
                            onDrawBehind { line(out, size.height, size.height) }
                        },
                    )
                },
                end = action?.let { { Word(it, onAction, ink = colors.text, style = Northstar.type.label.copy(textAlign = TextAlign.End), align = Alignment.CenterEnd) } },
            )
            NorthstarText(detail, Modifier.padding(bottom = Northstar.space.m).semantics { liveRegion = LiveRegionMode.Polite }, Northstar.type.small, colors.textSecondary)
        }
    }
}

/**
 * For a page that has nothing to show because it could not be loaded. The line of the list it stands in for is broken,
 * and the message stands in the gap. Trying again draws the two ends together.
 *
 * @param detail what they can do, and that nothing is lost if nothing is.
 * @param working true while it tries again.
 */
@Composable
public fun NorthstarErrorPage(
    title: String,
    detail: String,
    action: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    working: Boolean = false,
) {
    val colors = Northstar.colors
    val light = Northstar.light
    val times = timeWidth()
    val join = animateFloatAsState(if (working) 1f else 0f, spring(dampingRatio = 1f, stiffness = 90f), label = "join")
    var gap by remember { mutableStateOf(0f to 0f) }
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 340.dp)
            .drawWithCache {
                val u = 1.dp.toPx()
                val x = (times + 24.dp).toPx()
                val faint = colors.lineStrong.copy(alpha = 0f)
                // One line, as tall as the page. Each end is that line, squeezed to where its gap begins.
                val lit = Brush.verticalGradient(0f to faint, .4f to colors.lineStrong, 1f to colors.accent, startY = 0f, endY = size.height)
                onDrawBehind {
                    val mid = (gap.first + gap.second) / 2
                    val top = lerp((gap.first - 24 * u).coerceAtLeast(12 * u), mid, join.value)
                    val bottom = lerp((gap.second + 24 * u).coerceAtMost(size.height - 12 * u), mid, join.value)
                    val end = { from: Float, to: Float ->
                        withTransform({
                            translate(top = from)
                            scale(1f, (to - from) / size.height, Offset.Zero)
                        }) { drawRect(lit, Offset(x - .75f * u, 0f), Size(1.5f * u, size.height)) }
                    }
                    end(0f, top)
                    end(size.height, bottom)
                    for (y in floatArrayOf(top, bottom)) halo(light.spark, Offset(x, y), 24 * u)
                }
            }
            .padding(start = times + 48.dp, end = Northstar.space.page),
        contentAlignment = Alignment.CenterStart,
    ) {
        Column(Modifier.padding(vertical = Northstar.space.xxl).onPlaced { gap = it.positionInParent().y.let { y -> y to y + it.size.height } }) {
            Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                NorthstarText(title, style = Northstar.type.lead)
                NorthstarText(detail, Modifier.padding(top = Northstar.space.xs), Northstar.type.small, colors.textSecondary)
            }
            NorthstarButton(action, onAction, Modifier.padding(top = Northstar.space.l), working = working)
        }
    }
}
