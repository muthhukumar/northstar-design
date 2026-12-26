package com.muthukumar.northstar.design

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** A day worth one tap, such as tomorrow. */
@Immutable
public class NorthstarQuickDay(public val text: String, public val date: LocalDate)

/** The days most things are put off to. */
public fun northstarQuickDays(today: LocalDate): List<NorthstarQuickDay> = listOf(
    NorthstarQuickDay("Today", today),
    NorthstarQuickDay("Tomorrow", today.plusDays(1)),
    NorthstarQuickDay("Next week", today.with(TemporalAdjusters.next(DayOfWeek.MONDAY))),
    NorthstarQuickDay("In a month", today.plusMonths(1)),
)

/** Dates as the reader's own language orders them: "Saturday 26 December", "Saturday, December 26". */
@Composable
private fun rememberDates(parts: String): DateTimeFormatter {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale, parts) { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, parts), locale) }
}

/**
 * A day, picked from one week on the horizon. Slide the week aside for the next or the last, or take one of the quick
 * days under it.
 *
 * @param date the chosen day, or null while there is none.
 * @param today the day the quick ones are counted from, and the week to start in while there is no [date].
 * @param quick up to six days worth one tap.
 * @param noDate the title while there is no [date].
 * @param onNoDate takes the date away. Null where there must be one.
 * @param onFar leads to a day too far off to slide to, in a [NorthstarFarDatePicker]. Null if there is no way there.
 */
