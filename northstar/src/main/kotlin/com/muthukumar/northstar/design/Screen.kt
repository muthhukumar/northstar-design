package com.muthukumar.northstar.design

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.lazy.LazyItemScope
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
 * @param actions up to three [NorthstarIconButton]s.
 * @param heading stands in for the large title, from one side of the screen to the other: a title that can be changed.
 */
@Composable
public fun NorthstarPage(
    title: String,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    overline: String? = null,
    onBack: (() -> Unit)? = null,
    backLabel: String = "Back",
    contentPadding: PaddingValues = PaddingValues(),
    actions: (@Composable RowScope.() -> Unit)? = null,
    heading: (@Composable () -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val colors = Northstar.colors
    val backdrop = rememberNorthstarBackdrop()
    val u = with(LocalDensity.current) { 1.dp.toPx() }
    // How far the large title has gone under the bar. The glass is there first, so that the title in the bar never stands on the
    // large one while that can still be read.
    val gone by remember(state, u) { derivedStateOf { if (state.firstVisibleItemIndex > 0) 48f else (state.firstVisibleItemScrollOffset / u).coerceAtMost(48f) } }
    val top = contentPadding.calculateTopPadding()
    val direction = LocalLayoutDirection.current
    val list = PaddingValues(
        start = contentPadding.calculateStartPadding(direction),
        top = top + if (onBack == null && actions == null) Northstar.space.l else BAR, // an empty bar takes no room
        end = contentPadding.calculateEndPadding(direction),
        bottom = contentPadding.calculateBottomPadding(),
    )
    val bottom = list.calculateBottomPadding()
    val edge = remember { mutableFloatStateOf(0f) }
    val view = remember(state, top, bottom) { PageView(top + BAR, bottom, edge) { state.layoutInfo.viewportSize.height.toFloat() } }
    Box(modifier.fillMaxSize().semantics { paneTitle = title }) {
        CompositionLocalProvider(LocalPageView provides view) {
            LazyColumn(Modifier.fillMaxSize().northstarBackdrop(backdrop).background(colors.background), state, list) {
                if (heading != null) item(key = "northstar-title") { heading() }
                else item(key = "northstar-title") {
                    Column(Modifier.padding(horizontal = Northstar.space.page).padding(top = Northstar.space.xs, bottom = Northstar.space.m)) {
                        if (overline != null) NorthstarText(overline.uppercase(), Modifier.padding(bottom = Northstar.space.xs), Northstar.type.overline, colors.textTertiary)
                        NorthstarText(title, Modifier.semantics { heading() }, Northstar.type.display)
                    }
                }
                content()
            }
        }
        Box(Modifier.fillMaxWidth().onGloballyPositioned { edge.floatValue = it.boundsInRoot().bottom }.pointerInput(Unit) { detectTapGestures() }) {
            Box(
                Modifier.matchParentSize().graphicsLayer { alpha = (gone / 16f).coerceAtMost(1f) }.floatingGlass(
                    backdrop,
                    outline = { Path().apply { addRect(size.toRect()) } },
                    edge = { line(SolidColor(colors.lineStrong), size.height, 1.dp.toPx(), alpha = .6f) }, // the list is below it
                ),
            )
            Row(
                Modifier.padding(top = top, start = list.calculateStartPadding(direction), end = list.calculateEndPadding(direction))
                    .fillMaxWidth().heightIn(min = BAR).padding(horizontal = Northstar.space.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) NorthstarIconButton(NorthstarIcons.Back, backLabel, onBack)
                NorthstarText(
                    title,
                    Modifier
                        .weight(1f)
                        .padding(start = if (onBack == null) Northstar.space.l else Northstar.space.xs, end = Northstar.space.s)
                        .clearAndSetSemantics {} // the large title already said it
                        .graphicsLayer {
                            alpha = ((gone - 24f) / 24f).coerceAtLeast(0f)
                            translationY = (1f - alpha) * 6.dp.toPx()
                        },
                    Northstar.type.heading,
                    maxLines = 1,
                )
                actions?.invoke(this)
            }
        }
    }
}

/** Northstar's motion for a lazy list's item that comes, goes or changes places. [NorthstarOrderRow] has it already. */
public fun Modifier.northstarItem(item: LazyItemScope): Modifier = with(item) {
    animateItem(fadeInSpec = NorthstarMotion.fade(), placementSpec = NorthstarMotion.gentle(), fadeOutSpec = NorthstarMotion.fade())
}

/**
 * One place in a [NorthstarNavBar].
 *
 * @param news marks it with a small star, and is what a screen reader says about it: "Something has waited for days".
 */
@Immutable
public class NorthstarNavItem(public val label: String, public val icon: ImageVector, public val news: String? = null)

/** One thing to do to everything picked, in a [NorthstarSelectionBar]. [danger] is for what destroys. */
@Immutable
public class NorthstarSelectionAction(public val label: String, public val icon: ImageVector, public val danger: Boolean = false, public val onClick: () -> Unit)

private val RISE = 24.dp
private val TAB = 64.dp
private val ADD = 56.dp

/** How much of the screen's bottom a [NorthstarNavBar] covers, the phone's own bar included. */
@Composable
public fun northstarNavBarHeight(): Dp = RISE + TAB + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

/** How much of the screen's bottom a [NorthstarSelectionBar] covers: the same, and the line that says how many. */
@Composable
public fun northstarSelectionBarHeight(): Dp = northstarNavBarHeight() + 48.dp

/** How much more a nav bar's add button covers. End a list this much higher, and lift a floating notice by it. */
public val NorthstarAddButtonSpace: Dp = ADD + 16.dp

/**
 * Three to five places to be, and one way to add. The bar's edge is a horizon, and the star stands over where you are.
 * Put it at the bottom of a box that fills the screen, over the content.
 *
 * @param onAdd what the add button does, or null for no button.
 */
@Composable
public fun NorthstarNavBar(
    items: List<NorthstarNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    addLabel: String = "Add",
    onAdd: (() -> Unit)? = null,
) {
    val colors = Northstar.colors
    val haptics = Northstar.haptics
    val at = animateFloatAsState(selected.toFloat(), Northstar.motion.snappy(), label = "place")
    val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        if (onAdd != null) AddButton(addLabel, onAdd, Modifier.padding(end = Northstar.space.l, bottom = Northstar.space.s))
        Row(
            Modifier
                .fillMaxWidth()
                .pointerInput(Unit) { detectTapGestures() }
                .selectableGroup()
                .horizonGround { (at.value + .5f) / items.size }
                .padding(top = RISE, bottom = inset),
        ) {
            items.forEachIndexed { i, item ->
                val source = remember { MutableInteractionSource() }
                val here = i == selected
                val ink = animateColorAsState(if (here) colors.text else colors.textSecondary, Northstar.motion.fade(), label = "ink")
                val icon by animateColorAsState(if (here) colors.accent else colors.textSecondary, Northstar.motion.fade(), label = "icon")
                Stop(
                    item.label, item.icon, ink::value, icon,
                    Modifier
                        .weight(1f)
                        .focusRing(source, 10.dp)
                        .selectable(here, source, indication = null, role = Role.Tab) {
                            if (!here) haptics.tick()
                            onSelect(i)
                        }
                        .semantics { if (item.news != null) stateDescription = item.news },
                    marked = item.news != null,
                )
            }
        }
    }
}

