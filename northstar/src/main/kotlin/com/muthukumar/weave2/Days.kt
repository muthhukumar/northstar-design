package com.muthukumar.weave2

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit

// Time without a grid: only the days that hold something, and the free stretches between them.

/** One part of a [weaveAgenda], in order down its line. */
@Immutable
public sealed interface WeaveAgendaPart {
    /** A new month starts. */
    public class Month(public val month: YearMonth) : WeaveAgendaPart

    /** A day that holds something. */
    public class Day(public val date: LocalDate) : WeaveAgendaPart

    /** Days in a row with nothing on them, all in one month. */
    public class Free(public val from: LocalDate, public val to: LocalDate) : WeaveAgendaPart {
        public val days: Int get() = (ChronoUnit.DAYS.between(from, to) + 1).toInt()
    }
}

/** What there is [from] one day [to] another, both included: the [busy] days, and what is free between them. */
public fun weaveAgenda(from: LocalDate, to: LocalDate, busy: Set<LocalDate>): List<WeaveAgendaPart> = buildList {
    var start = from
    while (start <= to) {
        val end = minOf(start.withDayOfMonth(start.lengthOfMonth()), to)
        add(WeaveAgendaPart.Month(YearMonth.from(start)))
        var free = start
        for (day in busy.filter { it in start..end }.sorted()) {
            if (free < day) add(WeaveAgendaPart.Free(free, day.minusDays(1)))
            add(WeaveAgendaPart.Day(day))
            free = day.plusDays(1)
        }
        if (free <= end) add(WeaveAgendaPart.Free(free, end))
        start = end.plusDays(1)
    }
}

/** How a day reads in front of its [WeaveTimelineRow]: "Fri 26". It takes the place of a time. */
@Composable
public fun weaveDayLabel(day: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(day, locale) {
        // American English would say "26 Fri", which no sentence can start with.
        val pattern = if (locale.language == "en") "EEE d" else DateFormat.getBestDateTimePattern(locale, "EEEd")
        day.format(DateTimeFormatter.ofPattern(pattern, locale)).replace(",", "")
    }
}

/** The name of a month, on the line. The year is said when it is not [today]'s. */
@Composable
public fun WeaveMonthHeader(month: YearMonth, modifier: Modifier = Modifier, today: LocalDate = LocalDate.now(), place: WeaveLinePlace = WeaveLinePlace.Middle) {
    val locale = LocalConfiguration.current.locales[0]
    val name = remember(month, locale, today.year) {
        month.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, if (month.year == today.year) "LLLL" else "LLLLyyyy"), locale))
    }
    Box(
        modifier.fillMaxWidth().rail(place, dashed = false).heightIn(min = 48.dp).padding(start = timeWidth() + 48.dp, end = Weave.space.page, top = Weave.space.m),
        contentAlignment = Alignment.CenterStart,
    ) { WeaveText(name, Modifier.semantics { heading() }, Weave.type.input.copy(fontWeight = FontWeight.SemiBold)) }
}

/**
 * Days with nothing on them. Tapping it opens it into those days, and tapping one of them picks it. A single day has nothing
 * to open into: it says which day it is, and tapping it picks it.
 *
 * @param text what a stretch of a number of days says: "12 free days".
 * @param one what a single day says, from its name: "Sun 27 is free".
 * @param firstDay the day the reader's week starts with.
 */
