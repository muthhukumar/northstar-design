package com.muthukumar.northstar.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** One thing to do from a menu. [danger] is for what destroys. */
@Immutable
public class NorthstarMenuItem(public val text: String, public val danger: Boolean = false, public val onClick: () -> Unit)

/** The one menu a screen has open. Its button opens it, and its [NorthstarMenuHost] shows it. */
@Stable
public class NorthstarMenuState {
    public var isOpen: Boolean by mutableStateOf(false)
        private set
    internal var title by mutableStateOf("")
    internal var items by mutableStateOf(emptyList<NorthstarMenuItem>())
    internal var anchor by mutableStateOf(Rect.Zero)

    /** The item under the finger, or -1. */
    internal var over by mutableIntStateOf(-1)
    internal var chosen by mutableStateOf<NorthstarMenuItem?>(null)

    /** Where the first item starts and how high each is, in the root. The host says so once it is laid out. */
    internal var top = 0f
    internal var stop = 0f

    internal fun open(title: String, items: List<NorthstarMenuItem>, anchor: Rect) {
        this.title = title
        this.items = items
        this.anchor = anchor
        over = -1
        chosen = null
        stop = 0f
        isOpen = true
    }

    public fun close() {
        isOpen = false
    }

    internal fun choose(index: Int) {
        if (!isOpen || chosen != null) return
        over = index
        chosen = items.getOrNull(index)
    }

    /** Puts the star on the item at [y] in the root, or lets it hang again. */
    internal fun point(y: Float) {
        if (chosen != null) return
        val at = if (stop > 0f) floor((y - top) / stop).toInt() else -1
        over = if (at in items.indices) at else -1
    }
}

/**
 * Follows one finger over the menu. Letting go on an item chooses it; letting go anywhere else chooses nothing.
 *
 * @param waits true to ignore the finger until it has clearly moved: it came down on the button, not on an item.
 */
private suspend fun PointerInputScope.follow(menu: NorthstarMenuState, top: () -> Float, waits: Boolean, onDown: () -> Unit) = awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
    down.consume()
    onDown()
    var moving = !waits
    if (moving) menu.point(top() + down.position.y)
    while (true) {
        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
        if (abs(change.position.y - down.position.y) > viewConfiguration.touchSlop) moving = true
        if (moving) menu.point(top() + change.position.y)
        val lost = change.isConsumed // the phone took the gesture over
        val up = change.changedToUpIgnoreConsumed()
        change.consume()
        if (!up) continue
        if (menu.over >= 0 && !lost) menu.choose(menu.over) else menu.over = -1
        break
    }
}

/**
 * The button a menu hangs from. Press it and slide down without lifting: the star rides to each item, and letting go
 * chooses it. A tap opens it to choose from calmly. It belongs at the end of a bar, where the thread has room below it.
 *
 * @param label what the menu is about: "More for Travel".
 */
@Composable
public fun NorthstarMenuButton(
    menu: NorthstarMenuState,
    label: String,
    items: List<NorthstarMenuItem>,
    modifier: Modifier = Modifier,
    icon: ImageVector = NorthstarIcons.More,
    enabled: Boolean = true,
) {
    var place by remember { mutableStateOf(Rect.Zero) }
    val open by rememberUpdatedState { menu.open(label, items, place) }
    NorthstarIconButton(
        icon, label, { open() },
        modifier
            .onGloballyPositioned { place = it.boundsInRoot() }
            .then(if (enabled) Modifier.pointerInput(menu) { follow(menu, { place.top }, waits = true) { open() } } else Modifier),
        enabled = enabled,
    )
}

private val STOP = 48.dp
private val HEAD = 14.dp

/** How long the star rests on what you chose before the menu goes. */
private const val REST = 140L

/**
 * Shows the menu: a thread drops from its button with the star as its weight, and each item is a branch of it. Put one
 * last in the box that fills the screen, outside [northstarBackdrop].
 */
