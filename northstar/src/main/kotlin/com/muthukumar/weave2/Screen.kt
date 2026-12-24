package com.muthukumar.weave2

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp

private val BAR = 56.dp

/**
 * A scrolling page. Its title starts large. Once the list passes under the bar, the bar turns to glass and takes the
 * title.
 *
 * @param overline a few words above the title: a date.
 * @param onBack leaves the page, or null for a page there is no way back from.
 * @param contentPadding what covers the screen's edges: the status bar, a nav bar.
 * @param actions up to three [WeaveIconButton]s.
 */
@Composable
public fun WeavePage(
    title: String,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    overline: String? = null,
    onBack: (() -> Unit)? = null,
    backLabel: String = "Back",
    contentPadding: PaddingValues = PaddingValues(),
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val colors = Weave.colors
    val backdrop = rememberWeaveBackdrop()
    val way = with(LocalDensity.current) { 48.dp.toPx() }
    val glass by remember(state, way) {
        derivedStateOf { if (state.firstVisibleItemIndex > 0) 1f else (state.firstVisibleItemScrollOffset / way).coerceAtMost(1f) }
    }
    val top = contentPadding.calculateTopPadding()
    val direction = LocalLayoutDirection.current
    val list = PaddingValues(
        start = contentPadding.calculateStartPadding(direction),
        top = top + if (onBack == null && actions == null) Weave.space.l else BAR, // an empty bar takes no room
        end = contentPadding.calculateEndPadding(direction),
        bottom = contentPadding.calculateBottomPadding(),
    )
    Box(modifier.fillMaxSize().semantics { paneTitle = title }) {
        CompositionLocalProvider(LocalCoveredBelow provides list.calculateBottomPadding()) {
            LazyColumn(Modifier.fillMaxSize().weaveBackdrop(backdrop).background(colors.background), state, list) {
                item(key = "weave-title") {
                    Column(Modifier.padding(horizontal = Weave.space.page).padding(top = Weave.space.xs, bottom = Weave.space.m)) {
                        if (overline != null) WeaveText(overline.uppercase(), Modifier.padding(bottom = Weave.space.xs), Weave.type.overline, colors.textTertiary)
                        WeaveText(title, Modifier.semantics { heading() }, Weave.type.display)
                    }
                }
                content()
            }
        }
        Box(Modifier.fillMaxWidth().pointerInput(Unit) { detectTapGestures() }) {
            Box(
                Modifier.matchParentSize().graphicsLayer { alpha = glass }.floatingGlass(
                    backdrop,
                    outline = { Path().apply { addRect(size.toRect()) } },
                    edge = { line(SolidColor(colors.lineStrong), size.height, 1.dp.toPx(), alpha = .6f) }, // the list is below it
                ),
            )
            Row(
                Modifier.padding(top = top, start = list.calculateStartPadding(direction), end = list.calculateEndPadding(direction))
                    .fillMaxWidth().heightIn(min = BAR).padding(horizontal = Weave.space.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) WeaveIconButton(WeaveIcons.Back, backLabel, onBack)
                WeaveText(
                    title,
                    Modifier
                        .weight(1f)
                        .padding(start = if (onBack == null) Weave.space.l else Weave.space.xs, end = Weave.space.s)
                        .clearAndSetSemantics {} // the large title already said it
                        .graphicsLayer {
                            alpha = glass
                            translationY = (1f - glass) * 6.dp.toPx()
                        },
                    Weave.type.heading,
                    maxLines = 1,
                )
                actions?.invoke(this)
            }
        }
    }
}

/** One place in a [WeaveNavBar]. */
@Immutable
public class WeaveNavItem(public val label: String, public val icon: ImageVector)

private val RISE = 24.dp
private val TAB = 64.dp
private val ADD = 56.dp

/** How much of the screen's bottom a [WeaveNavBar] covers, the phone's own bar included. */
@Composable
public fun weaveNavBarHeight(): Dp = RISE + TAB + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

/** How much more its add button covers. End a list this much higher, and lift a floating notice by it. */
public val WeaveAddButtonSpace: Dp = ADD + 16.dp

