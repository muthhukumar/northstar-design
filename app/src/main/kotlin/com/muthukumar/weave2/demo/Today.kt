package com.muthukumar.weave2.demo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.muthukumar.weave2.Weave
import com.muthukumar.weave2.WeaveButton
import com.muthukumar.weave2.WeaveButtonKind
import com.muthukumar.weave2.WeaveEmptyState
import com.muthukumar.weave2.WeaveFilterTag
import com.muthukumar.weave2.WeaveHorizon
import com.muthukumar.weave2.WeaveLinePlace
import com.muthukumar.weave2.WeaveNoticeSlot
import com.muthukumar.weave2.WeavePage
import com.muthukumar.weave2.WeaveSectionHeader
import com.muthukumar.weave2.WeaveText
import com.muthukumar.weave2.WeaveTimelineRow
import com.muthukumar.weave2.WeaveViewSwitcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** How long a finished task stays in To do, so a mistaken tap can be taken back. */
private const val HOLD = 1_200L

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Today(covered: PaddingValues) {
    val page = Weave.space.page
    val scope = rememberCoroutineScope()
    var view by rememberSaveable { mutableIntStateOf(0) }
    var areas by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    var held by remember { mutableStateOf(emptySet<Int>()) }

    val live = Demo.tasks.filter { !it.trashed && it.day == Day.Today }
    val next = live.firstOrNull { !it.done }?.id
    val shown = Demo.tasks.filter { task ->
        val inView = when (view) {
            1 -> !task.done || task.id in held
            2 -> task.done
            else -> true
        }
        (Demo.notices.holds(task.id) || (!task.trashed && task.day == Day.Today && inView)) && (areas.isEmpty() || task.area in areas)
    }

    WeavePage("Today", overline = "Thursday 24 December", contentPadding = covered) {
        item(key = "head") {
            val done = live.count { it.done }
            WeaveHorizon(
                if (live.isEmpty()) 1f else done.toFloat() / live.size,
                "$done of ${live.size} done",
                Modifier.padding(horizontal = page),
            )
            WeaveText("$done of ${live.size} done", Modifier.padding(horizontal = page), Weave.type.small, Weave.colors.textSecondary)
        }
        item(key = "views") {
            WeaveViewSwitcher(listOf("Day", "To do", "Done"), view, { view = it }, Modifier.padding(horizontal = page).padding(top = Weave.space.l))
            FlowRow(Modifier.padding(horizontal = page, vertical = Weave.space.s), horizontalArrangement = Arrangement.spacedBy(Weave.space.s)) {
                Demo.tasks.map { it.area }.distinct().forEach { area ->
                    WeaveFilterTag(area, area in areas, { areas = if (it) areas + area else areas - area })
                }
            }
        }
        if (shown.isNotEmpty()) {
            item(key = "header") {
                WeaveSectionHeader("On the line", Modifier.animateItem().padding(horizontal = page), now = view != 2, count = "${shown.size}")
            }
        }
        itemsIndexed(shown, key = { _, it -> it.id }) { i, task ->
            val place = WeaveLinePlace.of(i, shown.size)
            WeaveNoticeSlot(Demo.notices, task.id, task.time, Modifier.animateItem().padding(end = page), place) {
                WeaveTimelineRow(
                    title = task.title,
                    time = task.time,
                    done = task.done,
                    onDoneChange = { done ->
                        Demo.update(task.id) { it.copy(done = done) }
                        if (done) {
                            held = held + task.id
                            scope.launch {
                                delay(HOLD)
                                held = held - task.id
                            }
                        }
                    },
                    detail = listOfNotNull(task.area, task.repeats).joinToString("  ·  "),
                    priority = task.priority,
                    next = task.id == next,
                    place = place,
                    onClick = { Demo.moving = task },
                    actions = Demo.actionsFor(task),
                    open = open == task.id,
                    onOpenChange = { open = if (it) task.id else null },
                )
            }
        }
        if (shown.isEmpty()) {
            item(key = "empty") {
                WeaveEmptyState(
                    if (areas.isEmpty()) "All clear for today" else "Nothing here for ${areas.joinToString(" or ")}",
                    if (areas.isEmpty()) "Add something, or enjoy the quiet." else "Other areas may still have something.",
                    Modifier.animateItem().padding(horizontal = page),
                ) {
                    if (areas.isEmpty()) {
                        WeaveButton("Start the day again", { Demo.reset() }, kind = WeaveButtonKind.Quiet)
                    } else {
                        WeaveButton("Show every area", { areas = emptyList() }, kind = WeaveButtonKind.Quiet)
                    }
                }
            }
        }
        item(key = "hint") {
            WeaveText(
                "Tap a task to move it. Hold it for more.",
                Modifier.animateItem().padding(horizontal = page, vertical = Weave.space.l), Weave.type.small, Weave.colors.textTertiary,
            )
        }
    }
}
