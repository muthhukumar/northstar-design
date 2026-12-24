package com.muthukumar.weave2.demo

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave2.Weave
import com.muthukumar.weave2.WeaveEmptyState
import com.muthukumar.weave2.WeaveIconButton
import com.muthukumar.weave2.WeaveLinePlace
import com.muthukumar.weave2.WeaveMenuButton
import com.muthukumar.weave2.WeaveMenuItem
import com.muthukumar.weave2.WeavePage
import com.muthukumar.weave2.WeaveRow
import com.muthukumar.weave2.WeaveSectionHeader
import com.muthukumar.weave2.WeaveTimelineRow
import com.muthukumar.weave2.weaveIcon

private val Bin = weaveIcon("M3 6h18M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6M8 6V4a2 2 0 012-2h4a2 2 0 012 2v2")
private const val TRASH = "Trash"

/** Every area and every day, and the page each one opens. */
@Composable
fun Browse(covered: PaddingValues) {
    var place by rememberSaveable { mutableStateOf<String?>(null) }
    val pages = rememberSaveableStateHolder()
    BackHandler(place != null) { place = null }
    AnimatedContent(place, transitionSpec = { fadeIn(Weave.motion.fade()) togetherWith fadeOut(Weave.motion.fade()) }, label = "page") { here ->
        pages.SaveableStateProvider(here ?: "") { if (here == null) Index(covered) { place = it } else Place(here, covered) { place = null } }
    }
}

@Composable
private fun Index(covered: PaddingValues, open: (String) -> Unit) {
    val live = Demo.tasks.filter { !it.trashed && !it.done }
    WeavePage("Browse", contentPadding = covered) {
        rows("Areas", Demo.tasks.map { it.area }.distinct().map { area -> area to live.count { it.area == area } }, open)
        rows("Later", Day.entries.drop(1).map { day -> day.title to live.count { it.day == day } }, open)
        rows("Put away", listOf("Done" to Demo.tasks.count { it.done && !it.trashed }, TRASH to Demo.tasks.count { it.trashed }), open)
    }
}

private fun LazyListScope.rows(title: String, rows: List<Pair<String, Int>>, open: (String) -> Unit) {
    item(key = title) { WeaveSectionHeader(title, Modifier.padding(horizontal = Weave.space.page).padding(top = Weave.space.s)) }
    itemsIndexed(rows, key = { _, row -> "$title ${row.first}" }) { _, (name, count) ->
        WeaveRow(name, Modifier.padding(horizontal = Weave.space.page), value = "$count") { open(name) }
    }
}

@Composable
private fun Place(name: String, covered: PaddingValues, back: () -> Unit) {
    val tasks = Demo.tasks.filter { task ->
        when (name) {
            TRASH -> task.trashed
            "Done" -> task.done && !task.trashed
            else -> !task.trashed && (task.area == name || task.day.title == name)
        }
    }
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    WeavePage(
        name, onBack = back, contentPadding = covered,
        actions = {
            if (name == TRASH) {
                WeaveIconButton(Bin, "Empty Trash", { Demo.emptying = true }, enabled = tasks.isNotEmpty())
            } else {
                WeaveMenuButton(
                    Demo.menu, "More for $name",
                    listOf(
                        WeaveMenuItem("Mark all done") { Demo.changeAll(name, tasks, "done") { it.copy(done = true) } },
                        WeaveMenuItem("Move all to today") { Demo.changeAll(name, tasks, "moved to today") { it.copy(day = Day.Today) } },
                        WeaveMenuItem("Move all to tomorrow") { Demo.changeAll(name, tasks, "moved to tomorrow") { it.copy(day = Day.Tomorrow) } },
                        WeaveMenuItem("Move all to Trash", danger = true) { Demo.changeAll(name, tasks, "moved to Trash") { it.copy(trashed = true) } },
                    ),
                    enabled = tasks.isNotEmpty(),
                )
            }
        },
    ) {
        itemsIndexed(tasks, key = { _, it -> it.id }) { i, task ->
            WeaveTimelineRow(
                task.title, task.time, task.done, { done -> Demo.update(task.id) { it.copy(done = done) } },
                Modifier.animateItem().padding(end = Weave.space.page),
                detail = if (task.day == Day.Today) task.area else "${task.area}  ·  ${task.day.title}",
                priority = task.priority, place = WeaveLinePlace.of(i, tasks.size),
                actions = Demo.actionsFor(task), open = open == task.id, onOpenChange = { open = if (it) task.id else null },
            )
        }
        if (tasks.isEmpty()) item(key = "empty") { WeaveEmptyState("Nothing here", "What you put here will wait for you.", Modifier.padding(horizontal = Weave.space.page)) }
    }
}
