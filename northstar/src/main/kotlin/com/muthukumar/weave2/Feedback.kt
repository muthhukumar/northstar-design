package com.muthukumar.weave2

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** How far along something is: the star travels the horizon, and the sky under it glows. */
@Composable
public fun WeaveHorizon(progress: Float, label: String, modifier: Modifier = Modifier) {
    val colors = Weave.colors
    val light = Weave.light
    val way = animateFloatAsState(progress.coerceIn(0f, 1f), Weave.motion.gentle(), label = "progress")
    Spacer(
        modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .height(78.dp)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f)
            }
            .drawWithCache {
                val u = 1.dp.toPx()
                val arc = Path().apply {
                    moveTo(4 * u, 60 * u)
                    quadraticTo(size.width / 2, -14 * u, size.width - 4 * u, 60 * u)
                }
                val under = Path().apply {
                    addPath(arc)
                    close()
                }
                val sky = Brush.verticalGradient(listOf(colors.glowMid, colors.glowMid.copy(alpha = 0f)), 23 * u, 60 * u)
                val lit = Brush.horizontalGradient(0f to colors.accent.copy(alpha = 0f), .3f to colors.accent, 1f to colors.accent)
                val measure = PathMeasure().apply { setPath(arc, false) }
                val gone = Path()
                val pen = Stroke(2.25f * u, cap = StrokeCap.Round)
                onDrawBehind {
                    val t = way.value.coerceIn(0f, 1f)
                    drawPath(under, sky)
                    drawPath(arc, colors.line, style = Stroke(1.5f * u))
                    gone.rewind()
                    measure.getSegment(0f, measure.length * t, gone, true)
                    drawPath(gone, lit, style = pen)
                    val at = measure.getPosition(measure.length * t)
                    halo(light.star, at, 26 * u)
                    star(at, 26 * u, colors.accent)
                }
            },
    )
}

/** Nothing here, said kindly: the star on its line, what that means, and one thing to do. */
@Composable
public fun WeaveEmptyState(
    title: String,
    detail: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = Weave.colors
    val light = Weave.light
    Column(
        modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = false) {}
            .drawWithCache {
                val u = 1.dp.toPx()
                val x = 22 * u
                val rail = Brush.verticalGradient(
                    0f to colors.accent.copy(alpha = 0f), .24f to colors.accent, .5f to colors.lineStrong,
                    1f to colors.lineStrong.copy(alpha = 0f),
                )
                onDrawBehind {
                    drawRect(rail, Offset(x - u / 2, 0f), Size(u, size.height))
                    halo(light.star, Offset(x, 34 * u), 36 * u)
                    star(Offset(x, 34 * u), 26 * u, colors.accent)
                }
            }
            .padding(start = 52.dp, top = 22.dp, bottom = 26.dp),
    ) {
        WeaveText(title, style = Weave.type.heading)
        WeaveText(detail, Modifier.padding(top = Weave.space.xs), Weave.type.small, colors.textSecondary)
        if (action != null) Box(Modifier.padding(top = Weave.space.l)) { action() }
    }
}

/** One thing that just happened. Compared by identity, so the same words twice are two notices. */
@Stable
internal class Notice(
    val key: Any?,
    val title: String,
    val message: String,
    val action: String,
    val onAction: () -> Unit,
)

/**
 * What just happened on a screen, and the few seconds in which it can be undone. A new notice replaces the last.
 *
 * Keep the item in its list while [holds] says so, wrapped in a [WeaveNoticeSlot]: its row then says what happened,
 * right where the user is looking. [WeaveNoticeHost] counts the time down, and shows the notice itself whenever that
 * row is out of sight.
 */
@Stable
public class WeaveNoticeState {
    internal var current by mutableStateOf<Notice?>(null)

    /** From 0 to 1: how much of its time is gone. */
    internal var spent by mutableFloatStateOf(0f)

    /** Where the row that shows it is, or null if there is none. */
    internal var row by mutableStateOf<Rect?>(null)

    /**
     * Says that something happened.
     *
     * @param key the list item it happened to, if there is one.
     * @param title the thing: "Reply to the school".
     * @param message what happened to it: "Moved to Trash".
     * @param action what the button says: "Undo".
     */
    public fun show(title: String, message: String, action: String, key: Any? = null, onAction: () -> Unit) {
        spent = 0f
        row = null
        current = Notice(key, title, message, action, onAction)
    }

    /** True while the item with [key] is the notice, so it must stay in its list. */
    public fun holds(key: Any): Boolean = current?.key == key

    /** Takes the notice away. What happened stands. */
    public fun dismiss() {
        current = null
        row = null
    }

    internal fun act(notice: Notice) {
        if (current !== notice) return
        dismiss()
        notice.onAction()
    }
}

