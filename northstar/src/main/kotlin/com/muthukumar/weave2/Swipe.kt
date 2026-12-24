package com.muthukumar.weave2

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** What swiping a row does. Never something that can't be undone: it is too easy to do without meaning to. */
@Immutable
public class WeaveSwipe(public val text: String, public val onSwipe: () -> Unit) {
    internal fun asAction() = CustomAccessibilityAction(text) {
        onSwipe()
        true
    }
}

/** The swipes around a row, which it offers to a screen reader itself: that can't swipe a row aside. */
internal val LocalSwipes = compositionLocalOf { emptyList<WeaveSwipe>() }

/**
 * A row that can be swiped aside. Light comes in from the edge with the word of what will happen, and the star appears
 * once letting go will do it. Give it the screen's full width, with the row's own margin inside it. Where the row can
 * turn into a notice, put this around the [WeaveNoticeSlot], and [enabled] false while the slot holds one.
 *
 * @param right what swiping to the right does: the thing done most, such as "Done".
 * @param left what swiping to the left does: putting it off, such as "Tomorrow".
 */
@Composable
public fun WeaveSwipeRow(
    modifier: Modifier = Modifier,
    right: WeaveSwipe? = null,
    left: WeaveSwipe? = null,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colors = Weave.colors
    val light = Weave.light
    val haptics = Weave.haptics
    val scope = rememberCoroutineScope()
    val least = with(LocalDensity.current) { 96.dp.toPx() }
    var x by remember { mutableFloatStateOf(0f) }
    var back by remember { mutableStateOf<Job?>(null) }
    var rightWord by remember { mutableIntStateOf(0) }
    var leftWord by remember { mutableIntStateOf(0) }
    // Far enough that the whole word shows, at any text size.
    val far = { side: Float -> maxOf(least, (if (side > 0) rightWord else leftWord).toFloat()) }
    val armed by remember(least) { derivedStateOf { x != 0f && abs(x) >= far(x) } }
    val star = animateFloatAsState(if (armed) 1f else 0f, Weave.motion.snappy(), label = "star")
    val toRight by rememberUpdatedState(right)
    val toLeft by rememberUpdatedState(left)
    LaunchedEffect(armed) { if (armed) haptics.threshold() }
    val drag = rememberDraggableState { by ->
        // Past the point where letting go does it, the row gets heavy.
        val next = x + if (armed && by * x > 0) by * .3f else by
        x = next.coerceIn(if (toLeft == null) 0f else -Float.MAX_VALUE, if (toRight == null) 0f else Float.MAX_VALUE)
    }
    Box(
        modifier
            .fillMaxWidth()
            .draggable(
                drag, Orientation.Horizontal, enabled = enabled && (right != null || left != null),
                onDragStarted = { back?.cancel() },
                onDragStopped = {
                    val done = if (!armed) null else if (x > 0) toRight else toLeft
                    back = scope.launch { animate(x, 0f, animationSpec = WeaveMotion.gentle()) { value, _ -> x = value } }
                    done?.onSwipe?.invoke()
                },
            )
            .drawBehind {
                if (x == 0f) return@drawBehind
                val edge = if (x > 0) 0f else size.width
                val w = 2.dp.toPx()
                clipRect { halo(if (x > 0) light.high else light.plain, Offset(edge, size.height / 2), abs(x) * 1.5f, size.height * .6f) }
                drawRect(if (x > 0) colors.accent else colors.textSecondary, Offset(if (x > 0) 0f else edge - w, 0f), Size(w, size.height))
            },
    ) {
        // The row uncovers the word as it moves aside.
        Box(
            Modifier.matchParentSize().clearAndSetSemantics {}.drawWithContent {
                if (x != 0f) clipRect(if (x > 0) 0f else size.width + x, 0f, if (x > 0) x else size.width, size.height) { this@drawWithContent.drawContent() }
            },
        ) {
            if (right != null) SwipeWord(right.text, starFirst = true, star, Modifier.align(Alignment.CenterStart).onSizeChanged { rightWord = it.width }.graphicsLayer { alpha = if (x > 0) 1f else 0f })
            if (left != null) SwipeWord(left.text, starFirst = false, star, Modifier.align(Alignment.CenterEnd).onSizeChanged { leftWord = it.width }.graphicsLayer { alpha = if (x < 0) 1f else 0f })
        }
        CompositionLocalProvider(LocalSwipes provides if (enabled) listOfNotNull(right, left) else emptyList()) {
            Box(Modifier.graphicsLayer { translationX = x }) { content() }
        }
    }
}

@Composable
private fun SwipeWord(text: String, starFirst: Boolean, star: State<Float>, modifier: Modifier) {
    val accent = Weave.colors.accent
    val mark = @Composable { Spacer(Modifier.size(20.dp).drawBehind { star(center, 20.dp.toPx(), accent, star.value) }) }
    Row(modifier.padding(horizontal = 18.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        if (starFirst) mark()
        WeaveText(text, style = Weave.type.label, maxLines = 1)
        if (!starFirst) mark()
    }
}
