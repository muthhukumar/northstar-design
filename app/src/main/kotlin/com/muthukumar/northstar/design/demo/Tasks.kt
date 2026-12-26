package com.muthukumar.northstar.design.demo

import androidx.compose.runtime.Composable
import com.muthukumar.northstar.design.NorthstarSwipe
import com.muthukumar.northstar.design.NorthstarSwipeRow

/** The two swipes every task has: what is done most, and putting it off. */
@Composable
fun TaskSwipes(task: Task, onDoneChange: (Boolean) -> Unit, row: @Composable () -> Unit) {
    val day = if (task.day == Tomorrow) Today else Tomorrow
    NorthstarSwipeRow(
        right = NorthstarSwipe(if (task.done) "Not done" else "Done") { onDoneChange(!task.done) },
        left = NorthstarSwipe(dayTitle(day)) { Demo.move(task, day) },
        enabled = !task.trashed && Demo.picked == null && !Demo.notices.holds(task.id),
        content = row,
    )
}
