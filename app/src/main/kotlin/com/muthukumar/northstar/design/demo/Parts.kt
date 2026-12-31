package com.muthukumar.northstar.design.demo

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextRange
import com.muthukumar.northstar.design.Northstar
import com.muthukumar.northstar.design.NorthstarAnswer
import com.muthukumar.northstar.design.NorthstarAnswerBar
import com.muthukumar.northstar.design.NorthstarBanner
import com.muthukumar.northstar.design.NorthstarButton
import com.muthukumar.northstar.design.NorthstarButtonKind
import com.muthukumar.northstar.design.NorthstarCheck
import com.muthukumar.northstar.design.NorthstarEmptyState
import com.muthukumar.northstar.design.NorthstarFarDatePicker
import com.muthukumar.northstar.design.NorthstarFigureHeading
import com.muthukumar.northstar.design.NorthstarFigureStar
import com.muthukumar.northstar.design.NorthstarFilterTag
import com.muthukumar.northstar.design.NorthstarFork
import com.muthukumar.northstar.design.NorthstarHorizon
import com.muthukumar.northstar.design.NorthstarHue
import com.muthukumar.northstar.design.NorthstarHuePicker
import com.muthukumar.northstar.design.NorthstarIconButton
import com.muthukumar.northstar.design.NorthstarIcons
import com.muthukumar.northstar.design.NorthstarInlineField
import com.muthukumar.northstar.design.NorthstarLinePlace
import com.muthukumar.northstar.design.NorthstarLoadingRows
import com.muthukumar.northstar.design.NorthstarMenuItem
import com.muthukumar.northstar.design.NorthstarPasswordField
import com.muthukumar.northstar.design.NorthstarPlaces
import com.muthukumar.northstar.design.NorthstarPriority
import com.muthukumar.northstar.design.NorthstarProse
import com.muthukumar.northstar.design.NorthstarRing
import com.muthukumar.northstar.design.NorthstarRow
import com.muthukumar.northstar.design.NorthstarSaid
import com.muthukumar.northstar.design.NorthstarSectionHeader
import com.muthukumar.northstar.design.NorthstarSlider
import com.muthukumar.northstar.design.NorthstarStepper
import com.muthukumar.northstar.design.NorthstarStop
import com.muthukumar.northstar.design.NorthstarStopKind
import com.muthukumar.northstar.design.NorthstarSwitchRow
import com.muthukumar.northstar.design.NorthstarText
import com.muthukumar.northstar.design.NorthstarTextField
import com.muthukumar.northstar.design.NorthstarViewSwitcher
import com.muthukumar.northstar.design.NorthstarWeekdays
import com.muthukumar.northstar.design.NorthstarWord
import com.muthukumar.northstar.design.hue
import com.muthukumar.northstar.design.northstarIcon
import com.muthukumar.northstar.design.northstarStrength
import java.time.DayOfWeek
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Flag = northstarIcon("M4 22V4a1 1 0 011-1h13l-3 5 3 5H4")
private val Bell = northstarIcon("M10.3 21a2 2 0 003.4 0M3.3 15.3A1 1 0 004 17h16a1 1 0 00.7-1.7C19.4 14 18 12.5 18 8A6 6 0 006 8c0 4.5-1.4 6-2.7 7.3Z")