/** A list item that turns into its own notice, in place. [place] is where it sits on the list's line. */
@Composable
public fun WeaveNoticeSlot(
    notices: WeaveNoticeState,
    key: Any,
    time: String,
    modifier: Modifier = Modifier,
    place: WeaveLinePlace = WeaveLinePlace.Middle,
    content: @Composable () -> Unit,
) {
    AnimatedContent(
        targetState = notices.current?.takeIf { it.key == key },
        modifier = modifier,
        transitionSpec = {
            fadeIn(WeaveMotion.fade()) togetherWith fadeOut(WeaveMotion.fade()) using SizeTransform(clip = false) { _, _ -> WeaveMotion.gentle() }
        },
        label = "notice",
    ) { notice ->
        if (notice == null) {
            content()
        } else {
            DisposableEffect(notice) { onDispose { if (notices.current === notice) notices.row = null } }
            val lit = remember { mutableFloatStateOf(1f) }
            OnLine(
                time = time,
                timeColor = Weave.colors.textTertiary,
                place = place,
                shine = lit,
                modifier = Modifier.onGloballyPositioned { if (notices.current === notice) notices.row = it.boundsInRoot() },
                node = { Countdown(notices, onLine = true) },
            ) {
                NoticeText(notice, struck = true, Modifier.weight(1f).padding(vertical = Weave.space.s))
                Box(Modifier.align(Alignment.CenterVertically)) { NoticeAction(notices, notice) }
            }
        }
    }
}

/**
 * Counts the notice's time down, and floats it over the bottom of the screen while its row is out of sight. Put it
 * last in a box that fills the screen.
 *
 * @param contentPadding what covers the screen's edges, such as a bar at the bottom.
 * @param lift how much higher the floating notice sits, to stay clear of an add button.
 * @param backdrop the content behind it, for the glass to blur.
 */
@Composable
public fun WeaveNoticeHost(
    notices: WeaveNoticeState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    lift: Dp = 0.dp,
    backdrop: WeaveBackdrop? = null,
) {
    val notice = notices.current
    val density = LocalDensity.current
    val patience = LocalAccessibilityManager.current
    var screen by remember { mutableStateOf(Rect.Zero) }
    // The row gets a moment to appear before the floating one steps in for it.
    var late by remember { mutableStateOf(false) }
    LaunchedEffect(notice) {
        late = false
        if (notice == null) return@LaunchedEffect
        val total = patience?.calculateRecommendedTimeoutMillis(TIME, containsIcons = true, containsText = true, containsControls = true) ?: TIME
        var gone = 0L
        var last = withFrameMillis { it }
        while (gone < total) {
            val now = withFrameMillis { it }
            // Long gaps are the app in the background: that time is not the user's to lose.
            gone += (now - last).coerceIn(0, 100)
            last = now
            notices.spent = gone.toFloat() / total
            if (gone > 100) late = true
        }
        if (notices.current === notice) notices.dismiss()
    }
    val seen by remember(density, contentPadding) {
        derivedStateOf {
            val row = notices.row
            row != null && with(density) {
                val top = screen.top + contentPadding.calculateTopPadding().toPx()
                val bottom = screen.bottom - contentPadding.calculateBottomPadding().toPx()
                row.height > 0f && row.center.y in top..bottom
            }
        }
    }
    Box(
        modifier.fillMaxSize().onGloballyPositioned { screen = it.boundsInRoot() }.padding(contentPadding).padding(Weave.space.s).padding(bottom = lift),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedContent(
            targetState = notice.takeIf { late && !seen },
            transitionSpec = {
                (fadeIn(WeaveMotion.fade()) + slideInVertically(WeaveMotion.gentle()) { it / 2 }) togetherWith
                    (fadeOut(WeaveMotion.fade()) + slideOutVertically(WeaveMotion.gentle()) { it / 2 }) using SizeTransform(clip = false)
            },
            contentAlignment = Alignment.BottomCenter,
            label = "floating notice",
        ) { floating ->
            if (floating != null) {
                Row(
                    Modifier.widthIn(max = 480.dp).fillMaxWidth().weaveFloatingGlass(backdrop).padding(start = Weave.space.xs, end = Weave.space.m, top = Weave.space.xs, bottom = Weave.space.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Countdown(notices, onLine = false)
                    NoticeText(floating, struck = false, Modifier.weight(1f).padding(vertical = Weave.space.s))
                    NoticeAction(notices, floating)
                }
            }
        }
    }
}

private const val TIME = 5_000L

@Composable
private fun NoticeText(notice: Notice, struck: Boolean, modifier: Modifier) {
    val colors = Weave.colors
    Column(modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        val style = if (struck) Weave.type.body.copy(textDecoration = TextDecoration.LineThrough) else Weave.type.body
        WeaveText(notice.title, style = style, color = if (struck) colors.textSecondary else colors.text, maxLines = 2)
        WeaveText(notice.message, style = Weave.type.small, color = colors.textSecondary)
    }
}

@Composable
private fun NoticeAction(notices: WeaveNoticeState, notice: Notice) {
    WeaveButton(notice.action, { notices.act(notice) })
}

/** The time that is left, as a ring that empties. */
@Composable
private fun Countdown(notices: WeaveNoticeState, onLine: Boolean) {
    val colors = Weave.colors
    val light = Weave.light
    Spacer(
        Modifier.size(48.dp).drawWithCache {
            val u = 1.dp.toPx()
            val c = Offset(size.width / 2, size.height / 2)
            val r = 10 * u
            val pen = Stroke(2.25f * u, cap = StrokeCap.Round)
            onDrawBehind {
                halo(light.star, c, 22 * u)
                if (onLine) drawCircle(colors.background, r, c)
                drawCircle(colors.line, r, c, style = Stroke(2 * u))
                val left = 360f * (1f - notices.spent)
                drawArc(colors.accent, -90f + 360f - left, left, false, c - Offset(r, r), Size(2 * r, 2 * r), style = pen)
            }
        },
    )
}