@Composable
public fun NorthstarMenuHost(menu: NorthstarMenuState, modifier: Modifier = Modifier, backdrop: NorthstarBackdrop? = null) {
    val colors = Northstar.colors
    val light = Northstar.light
    val haptics = Northstar.haptics
    val chosen = menu.chosen
    LaunchedEffect(chosen) {
        if (chosen == null) return@LaunchedEffect
        delay(REST)
        menu.close()
        chosen.onClick()
    }
    LaunchedEffect(menu.over) { if (menu.isOpen && menu.over >= 0) haptics.tick() }
    Over(menu.isOpen, menu::close, backdrop, dim = 0f) { shown ->
        var origin by remember { mutableStateOf(Offset.Zero) }
        val items = menu.items
        val at = animateFloatAsState((if (menu.over >= 0) menu.over else items.size).toFloat(), Northstar.motion.snappy(), label = "star")
        val density = LocalDensity.current
        val safe = WindowInsets.safeDrawing
        BoxWithConstraints(modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }.semantics { paneTitle = menu.title }) {
            val under = menu.anchor.bottom - origin.y
            // Where the thread starts, and how far apart its stops are. A short screen brings them closer together.
            val (top, stop) = with(density) {
                val low = constraints.maxHeight - safe.getBottom(density) - 8.dp.toPx()
                val high = safe.getTop(density).toFloat()
                val stop = STOP.toPx().coerceAtMost((low - high - HEAD.toPx()) / (items.size + 1))
                val height = HEAD.toPx() + stop * (items.size + 1)
                under.coerceIn(high, (low - height).coerceAtLeast(high)) to stop
            }
            val x = menu.anchor.center.x - origin.x
            Spacer(
                Modifier.fillMaxSize().drawWithCache {
                    val u = 1.dp.toPx()
                    val end = top + HEAD.toPx() + stop * (items.size + 1)
                    val ground = colors.background
                    val clear = ground.copy(alpha = 0f)
                    // Solid behind the words. The bar above stays, and the screen comes back below the star.
                    val above = Brush.verticalGradient(listOf(clear, ground), top, top + 16 * u)
                    val below = Brush.verticalGradient(listOf(ground, ground.copy(alpha = .62f)), end, end + 64 * u)
                    val rest = Brush.verticalGradient(listOf(colors.lineStrong.copy(alpha = 0f), colors.lineStrong), top, top + 24 * u)
                    val lit = Brush.verticalGradient(listOf(colors.accent.copy(alpha = 0f), colors.accent), top, top + 30 * u)
                    fun node(i: Float) = top + HEAD.toPx() + stop * (i + .5f)
                    onDrawBehind {
                        val t = shown.value.coerceIn(0f, 1f)
                        drawRect(above, Offset(0f, top), Size(size.width, end - top), t)
                        drawRect(below, Offset(0f, end), Size(size.width, size.height - end), t)
                        val star = lerp(top, node(at.value), shown.value)
                        drawRect(rest, Offset(x - u / 2, top), Size(u, (node(items.size - 1f) - top) * t))
                        drawRect(lit, Offset(x - u, top), Size(2 * u, (star - top).coerceAtLeast(0f)), t)
                        items.forEachIndexed { i, item ->
                            if (i == menu.over) return@forEachIndexed
                            val c = Offset(x, node(i.toFloat()))
                            drawCircle(ground, 8.5f * u, c, t)
                            drawCircle(if (item.danger) colors.danger else colors.textSecondary, 4.25f * u, c, t, Stroke(1.5f * u))
                        }
                        halo(light.star, Offset(x, star), 28 * u, alpha = t)
                        star(Offset(x, star), 26 * u, colors.accent, t)
                    }
                },
            )
            val first = (top + with(density) { HEAD.toPx() }).roundToInt()
            Box(
                Modifier
                    .offset { IntOffset(0, first) }
                    .fillMaxWidth()
                    .onGloballyPositioned {
                        menu.top = it.positionInRoot().y
                        menu.stop = stop
                    }
                    .pointerInput(menu) { follow(menu, { menu.top }, waits = false) {} },
            ) {
                Column(Modifier.padding(start = Northstar.space.page).width((with(density) { x.toDp() } - Northstar.space.page - 10.dp).coerceAtLeast(0.dp))) {
                    items.forEachIndexed { i, item ->
                        Item(item, menu.over == i, Modifier.height(with(density) { stop.toDp() }).graphicsLayer {
                            // One after the other, from the button down.
                            val t = (shown.value * (1f + .14f * items.size) - .14f * i).coerceIn(0f, 1f)
                            alpha = t
                            translationY = -12.dp.toPx() * (1f - t)
                        }) { menu.choose(i) }
                    }
                }
            }
        }
    }
}

/** Its name, and the branch that joins it to the thread. The branch lights from the thread outwards. */
@Composable
private fun Item(item: NorthstarMenuItem, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = Northstar.colors
    val source = remember { MutableInteractionSource() }
    val reach = animateFloatAsState(if (on) 1f else 0f, Northstar.motion.snappy(), label = "branch")
    val ink = if (item.danger) colors.danger else colors.text
    Led(
        // The finger is followed by the whole menu. This is for a keyboard and a screen reader.
        modifier.fillMaxWidth().focusRing(source, 4.dp).clickable(source, indication = null, role = Role.Button, onClick = onClick),
        start = {
            // Shrinks rather than cuts: each item stays whole, on its one stop, at any text size.
            BasicText(
                item.text,
                style = Northstar.type.input.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = Northstar.type.input.fontSize),
                color = { ink },
            )
        },
        line = {
            Spacer(
                Modifier.height(2.dp).drawWithCache {
                    val u = 1.dp.toPx()
                    val lights = if (item.danger) colors.danger else colors.accent
                    val rest = Brush.horizontalGradient(0f to colors.lineStrong.copy(alpha = 0f), .24f to colors.lineStrong)
                    val lit = Brush.horizontalGradient(listOf(lights.copy(alpha = 0f), lights))
                    onDrawBehind {
                        val t = reach.value.coerceIn(0f, 1f)
                        line(rest, 1.5f * u, u, alpha = 1f - t)
                        line(lit, 2 * u, 2 * u, left = size.width * (1f - t), width = size.width * t)
                    }
                },
            )
        },
        end = null,
    )
}
