package com.muthukumar.northstar.design

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

// Words you can press, alone or inside a sentence. A line under a word says that it can change.

/** How the line under a word looks. */
internal enum class Mark { Rest, Set, Lit, Wrong }

/** One word of a [LinkedText]: what it says, its ink and its line. */
internal data class Linked(val text: String, val ink: Color, val mark: Mark, val weight: FontWeight? = null)

/**
 * A sentence in which some words can be pressed.
 *
 * @param template the sentence, with each word's name in braces.
 */
@Composable
internal fun LinkedText(template: String, words: Map<String, Linked>, onClick: (String) -> Unit, style: TextStyle, modifier: Modifier = Modifier) {
    val colors = Northstar.colors
    val haptics = Northstar.haptics
    val press by rememberUpdatedState(onClick)
    // Where each word landed in the text, to draw its line.
    val (sentence, places) = remember(template, words, colors) {
        val places = mutableMapOf<String, TextRange>()
        buildAnnotatedString {
            // Cut at the braces, every second piece is a word's name.
            template.split('{', '}').forEachIndexed { i, piece ->
                if (i % 2 == 0) {
                    append(piece)
                    return@forEachIndexed
                }
                val word = requireNotNull(words[piece]) { "No word named {$piece} for this sentence" }
                val start = length
                val ink = SpanStyle(color = word.ink, fontWeight = word.weight)
                withLink(LinkAnnotation.Clickable(piece, TextLinkStyles(ink)) { haptics.tick(); press(piece) }) { append(word.text) }
                places[piece] = TextRange(start, length)
            }
        } to places
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    BasicText(
        sentence,
        modifier.fillMaxWidth().drawBehind {
            // Compare the letters only: Compose adds its own styles to text with links in it.
            val text = layout?.takeIf { it.layoutInput.text.text == sentence.text } ?: return@drawBehind
            for ((name, place) in places) mark(text, place, words.getValue(name).mark, colors, 9.dp.toPx())
        },
        style = style,
        onTextLayout = { layout = it },
    )
}

/** The line under some letters, [drop] below them, on every line of text they run over. */
internal fun DrawScope.mark(text: TextLayoutResult, place: TextRange, mark: Mark, colors: NorthstarColors, drop: Float) {
    if (place.collapsed) return
    val (ink, light, thick) = when (mark) {
        Mark.Rest -> Triple(colors.lineStrong, Color.Unspecified, 1.dp)
        Mark.Set -> Triple(colors.accent, colors.glowLow, 1.5.dp)
        Mark.Lit -> Triple(colors.accent, colors.glowMid, 2.dp)
        Mark.Wrong -> Triple(colors.danger, Color.Unspecified, 1.5.dp)
    }
    for (i in text.getLineForOffset(place.min)..text.getLineForOffset(place.max - 1)) {
        val start = maxOf(place.min, text.getLineStart(i))
        val end = minOf(place.max, text.getLineEnd(i, visibleEnd = true))
        if (end <= start) continue
        // By its letters: a line's own end takes in a space that was typed after it.
        val first = text.getBoundingBox(start)
        val last = text.getBoundingBox(end - 1)
        // No wider than the letters: two words that can both be pressed often stand next to each other.
        val left = minOf(first.left, last.left)
        val right = maxOf(first.right, last.right)
        val foot = text.getLineBaseline(i) + drop
        if (mark == Mark.Set || mark == Mark.Lit) {
            val rise = 24.dp.toPx() + if (mark == Mark.Lit) 8.dp.toPx() else 0f
            drawRect(Brush.verticalGradient(listOf(light.copy(alpha = 0f), light), foot - rise, foot), Offset(left, foot - rise), Size(right - left, rise))
        }
        drawRect(ink, Offset(left, foot - thick.toPx()), Size(right - left, thick.toPx()))
    }
}

/** One word of a [NorthstarProse] that can be changed. [alert] is for one that is wrong: a day that has passed. */
@Immutable
public class NorthstarSaid(internal val text: String, internal val alert: Boolean = false, internal val onClick: () -> Unit)

/**
 * What something is, said in a sentence or two: "Today at 09:30, in Home. Repeats every month." Tapping a word is how
 * it is changed. Answer with a [NorthstarAnswerBar] or a sheet, so the sentence stays in view.
 *
 * @param template the sentences, with each word's name in braces: "{day} at {time}, in {place}." Translate it whole.
 */
@Composable
public fun NorthstarProse(template: String, words: Map<String, NorthstarSaid>, modifier: Modifier = Modifier) {
    val colors = Northstar.colors
    LinkedText(
        template,
        words.mapValues { (_, it) -> Linked(it.text, if (it.alert) colors.danger else colors.text, if (it.alert) Mark.Wrong else Mark.Set, FontWeight.SemiBold) },
        { words.getValue(it).onClick() },
        Northstar.type.lead.copy(fontWeight = FontWeight.Medium, lineHeight = 44.sp, letterSpacing = (-.012).em, color = colors.textTertiary),
        modifier,
    )
}

/**
 * A word with a line under it, which can be pressed: something to add, or a small thing to do.
 *
 * @param set true if it is something that has been chosen; its line is then gold.
 */
@Composable
public fun NorthstarWord(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, set: Boolean = false, enabled: Boolean = true) {
    val colors = Northstar.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val style = if (set) Northstar.type.input.copy(fontWeight = FontWeight.SemiBold) else Northstar.type.body.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium)
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val ink = if (!enabled) colors.textTertiary else if (pressed) colors.accent else if (set) colors.text else colors.textSecondary
    Box(
        modifier
            .focusRing(source, 4.dp)
            .clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .widthIn(min = 28.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicText(
            text,
            Modifier.drawBehind { layout?.let { mark(it, TextRange(0, text.length), if (set || pressed) Mark.Set else Mark.Rest, colors, 7.dp.toPx()) } },
            style = style,
            onTextLayout = { layout = it },
            color = { ink },
        )
    }
}

/** One of a few answers, as a word among others. The light under it says it is the one that holds. */
@Composable
public fun NorthstarAnswer(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Northstar.colors
    val light = Northstar.light
    val haptics = Northstar.haptics
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val on = animateFloatAsState(if (selected) 1f else 0f, Northstar.motion.snappy(), label = "lit")
    val ink by animateColorAsState(if (pressed) colors.accent else if (selected) colors.text else colors.textSecondary, Northstar.motion.fade(), label = "ink")
    Box(
        modifier
            .focusRing(source, 4.dp)
            .selectable(selected, source, indication = null, role = Role.RadioButton) {
                haptics.tick()
                onClick()
            }
            .drawWithCache {
                val beam = beam(colors.accent, size.width)
                val foot = size.height / 2 + 12.sp.toPx() + 4.dp.toPx() // just under the word, at any text size
                onDrawBehind {
                    pool(light.mid, Offset(size.width / 2, foot), size.width / 2, 22.dp.toPx(), on.value)
                    line(beam, foot, 2.dp.toPx(), alpha = on.value.coerceIn(0f, 1f))
                }
            }
            .heightIn(min = 48.dp)
            .widthIn(min = 32.dp),
        contentAlignment = Alignment.CenterStart,
    ) { NorthstarText(text, style = Northstar.type.input.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium), color = ink) }
}