/** Every component in every state, and the switches for the whole app's look. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Parts(covered: PaddingValues) {
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(covered).padding(horizontal = Northstar.space.page),
    ) {
        NorthstarText("Parts", Modifier.padding(top = Northstar.space.xl), Northstar.type.display)

        Part("Look") {
            val dark = Demo.dark ?: isSystemInDarkTheme()
            NorthstarSwitchRow("Dark", dark, { Demo.dark = it }, detail = "True black")
            NorthstarSwitchRow("Less motion", Demo.still, { Demo.still = it }, detail = "Nothing travels; light still fades")
            NorthstarSwitchRow("Off and not available", false, {}, enabled = false)
        }
        Part("Places on a horizon") {
            var at by rememberSaveable { mutableIntStateOf(1) }
            NorthstarPlaces(listOf("Before", "Packing", "Move day", "After"), at, { at = it })
            var far by rememberSaveable { mutableIntStateOf(3) }
            NorthstarPlaces(listOf("Ideas", "Sketch", "Waiting for the client", "Build", "Check", "Ship", "Celebrate"), far, { far = it }, Modifier.padding(top = Northstar.space.l))
        }
        Part("Weekdays") {
            var days by remember { mutableStateOf(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)) }
            NorthstarWeekdays(days, { days = it })
        }
        Part("In words") {
            var day by rememberSaveable { mutableStateOf("Today") }
            var asked by remember { mutableStateOf(false) }
            NorthstarProse(
                "{day} at {time}, in {place}. Repeats {repeat}. Due {due}.",
                mapOf(
                    "day" to NorthstarSaid(day) { asked = !asked }, "time" to NorthstarSaid("09:30") {}, "place" to NorthstarSaid("Home") {},
                    "repeat" to NorthstarSaid("every month") {}, "due" to NorthstarSaid("2 days ago", alert = true) {},
                ),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Northstar.space.l)) {
                NorthstarWord("a reminder", {})
                NorthstarWord("a deadline", {})
                NorthstarWord("not now", {}, enabled = false)
            }
            Box(Modifier.fillMaxWidth()) {
                NorthstarAnswerBar(asked, { asked = false }, "When") {
                    for (name in listOf("Today", "Tomorrow", "This evening", "Saturday", "Someday")) NorthstarAnswer(name, name == day, { day = name; asked = false })
                }
            }
        }
        Part("Text in place") {
            val title = rememberTextFieldState("Send the rent receipt tomorrow")
            NorthstarInlineField(title, "Title", style = Northstar.type.title, lit = listOf(TextRange(22, 30)))
            NorthstarInlineField(rememberTextFieldState(), "Step", placeholder = "Add a step")
            NorthstarInlineField(rememberTextFieldState("Download the receipt"), "Step", struck = true)
        }
        Part("A project’s colour") {
            var hue by remember { mutableStateOf(NorthstarHue.Crimson) }
            NorthstarRow("Move flat", value = "5 of 12", progress = 5 / 12f, color = Northstar.colors.hue(hue)) {}
            NorthstarHuePicker(hue, { hue = it })
        }
        Wide("One by one") {
            NorthstarStop("Look up trains to Madurai", kind = NorthstarStopKind.Star, place = NorthstarLinePlace.First, detail = "Before the sixth, two seats")
            NorthstarFork(listOf(NorthstarMenuItem("Today") {}, NorthstarMenuItem("Tomorrow") {}), strong = true)
            NorthstarFork(listOf(NorthstarMenuItem("Another day") {}, NorthstarMenuItem("Someday") {}), strong = true)
            NorthstarFork(listOf(NorthstarMenuItem("Move to a project") {}))
            NorthstarFork(listOf(NorthstarMenuItem("Trash", danger = true) {}))
            NorthstarStop("Birthday gift for Appa")
            NorthstarStop("Read the insurance letter", place = NorthstarLinePlace.Last)
        }
        Wide("Only what’s there") {
            NorthstarFarDatePicker(
                Today.plusDays(4), {}, mapOf(Today to listOf("Send the rent receipt", "Book the movers"), Today.plusDays(1) to listOf("Measure the kitchen"), Today.plusDays(12) to listOf("Collect the keys")),
                today = Today, months = 2,
            )
        }
        Part("Button") {
            var working by remember { mutableStateOf(false) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Northstar.space.m), verticalArrangement = Arrangement.spacedBy(Northstar.space.m)) {
                NorthstarButton("Plan my day", { working = true; scope.launch { delay(2400); working = false } }, working = working)
                NorthstarButton("Not now", {}, kind = NorthstarButtonKind.Quiet)
                NorthstarButton("Empty Trash", {}, kind = NorthstarButtonKind.Danger)
                NorthstarButton("Offline", {}, kind = NorthstarButtonKind.Quiet, enabled = false)
            }
        }
        Part("Icon button") {
            var on by remember { mutableStateOf(true) }
            Row {
                NorthstarIconButton(Flag, "Flag", { on = !on }, selected = on)
                NorthstarIconButton(Bell, "Reminders, 1 new", {}, hasNew = true)
                NorthstarIconButton(NorthstarIcons.More, "More", {})
                NorthstarIconButton(NorthstarIcons.Close, "Not available", {}, enabled = false)
            }
        }
        Part("Section header") {
            NorthstarSectionHeader("Now", now = true, count = "5")
            NorthstarSectionHeader("From earlier", action = "Move to today")
        }
        Part("Plain row") {
            NorthstarRow("Morning reminder", value = "09:00") {}
            NorthstarRow("Shared with the people who live here and anyone they invite", value = "4 people") {}
            NorthstarRow("Not available", value = "Off", enabled = false) {}
            NorthstarRow("Version", value = "2.0")
        }
        Part("Check") {
            Row {
                NorthstarPriority.entries.forEach { priority ->
                    var on by remember { mutableStateOf(false) }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        NorthstarCheck(on, { on = it }, "${priority.name} priority", priority = priority)
                        NorthstarText(priority.name, style = Northstar.type.small, color = Northstar.colors.textSecondary)
                    }
                }
            }
        }
        Part("View switcher") {
            var view by rememberSaveable { mutableIntStateOf(0) }
            NorthstarViewSwitcher(listOf("List", "Board", "Calendar", "Timeline"), view, { view = it })
        }
        Part("Filters") {
            var on by remember { mutableStateOf(setOf("Home", "Health")) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Northstar.space.s)) {
                listOf("Home", "Work", "Health", "Family", "Travel", "Errands", "Learning").forEach { name ->
                    NorthstarFilterTag(name, name in on, { on = if (it) on + name else on - name })
                }
            }
        }
        Part("Text field") {
            val title = rememberTextFieldState("Send the rent receipt")
            val notes = rememberTextFieldState()
            val email = rememberTextFieldState("you@example")
            Column(verticalArrangement = Arrangement.spacedBy(Northstar.space.l)) {
                NorthstarTextField(title, "Title")
                NorthstarTextField(notes, "Notes", placeholder = "Add a note", lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 5))
                NorthstarTextField(email, "Email", error = if (email.text.endsWith(".com")) null else "Add the ending, such as .com")
                NorthstarTextField(rememberTextFieldState("Set by your school"), "Account", enabled = false)
            }
        }
        Part("Password") {
            Column(verticalArrangement = Arrangement.spacedBy(Northstar.space.l)) {
                NorthstarPasswordField(rememberTextFieldState("monsoon"), "New password", strength = ::northstarStrength)
                NorthstarPasswordField(rememberTextFieldState("monsoon42"), "Password", error = "That isn’t the password for this account")
            }
        }
        Part("Focus: slider and ring") {
            var length by rememberSaveable { mutableIntStateOf(25) }
            var gone by rememberSaveable { mutableIntStateOf(15) }
            NorthstarSlider(length, { length = it; gone = gone.coerceAtMost(it) }, 5..90 step 5, "Focus for", text = { "$it min" })
            val left = length - gone
            NorthstarRing(
                gone / length.toFloat(), "Focus, $left minutes left", Modifier.padding(vertical = Northstar.space.l).align(Alignment.CenterHorizontally),
                title = if (left == 0) "Done" else "$left:00", detail = if (left == 0) "$length minutes" else "left of $length",
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Northstar.space.m)) {
                NorthstarButton("5 min back", { gone = (gone - 5).coerceAtLeast(0) }, kind = NorthstarButtonKind.Quiet, enabled = gone > 0)
                NorthstarButton("5 min on", { gone = (gone + 5).coerceAtMost(length) }, kind = NorthstarButtonKind.Quiet, enabled = left > 0)
            }
        }
        Part("Stepper") {
            var days by rememberSaveable { mutableIntStateOf(3) }
            NorthstarStepper(days, { days = it }, 1..12, "Repeat every", unit = { if (it == 1) "day" else "days" })
        }
        Part("Trouble") {
            NorthstarSwitchRow("Offline", Demo.offline, { Demo.offline = it }, detail = "Shows a banner on Today")
            NorthstarSwitchRow("Today won’t load", Demo.broken, { Demo.broken = it }, detail = "Shows its error page")
            var stopped by rememberSaveable { mutableStateOf(true) }
            NorthstarBanner(stopped, "Sync stopped", "Your password changed. Sign in to go on.", action = "Sign in", serious = true) { stopped = false }
        }
        Part("Progress") {
            var done by rememberSaveable { mutableIntStateOf(3) }
            NorthstarHorizon(done / 8f, "$done of 8 done")
            Row(horizontalArrangement = Arrangement.spacedBy(Northstar.space.m)) {
                NorthstarButton("Complete one", { done = (done + 1).coerceAtMost(8) }, kind = NorthstarButtonKind.Quiet)
                NorthstarButton("Undo one", { done = (done - 1).coerceAtLeast(0) }, kind = NorthstarButtonKind.Quiet)
            }
        }
        Part("A day as a figure") {
            var tasks by rememberSaveable { mutableIntStateOf(8) }
            var done by rememberSaveable { mutableIntStateOf(3) }
            val stars = List(tasks) { NorthstarFigureStar(it, if (tasks == 1) .5f else it / (tasks - 1f), it < done) }
            NorthstarFigureHeading("Today", stars, overline = "Wednesday 30 September", detail = if (done == tasks) "All $tasks done" else "$done of $tasks done")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Northstar.space.m)) {
                NorthstarButton("Finish one", { done = (done + 1).coerceAtMost(tasks) }, kind = NorthstarButtonKind.Quiet)
                NorthstarButton("Take one back", { done = (done - 1).coerceAtLeast(0) }, kind = NorthstarButtonKind.Quiet)
                NorthstarButton("2, 8 or 16 tasks", { tasks = when (tasks) { 2 -> 8; 8 -> 16; else -> 2 }; done = done.coerceAtMost(tasks) }, kind = NorthstarButtonKind.Quiet)
            }
        }
        Part("Loading") { NorthstarLoadingRows("Loading your day", rows = 4) }
        Part("Notice") {
            NorthstarText("In a list, the row itself becomes the notice. With no row to change, it floats.", style = Northstar.type.small, color = Northstar.colors.textSecondary)
            NorthstarButton("Delete something", { Demo.notices.show("Reply to the school", "Moved to Trash", "Undo") {} }, kind = NorthstarButtonKind.Quiet)
        }
        Part("Empty state") {
            NorthstarEmptyState("All clear for today", "8 done. Tomorrow has 3 waiting.") { NorthstarButton("See tomorrow", {}, kind = NorthstarButtonKind.Quiet) }
        }
    }
}

@Composable
private fun Part(name: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(top = Northstar.space.xxl, bottom = Northstar.space.xs)) {
        NorthstarText(name.uppercase(), Modifier.padding(bottom = Northstar.space.m), Northstar.type.overline, Northstar.colors.textTertiary)
        content()
    }
}

/** For what reaches the sides of the screen. */
@Composable
private fun Wide(name: String, content: @Composable ColumnScope.() -> Unit) = Part(name) {
    val side = Northstar.space.page
    Column(
        Modifier.layout { it, box ->
            val out = side.roundToPx()
            val laid = it.measure(box.copy(minWidth = box.maxWidth + 2 * out, maxWidth = box.maxWidth + 2 * out))
            layout(box.maxWidth, laid.height) { laid.place(-out, 0) }
        },
        content = content,
    )
}
