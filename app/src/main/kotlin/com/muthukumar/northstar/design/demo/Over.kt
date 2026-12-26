package com.muthukumar.northstar.design.demo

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
import com.muthukumar.northstar.design.Northstar
import com.muthukumar.northstar.design.NorthstarAnswer
import com.muthukumar.northstar.design.NorthstarBackdrop
import com.muthukumar.northstar.design.NorthstarBlank
import com.muthukumar.northstar.design.NorthstarChoice
import com.muthukumar.northstar.design.NorthstarDatePicker
import com.muthukumar.northstar.design.NorthstarDialog
import com.muthukumar.northstar.design.NorthstarFarDatePicker
import com.muthukumar.northstar.design.NorthstarFullSheet
import com.muthukumar.northstar.design.NorthstarInlineField
import com.muthukumar.northstar.design.NorthstarQuestion
import com.muthukumar.northstar.design.NorthstarQuestions
import com.muthukumar.northstar.design.NorthstarSearch
import com.muthukumar.northstar.design.NorthstarSearchResult
import com.muthukumar.northstar.design.NorthstarSentence
import com.muthukumar.northstar.design.NorthstarSheet
import com.muthukumar.northstar.design.NorthstarStepper
import com.muthukumar.northstar.design.NorthstarTextField
import com.muthukumar.northstar.design.NorthstarTimePicker
import com.muthukumar.northstar.design.NorthstarViewSwitcher
import com.muthukumar.northstar.design.NorthstarWord
import com.muthukumar.northstar.design.northstarBestMatches
import com.muthukumar.northstar.design.northstarQuickDays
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
fun NewTask(backdrop: NorthstarBackdrop) {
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
    NorthstarFullSheet(
        Demo.adding, { Demo.adding = false }, "New task", "Create", { save(false) },
        actionEnabled = what.text.isNotBlank(), backdrop = backdrop, other = "Save and new", onOther = { save(true) },
        foot = {
            NorthstarQuestions(
                listOf(
                    NorthstarQuestion("When") {
                        for (d in northstarQuickDays(Today)) NorthstarAnswer(d.text, d.date == day, { day = d.date; at = 1 })
                        NorthstarAnswer("Another day", false, { picking = true })
                    },
                    NorthstarQuestion("Time") {
                        NorthstarAnswer("Any time", time == null, { time = null; at = 2 })
                        for (h in listOf(9, 13, 18)) NorthstarAnswer(LocalTime.of(h, 0).toString(), time?.hour == h, { time = LocalTime.of(h, 0); at = 2 })
                    },
                    NorthstarQuestion("Where") { for (a in Areas) NorthstarAnswer(a, a == area, { area = a; at = 3 }) },
                    NorthstarQuestion("Repeat") {
                        NorthstarAnswer("Just once", repeats == null, { repeats = null })
                        for (u in Units) NorthstarAnswer("Every $u", repeats?.unit == u, { repeats = Repeat(1, u) })
                    },
                ),
                at, { at = it },
            )
        },
    ) {
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.requestFocus() }
        NorthstarInlineField(
            what, "What needs doing", Modifier.focusRequester(focus), placeholder = "What needs doing?", style = Northstar.type.title.copy(fontSize = 24.sp, lineHeight = 32.sp),
            lit = Understood.findAll(what.text).map { TextRange(it.range.first, it.range.last + 1) }.toList(),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Northstar.space.l)) {
            NorthstarWord(dayTitle(day), { at = 0 }, set = true)
            time?.let { NorthstarWord(it.toString(), { at = 1 }, set = true) }
            NorthstarWord(area, { at = 2 }, set = true)
            repeats?.let { NorthstarWord(it.title, { at = 3 }, set = true) }
        }
    }
    NorthstarSheet(picking, { picking = false }, "Another day") {
        FarOrNear(day) { day = it; picking = false; at = 1 }
    }
}

