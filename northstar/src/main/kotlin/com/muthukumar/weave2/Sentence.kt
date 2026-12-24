package com.muthukumar.weave2

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * One part of a [WeaveSentence] that you fill in.
 *
 * @param text what it says now, or null while it is empty.
 * @param hint what it says while it is empty: "do something".
 * @param answer the field or the choices that fill it, shown under the sentence while this part is active.
 */
public class WeaveBlank(
    internal val text: String?,
    internal val hint: String,
    internal val answer: @Composable () -> Unit,
)

private val Slot = Regex("""\{(\w+)}""")

/**
 * A form you read instead of fill in: one sentence, with the parts you can change underlined. Tapping one lights it
 * and shows how to answer it below.
 *
 * @param template the sentence, with each blank's name in braces: "Remind me to {what} {day}." Translate it whole, so
 * every language can put the blanks in its own order.
 * @param active the name of the blank being answered, or null for none.
 */
@Composable
public fun WeaveSentence(
    template: String,
    blanks: Map<String, WeaveBlank>,
    active: String?,
    onActiveChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Weave.colors
    val haptics = Weave.haptics
    val choose by rememberUpdatedState(onActiveChange)
    val said = blanks.mapValues { (_, blank) -> blank.text?.takeIf { it.isNotBlank() } to blank.hint }
    // Where each blank landed in the text, to draw its line.
    val (sentence, places) = remember(template, said, colors) {
        val places = mutableMapOf<String, TextRange>()
        buildAnnotatedString {
            var from = 0
            for (match in Slot.findAll(template)) {
                append(template, from, match.range.first)
                from = match.range.last + 1
                val name = match.groupValues[1]
                val (text, hint) = requireNotNull(said[name]) { "No blank named {$name} for this sentence" }
                val start = length
                val ink = SpanStyle(color = if (text == null) colors.textSecondary else colors.text)
                withLink(LinkAnnotation.Clickable(name, TextLinkStyles(ink)) { haptics.tick(); choose(name) }) { append(text ?: hint) }
                places[name] = TextRange(start, length)
            }
            append(template, from, template.length)
        } to places
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Column(modifier.fillMaxWidth()) {
        BasicText(
            sentence,
            Modifier.fillMaxWidth().drawBehind {
                // Compare the letters only: Compose adds its own styles to text with links in it.
                val text = layout?.takeIf { it.layoutInput.text.text == sentence.text } ?: return@drawBehind
                for ((name, place) in places) for (i in text.getLineForOffset(place.start)..text.getLineForOffset(place.end - 1)) {
                    val start = maxOf(place.start, text.getLineStart(i))
                    val end = minOf(place.end, text.getLineEnd(i, visibleEnd = true))
                    if (end <= start) continue
                    val left = text.getHorizontalPosition(start, true) - 2.dp.toPx()
                    val right = (if (end == text.getLineEnd(i, visibleEnd = true)) text.getLineRight(i) else text.getHorizontalPosition(end, true)) + 2.dp.toPx()
                    val foot = text.getLineBaseline(i) + 9.dp.toPx()
                    if (name == active) {
                        val rise = 32.dp.toPx()
                        drawRect(
                            Brush.verticalGradient(listOf(colors.glowMid.copy(alpha = 0f), colors.glowMid), foot - rise, foot),
                            Offset(left, foot - rise), Size(right - left, rise),
                        )
                        drawRect(colors.accent, Offset(left, foot - 2.dp.toPx()), Size(right - left, 2.dp.toPx()))
                    } else {
                        drawRect(colors.lineStrong, Offset(left, foot - 1.dp.toPx()), Size(right - left, 1.dp.toPx()))
                    }
                }
            },
            style = Weave.type.title.copy(fontSize = 24.sp, lineHeight = 44.sp, fontWeight = FontWeight.Medium, color = colors.textTertiary),
            onTextLayout = { layout = it },
        )
        AnimatedContent(
            active,
            Modifier.padding(top = Weave.space.xl),
            transitionSpec = { fadeIn(WeaveMotion.fade()) togetherWith fadeOut(WeaveMotion.fade()) },
            label = "answer",
        ) { name -> Box(Modifier.fillMaxWidth()) { blanks[name]?.answer?.invoke() } }
    }
}
