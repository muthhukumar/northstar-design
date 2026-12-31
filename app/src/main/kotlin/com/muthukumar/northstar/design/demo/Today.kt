package com.muthukumar.northstar.design.demo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.northstar.design.Northstar
import com.muthukumar.northstar.design.NorthstarBanner
import com.muthukumar.northstar.design.NorthstarButton
import com.muthukumar.northstar.design.NorthstarButtonKind
import com.muthukumar.northstar.design.NorthstarEmptyState
import com.muthukumar.northstar.design.NorthstarErrorPage
import com.muthukumar.northstar.design.NorthstarFigureHeading
import com.muthukumar.northstar.design.NorthstarFigureStar
import com.muthukumar.northstar.design.NorthstarFilterTag
import com.muthukumar.northstar.design.NorthstarIconButton
import com.muthukumar.northstar.design.NorthstarIcons
import com.muthukumar.northstar.design.NorthstarLinePlace
import com.muthukumar.northstar.design.NorthstarNoticeSlot
import com.muthukumar.northstar.design.NorthstarOrderRow
import com.muthukumar.northstar.design.NorthstarPage
import com.muthukumar.northstar.design.NorthstarSectionHeader
import com.muthukumar.northstar.design.NorthstarText
import com.muthukumar.northstar.design.NorthstarTimelineRow
import com.muthukumar.northstar.design.NorthstarViewSwitcher
import com.muthukumar.northstar.design.northstarItem
import com.muthukumar.northstar.design.rememberNorthstarOrder
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** How long a finished task stays in To do, so a mistaken tap can be taken back. */
private const val HOLD = 1_200L

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayPage(covered: PaddingValues) {
    val page = Northstar.space.page
    val scope = rememberCoroutineScope()
    var view by rememberSaveable { mutableIntStateOf(0) }
    var areas by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    var held by remember { mutableStateOf(emptySet<Int>()) }

    val list = rememberLazyListState()
    val order = rememberNorthstarOrder(list)

    val live = Demo.tasks.filter { !it.trashed && it.day == Today }
    val next = live.firstOrNull { !it.done }?.id
    val inOrder = Demo.tasks.filter { task ->
        val inView = when (view) {
            1 -> !task.done || task.id in held
            2 -> task.done
            else -> true
        }
        (Demo.notices.holds(task.id) || (!task.trashed && task.day == Today && inView)) && (areas.isEmpty() || task.area in areas)
    }

    val shown = order.sorted(inOrder) { it.id }
    val ids = shown.map { it.id }

    fun mark(task: Task, done: Boolean) {
        Demo.update(task.id) { it.copy(done = done) }
        if (!done) return
        held = held + task.id
        scope.launch {
            delay(HOLD)
            held = held - task.id
        }
    }
    var trying by remember { mutableStateOf(false) }

    NorthstarPage(
        "Today", state = list, contentPadding = covered,
        heading = {
            val done = live.count { it.done }
            val said = if (live.isEmpty() || Demo.broken) null else if (done == live.size) "All $done done" else "$done of ${live.size} done"
            val stars = if (Demo.broken) emptyList() else live.map { NorthstarFigureStar(it.id, ((it.time?.hour ?: 14) - 7) / 14f, it.done) }
            NorthstarFigureHeading("Today", stars.sortedBy { it.at }, overline = "Thursday 24 December", detail = said)
        },
        actions = {
            Spacer(Modifier.weight(1f))
            NorthstarIconButton(NorthstarIcons.Search, "Search", { Demo.searching = true })
        },
    ) {
        item(key = "offline") {
            NorthstarBanner(Demo.offline, "Offline", "Changes are saved here and sent later.", Modifier.padding(horizontal = page), action = "Try again") { Demo.offline = false }
        }
        if (Demo.broken) {
            item(key = "broken") {
                NorthstarErrorPage(
                    "Your tasks didn’t load", "Nothing is lost. Check your connection.", "Try again",
                    {
                        trying = true
                        scope.launch {
                            delay(1_400)
                            Demo.broken = false
                            trying = false
                        }
                    },
                    Modifier.northstarItem(this).fillParentMaxHeight(.62f), working = trying,
                )
            }
            return@NorthstarPage
        }
        item(key = "views") {
            NorthstarViewSwitcher(listOf("Day", "To do", "Done"), view, { view = it }, Modifier.padding(horizontal = page).padding(top = Northstar.space.l))
            FlowRow(Modifier.padding(horizontal = page, vertical = Northstar.space.s), horizontalArrangement = Arrangement.spacedBy(Northstar.space.s)) {
                Demo.tasks.map { it.area }.distinct().forEach { area ->
                    NorthstarFilterTag(area, area in areas, { areas = if (it) areas + area else areas - area })
                }
            }
        }
        if (shown.isNotEmpty()) {
            item(key = "header") {
                NorthstarSectionHeader("On the line", Modifier.northstarItem(this).padding(horizontal = page), now = view != 2, count = "${shown.size}")
            }
        }
        itemsIndexed(shown, key = { _, it -> it.id }) { i, task ->
            val place = NorthstarLinePlace.of(i, shown.size)
            val picked = Demo.picked
            // The swipe has the whole width, the notice keeps the page's margin.
            NorthstarOrderRow(order, task.id, ids, { new -> Demo.order(new.map { it as Int }) }, enabled = picked == null && !Demo.notices.holds(task.id)) {
                TaskSwipes(task, { mark(task, it) }) {
                    NorthstarNoticeSlot(Demo.notices, task.id, timeTitle(task.time), Modifier.padding(end = page), place) {
                        NorthstarTimelineRow(
                            title = task.title,
                            time = timeTitle(task.time),
                            done = task.done,
                            onDoneChange = { mark(task, it) },
                            detail = listOfNotNull(task.area, task.repeats?.title).joinToString("  ·  "),
                            priority = task.priority,
                            next = task.id == next,
                            place = place,
                            onClick = { if (picked == null) Demo.moving = task else Demo.picked = if (task.id in picked) picked - task.id else picked + task.id },
                            actions = if (picked == null) Demo.actionsFor(task, pick = true) else emptyList(),
                            open = open == task.id,
                            onOpenChange = { open = if (it) task.id else null },
                            selected = picked?.contains(task.id),
                        )
                    }
                }
            }
        }
        if (shown.isEmpty()) {
            item(key = "empty") {
                NorthstarEmptyState(
                    if (areas.isEmpty()) "All clear for today" else "Nothing here for ${areas.joinToString(" or ")}",
                    if (areas.isEmpty()) "Add something, or enjoy the quiet." else "Other areas may still have something.",
                    Modifier.northstarItem(this).padding(horizontal = page),
                ) {
                    if (areas.isEmpty()) {
                        NorthstarButton("Start the day again", { Demo.reset() }, kind = NorthstarButtonKind.Quiet)
                    } else {
                        NorthstarButton("Show every area", { areas = emptyList() }, kind = NorthstarButtonKind.Quiet)
                    }
                }
            }
        }
        item(key = "hint") {
            NorthstarText(
                "Tap a task to move it. Swipe it to finish it or put it off. Hold it for more, or hold and drag to put it somewhere else.",
                Modifier.northstarItem(this).padding(horizontal = page, vertical = Northstar.space.l), Northstar.type.small, Northstar.colors.textTertiary,
            )
        }
    }
}
