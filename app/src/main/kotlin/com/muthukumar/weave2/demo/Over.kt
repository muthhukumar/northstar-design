package com.muthukumar.weave2.demo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.sp
import com.muthukumar.weave2.Weave
import com.muthukumar.weave2.WeaveAnswer
import com.muthukumar.weave2.WeaveBackdrop
import com.muthukumar.weave2.WeaveBlank
import com.muthukumar.weave2.WeaveChoice
import com.muthukumar.weave2.WeaveDatePicker
import com.muthukumar.weave2.WeaveDialog
import com.muthukumar.weave2.WeaveFarDatePicker
import com.muthukumar.weave2.WeaveFullSheet
import com.muthukumar.weave2.WeaveInlineField
import com.muthukumar.weave2.WeaveQuestion
import com.muthukumar.weave2.WeaveQuestions
import com.muthukumar.weave2.WeaveSearch
import com.muthukumar.weave2.WeaveSearchResult
import com.muthukumar.weave2.WeaveSentence
import com.muthukumar.weave2.WeaveSheet
import com.muthukumar.weave2.WeaveStepper
import com.muthukumar.weave2.WeaveTextField
import com.muthukumar.weave2.WeaveTimePicker
import com.muthukumar.weave2.WeaveViewSwitcher
import com.muthukumar.weave2.WeaveWord
import com.muthukumar.weave2.weaveBestMatches
import com.muthukumar.weave2.weaveQuickDays
import java.time.LocalDate
import java.time.LocalTime

// Everything that opens over the demo.

private val Units = listOf("day", "week", "month")

/** The words of a title that mean something. */
private val Understood = Regex("today|tomorrow", RegexOption.IGNORE_CASE)
private val Areas = listOf("Home", "Travel", "Family", "Errands")

/** A new task: its title, and then one question at a time. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewTask(backdrop: WeaveBackdrop) {
    val what = rememberTextFieldState()
    var at by rememberSaveable { mutableIntStateOf(0) }
    var day by rememberSaveable { mutableStateOf<LocalDate?>(Today) }
    var time by rememberSaveable { mutableStateOf<LocalTime?>(null) }
    var area by rememberSaveable { mutableStateOf("Home") }
    var repeats by rememberSaveable { mutableStateOf<Repeat?>(null) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val clear = {
        what.clearText()
        at = 0
        day = Today
        time = null
        area = "Home"
        repeats = null
    }
    fun save(more: Boolean) {
        Demo.add(what.text.toString().trim(), day, time, repeats, area)
        clear()
        if (!more) Demo.adding = false
    }
    WeaveFullSheet(
        Demo.adding, { Demo.adding = false }, "New task", "Create", { save(false) },
        actionEnabled = what.text.isNotBlank(), backdrop = backdrop, other = "Save and new", onOther = { save(true) },
        foot = {
            WeaveQuestions(
                listOf(
                    WeaveQuestion("When") {
                        for (d in weaveQuickDays(Today)) WeaveAnswer(d.text, d.date == day, { day = d.date; at = 1 })
                        WeaveAnswer("Another day", false, { picking = true })
                    },
                    WeaveQuestion("Time") {
                        WeaveAnswer("Any time", time == null, { time = null; at = 2 })
                        for (h in listOf(9, 13, 18)) WeaveAnswer(LocalTime.of(h, 0).toString(), time?.hour == h, { time = LocalTime.of(h, 0); at = 2 })
                    },
                    WeaveQuestion("Where") { for (a in Areas) WeaveAnswer(a, a == area, { area = a; at = 3 }) },
                    WeaveQuestion("Repeat") {
                        WeaveAnswer("Just once", repeats == null, { repeats = null })
                        for (u in Units) WeaveAnswer("Every $u", repeats?.unit == u, { repeats = Repeat(1, u) })
                    },
                ),
                at, { at = it },
            )
        },
    ) {
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.requestFocus() }
        WeaveInlineField(
            what, "What needs doing", Modifier.focusRequester(focus), placeholder = "What needs doing?", style = Weave.type.title.copy(fontSize = 24.sp, lineHeight = 32.sp),
            lit = Understood.findAll(what.text).map { TextRange(it.range.first, it.range.last + 1) }.toList(),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Weave.space.l)) {
            WeaveWord(dayTitle(day), { at = 0 }, set = true)
            time?.let { WeaveWord(it.toString(), { at = 1 }, set = true) }
            WeaveWord(area, { at = 2 }, set = true)
            repeats?.let { WeaveWord(it.title, { at = 3 }, set = true) }
        }
    }
    WeaveSheet(picking, { picking = false }, "Another day") {
        FarOrNear(day) { day = it; picking = false; at = 1 }
    }
}

/** The week, and from there any day of the year. */
@Composable
private fun FarOrNear(day: LocalDate?, choose: (LocalDate?) -> Unit) {
    var far by rememberSaveable { mutableStateOf(false) }
    if (far) {
        val busy = Demo.tasks.filter { it.day != null && !it.trashed && !it.done }.groupBy({ it.day!! }, { it.title })
        WeaveFarDatePicker(day, choose, busy, today = Today)
    } else {
        WeaveDatePicker(day, choose, today = Today, onNoDate = { choose(null) }, onFar = { far = true })
    }
}

