package com.muthukumar.northstar.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What the things around a row let it do: a swipe, a move up or down. The row offers them to a screen reader itself. */
internal val LocalRowActions = compositionLocalOf { emptyList<CustomAccessibilityAction>() }

/** True for the row that is picked up, so that it closes what hangs below it. */
internal val LocalPickedUp = compositionLocalOf { false }

/** Where a row's grip is. The row draws it, and the [NorthstarOrderRow] around it listens there. */
internal class Grip {
    var row: LayoutCoordinates? = null
    var at: LayoutCoordinates? = null

    /** Whether a finger there, on the row, is on the grip. */
    fun holds(finger: Offset): Boolean {
        val row = row?.takeIf { it.isAttached } ?: return false
        val at = at?.takeIf { it.isAttached } ?: return false
        return row.localBoundingBoxOf(at, clipBounds = false).contains(finger)
    }
}

/** The grip the row inside is to draw, or null for none. */
internal val LocalGrip = compositionLocalOf<Grip?> { null }

/** Two short lines at the end of a row. A screen reader isn't told: the row itself offers to be moved. */
@Composable
internal fun GripMark(grip: Grip) {
    val ink by animateColorAsState(if (LocalPickedUp.current) Northstar.colors.text else Northstar.colors.textTertiary, Northstar.motion.fade(), label = "ink")
    // The lines end where the row does, and the touch area goes past them.
    Box(
        Modifier.width(35.dp).wrapContentSize(Alignment.TopStart, unbounded = true).offset(y = firstLine() - 24.dp).size(48.dp).onPlaced { grip.at = it },
        contentAlignment = Alignment.Center,
    ) { NorthstarIcon(NorthstarIcons.Grip, color = ink) }
}

/** The order a hand is giving to rows of one list. Make it with [rememberNorthstarOrder]. */
@Stable
public class NorthstarOrder internal constructor(private val list: LazyListState, private val scope: CoroutineScope, private val haptics: Haptics, private val edge: Float) {
    /** The row that is picked up, and the one that is on its way down to its place. */
    internal var held by mutableStateOf<Any?>(null)
        private set
    internal var falling by mutableStateOf<Any?>(null)
        private set

    /** Its group's rows, in the order they have now. */
    private var keys by mutableStateOf<List<Any>?>(null)
    private var before = emptyList<Any>()

    /** Where the finger is on the list, and how far down the row it holds it. */
    private var finger by mutableFloatStateOf(0f)
    private var start = 0f
    private var grip by mutableFloatStateOf(0f)
    private var fall by mutableFloatStateOf(0f)
    private var scroll: Job? = null
    private var after: Job? = null

    /** [items] in the order they have now. Give each group of rows to this before showing it. */
    public fun <T> sorted(items: List<T>, key: (T) -> Any): List<T> {
        val now = keys ?: return items
        if (items.none { key(it) in now }) return items
        val by = items.associateBy(key)
        return now.mapNotNull(by::get) + items.filter { key(it) !in now }
    }

