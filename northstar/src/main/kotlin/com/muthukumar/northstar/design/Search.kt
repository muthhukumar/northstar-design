package com.muthukumar.northstar.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Something a search found. */
@Immutable
public class NorthstarSearchResult(
    public val title: String,
    public val detail: String = "",
    public val key: Any = title + detail,
    public val onClick: () -> Unit,
)

/** Where [query] is best found in [text]: at its start, else at the start of a word, else anywhere. -1 if nowhere. */
internal fun bestAt(text: String, query: String): Int {
    val first = text.indexOf(query, ignoreCase = true)
    var i = first
    while (i > 0) {
        if (!text[i - 1].isLetterOrDigit()) return i
        i = text.indexOf(query, i + 1, ignoreCase = true)
    }
    return first
}

/**
 * The [items] that match [query], best first: those whose title starts with it, then those with a word that does, then
 * any that hold it, then those that only have it in their [detail]. Equal ones keep their order.
 */
public fun <T> northstarBestMatches(items: List<T>, query: String, title: (T) -> String, detail: (T) -> String = { "" }): List<T> {
    val word = query.trim()
    if (word.isEmpty()) return emptyList()
    fun rank(item: T): Int {
        val text = title(item)
        val at = bestAt(text, word)
        return when {
            at == 0 -> 0
            at > 0 -> if (text[at - 1].isLetterOrDigit()) 2 else 1
            detail(item).contains(word, ignoreCase = true) -> 3
            else -> 4
        }
    }
    return items.map { it to rank(it) }.filter { it.second < 4 }.sortedBy { it.second }.map { it.first }
}

/**
 * Search over the whole screen. The words are typed at the bottom, by the thumb, and what they find stacks up from
 * there with the best match nearest. The keyboard's search key opens that one.
 *
 * @param state what is typed. Clear it when search closes, or keep it for next time.
 * @param results what it finds, best first. [northstarBestMatches] puts them in order.
 * @param label what is searched: "Search tasks".
 * @param hint what can be typed. Shown while nothing is.
 * @param none says that nothing was found for the words it is given.
 */
@Composable
public fun NorthstarSearch(
    open: Boolean,
    onDismiss: () -> Unit,
    state: TextFieldState,
    results: List<NorthstarSearchResult>,
    label: String,
    hint: String,
    modifier: Modifier = Modifier,
    none: (String) -> String = { "Nothing matches “$it”." },
    clearLabel: String = "Clear",
    closeLabel: String = "Close",
    backdrop: NorthstarBackdrop? = null,
) {
    val colors = Northstar.colors
    Over(open, onDismiss, backdrop, dim = 1f) { shown ->
        val focus = remember { FocusRequester() }
        val focuses = LocalFocusManager.current
        val mine = remember { booleanArrayOf(false) }
        // What a result opens may already have taken the focus. Then it is not ours to clear.
        LaunchedEffect(open) { if (open) focus.requestFocus() else if (mine[0]) focuses.clearFocus() }
        val query = state.text.toString().trim()
        val list = rememberLazyListState()
        LaunchedEffect(query) { list.scrollToItem(0) } // the best match is always the one by the thumb
        val best by rememberUpdatedState(results.firstOrNull())
        Column(modifier.fillMaxSize().graphicsLayer { alpha = shown.value.coerceIn(0f, 1f) }.pane(label, onDismiss)) {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().fadingTop(),
                list,
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    .add(WindowInsets(left = Northstar.space.xl, top = 56.dp, right = Northstar.space.xl, bottom = 30.dp)).asPaddingValues(),
                reverseLayout = true,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (query.isEmpty() || results.isEmpty()) {
                    item(key = "northstar-none") {
                        NorthstarText(
                            if (query.isEmpty()) hint else none(query),
                            Modifier.widthIn(max = 320.dp).padding(vertical = Northstar.space.l).semantics { liveRegion = LiveRegionMode.Polite },
                            Northstar.type.body.copy(textAlign = TextAlign.Center), colors.textSecondary,
                        )
                    }
                } else {
                    itemsIndexed(results, key = { _, it -> it.key }) { i, it -> Found(it, query, best = i == 0, Modifier.animateItem()) }
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationY = 40.dp.toPx() * (1f - shown.value) }
                    .horizonGround { .5f }
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .padding(start = 52.dp, end = Northstar.space.xs, top = 26.dp)
                    .heightIn(min = 66.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val style = Northstar.type.title.copy(fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                BasicTextField(
                    state,
                    Modifier.weight(1f).focusRequester(focus).onFocusChanged { mine[0] = it.isFocused }.semantics { contentDescription = label },
                    textStyle = style.copy(color = colors.text),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = { best?.onClick?.invoke() },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    // Centred, it would stand in the middle of the label.
                    cursorBrush = SolidColor(if (state.text.isEmpty()) Color.Transparent else colors.accent),
                    decorator = { field ->
                        Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                            if (state.text.isEmpty()) NorthstarText(label, Modifier.fillMaxWidth().clearAndSetSemantics {}, style, colors.textTertiary, maxLines = 1)
                            field()
                        }
                    },
                )
                val typed = state.text.isNotEmpty()
                NorthstarIconButton(NorthstarIcons.Close, if (typed) clearLabel else closeLabel, { if (typed) state.clearText() else onDismiss() })
            }
        }
    }
}

/** Fades what scrolls out at the top, where there is no bar to pass under. */
private fun Modifier.fadingTop() = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
    val fade = Brush.verticalGradient(listOf(Color.Transparent, Color.Black), 0f, 56.dp.toPx())
    onDrawWithContent {
        drawContent()
        drawRect(fade, blendMode = BlendMode.DstIn)
    }
}

@Composable
private fun Found(result: NorthstarSearchResult, query: String, best: Boolean, modifier: Modifier) {
    val colors = Northstar.colors
    val light = Northstar.light
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press = animateFloatAsState(if (pressed) 1f else 0f, Northstar.motion.fade(), label = "press")
    val title = remember(result.title, query, colors) {
        buildAnnotatedString {
            append(result.title)
            val at = bestAt(result.title, query)
            if (at >= 0) addStyle(SpanStyle(colors.accent, fontWeight = FontWeight.SemiBold), at, at + query.length)
        }
    }
    val style = if (best) Northstar.type.lead.copy(fontSize = 19.sp, fontWeight = FontWeight.SemiBold) else Northstar.type.body
    Column(
        modifier
            .fillMaxWidth()
            .focusRing(source, 4.dp)
            .clickable(source, indication = null, role = Role.Button, onClick = result.onClick)
            .drawBehind { halo(light.mid, center, size.width / 2, size.height * .7f, press.value) }
            .heightIn(min = 56.dp)
            .padding(vertical = Northstar.space.s),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(title, style = style.copy(textAlign = TextAlign.Center), color = { colors.text })
        if (result.detail.isNotEmpty()) NorthstarText(result.detail, style = Northstar.type.small.copy(textAlign = TextAlign.Center), color = colors.textSecondary)
    }
}