/** A task that is there already, as one sentence. */
@Composable
fun EditTask(backdrop: WeaveBackdrop) {
    val what = rememberTextFieldState()
    var part by rememberSaveable { mutableStateOf<String?>("what") }
    var day by rememberSaveable { mutableStateOf<LocalDate?>(Today) }
    var time by rememberSaveable { mutableStateOf<LocalTime?>(null) }
    var repeats by rememberSaveable { mutableStateOf<Repeat?>(null) }
    val task = Demo.editing
    LaunchedEffect(task) {
        if (task == null) return@LaunchedEffect
        what.setTextAndPlaceCursorAtEnd(task.title)
        part = "what"
        day = task.day
        time = task.time
        repeats = task.repeats
    }
    WeaveFullSheet(
        task != null, { Demo.editing = null }, "Edit task", "Save task",
        {
            val title = what.text.toString().trim()
            task?.let { old -> Demo.update(old.id) { it.copy(title = title, day = day, time = time, repeats = repeats) } }
            Demo.editing = null
        },
        actionEnabled = what.text.isNotBlank(), backdrop = backdrop,
    ) {
        WeaveSentence(
            "Remind me to {what} {day} at {time}, {repeat}.",
            mapOf(
                "what" to WeaveBlank(midSentence(what.text.toString()), "do something") {
                    val focus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { focus.requestFocus() }
                    WeaveTextField(
                        what, "What needs doing", Modifier.focusRequester(focus), placeholder = "Buy stamps",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), onKeyboardAction = { part = "day" },
                    )
                },
                "day" to WeaveBlank(day?.let(::dayInSentence) ?: "some day", "") { PickDay(day) { day = it } },
                "time" to WeaveBlank(time?.toString() ?: "any time", "") {
                    Column(Modifier.selectableGroup()) {
                        WeaveChoice("Any time", time == null, { time = null })
                        WeaveChoice("At a set time", time != null, { time = time ?: LocalTime.of(9, 0) })
                    }
                    time?.let { WeaveTimePicker(it, { time = it }, "Time") }
                },
                "repeat" to WeaveBlank(midSentence(repeats?.title ?: "Just once"), "") {
                    val unit = Units.indexOf(repeats?.unit)
                    WeaveViewSwitcher(listOf("Once", "Days", "Weeks", "Months"), unit + 1, { repeats = if (it == 0) null else Repeat(repeats?.every ?: 1, Units[it - 1]) })
                    repeats?.let { now ->
                        WeaveStepper(
                            now.every, { repeats = now.copy(every = it) }, 1..30, "Repeat every", Modifier.padding(top = Weave.space.l),
                            unit = { if (it == 1) now.unit else "${now.unit}s" },
                        )
                    }
                },
            ),
            part, { part = it },
        )
    }
}

/** Any day, or none. */
@Composable
private fun PickDay(day: LocalDate?, choose: (LocalDate?) -> Unit) {
    FarOrNear(day, choose)
}

/** Finds a task by its words or its area. The best match opens for editing. */
@Composable
fun SearchTasks(backdrop: WeaveBackdrop) {
    val words = rememberTextFieldState()
    val found = weaveBestMatches(Demo.tasks.filter { !it.trashed }, words.text.toString(), { it.title }, { it.area })
    WeaveSearch(
        Demo.searching, { Demo.searching = false }, words,
        found.map { task ->
            WeaveSearchResult(task.title, listOf(task.area, dayTitle(task.day), timeTitle(task.time)).filter { it != "Any" }.joinToString("  ·  "), key = task.id) {
                Demo.searching = false
                Demo.editing = task
            }
        },
        label = "Search tasks", hint = "Type a word from the task, or the name of its area.", backdrop = backdrop,
    )
}

/** Another day for a task. */
@Composable
fun MoveTask(backdrop: WeaveBackdrop) {
    // Kept while the sheet leaves, so it never empties on the way out.
    var task by remember { mutableStateOf(Demo.moving) }
    Demo.moving?.let { task = it }
    WeaveSheet(Demo.moving != null, { Demo.moving = null }, "Move to", backdrop = backdrop) {
        PickDay(task?.day) { day ->
            Demo.moving = null
            task?.let { Demo.move(it, day) }
        }
    }
}

@Composable
fun EmptyTrash(backdrop: WeaveBackdrop) {
    var count by remember { mutableStateOf(0) }
    if (Demo.emptying) count = Demo.tasks.count { it.trashed }
    WeaveDialog(
        Demo.emptying, { Demo.emptying = false },
        title = if (count == 1) "Delete 1 task for good?" else "Delete $count tasks for good?",
        detail = "This can’t be undone.",
        confirm = "Delete",
        onConfirm = {
            Demo.emptying = false
            Demo.emptyTrash()
        },
        cancel = if (count == 1) "Keep it" else "Keep them",
        danger = true, backdrop = backdrop,
    )
}