    private fun row(key: Any) = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }

    /** How far from its place the row is drawn. */
    internal fun shift(key: Any): Float = when (key) {
        held -> row(key)?.let { finger - grip - it.offset } ?: 0f
        falling -> fall
        else -> 0f
    }

    internal fun pickUp(key: Any, group: List<Any>, at: Float) {
        val row = row(key) ?: return
        after?.cancel()
        keys = group
        before = group
        falling = null
        grip = at
        finger = row.offset + at
        start = finger
        held = key
        // Opening its actions may have moved the row away under the finger. It comes back to it.
        val near = at.coerceIn(0f, edge * .75f)
        if (near != at) scope.launch { animate(at, near, animationSpec = NorthstarMotion.gentle()) { value, _ -> grip = value } }
        haptics.threshold() // the row already said it was held
    }

    internal fun drag(by: Float) {
        if (held == null) return
        finger += by
        settle()
        val speed = speed()
        if (speed == 0f || scroll?.isActive == true) return
        scroll = scope.launch {
            while (held != null) {
                val now = speed()
                if (now == 0f || list.scrollBy(now) == 0f) break
                withFrameNanos {}
                settle()
            }
        }
    }

    /**
     * How fast the list moves while the finger is near its top or bottom. It stops at the ends of the group, and never
     * goes the other way from the finger: a row picked up at the top may only be on its way down.
     */
    private fun speed(): Float {
        val info = list.layoutInfo
        val top = info.viewportStartOffset + info.beforeContentPadding + edge - finger
        val bottom = finger - (info.viewportEndOffset - info.afterContentPadding - edge)
        return when {
            top > 0 && finger < start && keys?.first() != held -> -(top / edge).coerceAtMost(1f) * edge / 5
            bottom > 0 && finger > start && keys?.last() != held -> (bottom / edge).coerceAtMost(1f) * edge / 5
            else -> 0f
        }
    }

    /** Gives the row the place the finger is over. A row it passes must have room for it, or the two would swap for ever. */
    private fun settle() {
        val key = held ?: return
        val now = keys ?: return
        val rows = list.layoutInfo.visibleItemsInfo
        val mine = rows.firstOrNull { it.key == key } ?: return
        val below = rows.lastOrNull { it.offset > mine.offset && it.key in now && finger > maxOf(it.offset, it.offset + it.size - mine.size) }
        val above = rows.firstOrNull { it.offset < mine.offset && it.key in now && finger < it.offset + minOf(it.size, mine.size) }
        val passed = below ?: above ?: return
        val next = (now - key).toMutableList()
        next.add(next.indexOf(passed.key) + if (below != null) 1 else 0, key)
        if (next == now) return
        // The list holds on to its first row by key, and would follow that one to its new place.
        val first = list.firstVisibleItemIndex
        if (mine.index == first || passed.index == first) list.requestScrollToItem(first, list.firstVisibleItemScrollOffset)
        keys = next
        haptics.tick()
    }

    internal fun letGo(onOrder: (List<Any>) -> Unit) {
        val key = held ?: return
        val now = keys.orEmpty()
        val from = shift(key)
        scroll?.cancel()
        fall = from
        falling = key
        held = null
        if (now != before) {
            haptics.confirm()
            onOrder(now)
        }
        after = scope.launch {
            launch {
                animate(from, 0f, animationSpec = NorthstarMotion.gentle()) { value, _ -> fall = value }
                falling = null
            }
            // The rows keep this order until the app has had time to give it back.
            delay(KEEP)
            keys = null
        }
    }

    /** Puts the row back where it was. */
    internal fun cancel() {
        keys = before
        letGo {}
    }
}

private const val KEEP = 400L

/** The order of the rows in [list]. One for a list, whatever number of groups it has. */
@Composable
public fun rememberNorthstarOrder(list: LazyListState): NorthstarOrder {
    val scope = rememberCoroutineScope()
    val haptics = Northstar.haptics
    val edge = with(LocalDensity.current) { 64.dp.toPx() }
    return remember(list, haptics, edge) { NorthstarOrder(list, scope, haptics, edge) }
}

/**
 * A row that can be put somewhere else in its group: hold it, then drag. Holding alone still opens a
 * [NorthstarTimelineRow]'s actions, and dragging on from there closes them. A screen reader gets "Move up" and "Move down".
 *
 * Put it around a [NorthstarSwipeRow], as the whole of a lazy list's item. It brings [northstarItem] with it.
 *
 * @param key the item's own key in the lazy list.
 * @param group the keys of all the rows it can trade places with, in their order.
 * @param onOrder gets the keys in their new order, once, when the row is let go somewhere else.
 * @param grip shows a grip at the end of its [NorthstarTimelineRow], which moves the row at once, with no hold first. For a
 * list whose order is what it is for.
 */