@Composable
public fun WeaveFreeDays(
    from: LocalDate,
    to: LocalDate,
    onPick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    place: WeaveLinePlace = WeaveLinePlace.Middle,
    firstDay: DayOfWeek = DayOfWeek.MONDAY,
    text: (Int) -> String = { "$it free days" },
    one: (String) -> String = { "$it is free" },
) {
    val colors = Weave.colors
    val light = Weave.light
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press = animateFloatAsState(if (pressed) 1f else 0f, Weave.motion.fade(), label = "press")
    val single = from == to
    val label = if (single) one(weaveDayLabel(from)) else text((ChronoUnit.DAYS.between(from, to) + 1).toInt())
    var open by rememberSaveable(from, to) { mutableStateOf(false) }
    val times = timeWidth()
    Column(modifier.fillMaxWidth()) {
        val toggle = { if (single) onPick(from) else open = !open }
        Box(
            Modifier
                .fillMaxWidth()
                .rail(place, dashed = true)
                .focusRing(source, 4.dp)
                .clickable(source, indication = null, role = Role.Button, onClick = toggle)
                .semantics { if (single) Unit else if (open) collapse { toggle(); true } else expand { toggle(); true } }
                .drawBehind {
                    val x = (times + 24.dp).toPx()
                    clipRect(left = x) { halo(light.low, Offset(x, size.height / 2), (size.width - x) * .75f, size.height / 2, press.value) }
                }
                .heightIn(min = 48.dp)
                .padding(start = times + 48.dp, end = Weave.space.page),
            contentAlignment = Alignment.CenterStart,
        ) { WeaveText(label, style = Weave.type.small, color = if (pressed) colors.accent else colors.textTertiary) }
        AnimatedVisibility(
            open && !single,
            enter = expandVertically(Weave.motion.gentle()) + fadeIn(Weave.motion.fade()),
            exit = shrinkVertically(Weave.motion.gentle()) + fadeOut(Weave.motion.fade()),
        ) { FreeGrid(from, to, firstDay, onPick, Modifier.padding(horizontal = Weave.space.s).padding(bottom = Weave.space.s)) }
    }
}

/** The days of a free stretch under their weekdays. */
@Composable
private fun FreeGrid(from: LocalDate, to: LocalDate, firstDay: DayOfWeek, onPick: (LocalDate) -> Unit, modifier: Modifier) {
    val colors = Weave.colors
    val light = Weave.light
    val haptics = Weave.haptics
    val locale = LocalConfiguration.current.locales[0]
    val full = remember(locale) { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale) }
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            for (i in 0..6) {
                val name = firstDay.plus(i.toLong()).getDisplayName(TextStyle.NARROW, locale)
                WeaveText(name, Modifier.weight(1f), Weave.type.overline.copy(textAlign = TextAlign.Center), colors.textTertiary)
            }
        }
        var week = from.minusDays(((from.dayOfWeek.value - firstDay.value + 7) % 7).toLong())
        while (week <= to) {
            val start = week
            Row(Modifier.fillMaxWidth()) {
                for (i in 0..6) {
                    val day = start.plusDays(i.toLong())
                    if (day < from || day > to) {
                        Spacer(Modifier.weight(1f))
                        continue
                    }
                    val source = remember { MutableInteractionSource() }
                    val pressed by source.collectIsPressedAsState()
                    val press = animateFloatAsState(if (pressed) 1f else 0f, Weave.motion.snappy(), label = "press")
                    Box(
                        Modifier
                            .weight(1f)
                            .focusRing(source, 10.dp)
                            .clickable(source, indication = null, role = Role.Button) {
                                haptics.tick()
                                onPick(day)
                            }
                            .clearAndSetSemantics { contentDescription = day.format(full) }
                            .drawBehind { halo(light.star, center, size.minDimension / 2, alpha = press.value) }
                            .heightIn(min = 44.dp),
                        contentAlignment = Alignment.Center,
                    ) { WeaveText("${day.dayOfMonth}", style = Weave.type.body.copy(fontWeight = FontWeight.Medium), color = if (pressed) colors.accent else colors.text, maxLines = 1) }
                }
            }
            week = week.plusWeeks(1)
        }
    }
}