/** An icon and its word, as they stand in a bar. */
@Composable
private fun Stop(label: String, icon: ImageVector, ink: () -> Color, iconInk: Color, modifier: Modifier, marked: Boolean = false) {
    val colors = Northstar.colors
    Column(
        modifier.heightIn(min = TAB).padding(horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NorthstarIcon(
            icon,
            Modifier.drawWithContent {
                drawContent()
                val u = 1.dp.toPx()
                if (marked) star(center + Offset(10.5f * u, -9.5f * u), 15 * u, colors.accent, ground = colors.background)
            },
            color = iconInk,
        )
        BasicText(
            label,
            style = Northstar.type.overline.copy(letterSpacing = 0.sp, textAlign = TextAlign.Center),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = Northstar.type.overline.fontSize),
            color = ink,
        )
    }
}

/**
 * Takes the place of a [NorthstarNavBar] while rows are being picked: how many there are, and what can be done to all of
 * them at once. The rows show it themselves with [NorthstarTimelineRow]'s `selected`.
 *
 * @param title how many are picked: "3 selected".
 * @param actions up to five.
 * @param onClose stops picking. Do the same on Back.
 */
@Composable
public fun NorthstarSelectionBar(
    title: String,
    actions: List<NorthstarSelectionAction>,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    closeLabel: String = "Stop selecting",
) {
    val colors = Northstar.colors
    Column(
        modifier
            .fillMaxWidth()
            .pointerInput(Unit) { detectTapGestures() }
            .horizonGround { .5f }
            .padding(top = RISE, bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = Northstar.space.xs), contentAlignment = Alignment.Center) {
            NorthstarText(
                title,
                Modifier.padding(horizontal = 48.dp).semantics { liveRegion = LiveRegionMode.Polite },
                Northstar.type.heading.copy(textAlign = TextAlign.Center),
            )
            NorthstarIconButton(NorthstarIcons.Close, closeLabel, onClose, Modifier.align(Alignment.CenterStart))
        }
        Row(Modifier.fillMaxWidth()) {
            actions.forEach { action ->
                val source = remember { MutableInteractionSource() }
                val pressed by source.collectIsPressedAsState()
                val ink by animateColorAsState(if (action.danger) colors.danger else if (pressed) colors.accent else colors.text, Northstar.motion.fade(), label = "ink")
                Stop(
                    action.label, action.icon, { ink }, ink,
                    Modifier.weight(1f).focusRing(source, 10.dp).clickable(source, indication = null, role = Role.Button, onClick = action.onClick),
                )
            }
        }
    }
}

/** The one gold fill on a screen: a squared button that is always in reach. */
@Composable
private fun AddButton(label: String, onClick: () -> Unit, modifier: Modifier) {
    val colors = Northstar.colors
    val light = Northstar.light
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press = animateFloatAsState(if (pressed) 1f else 0f, Northstar.motion.snappy(), label = "press")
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
    ) { NorthstarIcon(NorthstarIcons.Add, color = colors.onLit, size = 26.dp) }
}

/**
 * The pages a nav bar leads to, one at a time. Each keeps where it was scrolled to and what was typed in it while another is
 * shown. [at] is the one that shows, counted as in the bar: a page comes from the side its place in the bar is on.
 */
@Composable
public fun NorthstarTabPages(at: Int, modifier: Modifier = Modifier, page: @Composable (Int) -> Unit) {
    val kept = rememberSaveableStateHolder()
    AnimatedContent(at, modifier.fillMaxSize(), transitionSpec = { NorthstarMotion.page(forward = targetState > initialState) }, label = "tab") { which ->
        kept.SaveableStateProvider(which) { page(which) }
    }
}
