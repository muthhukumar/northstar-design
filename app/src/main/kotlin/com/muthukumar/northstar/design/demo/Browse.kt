package com.muthukumar.northstar.design.demo

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.northstar.design.Northstar
import com.muthukumar.northstar.design.NorthstarBranch
import com.muthukumar.northstar.design.NorthstarEmptyState
import com.muthukumar.northstar.design.NorthstarHue
import com.muthukumar.northstar.design.NorthstarIconButton
import com.muthukumar.northstar.design.NorthstarIcons
import com.muthukumar.northstar.design.NorthstarLinePlace
import com.muthukumar.northstar.design.NorthstarMenuButton
import com.muthukumar.northstar.design.NorthstarMenuItem
import com.muthukumar.northstar.design.NorthstarPage
import com.muthukumar.northstar.design.NorthstarStop
import com.muthukumar.northstar.design.NorthstarStopKind
import com.muthukumar.northstar.design.NorthstarTimelineRow
import com.muthukumar.northstar.design.hue
import com.muthukumar.northstar.design.northstarIcon
import com.muthukumar.northstar.design.northstarItem
import java.time.LocalDate

private val Bin = northstarIcon("M3 6h18M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6M8 6V4a2 2 0 012-2h4a2 2 0 012 2v2")
private const val TRASH = "Trash"

/** What is not for today, by how far off it is. */
private enum class Later(val title: String, val holds: (LocalDate?) -> Boolean) {
    Tomorrow("Tomorrow", { it == com.muthukumar.northstar.design.demo.Tomorrow }),
    After("After that", { it != null && it > com.muthukumar.northstar.design.demo.Tomorrow }),
    None("No date", { it == null }),
}

/** Every area and every day, and the page each one opens. */
@Composable
fun Browse(covered: PaddingValues) {
    var place by rememberSaveable { mutableStateOf<String?>(null) }
    val pages = rememberSaveableStateHolder()
    BackHandler(place != null) { place = null }
    AnimatedContent(place, transitionSpec = { fadeIn(Northstar.motion.fade()) togetherWith fadeOut(Northstar.motion.fade()) }, label = "page") { here ->
        pages.SaveableStateProvider(here ?: "") { if (here == null) Index(covered) { place = it } else Place(here, covered) { place = null } }
    }
}

@Composable
private fun Index(covered: PaddingValues, open: (String) -> Unit) {
    val live = Demo.tasks.filter { !it.trashed && !it.done }
    var areas by rememberSaveable { mutableStateOf(true) }
    NorthstarPage(
        "Browse", contentPadding = covered,
        actions = {
            Spacer(Modifier.weight(1f))
            NorthstarIconButton(NorthstarIcons.Search, "Search", { Demo.searching = true })
        },
    ) {
        itemsIndexed(Later.entries, key = { _, it -> it.title }) { i, later ->
            NorthstarStop(
                later.title, Modifier.northstarItem(this), if (i == 0) NorthstarStopKind.Star else NorthstarStopKind.Plain, NorthstarLinePlace.of(i, 9),
                value = "${live.count { later.holds(it.day) }}",
            ) { open(later.title) }
        }
        val all = Demo.tasks.filter { !it.trashed }.groupBy { it.area }.toList()
        item(key = "areas") { NorthstarStop("Areas", Modifier.northstarItem(this), NorthstarStopKind.Main, value = "${all.size}", open = areas) { areas = !areas } }
        if (areas) itemsIndexed(all, key = { _, it -> "area ${it.first}" }) { i, (area, tasks) ->
            val done = tasks.count { it.done }
            NorthstarBranch(
                area, { open(area) }, Modifier.northstarItem(this), value = "$done of ${tasks.size}", progress = done / tasks.size.toFloat(),
                color = Northstar.colors.hue(NorthstarHue.entries[i % NorthstarHue.entries.size]),
            )
        }
        item(key = "done") { NorthstarStop("Done", Modifier.northstarItem(this), value = "${Demo.tasks.count { it.done && !it.trashed }}") { open("Done") } }
        item(key = TRASH) { NorthstarStop(TRASH, Modifier.northstarItem(this), place = NorthstarLinePlace.Last, value = "${Demo.tasks.count { it.trashed }}") { open(TRASH) } }
    }
}

@Composable
private fun Place(name: String, covered: PaddingValues, back: () -> Unit) {
    val tasks = Demo.tasks.filter { task ->
        when (name) {
            TRASH -> task.trashed
            "Done" -> task.done && !task.trashed
            else -> !task.trashed && (task.area == name || Later.entries.any { it.title == name && it.holds(task.day) })
        }
    }
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    NorthstarPage(
        name, onBack = back, contentPadding = covered,
        actions = {
            if (name == TRASH) {
                NorthstarIconButton(Bin, "Empty Trash", { Demo.emptying = true }, enabled = tasks.isNotEmpty())
            } else {
                NorthstarMenuButton(
                    Demo.menu, "More for $name",
                    listOf(
                        NorthstarMenuItem("Mark all done") { Demo.changeAll(name, tasks, "done") { it.copy(done = true) } },
                        NorthstarMenuItem("Move all to today") { Demo.changeAll(name, tasks, "moved to today") { it.copy(day = Today) } },
                        NorthstarMenuItem("Move all to tomorrow") { Demo.changeAll(name, tasks, "moved to tomorrow") { it.copy(day = Tomorrow) } },
                        NorthstarMenuItem("Move all to Trash", danger = true) { Demo.changeAll(name, tasks, "moved to Trash") { it.copy(trashed = true) } },
                    ),
                    enabled = tasks.isNotEmpty(),
                )
            }
        },
    ) {
        itemsIndexed(tasks, key = { _, it -> it.id }) { i, task ->
            val mark = { done: Boolean -> Demo.update(task.id) { it.copy(done = done) } }
            Box(Modifier.northstarItem(this)) {
                TaskSwipes(task, mark) {
                    NorthstarTimelineRow(
                        task.title, timeTitle(task.time), task.done, mark, Modifier.padding(end = Northstar.space.page),
                        detail = if (task.day == Today) task.area else "${task.area}  ·  ${dayTitle(task.day)}",
                        priority = task.priority, place = NorthstarLinePlace.of(i, tasks.size),
                        actions = Demo.actionsFor(task), open = open == task.id, onOpenChange = { open = if (it) task.id else null },
                    )
                }
            }
        }
        if (tasks.isEmpty()) item(key = "empty") { NorthstarEmptyState("Nothing here", "What you put here will wait for you.", Modifier.padding(horizontal = Northstar.space.page)) }
    }
}
