package com.muthukumar.northstar.design

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// Things that open over a screen. Each goes last in the box that fills the screen, outside `northstarBackdrop`, or in a
// `NorthstarInFront` from anywhere in it. It stays in the composition: `open` alone opens and closes it, so it can leave the
// way it came.

/** What they share: Back, a tap outside, and nothing behind them being read out or typed into. */
@Composable
internal fun Over(
    open: Boolean,
    onDismiss: () -> Unit,
    backdrop: NorthstarBackdrop?,
    dim: Float,
    content: @Composable BoxScope.(shown: State<Float>) -> Unit,
) {
    @Suppress("NAME_SHADOWING")
    val open = open && !LocalLeft.current
    // From nothing, so one that is open the first time it is composed comes in as well.
    val way = remember { Animatable(0f) }
    LaunchedEffect(open) { way.animateTo(if (open) 1f else 0f, NorthstarMotion.gentle()) }
    val shown = way.asState()
    val there by remember { derivedStateOf { shown.value > 0f } }
    if (!open && !there) return
    val ground = Northstar.colors.background
    val focus = LocalFocusManager.current
    val leave by rememberUpdatedState(onDismiss)
    BackHandler(open) { leave() }
    if (open) {
        DisposableEffect(backdrop) {
            focus.clearFocus()
            if (backdrop != null) backdrop.covers += 1
            onDispose { if (backdrop != null) backdrop.covers -= 1 }
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(ground, alpha = (dim * shown.value).coerceIn(0f, 1f)) }
            .then(if (open) Modifier.pointerInput(Unit) { detectTapGestures { leave() } } else Modifier),
    ) { content(shown) }
}

internal fun Modifier.pane(title: String, onDismiss: () -> Unit) = this
    .pointerInput(Unit) { detectTapGestures() } // a tap between its controls is not a tap outside
    .semantics {
        paneTitle = title
        dismiss {
            onDismiss()
            true
        }
    }

/** How far a sheet has been pulled down. Letting go far enough, or fast enough, closes it. */
private class Pull(private val scope: CoroutineScope, private val far: Float, private val fast: Float, private val leave: () -> Unit) : NestedScrollConnection {
    var by by mutableFloatStateOf(0f)
        private set
    private var back: Job? = null

    fun drag(amount: Float) {
        back?.cancel()
        by = (by + amount).coerceAtLeast(0f)
    }

    fun release(velocity: Float) {
        if (by > far || (by > 0f && velocity > fast)) leave()
        // Also when closing: the sheet's own way out takes over from here, without a jump.
        back?.cancel()
        back = scope.launch { animate(by, 0f, animationSpec = NorthstarMotion.gentle()) { value, _ -> by = value } }
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || by <= 0f || available.y >= 0f) return Offset.Zero
        val used = maxOf(available.y, -by)
        drag(used)
        return Offset(0f, used)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
        drag(available.y)
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (by <= 0f) return Velocity.Zero
        release(available.y)
        return available
    }
}

private val CURVE = 44.dp
private const val DIM = .66f

/**
 * A quick choice, on glass with a curved edge. The star on top is its handle: pull it down, tap outside or go Back to
 * close it.
 *
 * @param backdrop the screen behind it.
 * @param wide true if [content] goes from side to side and keeps off the edge by itself: [NorthstarStop]s and their branches.
 */
