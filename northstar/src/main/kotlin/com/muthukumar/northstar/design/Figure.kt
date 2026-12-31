package com.muthukumar.northstar.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * One thing to do, as a star in a day's figure.
 *
 * @param key what it is, so that it keeps its light when others come and go.
 * @param at when in the day it is, from 0 in the morning to 1 in the evening.
 * @param lit whether it is done.
 */
@Immutable
public data class NorthstarFigureStar(public val key: Any, public val at: Float, public val lit: Boolean)

/**
 * A page's title with the day beside it: a star for each thing to do, and a line through the ones that are done, so every
 * day ends as a figure of its own. Give it to [NorthstarPage] as its `heading`. If the words leave no room beside them, in
 * large text, the figure stands under them.
 *
 * @param detail how far the day is, in words: "4 of 8 done". The figure says nothing to a screen reader, so this must.
 * @param stars in the order of the day. None leaves only the words.
 */
@Composable
public fun NorthstarFigureHeading(
    title: String,
    stars: List<NorthstarFigureStar>,
    modifier: Modifier = Modifier,
    overline: String? = null,
    detail: String? = null,
) {
    Layout(
        content = {
            Column {
                if (overline != null) NorthstarText(overline.uppercase(), Modifier.padding(bottom = Northstar.space.xs), Northstar.type.overline, Northstar.colors.textTertiary)
                NorthstarText(title, Modifier.semantics { heading() }, Northstar.type.display)
                if (detail != null) NorthstarText(detail, style = Northstar.type.small, color = Northstar.colors.textSecondary)
            }
            if (stars.isNotEmpty()) Figure(stars)
        },
        modifier.fillMaxWidth().padding(horizontal = Northstar.space.page).padding(top = Northstar.space.xs, bottom = Northstar.space.xs),
    ) { parts, constraints ->
        val wide = constraints.maxWidth
        val gap = Northstar.space.m.roundToPx()
        val room = wide - parts[0].maxIntrinsicWidth(Constraints.Infinity) - gap
        val beside = room >= 88.dp.roundToPx()
        val words = parts[0].measure(Constraints(maxWidth = wide))
        val figure = parts.getOrNull(1)?.measure(Constraints.fixed(if (beside) minOf(room, 172.dp.roundToPx()) else wide, 62.dp.roundToPx()))
        val height = when {
            figure == null -> words.height
            beside -> maxOf(words.height, figure.height)
            else -> words.height + gap + figure.height
        }
        layout(wide, height) {
            words.placeRelative(0, 0)
            figure?.placeRelative(wide - figure.width, if (beside) 0 else words.height + gap)
        }
    }
}

/** How high each star stands, from 0 at the top to 1: the same rise and fall every day, so that no two neighbours are level. */
private val Heights = floatArrayOf(.8f, .22f, .55f, 0f, .42f, 1f, .48f, .12f, .7f, .3f, .9f, .1f, .6f, .25f, .85f, .4f)

/** How far across each star stands: at its hour, but never closer to the last one than [step]. All of them stay between 0 and [width]. */
internal fun figurePlaces(hours: List<Float>, width: Float, step: Float): FloatArray {
    val gap = if (hours.size > 1) minOf(step, width / (hours.size - 1)) else 0f
    val places = FloatArray(hours.size)
    for (i in places.indices) {
        val hour = hours[i].coerceIn(0f, 1f) * width
        places[i] = if (i == 0) hour else maxOf(hour, places[i - 1] + gap)
    }
    for (i in places.indices) places[i] = minOf(places[i], width - (places.lastIndex - i) * gap)
    return places
}

@Composable
private fun Figure(stars: List<NorthstarFigureStar>) {
    val colors = Northstar.colors
    val light = Northstar.light
    val glow = stars.map { star -> key(star.key) { animateFloatAsState(if (star.lit) 1f else 0f, Northstar.motion.gentle(), label = "star") } }
    val joined = remember(stars) { stars.filter { it.lit }.zipWithNext { a, b -> a.key to b.key } }
    // How much of each line is drawn. One that is no longer wanted goes back the way it came.
    val lines = remember { mutableStateMapOf<Pair<Any, Any>, Animatable<Float, AnimationVector1D>>().apply { joined.forEach { put(it, Animatable(1f)) } } }
    LaunchedEffect(joined) {
        joined.forEach { if (it !in lines) lines[it] = Animatable(0f) }
        lines.toMap().forEach { (ends, drawn) ->
            launch {
                val stays = ends in joined
                drawn.animateTo(if (stays) 1f else 0f, Northstar.motion.gentle())
                if (!stays) lines.remove(ends)
            }
        }
    }
    Spacer(
        Modifier.drawWithCache {
            val u = 1.dp.toPx()
            val margin = 9 * u
            val across = size.width - 2 * margin
            // Smaller on a busy day, so that they stay apart.
            val star = minOf((if (stars.size > 10) 12 else 17) * u, across / (stars.size - 1).coerceAtLeast(1) / .75f)
            val places = figurePlaces(stars.map { it.at }, across, star * .75f)
            val at = stars.indices.map { Offset(margin + places[it], margin + Heights[it % Heights.size] * (size.height - 2 * margin)) }
            val byKey = stars.indices.associate { stars[it].key to at[it] }
            onDrawBehind {
                lines.forEach { (ends, drawn) ->
                    val from = byKey[ends.first] ?: return@forEach
                    val to = byKey[ends.second] ?: return@forEach
                    if (drawn.value > 0f) drawLine(colors.accent, from, lerp(from, to, drawn.value), 1.5f * u, StrokeCap.Round)
                }
                at.forEachIndexed { i, place ->
                    val lit = glow[i].value.coerceIn(0f, 1f)
                    halo(light.star, place, star, alpha = lit)
                    if (lit < 1f) starOutline(place, star, colors.lineStrong, colors.background)
                    star(place, star, colors.accent, lit)
                }
            }
        },
    )
}