@Composable
public fun NorthstarDatePicker(
    date: LocalDate?,
    onDateChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
    quick: List<NorthstarQuickDay> = northstarQuickDays(today),
    noDate: String = "No date",
    onNoDate: (() -> Unit)? = null,
    farLabel: String = "Further away",
    onFar: (() -> Unit)? = null,
    firstDay: DayOfWeek = DayOfWeek.MONDAY,
    beforeLabel: String = "Week before",
    afterLabel: String = "Week after",
    span: (from: String, to: String) -> String = { from, to -> "$from to $to" },
) {
    val colors = Northstar.colors
    val light = Northstar.light
    val haptics = Northstar.haptics
    val full = rememberDates("EEEEdMMMM")
    val short = rememberDates("dMMM")
    // Shows the week the day is in, until it is moved to look at another.
    var week by rememberSaveable(date, firstDay) { mutableStateOf((date ?: today).with(TemporalAdjusters.previousOrSame(firstDay))) }
    val here = if (date == null) -1 else ChronoUnit.DAYS.between(week, date)
    val inView = here in 0..6
    val place = remember { mutableFloatStateOf((here.coerceIn(0, 6) + .5f) / 7) }
    LaunchedEffect(here) {
        if (inView) animate(place.floatValue, (here + .5f) / 7, animationSpec = NorthstarMotion.gentle()) { way, _ -> place.floatValue = way }
    }
    val there = animateFloatAsState(if (inView) 1f else 0f, Northstar.motion.fade(), label = "star")
    var pull by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    val far = with(LocalDensity.current) { 40.dp.toPx() }
    val pick = { day: LocalDate ->
        if (day != date) {
            haptics.tick()
            onDateChange(day)
        }
        // Also when it is the same day, looked away from.
        week = day.with(TemporalAdjusters.previousOrSame(firstDay))
    }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        NorthstarText(
            date?.format(full) ?: noDate,
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            Northstar.type.title.copy(fontSize = 24.sp, lineHeight = 30.sp, textAlign = TextAlign.Center),
        )
        Box(
            Modifier
                .padding(top = 14.dp)
                .fillMaxWidth()
                .draggable(
                    rememberDraggableState { pull += it }, Orientation.Horizontal,
                    onDragStopped = {
                        if (abs(pull) > far) week = week.plusWeeks(if (pull < 0) 1 else -1)
                        scope.launch { animate(pull, 0f, animationSpec = NorthstarMotion.gentle()) { way, _ -> pull = way } }
                    },
                )
                .drawWithCache {
                    val u = 1.dp.toPx()
                    val sky = Sky(this, colors, light)
                    onDrawBehind {
                        sky.draw(this)
                        val star = sky.horizon.at(place.floatValue)
                        halo(light.star, star, 26 * u, alpha = there.value)
                        star(star, 24 * u, colors.accent, there.value)
                    }
                }
                .heightIn(min = 150.dp),
        ) {
            AnimatedContent(
                week,
                transitionSpec = {
                    val way = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(Northstar.motion.gentle()) { it / 6 * way } + fadeIn(Northstar.motion.fade())) togetherWith
                        (slideOutHorizontally(Northstar.motion.gentle()) { -it / 6 * way } + fadeOut(Northstar.motion.fade()))
                },
                label = "week",
            ) { from ->
                Row(Modifier.fillMaxWidth().graphicsLayer { translationX = pull * .4f }.selectableGroup()) {
                    for (i in 0..6) {
                        val day = from.plusDays(i.toLong())
                        Day(day, day.format(full), day == date, { pick(day) }, Modifier.weight(1f).padding(top = skyLine((i + .5f) / 7) + 20.dp))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = Northstar.space.s), verticalAlignment = Alignment.CenterVertically) {
            NorthstarIconButton(NorthstarIcons.Previous, beforeLabel, { week = week.minusWeeks(1) })
            NorthstarText(
                span(week.format(short), week.plusDays(6).format(short)),
                Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                Northstar.type.small.copy(textAlign = TextAlign.Center), colors.textSecondary,
            )
            NorthstarIconButton(NorthstarIcons.Next, afterLabel, { week = week.plusWeeks(1) })
        }
        quick.chunked(2).forEach { two ->
            Row(Modifier.fillMaxWidth().padding(horizontal = Northstar.space.l)) {
                two.forEach { Word(it.text, { pick(it.date) }, Modifier.weight(1f), if (it.date == date) colors.accent else colors.textSecondary) }
                if (two.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (onNoDate != null || onFar != null) {
            Row(Modifier.fillMaxWidth().padding(horizontal = Northstar.space.l)) {
                if (onNoDate != null) Word(noDate, onNoDate, Modifier.weight(1f), if (date == null) colors.accent else colors.textSecondary)
                if (onFar != null) Word(farLabel, onFar, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Day(day: LocalDate, said: String, chosen: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = Northstar.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val number by animateColorAsState(if (pressed) colors.accent else if (chosen) colors.text else colors.textSecondary, Northstar.motion.fade(), label = "ink")
    Column(
        modifier
            .focusRing(source, 10.dp)
            .selectable(chosen, source, indication = null, role = Role.RadioButton, onClick = onClick)
            .clearAndSetSemantics { contentDescription = said }
            .heightIn(min = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NorthstarText("${day.dayOfMonth}", style = Northstar.type.input.copy(fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Medium), color = number, maxLines = 1)
        val name = day.dayOfWeek.getDisplayName(TextStyle.SHORT, LocalConfiguration.current.locales[0])
        val style = Northstar.type.overline.copy(letterSpacing = 0.sp, textAlign = TextAlign.Center)
        BasicText(name, style = style, maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize), color = { colors.textTertiary })
    }
}

private const val QUARTER = 15
private const val DAY = 24 * 60

/**
 * A time of day, on a 24-hour clock. The star crosses the day from midnight to midnight in quarters of an hour, and the
 * two words under it take it to five minutes.
 *
 * @param label what the time is for, for a screen reader.
 */
@Composable
public fun NorthstarTimePicker(
    time: LocalTime,
    onTimeChange: (LocalTime) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    lessLabel: String = "5 min less",
    moreLabel: String = "5 min more",
) {
    val colors = Northstar.colors
    val minutes = time.hour * 60 + time.minute
    val quarters = DAY / QUARTER
    val near = (minutes / QUARTER.toFloat()).roundToInt().coerceAtMost(quarters - 1)
    val step = rememberStep(if (minutes % QUARTER == 0) near else -1, quarters) { onTimeChange(LocalTime.MIDNIGHT.plusMinutes(it.toLong() * QUARTER)) }
    val way = animateFloatAsState(minutes / DAY.toFloat(), Northstar.motion.snappy(), label = "time")
    val said = "%02d:%02d".format(Locale.ROOT, time.hour, time.minute)
    Column(modifier.fillMaxWidth().padding(top = Northstar.space.s), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 300.dp).fillMaxWidth().steps(label, said, near, quarters, true, step), horizontalAlignment = Alignment.CenterHorizontally) {
            NorthstarText(said, style = Northstar.type.mono.copy(fontSize = 52.sp, lineHeight = 60.sp, letterSpacing = (-.04).em), maxLines = 1)
            Spacer(
                Modifier.fillMaxWidth()
                    .slides(true, inset = 4.dp) { step((it * DAY / QUARTER).roundToInt()) }
                    .horizon(sky = false) { way.value },
            )
            Row(Modifier.fillMaxWidth().offset(y = (-8).dp), Arrangement.SpaceBetween) {
                listOf("00", "12", "24").forEach { NorthstarText(it, style = Northstar.type.mono.copy(fontSize = 11.sp, lineHeight = 16.sp), color = colors.textTertiary) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            Word(lessLabel, { onTimeChange(time.minusMinutes(5)) })
            Word(moreLabel, { onTimeChange(time.plusMinutes(5)) })
        }
    }
}
