package com.muthukumar.northstar.design.demo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.muthukumar.northstar.design.NorthstarMenuItem
import com.muthukumar.northstar.design.NorthstarMenuState
import com.muthukumar.northstar.design.NorthstarNoticeState
import com.muthukumar.northstar.design.NorthstarPriority
import java.io.Serializable
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The demo's today. It never changes, so every look at the app starts from the same day. */
val Today: LocalDate = LocalDate.of(2026, 12, 24)
val Tomorrow: LocalDate = Today.plusDays(1)

/** How a day reads in a row or a sentence. */
fun dayTitle(day: LocalDate?): String = when (day) {
    null -> "No date"
    Today -> "Today"
    Tomorrow -> "Tomorrow"
    else -> day.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH))
}

/** "tomorrow", but "Mon 28 Dec". */
fun dayInSentence(day: LocalDate): String = if (day == Today || day == Tomorrow) dayTitle(day).lowercase() else dayTitle(day)

fun timeTitle(time: LocalTime?): String = time?.toString() ?: "Any"

/** How often a task comes back. */
data class Repeat(val every: Int, val unit: String) : Serializable {
    val title get() = if (every == 1) "Every $unit" else "Every $every ${unit}s"
}

data class Task(
    val id: Int,
    val title: String,
    val time: LocalTime?,
    val area: String,
    val priority: NorthstarPriority = NorthstarPriority.None,
    val repeats: Repeat? = null,
    val day: LocalDate? = Today,
    val done: Boolean = false,
    val trashed: Boolean = false,
)

/** "Buy stamps" reads as "buy stamps" inside a sentence. "SIM card" stays as it is. */
fun midSentence(text: String) = if (text.drop(1).firstOrNull()?.isUpperCase() == true) text else text.replaceFirstChar { it.lowercase() }

/** The demo's one day, kept while the app runs. */
object Demo {
    /** Null follows the phone. */
    var dark by mutableStateOf<Boolean?>(null)

    /** Less motion. */
    var still by mutableStateOf(false)
    val notices = NorthstarNoticeState()
    val menu = NorthstarMenuState()

    /** What is open over the screen. */
    var adding by mutableStateOf(false)
    var editing by mutableStateOf<Task?>(null)
    var moving by mutableStateOf<Task?>(null)
    var emptying by mutableStateOf(false)
    var searching by mutableStateOf(false)

    /** Trouble, switched on in Parts to see what Today does with it. */
    var offline by mutableStateOf(false)
    var broken by mutableStateOf(false)

    /** The tasks being picked to change together, or null while none are. */
    var picked by mutableStateOf<Set<Int>?>(null)

    val tasks = mutableStateListOf<Task>().apply { addAll(day()) }

    fun update(id: Int, change: (Task) -> Task) {
        val i = tasks.indexOfFirst { it.id == id }
        if (i >= 0) tasks[i] = change(tasks[i])
    }

    fun trash(task: Task) {
        update(task.id) { it.copy(trashed = true) }
        notices.show(task.title, "Moved to Trash", "Undo", key = task.id) { update(task.id) { it.copy(trashed = false) } }
    }

    /** What holding a task offers. [pick] where several can be picked. */
    fun actionsFor(task: Task, pick: Boolean = false): List<NorthstarMenuItem> = if (task.trashed) {
        listOf(NorthstarMenuItem("Put it back") { update(task.id) { it.copy(trashed = false) } })
    } else {
        listOfNotNull(
            NorthstarMenuItem("Edit") { editing = task },
            NorthstarMenuItem("Move to another day") { moving = task },
            if (pick) NorthstarMenuItem("Select") { picked = setOf(task.id) } else null,
            NorthstarMenuItem("Move to Trash", danger = true) { trash(task) },
        )
    }

    fun move(task: Task, day: LocalDate?) {
        if (day == task.day) return
        update(task.id) { it.copy(day = day) }
        notices.show(task.title, if (day == null) "Has no date now" else "Moved to ${dayInSentence(day)}", "Undo", key = task.id) {
            update(task.id) { it.copy(day = task.day) }
        }
    }

    fun add(title: String, day: LocalDate?, time: LocalTime?, repeats: Repeat?, area: String) {
        val task = Task((tasks.maxOfOrNull { it.id } ?: 0) + 1, title, time, area, repeats = repeats, day = day)
        val before = if (time == null) -1 else tasks.indexOfFirst { it.time == null || it.time > time }
        if (before < 0) tasks += task else tasks.add(before, task)
        if (day != Today) notices.show(title, if (day == null) "Added without a date" else "Added for ${dayInSentence(day)}", "Undo") { tasks.remove(task) }
    }

    /** Changes [some] tasks at once, with one Undo for all of them. */
    fun changeAll(place: String, some: List<Task>, message: String, change: (Task) -> Task) {
        val before = some.associateBy { it.id }
        before.keys.forEach { update(it, change) }
        notices.show(place, if (some.size == 1) "1 task $message" else "${some.size} tasks $message", "Undo") {
            before.values.forEach { old -> update(old.id) { old } }
        }
    }

    fun changePicked(message: String, change: (Task) -> Task) {
        val some = tasks.filter { it.id in picked.orEmpty() }
        picked = null
        if (some.isNotEmpty()) changeAll("Today", some, message, change)
    }

    /** Puts the tasks with these [ids] in this order, in the places they have between them. */
    fun order(ids: List<Int>) {
        val places = tasks.indices.filter { tasks[it].id in ids }
        val moved = ids.map { id -> tasks.first { it.id == id } }
        places.zip(moved).forEach { (place, task) -> tasks[place] = task }
    }

    fun emptyTrash() {
        tasks.removeAll { it.trashed }
    }

    fun reset() {
        notices.dismiss()
        picked = null
        tasks.clear()
        tasks += day()
    }

    private fun day() = listOf(
        Task(1, "Water the plants", LocalTime.of(7, 10), "Home", repeats = Repeat(2, "day"), done = true),
        Task(2, "Send the rent receipt", LocalTime.of(9, 30), "Home", NorthstarPriority.High, Repeat(1, "month")),
        Task(3, "Book the train to Madurai", LocalTime.of(11, 0), "Travel", NorthstarPriority.Medium),
        Task(4, "Reply to the school", LocalTime.of(13, 0), "Family", NorthstarPriority.Low),
        Task(5, "Ask the landlord about the leaking tap in the kitchen and the balcony door", LocalTime.of(15, 15), "Home", NorthstarPriority.Medium),
        Task(6, "Pick up the parcel", LocalTime.of(17, 30), "Errands"),
        Task(7, "Call the clinic", LocalTime.of(18, 15), "Health", NorthstarPriority.High),
        Task(8, "Read chapter four", LocalTime.of(20, 0), "Learning", NorthstarPriority.Low),
        Task(9, "Plan tomorrow", LocalTime.of(21, 0), "Home", repeats = Repeat(1, "day")),
        Task(10, "Renew the library card", LocalTime.of(10, 0), "Errands", day = Tomorrow),
        Task(13, "Pay the electricity bill", LocalTime.of(9, 0), "Home", NorthstarPriority.High, day = Today.plusDays(7)),
        Task(11, "Fix the kitchen shelf", null, "Home", day = null),
        Task(12, "Old shopping list", null, "Errands", trashed = true),
    )
}