/**
 * Three to five places to be, and one way to add. The bar's edge is a horizon, and the star stands over where you are.
 * Put it at the bottom of a box that fills the screen, over the content.
 *
 * @param onAdd what the add button does, or null for no button.
 */
@Composable
public fun WeaveNavBar(
    items: List<WeaveNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    addLabel: String = "Add",
    onAdd: (() -> Unit)? = null,
) {
    val colors = Weave.colors
    val light = Weave.light
    val haptics = Weave.haptics
    val at = animateFloatAsState(selected.toFloat(), Weave.motion.snappy(), label = "place")
    val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        if (onAdd != null) AddButton(addLabel, onAdd, Modifier.padding(end = Weave.space.l, bottom = Weave.space.s))
        Row(
            Modifier
                .fillMaxWidth()
                .pointerInput(Unit) { detectTapGestures() }
                .selectableGroup()
                .drawWithCache {
                    val u = 1.dp.toPx()
                    val low = 23 * u
                    val peak = -21 * u // the curve's handle; the curve itself peaks one unit from the top
                    val arc = Path().apply {
                        moveTo(0f, low)
                        quadraticTo(size.width / 2, peak, size.width, low)
                    }
                    val ground = Path().apply {
                        addPath(arc)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    val sky = Brush.verticalGradient(listOf(colors.glowMid, colors.glowMid.copy(alpha = 0f)), u, 62 * u)
                    onDrawBehind {
                        // The list fades into the bar rather than being cut by it.
                        for (i in 8 downTo 1) translate(top = -i * 2.5f * u) { drawPath(ground, colors.background, alpha = .24f) }
                        drawPath(ground, colors.background)
                        drawPath(ground, sky, alpha = .7f)
                        drawPath(arc, colors.lineStrong, style = Stroke(1.25f * u))
                        val t = (at.value + .5f) / items.size
                        val star = Offset(size.width * t, low * (1 - 2 * t + 2 * t * t) + peak * 2 * t * (1 - t))
                        halo(light.star, star, 26 * u)
                        star(star, 22 * u, colors.accent)
                    }
                }
                .padding(top = RISE, bottom = inset),
        ) {
            items.forEachIndexed { i, item ->
                val source = remember { MutableInteractionSource() }
                val here = i == selected
                val ink = animateColorAsState(if (here) colors.text else colors.textSecondary, Weave.motion.fade(), label = "ink")
                val icon by animateColorAsState(if (here) colors.accent else colors.textSecondary, Weave.motion.fade(), label = "icon")
                Column(
                    Modifier
                        .weight(1f)
                        .focusRing(source, 10.dp)
                        .selectable(here, source, indication = null, role = Role.Tab) {
                            if (!here) haptics.tick()
                            onSelect(i)
                        }
                        .heightIn(min = TAB)
                        .padding(horizontal = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    WeaveIcon(item.icon, color = icon)
                    BasicText(
                        item.label,
                        style = Weave.type.overline.copy(letterSpacing = 0.sp, textAlign = TextAlign.Center),
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = Weave.type.overline.fontSize),
                        color = { ink.value },
                    )
                }
            }
        }
    }
}

/** The one gold fill on a screen: a squared button that is always in reach. */
@Composable
private fun AddButton(label: String, onClick: () -> Unit, modifier: Modifier) {
    val colors = Weave.colors
    val light = Weave.light
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press = animateFloatAsState(if (pressed) 1f else 0f, Weave.motion.snappy(), label = "press")
    Box(
        modifier
            .size(ADD)
            .graphicsLayer {
                scaleX = lerp(1f, .95f, press.value)
                scaleY = scaleX
            }
            .focusRing(source, 18.dp)
            .clickable(source, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .drawWithCache {
                val face = Brush.verticalGradient(0f to colors.litHigh, .45f to colors.lit, 1f to colors.litLow)
                val corner = CornerRadius(18.dp.toPx())
                val under = Offset(size.width / 2, size.height * .62f)
                onDrawBehind {
                    halo(light.mid, under, size.width * lerp(.95f, 1.15f, press.value))
                    drawRoundRect(face, cornerRadius = corner)
                }
            },
        contentAlignment = Alignment.Center,
    ) { WeaveIcon(WeaveIcons.Add, color = colors.onLit, size = 26.dp) }
}