@Composable
public fun NorthstarSheet(
    open: Boolean,
    onDismiss: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    backdrop: NorthstarBackdrop? = null,
    wide: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Northstar.colors
    val light = Northstar.light
    Over(open, onDismiss, backdrop, dim = DIM) { shown ->
        val leave by rememberUpdatedState(onDismiss)
        val scope = rememberCoroutineScope()
        val density = LocalDensity.current
        val pull = remember(scope, density) { with(density) { Pull(scope, 96.dp.toPx(), 700.dp.toPx()) { leave() } } }
        Column(
            modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(top = 40.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .graphicsLayer { translationY = (size.height + 48.dp.toPx()) * (1f - shown.value) + pull.by }
                .pane(title, onDismiss)
                .drawBehind { halo(light.clear, Offset(size.width / 2, 0f), 34.dp.toPx()) }
                .floatingGlass(
                    backdrop,
                    outline = {
                        Path().apply {
                            arcTo(Rect(0f, 0f, size.width, 2 * CURVE.toPx()), 180f, 180f, forceMoveTo = true)
                            lineTo(size.width, size.height)
                            lineTo(0f, size.height)
                            close()
                        }
                    },
                    dim = DIM,
                    edge = { drawArc(it, 180f, 180f, false, size = Size(size.width, 2 * CURVE.toPx()), style = Stroke(1.dp.toPx())) },
                )
                .drawWithCache {
                    val peak = Offset(size.width / 2, 0f)
                    val under = Path().apply { addOval(Rect(0f, 0f, size.width, 2 * CURVE.toPx())) }
                    onDrawBehind {
                        clipPath(under) { halo(light.mid, peak, size.width / 2, 2 * CURVE.toPx()) }
                        halo(light.star, peak, 28.dp.toPx())
                        star(peak, 26.dp.toPx(), colors.accent)
                    }
                }
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
        ) {
            NorthstarText(
                title,
                Modifier
                    .draggable(rememberDraggableState { pull.drag(it) }, Orientation.Vertical, onDragStopped = { pull.release(it) })
                    .fillMaxWidth()
                    .padding(start = Northstar.space.xl, end = Northstar.space.xl, top = 46.dp, bottom = Northstar.space.s)
                    .semantics { heading() },
                Northstar.type.heading.copy(textAlign = TextAlign.Center),
            )
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .nestedScroll(pull)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (wide) 0.dp else Northstar.space.page)
                    .padding(bottom = Northstar.space.l),
                content = content,
            )
        }
    }
}

/**
 * The whole screen, for making something new. Fill it with a [NorthstarSentence].
 *
 * @param action what saves it: "Save task". It stays in reach above the keyboard. Null if a tap in [content] is the answer.
 * @param other a second way to end, beside it: "Save and new".
 * @param foot what stays in reach above them: [NorthstarQuestions].
 * @param wide as for a [NorthstarSheet].
 */
@Composable
public fun NorthstarFullSheet(
    open: Boolean,
    onDismiss: () -> Unit,
    title: String,
    action: String?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    actionEnabled: Boolean = true,
    closeLabel: String = "Close",
    backdrop: NorthstarBackdrop? = null,
    other: String? = null,
    onOther: () -> Unit = {},
    otherEnabled: Boolean = actionEnabled,
    foot: (@Composable ColumnScope.() -> Unit)? = null,
    wide: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Northstar.colors
    Over(open, onDismiss, backdrop, dim = 0f) { shown ->
        Column(
            modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = shown.value.coerceIn(0f, 1f)
                    translationY = 56.dp.toPx() * (1f - shown.value)
                }
                .pane(title, onDismiss)
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = Northstar.space.xs), verticalAlignment = Alignment.CenterVertically) {
                NorthstarIconButton(NorthstarIcons.Close, closeLabel, onDismiss)
                NorthstarText(title, Modifier.weight(1f).padding(horizontal = Northstar.space.xs).semantics { heading() }, Northstar.type.heading)
            }
            val scroll = rememberScrollState()
            Column(
                Modifier.weight(1f).widthIn(max = 560.dp).fillMaxWidth().fadesAtFoot(scroll).verticalScroll(scroll)
                    .padding(horizontal = if (wide) 0.dp else Northstar.space.page, vertical = Northstar.space.m),
                content = content,
            )
            if (foot != null) Column(Modifier.widthIn(max = 560.dp).fillMaxWidth(), content = foot)
            if (action != null) NorthstarFoot(action, onAction, Modifier.widthIn(max = 560.dp), actionEnabled, other, onOther, otherEnabled)
        }
    }
}

/** While there is more below, what scrolls fades out at the bottom, so no line of it is cut in half there. */
private fun Modifier.fadesAtFoot(scroll: ScrollState) = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    val more = (scroll.maxValue - scroll.value).toFloat()
    val high = minOf(40.dp.toPx(), more)
    if (more > 0f && scroll.maxValue != Int.MAX_VALUE) {
        drawRect(Brush.verticalGradient(listOf(Color.Black, Color.Transparent), size.height - high, size.height), Offset(0f, size.height - high), Size(size.width, high), blendMode = BlendMode.DstIn)
    }
}