@Composable
public fun LazyItemScope.NorthstarOrderRow(
    order: NorthstarOrder,
    key: Any,
    group: List<Any>,
    onOrder: (List<Any>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    grip: Boolean = false,
    upLabel: String = "Move up",
    downLabel: String = "Move down",
    content: @Composable () -> Unit,
) {
    val held = order.held == key
    val above = held || order.falling == key
    val lift = animateFloatAsState(if (held) 1f else 0f, Northstar.motion.snappy(), label = "lift")
    val keys by rememberUpdatedState(group)
    val commit by rememberUpdatedState(onOrder)
    val at = group.indexOf(key)
    fun move(by: Int) = CustomAccessibilityAction(if (by < 0) upLabel else downLabel) {
        commit(keys.toMutableList().apply { add(at + by, removeAt(at)) })
        true
    }
    val moves = if (!enabled || at < 0) emptyList() else listOfNotNull(if (at > 0) move(-1) else null, if (at < group.lastIndex) move(1) else null)
    val handle = remember { Grip() }
    Box(
        modifier
            .zIndex(if (above) 1f else 0f)
            // The row in the hand follows the hand, not its place.
            .animateItem(NorthstarMotion.fade(), if (above) null else NorthstarMotion.gentle<IntOffset>(), NorthstarMotion.fade())
            .then(
                if (enabled && group.size > 1) {
                    Modifier.onPlaced { handle.row = it }.pointerInput(order, key) {
                        holdThenDrag(handle::holds, { order.pickUp(key, keys, it) }, order::drag, { order.letGo { commit(it) } }, order::cancel)
                    }
                } else {
                    Modifier
                },
            )
            .graphicsLayer { translationY = order.shift(key) },
    ) {
        if (above) Box(Modifier.matchParentSize().padding(horizontal = Northstar.space.s).graphicsLayer { alpha = lift.value.coerceIn(0f, 1f) }.northstarFloatingGlass(null))
        CompositionLocalProvider(
            LocalPickedUp provides held,
            LocalRowActions provides LocalRowActions.current + moves,
            LocalGrip provides handle.takeIf { grip && enabled && group.size > 1 },
            content = content,
        )
    }
}

/** What the finger does next, before the row hears of it. */
private suspend fun AwaitPointerEventScope.next(finger: PointerId): PointerInputChange? =
    awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == finger }

/**
 * Waits for a hold, and then for the finger to move on, or for neither where it is [atOnce]. It listens before the row
 * does, so that the row still gets the hold and the list never gets the drag.
 */
private suspend fun PointerInputScope.holdThenDrag(
    atOnce: (Offset) -> Boolean, onStart: (Float) -> Unit, onDrag: (Float) -> Unit, onEnd: () -> Unit, onCancel: () -> Unit,
) = awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
    if (atOnce(down.position)) {
        down.consume() // so the row isn't pressed
        onStart(down.position.y)
    } else {
        val gone = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            while (true) {
                val change = next(down.id) ?: break
                if (!change.pressed || change.isConsumed || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
            }
            true
        }
        if (gone != null) return@awaitEachGesture
        var moved = 0f
        while (abs(moved) <= viewConfiguration.touchSlop) {
            val change = next(down.id) ?: return@awaitEachGesture
            if (!change.pressed) return@awaitEachGesture
            moved += change.positionChangeIgnoreConsumed().y
            if (abs(moved) > viewConfiguration.touchSlop) {
                change.consume()
                onStart(change.position.y - moved) // where the finger is on the row now, wherever the row has gone
            }
        }
        onDrag(moved)
    }
    while (true) {
        val change = next(down.id) ?: return@awaitEachGesture onCancel()
        // Measured in the row's place as it is now, so the row changing places under the finger doesn't count.
        onDrag(change.positionChangeIgnoreConsumed().y)
        change.consume()
        if (!change.pressed) return@awaitEachGesture onEnd()
    }
}