/** The week, and from there any day of the year. */
@Composable
private fun FarOrNear(day: LocalDate?, choose: (LocalDate?) -> Unit) {
    var far by rememberSaveable { mutableStateOf(false) }
    if (far) {
        val busy = Demo.tasks.filter { it.day != null && !it.trashed && !it.done }.groupBy({ it.day!! }, { it.title })
        NorthstarFarDatePicker(day, choose, busy, today = Today)
    } else {
        NorthstarDatePicker(day, choose, today = Today, onNoDate = { choose(null) }, onFar = { far = true })
    }
}

/** A task that is there already, as one sentence. */
@Composable
fun EditTask(backdrop: NorthstarBackdrop) {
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
    NorthstarFullSheet(
        task != null, { Demo.editing = null }, "Edit task", "Save task",
        {
            val title = what.text.toString().trim()
            task?.let { old -> Demo.update(old.id) { it.copy(title = title, day = day, time = time, repeats = repeats) } }
            Demo.editing = null
        },
        actionEnabled = what.text.isNotBlank(), backdrop = backdrop,
    ) {
        NorthstarSentence(
            "Remind me to {what} {day} at {time}, {repeat}.",
            mapOf(
                "what" to NorthstarBlank(midSentence(what.text.toString()), "do something") {
                    val focus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { focus.requestFocus() }
                    NorthstarTextField(
                        what, "What needs doing", Modifier.focusRequester(focus), placeholder = "Buy stamps",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), onKeyboardAction = { part = "day" },
                    )
                },
                "day" to NorthstarBlank(day?.let(::dayInSentence) ?: "some day", "") { PickDay(day) { day = it } },
                "time" to NorthstarBlank(time?.toString() ?: "any time", "") {
                    Column(Modifier.selectableGroup()) {
                        NorthstarChoice("Any time", time == null, { time = null })
                        NorthstarChoice("At a set time", time != null, { time = time ?: LocalTime.of(9, 0) })
                    }
                    time?.let { NorthstarTimePicker(it, { time = it }, "Time") }
                },
                "repeat" to NorthstarBlank(midSentence(repeats?.title ?: "Just once"), "") {
                    val unit = Units.indexOf(repeats?.unit)
                    NorthstarViewSwitcher(listOf("Once", "Days", "Weeks", "Months"), unit + 1, { repeats = if (it == 0) null else Repeat(repeats?.every ?: 1, Units[it - 1]) })
                    repeats?.let { now ->
                        NorthstarStepper(
                            now.every, { repeats = now.copy(every = it) }, 1..30, "Repeat every", Modifier.padding(top = Northstar.space.l),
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
fun SearchTasks(backdrop: NorthstarBackdrop) {
    val words = rememberTextFieldState()
    val found = northstarBestMatches(Demo.tasks.filter { !it.trashed }, words.text.toString(), { it.title }, { it.area })
    NorthstarSearch(
        Demo.searching, { Demo.searching = false }, words,
        found.map { task ->
            NorthstarSearchResult(task.title, listOf(task.area, dayTitle(task.day), timeTitle(task.time)).filter { it != "Any" }.joinToString("  ·  "), key = task.id) {
                Demo.searching = false
                Demo.editing = task
            }
        },
        label = "Search tasks", hint = "Type a word from the task, or the name of its area.", backdrop = backdrop,
    )
}

/** Another day for a task. */
@Composable
fun MoveTask(backdrop: NorthstarBackdrop) {
    // Kept while the sheet leaves, so it never empties on the way out.
    var task by remember { mutableStateOf(Demo.moving) }
    Demo.moving?.let { task = it }
    NorthstarSheet(Demo.moving != null, { Demo.moving = null }, "Move to", backdrop = backdrop) {
        PickDay(task?.day) { day ->
            Demo.moving = null
            task?.let { Demo.move(it, day) }
        }
    }
}

@Composable
fun EmptyTrash(backdrop: NorthstarBackdrop) {
    var count by remember { mutableStateOf(0) }
    if (Demo.emptying) count = Demo.tasks.count { it.trashed }
    NorthstarDialog(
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
