package com.muthukumar.weave2.demo

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import com.muthukumar.weave2.WeaveBackdrop
import com.muthukumar.weave2.WeaveBlank
import com.muthukumar.weave2.WeaveChoice
import com.muthukumar.weave2.WeaveDialog
import com.muthukumar.weave2.WeaveFullSheet
import com.muthukumar.weave2.WeaveSentence
import com.muthukumar.weave2.WeaveSheet
import com.muthukumar.weave2.WeaveTextField

// Everything that opens over the demo.

private const val ONCE = "Just once"

/** "Buy stamps" reads as "buy stamps" inside a sentence. "SIM card" stays as it is. */
private fun midSentence(text: String) = if (text.drop(1).firstOrNull()?.isUpperCase() == true) text else text.replaceFirstChar { it.lowercase() }

/** A new task, as one sentence. */
@Composable
fun NewTask(backdrop: WeaveBackdrop) {
    val what = rememberTextFieldState()
    var part by rememberSaveable { mutableStateOf<String?>("what") }
    var day by rememberSaveable { mutableStateOf(Day.Today) }
    var time by rememberSaveable { mutableStateOf("Any") }
    var repeats by rememberSaveable { mutableStateOf(ONCE) }
    val task = Demo.editing
    // The words on it stay while it leaves.
    var editing by remember { mutableStateOf(false) }
    if (Demo.adding || task != null) editing = task != null
    // Starts from the task it edits, and from nothing for a new one. A new one that was closed half-way is still there.
    LaunchedEffect(task) {
        if (task == null) return@LaunchedEffect
        what.setTextAndPlaceCursorAtEnd(task.title)
        part = "what"
        day = task.day
        time = task.time
        repeats = task.repeats ?: ONCE
    }
    val clear = {
        what.clearText()
        part = "what"
        day = Day.Today
        time = "Any"
        repeats = ONCE
    }
    WeaveFullSheet(
        Demo.adding || task != null,
        {
            if (task != null) clear()
            Demo.adding = false
            Demo.editing = null
        },
        if (editing) "Edit task" else "New task", "Save task",
        {
            val title = what.text.toString().trim()
            val again = repeats.takeIf { it != ONCE }
            if (task == null) Demo.add(title, day, time, again) else Demo.update(task.id) { it.copy(title = title, day = day, time = time, repeats = again) }
            Demo.adding = false
            Demo.editing = null
            clear()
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
                "day" to WeaveBlank(if (day == Day.None) "some day" else day.title.lowercase(), "") {
                    Choices(Day.entries.map { it.title to it.date }, day.title) { name -> day = Day.entries.first { it.title == name } }
                },
                "time" to WeaveBlank(if (time == "Any") "any time" else time, "") {
                    Choices((listOf("Any" to "", "09:00" to "Morning", "13:00" to "Midday", "18:00" to "Evening") + (time to "Now")).distinctBy { it.first }, time) { time = it }
                },
                "repeat" to WeaveBlank(repeats.lowercase(), "") { Choices(listOf(ONCE, "Every day", "Every week", "Every month", repeats).distinct().map { it to "" }, repeats) { repeats = it } },
            ),
            part, { part = it },
        )
    }
}

@Composable
private fun Choices(all: List<Pair<String, String>>, chosen: String, choose: (String) -> Unit) {
    Column(Modifier.selectableGroup()) {
        all.forEach { (name, detail) -> WeaveChoice(name, name == chosen, { choose(name) }, detail = detail.ifEmpty { null }) }
    }
}

/** Another day for a task. */
@Composable
fun MoveTask(backdrop: WeaveBackdrop) {
    // Kept while the sheet leaves, so it never empties on the way out.
    var task by remember { mutableStateOf(Demo.moving) }
    Demo.moving?.let { task = it }
    WeaveSheet(Demo.moving != null, { Demo.moving = null }, "Move to", backdrop = backdrop) {
        Choices(Day.entries.map { it.title to it.date }, task?.day?.title.orEmpty()) { name ->
            Demo.moving = null
            task?.let { Demo.move(it, Day.entries.first { day -> day.title == name }) }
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
