package com.muthukumar.weave2.demo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.muthukumar.weave2.WeaveMenuItem
import com.muthukumar.weave2.WeaveMenuState
import com.muthukumar.weave2.WeaveNoticeState
import com.muthukumar.weave2.WeavePriority

/** Where a task can go. A day after today, or no day at all. */
enum class Day(val title: String, val date: String) {
    Today("Today", "Thu 24"), Tomorrow("Tomorrow", "Fri 25"), NextWeek("Next week", "Mon 28"), None("No date", "")
}

data class Task(
    val id: Int,
    val title: String,
    val time: String,
    val area: String,
    val priority: WeavePriority = WeavePriority.None,
    val repeats: String? = null,
    val day: Day = Day.Today,
    val done: Boolean = false,
    val trashed: Boolean = false,
)

/** The demo's one day, kept while the app runs. */
object Demo {
    /** Null follows the phone. */
    var dark by mutableStateOf<Boolean?>(null)
    val notices = WeaveNoticeState()
    val menu = WeaveMenuState()

    /** What is open over the screen. */
    var adding by mutableStateOf(false)
    var editing by mutableStateOf<Task?>(null)
    var moving by mutableStateOf<Task?>(null)
    var emptying by mutableStateOf(false)

    val tasks = mutableStateListOf<Task>().apply { addAll(day()) }

    fun update(id: Int, change: (Task) -> Task) {
        val i = tasks.indexOfFirst { it.id == id }
        if (i >= 0) tasks[i] = change(tasks[i])
    }

    fun trash(task: Task) {
        update(task.id) { it.copy(trashed = true) }
        notices.show(task.title, "Moved to Trash", "Undo", key = task.id) { update(task.id) { it.copy(trashed = false) } }
    }

    /** What holding a task offers. */
    fun actionsFor(task: Task): List<WeaveMenuItem> = if (task.trashed) {
        listOf(WeaveMenuItem("Put it back") { update(task.id) { it.copy(trashed = false) } })
    } else {
        listOf(
            WeaveMenuItem("Edit") { editing = task },
            WeaveMenuItem("Move to another day") { moving = task },
            WeaveMenuItem("Move to Trash", danger = true) { trash(task) },
        )
    }

    fun move(task: Task, day: Day) {
        if (day == task.day) return
        update(task.id) { it.copy(day = day) }
        notices.show(task.title, if (day == Day.None) "Has no date now" else "Moved to ${day.title.lowercase()}", "Undo", key = task.id) {
            update(task.id) { it.copy(day = task.day) }
        }
    }

    fun add(title: String, day: Day, time: String, repeats: String?) {
        val task = Task((tasks.maxOfOrNull { it.id } ?: 0) + 1, title, time, "Home", repeats = repeats, day = day)
        val before = tasks.indexOfFirst { it.time > time }
        if (before < 0) tasks += task else tasks.add(before, task)
        if (day != Day.Today) notices.show(title, "Added for ${if (day == Day.None) "no date" else day.title.lowercase()}", "Undo") { tasks.remove(task) }
    }

    /** Changes [some] tasks at once, with one Undo for all of them. */
    fun changeAll(place: String, some: List<Task>, message: String, change: (Task) -> Task) {
        val before = some.associateBy { it.id }
        before.keys.forEach { update(it, change) }
        notices.show(place, if (some.size == 1) "1 task $message" else "${some.size} tasks $message", "Undo") {
            before.values.forEach { old -> update(old.id) { old } }
        }
    }

    fun emptyTrash() {
        tasks.removeAll { it.trashed }
    }

    fun reset() {
        notices.dismiss()
        tasks.clear()
        tasks += day()
    }

    private fun day() = listOf(
        Task(1, "Water the plants", "07:10", "Home", repeats = "Every 2 days", done = true),
        Task(2, "Send the rent receipt", "09:30", "Home", WeavePriority.High, "Monthly"),
        Task(3, "Book the train to Madurai", "11:00", "Travel", WeavePriority.Medium),
        Task(4, "Reply to the school", "13:00", "Family", WeavePriority.Low),
        Task(5, "Ask the landlord about the leaking tap in the kitchen and the balcony door", "15:15", "Home", WeavePriority.Medium),
        Task(6, "Pick up the parcel", "17:30", "Errands"),
        Task(7, "Call the clinic", "18:15", "Health", WeavePriority.High),
        Task(8, "Read chapter four", "20:00", "Learning", WeavePriority.Low),
        Task(9, "Plan tomorrow", "21:00", "Home", repeats = "Daily"),
        Task(10, "Renew the library card", "10:00", "Errands", day = Day.Tomorrow),
        Task(11, "Fix the kitchen shelf", "Any", "Home", day = Day.None),
        Task(12, "Old shopping list", "Any", "Errands", trashed = true),
    )
}
