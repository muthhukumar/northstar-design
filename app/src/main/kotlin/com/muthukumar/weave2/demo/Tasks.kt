package com.muthukumar.weave2.demo

import androidx.compose.runtime.Composable
import com.muthukumar.weave2.WeaveSwipe
import com.muthukumar.weave2.WeaveSwipeRow

/** The two swipes every task has: what is done most, and putting it off. */
@Composable
fun TaskSwipes(task: Task, onDoneChange: (Boolean) -> Unit, row: @Composable () -> Unit) {
    val day = if (task.day == Tomorrow) Today else Tomorrow
    WeaveSwipeRow(
        right = WeaveSwipe(if (task.done) "Not done" else "Done") { onDoneChange(!task.done) },
        left = WeaveSwipe(dayTitle(day)) { Demo.move(task, day) },
        enabled = !task.trashed && Demo.picked == null && !Demo.notices.holds(task.id),
        content = row,
    )
}