/** The line of a list with times, going by. Broken into dashes where there is nothing. */
@Composable
private fun Modifier.rail(place: WeaveLinePlace, dashed: Boolean): Modifier {
    val colors = Weave.colors
    val times = timeWidth()
    return drawWithCache {
        val u = 1.dp.toPx()
        val x = (times + 24.dp).toPx()
        val clear = colors.lineStrong.copy(alpha = 0f)
        val line = Brush.verticalGradient(0f to if (place.opens) clear else colors.lineStrong, .3f to colors.lineStrong, .7f to colors.lineStrong, 1f to if (place.closes) clear else colors.lineStrong)
        val dashes = PathEffect.dashPathEffect(floatArrayOf(4 * u, 4 * u), 2 * u)
        onDrawBehind {
            if (dashed) drawLine(line, Offset(x, 0f), Offset(x, size.height), u, pathEffect = dashes) else drawRect(line, Offset(x - u / 2, 0f), Size(u, size.height))
        }
    }
}

/**
 * A day further away than a [WeaveDatePicker] is good for. It shows what is already planned, so a day is picked by
 * what is around it: tap a busy one, or open a free stretch and take one of its days.
 *
 * @param busy what is planned, by day. Any other day is free.
 * @param nothing what a chosen day says when nothing is planned on it.
 * @param months how far ahead it goes, this month included.
 */
@Composable
public fun WeaveFarDatePicker(
    date: LocalDate?,
    onDateChange: (LocalDate) -> Unit,
    busy: Map<LocalDate, List<String>>,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
    months: Int = 12,
    nothing: String = "Nothing planned",
    firstDay: DayOfWeek = DayOfWeek.MONDAY,
    text: (Int) -> String = { if (it == 1) "1 free day" else "$it free days" },
) {
    val last = YearMonth.from(today).plusMonths(months - 1L).atEndOfMonth()
    val parts = remember(today, last, busy, date) { weaveAgenda(today, last, busy.keys + setOfNotNull(date)) }
    Column(modifier.fillMaxWidth()) {
        parts.forEachIndexed { i, part ->
            val place = WeaveLinePlace.of(i, parts.size)
            when (part) {
                is WeaveAgendaPart.Month -> WeaveMonthHeader(part.month, today = today, place = place)
                is WeaveAgendaPart.Free -> WeaveFreeDays(part.from, part.to, onDateChange, place = place, firstDay = firstDay, text = text)
                is WeaveAgendaPart.Day -> BusyDay(part.date, busy[part.date] ?: listOf(nothing), part.date == date, place) { onDateChange(part.date) }
            }
        }
    }
}

@Composable
private fun BusyDay(day: LocalDate, holds: List<String>, chosen: Boolean, place: WeaveLinePlace, onClick: () -> Unit) {
    val colors = Weave.colors
    val light = Weave.light
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val on = animateFloatAsState(if (chosen || pressed) 1f else 0f, Weave.motion.snappy(), label = "star")
    val times = timeWidth()
    Row(
        Modifier
            .fillMaxWidth()
            .focusRing(source, 4.dp)
            .clickable(source, indication = null, role = Role.Button, onClick = onClick)
            .semantics { selected = chosen }
            .rail(place, dashed = false)
            .drawBehind {
                val u = density
                val c = Offset((times + 24.dp).toPx(), size.height / 2)
                val t = on.value.coerceIn(0f, 1f)
                drawCircle(colors.background, 9.5f * u, c)
                drawCircle(colors.textSecondary, 4.5f * u, c, 1f - t)
                halo(light.star, c, 24 * u, alpha = t)
                star(c, 24 * u, colors.accent, on.value)
            }
            .heightIn(min = 48.dp)
            .padding(end = Weave.space.page),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WeaveText(weaveDayLabel(day), Modifier.width(times), Weave.type.mono.copy(textAlign = TextAlign.End), if (chosen) colors.accent else colors.textTertiary, maxLines = 1)
        val what = if (holds.size > 2) holds.take(2).joinToString("\n") + "\n+${holds.size - 2}" else holds.joinToString("\n")
        WeaveText(what, Modifier.padding(start = 48.dp, top = Weave.space.s, bottom = Weave.space.s), color = if (chosen) colors.text else colors.textSecondary)
    }
}