/**
 * A few answers that rise over the foot of a page. The page stays in use behind it, so another of its words can be
 * tapped at once. Put it in the box that fills the screen, outside `northstarBackdrop`, or in [NorthstarInFront], and keep it in
 * the composition: [open] alone opens and closes it.
 *
 * @param title what is being asked: "When".
 * @param content [NorthstarAnswer]s. Keep what they are while it closes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun NorthstarAnswerBar(
    open: Boolean,
    onDismiss: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    backdrop: NorthstarBackdrop? = null,
    content: @Composable FlowRowScope.() -> Unit,
) {
    val colors = Northstar.colors
    val leave by rememberUpdatedState(onDismiss)
    @Suppress("NAME_SHADOWING")
    val open = open && !LocalLeft.current
    BackHandler(open) { leave() }
    AnimatedVisibility(
        open, modifier.fillMaxWidth(),
        enter = slideInVertically(Northstar.motion.gentle()) { it } + fadeIn(Northstar.motion.fade()),
        exit = slideOutVertically(Northstar.motion.gentle()) { it } + fadeOut(Northstar.motion.fade()),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .semantics { paneTitle = title }
                .pointerInput(Unit) { detectTapGestures() }
                .floatingGlass(backdrop, outline = { Path().apply { addRect(size.toRect()) } }, edge = {})
                .drawWithCache {
                    val beam = beam(colors.accent, size.width)
                    onDrawBehind { line(beam, 2.dp.toPx(), 2.dp.toPx()) }
                }
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = Northstar.space.page, end = Northstar.space.page, top = 14.dp, bottom = Northstar.space.m),
        ) {
            NorthstarText(title.uppercase(), Modifier.semantics { heading() }, Northstar.type.overline, colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Northstar.space.page)) { content() }
        }
    }
}