/**
 * How a screen ends: its one main action, and beside it a quieter one. It belongs at the bottom, below what scrolls.
 *
 * @param other the other way: "Back", "Save and new".
 */
@Composable
public fun NorthstarFoot(
    action: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    actionEnabled: Boolean = true,
    other: String? = null,
    onOther: () -> Unit = {},
    otherEnabled: Boolean = actionEnabled,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = Northstar.space.page).padding(top = Northstar.space.xs, bottom = Northstar.space.l),
        horizontalArrangement = Arrangement.spacedBy(Northstar.space.l),
        verticalAlignment = Alignment.Bottom,
    ) {
        if (other != null) Word(other, onOther, Modifier.weight(1f), enabled = otherEnabled, align = Alignment.CenterStart)
        NorthstarButton(action, onAction, Modifier.weight(1f), enabled = actionEnabled)
    }
}

/**
 * A question that must be answered, standing on its line with the answers under it. Prefer doing the thing and
 * offering Undo in a notice; keep this for what cannot be taken back.
 *
 * @param confirm the verb it would do: "Delete", never "OK". Close the dialog in [onConfirm].
 * @param cancel how to leave things as they are: "Keep them".
 * @param danger true if it destroys something.
 */
@Composable
public fun NorthstarDialog(
    open: Boolean,
    onDismiss: () -> Unit,
    title: String,
    confirm: String,
    onConfirm: () -> Unit,
    cancel: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    danger: Boolean = false,
    backdrop: NorthstarBackdrop? = null,
) {
    val colors = Northstar.colors
    val light = Northstar.light
    Over(open, onDismiss, backdrop, dim = .60f) { shown ->
        Box(
            modifier
                .align(Alignment.Center)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .graphicsLayer {
                    alpha = shown.value.coerceIn(0f, 1f)
                    translationY = 14.dp.toPx() * (1f - shown.value)
                }
                .drawWithCache {
                    // Solid behind the words, so the list never shows through them, and gone a little way past them.
                    val reach = 96.dp.toPx()
                    val clear = colors.background.copy(alpha = 0f)
                    val above = Brush.verticalGradient(listOf(clear, colors.background), -reach, 0f)
                    val below = Brush.verticalGradient(listOf(colors.background, clear), size.height, size.height + reach)
                    onDrawBehind {
                        drawRect(above, Offset(0f, -reach), Size(size.width, reach))
                        drawRect(colors.background)
                        drawRect(below, Offset(0f, size.height), Size(size.width, reach))
                    }
                }
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center,
        ) {
            Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().pane(title, onDismiss)) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .drawWithCache {
                            val beam = beam(colors.accent, size.width)
                            onDrawBehind {
                                pool(light.mid, Offset(size.width / 2, size.height), size.width / 2, minOf(90.dp.toPx(), size.height))
                                line(beam, size.height, 2.dp.toPx())
                            }
                        }
                        .padding(start = Northstar.space.xl, end = Northstar.space.xl, top = Northstar.space.xl, bottom = Northstar.space.page),
                ) {
                    NorthstarText(title, Modifier.semantics { heading() }, Northstar.type.title)
                    if (detail != null) NorthstarText(detail, Modifier.padding(top = 6.dp), Northstar.type.small, colors.textSecondary)
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = Northstar.space.m)) {
                    Answer(cancel, colors.textSecondary, onDismiss, Modifier.weight(1f))
                    Answer(confirm, if (danger) colors.danger else colors.accent, onConfirm, Modifier.weight(1f))
                }
            }
        }
    }
}

/** An answer hanging under the line. Pressed, light falls on it from there. */
@Composable
private fun Answer(text: String, ink: Color, onClick: () -> Unit, modifier: Modifier) {
    val light = Northstar.light
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press = animateFloatAsState(if (pressed) 1f else 0f, Northstar.motion.snappy(), label = "press")
    Box(
        modifier
            .focusRing(source, 4.dp)
            .clickable(source, indication = null, role = Role.Button, onClick = onClick)
            .drawBehind { clipRect { halo(light.mid, Offset(size.width / 2, 0f), size.width / 2, size.height * .8f, press.value) } }
            .heightIn(min = 60.dp)
            .padding(Northstar.space.s),
        contentAlignment = Alignment.Center,
    ) { NorthstarText(text, style = Northstar.type.label.copy(textAlign = TextAlign.Center), color = ink) }
}
