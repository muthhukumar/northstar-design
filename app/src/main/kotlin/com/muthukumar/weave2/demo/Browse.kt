package com.muthukumar.weave2.demo

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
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
import com.muthukumar.weave2.WeaveIcons
import com.muthukumar.weave2.WeaveLinePlace
import com.muthukumar.weave2.WeaveMenuButton
import com.muthukumar.weave2.WeaveMenuItem
import com.muthukumar.weave2.WeavePage
import com.muthukumar.weave2.WeaveRow
import com.muthukumar.weave2.WeaveSectionHeader
import com.muthukumar.weave2.WeaveTimelineRow
import com.muthukumar.weave2.weaveIcon
import com.muthukumar.weave2.weaveItem
import java.time.LocalDate

private val Bin = weaveIcon("M3 6h18M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6M8 6V4a2 2 0 012-2h4a2 2 0 012 2v2")
private const val TRASH = "Trash"

/** What is not for today, by how far off it is. */
private enum class Later(val title: String, val holds: (LocalDate?) -> Boolean) {
    Tomorrow("Tomorrow", { it == com.muthukumar.weave2.demo.Tomorrow }),
    After("After that", { it != null && it > com.muthukumar.weave2.demo.Tomorrow }),
    None("No date", { it == null }),
}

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
    WeavePage(
        "Browse", contentPadding = covered,
        actions = {
            Spacer(Modifier.weight(1f))
            WeaveIconButton(WeaveIcons.Search, "Search", { Demo.searching = true })
        },
    ) {
        rows(
            "Areas",
            Demo.tasks.filter { !it.trashed }.groupBy { it.area }.map { (area, all) -> Shelf(area, all.count { !it.done }, (all.count { it.done } / all.size.toFloat()).takeIf { it > 0f }) },
            open,
        )
        rows("Later", Later.entries.map { later -> Shelf(later.title, live.count { later.holds(it.day) }) }, open)
        rows("Put away", listOf(Shelf("Done", Demo.tasks.count { it.done && !it.trashed }), Shelf(TRASH, Demo.tasks.count { it.trashed })), open)
    }
}

/** One row of Browse. [done] is how far an area has come: an empty ring would look like a check to tick. */
private class Shelf(val name: String, val count: Int, val done: Float? = null)

private fun LazyListScope.rows(title: String, rows: List<Shelf>, open: (String) -> Unit) {
    item(key = title) { WeaveSectionHeader(title, Modifier.padding(horizontal = Weave.space.page).padding(top = Weave.space.s)) }
    itemsIndexed(rows, key = { _, row -> "$title ${row.name}" }) { _, row ->
        WeaveRow(row.name, Modifier.padding(horizontal = Weave.space.page), value = "${row.count}", progress = row.done) { open(row.name) }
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
                        WeaveMenuItem("Move all to today") { Demo.changeAll(name, tasks, "moved to today") { it.copy(day = Today) } },
                        WeaveMenuItem("Move all to tomorrow") { Demo.changeAll(name, tasks, "moved to tomorrow") { it.copy(day = Tomorrow) } },
                        WeaveMenuItem("Move all to Trash", danger = true) { Demo.changeAll(name, tasks, "moved to Trash") { it.copy(trashed = true) } },
                    ),
                    enabled = tasks.isNotEmpty(),
                )
            }
        },
    ) {
        itemsIndexed(tasks, key = { _, it -> it.id }) { i, task ->
            val mark = { done: Boolean -> Demo.update(task.id) { it.copy(done = done) } }
            Box(Modifier.weaveItem(this)) {
                TaskSwipes(task, mark) {
                    WeaveTimelineRow(
                        task.title, timeTitle(task.time), task.done, mark, Modifier.padding(end = Weave.space.page),
                        detail = if (task.day == Today) task.area else "${task.area}  ·  ${dayTitle(task.day)}",
                        priority = task.priority, place = WeaveLinePlace.of(i, tasks.size),
                        actions = Demo.actionsFor(task), open = open == task.id, onOpenChange = { open = if (it) task.id else null },
                    )
                }
            }
        }
        if (tasks.isEmpty()) item(key = "empty") { WeaveEmptyState("Nothing here", "What you put here will wait for you.", Modifier.padding(horizontal = Weave.space.page)) }
    }
}
