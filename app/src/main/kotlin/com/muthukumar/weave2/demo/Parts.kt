package com.muthukumar.weave2.demo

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
import com.muthukumar.weave2.Weave
import com.muthukumar.weave2.WeaveAnswer
import com.muthukumar.weave2.WeaveAnswerBar
import com.muthukumar.weave2.WeaveBanner
import com.muthukumar.weave2.WeaveButton
import com.muthukumar.weave2.WeaveButtonKind
import com.muthukumar.weave2.WeaveCheck
import com.muthukumar.weave2.WeaveEmptyState
import com.muthukumar.weave2.WeaveFarDatePicker
import com.muthukumar.weave2.WeaveFilterTag
import com.muthukumar.weave2.WeaveFork
import com.muthukumar.weave2.WeaveHorizon
import com.muthukumar.weave2.WeaveHue
import com.muthukumar.weave2.WeaveHuePicker
import com.muthukumar.weave2.WeaveIconButton
import com.muthukumar.weave2.WeaveIcons
import com.muthukumar.weave2.WeaveInlineField
import com.muthukumar.weave2.WeaveLinePlace
import com.muthukumar.weave2.WeaveLoadingRows
import com.muthukumar.weave2.WeaveMenuItem
import com.muthukumar.weave2.WeavePasswordField
import com.muthukumar.weave2.WeavePlaces
import com.muthukumar.weave2.WeavePriority
import com.muthukumar.weave2.WeaveProse
import com.muthukumar.weave2.WeaveRing
import com.muthukumar.weave2.WeaveRow
import com.muthukumar.weave2.WeaveSaid
import com.muthukumar.weave2.WeaveSectionHeader
import com.muthukumar.weave2.WeaveSlider
import com.muthukumar.weave2.WeaveStepper
import com.muthukumar.weave2.WeaveStop
import com.muthukumar.weave2.WeaveStopKind
import com.muthukumar.weave2.WeaveSwitchRow
import com.muthukumar.weave2.WeaveText
import com.muthukumar.weave2.WeaveTextField
import com.muthukumar.weave2.WeaveViewSwitcher
import com.muthukumar.weave2.WeaveWeekdays
import com.muthukumar.weave2.WeaveWord
import com.muthukumar.weave2.hue
import com.muthukumar.weave2.weaveIcon
import com.muthukumar.weave2.weaveStrength
import java.time.DayOfWeek
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Flag = weaveIcon("M4 22V4a1 1 0 011-1h13l-3 5 3 5H4")
private val Bell = weaveIcon("M10.3 21a2 2 0 003.4 0M3.3 15.3A1 1 0 004 17h16a1 1 0 00.7-1.7C19.4 14 18 12.5 18 8A6 6 0 006 8c0 4.5-1.4 6-2.7 7.3Z")

/** Every component in every state, and the switches for the whole app's look. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Parts(covered: PaddingValues) {
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(covered).padding(horizontal = Weave.space.page),
    ) {
        WeaveText("Parts", Modifier.padding(top = Weave.space.xl), Weave.type.display)

        Part("Look") {
            val dark = Demo.dark ?: isSystemInDarkTheme()
            WeaveSwitchRow("Dark", dark, { Demo.dark = it }, detail = "True black")
            WeaveSwitchRow("Less motion", Demo.still, { Demo.still = it }, detail = "Nothing travels; light still fades")
            WeaveSwitchRow("Off and not available", false, {}, enabled = false)
        }
        Part("Places on a horizon") {
            var at by rememberSaveable { mutableIntStateOf(1) }
            WeavePlaces(listOf("Before", "Packing", "Move day", "After"), at, { at = it })
            var far by rememberSaveable { mutableIntStateOf(3) }
            WeavePlaces(listOf("Ideas", "Sketch", "Waiting for the client", "Build", "Check", "Ship", "Celebrate"), far, { far = it }, Modifier.padding(top = Weave.space.l))
        }
        Part("Weekdays") {
            var days by remember { mutableStateOf(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)) }
            WeaveWeekdays(days, { days = it })
        }
        Part("In words") {
            var day by rememberSaveable { mutableStateOf("Today") }
            var asked by remember { mutableStateOf(false) }
            WeaveProse(
                "{day} at {time}, in {place}. Repeats {repeat}. Due {due}.",
                mapOf(
                    "day" to WeaveSaid(day) { asked = !asked }, "time" to WeaveSaid("09:30") {}, "place" to WeaveSaid("Home") {},
                    "repeat" to WeaveSaid("every month") {}, "due" to WeaveSaid("2 days ago", alert = true) {},
                ),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Weave.space.l)) {
                WeaveWord("a reminder", {})
                WeaveWord("a deadline", {})
                WeaveWord("not now", {}, enabled = false)
            }
            Box(Modifier.fillMaxWidth()) {
                WeaveAnswerBar(asked, { asked = false }, "When") {
                    for (name in listOf("Today", "Tomorrow", "This evening", "Saturday", "Someday")) WeaveAnswer(name, name == day, { day = name; asked = false })
                }
            }
        }
        Part("Text in place") {
            val title = rememberTextFieldState("Send the rent receipt tomorrow")
            WeaveInlineField(title, "Title", style = Weave.type.title, lit = listOf(TextRange(22, 30)))
            WeaveInlineField(rememberTextFieldState(), "Step", placeholder = "Add a step")
            WeaveInlineField(rememberTextFieldState("Download the receipt"), "Step", struck = true)
        }
        Part("A project’s colour") {
            var hue by remember { mutableStateOf(WeaveHue.Crimson) }
            WeaveRow("Move flat", value = "5 of 12", progress = 5 / 12f, color = Weave.colors.hue(hue)) {}
            WeaveHuePicker(hue, { hue = it })
        }
        Wide("One by one") {
            WeaveStop("Look up trains to Madurai", kind = WeaveStopKind.Star, place = WeaveLinePlace.First, detail = "Before the sixth, two seats")
            WeaveFork(listOf(WeaveMenuItem("Today") {}, WeaveMenuItem("Tomorrow") {}), strong = true)
            WeaveFork(listOf(WeaveMenuItem("Another day") {}, WeaveMenuItem("Someday") {}), strong = true)
            WeaveFork(listOf(WeaveMenuItem("Move to a project") {}))
            WeaveFork(listOf(WeaveMenuItem("Trash", danger = true) {}))
            WeaveStop("Birthday gift for Appa")
            WeaveStop("Read the insurance letter", place = WeaveLinePlace.Last)
        }
        Wide("Only what’s there") {
            WeaveFarDatePicker(
                Today.plusDays(4), {}, mapOf(Today to listOf("Send the rent receipt", "Book the movers"), Today.plusDays(1) to listOf("Measure the kitchen"), Today.plusDays(12) to listOf("Collect the keys")),
                today = Today, months = 2,
            )
        }
        Part("Button") {
            var working by remember { mutableStateOf(false) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Weave.space.m), verticalArrangement = Arrangement.spacedBy(Weave.space.m)) {
                WeaveButton("Plan my day", { working = true; scope.launch { delay(2400); working = false } }, working = working)
                WeaveButton("Not now", {}, kind = WeaveButtonKind.Quiet)
                WeaveButton("Empty Trash", {}, kind = WeaveButtonKind.Danger)
                WeaveButton("Offline", {}, kind = WeaveButtonKind.Quiet, enabled = false)
            }
        }
        Part("Icon button") {
            var on by remember { mutableStateOf(true) }
            Row {
                WeaveIconButton(Flag, "Flag", { on = !on }, selected = on)
                WeaveIconButton(Bell, "Reminders, 1 new", {}, hasNew = true)
                WeaveIconButton(WeaveIcons.More, "More", {})
                WeaveIconButton(WeaveIcons.Close, "Not available", {}, enabled = false)
            }
        }
        Part("Section header") {
            WeaveSectionHeader("Now", now = true, count = "5")
            WeaveSectionHeader("From earlier", action = "Move to today")
        }
        Part("Plain row") {
            WeaveRow("Morning reminder", value = "09:00") {}
            WeaveRow("Shared with the people who live here and anyone they invite", value = "4 people") {}
            WeaveRow("Not available", value = "Off", enabled = false) {}
            WeaveRow("Version", value = "2.0")
        }
        Part("Check") {
            Row {
                WeavePriority.entries.forEach { priority ->
                    var on by remember { mutableStateOf(false) }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        WeaveCheck(on, { on = it }, "${priority.name} priority", priority = priority)
                        WeaveText(priority.name, style = Weave.type.small, color = Weave.colors.textSecondary)
                    }
                }
            }
        }
        Part("View switcher") {
            var view by rememberSaveable { mutableIntStateOf(0) }
            WeaveViewSwitcher(listOf("List", "Board", "Calendar", "Timeline"), view, { view = it })
        }
        Part("Filters") {
            var on by remember { mutableStateOf(setOf("Home", "Health")) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Weave.space.s)) {
                listOf("Home", "Work", "Health", "Family", "Travel", "Errands", "Learning").forEach { name ->
                    WeaveFilterTag(name, name in on, { on = if (it) on + name else on - name })
                }
            }
        }
        Part("Text field") {
            val title = rememberTextFieldState("Send the rent receipt")
            val notes = rememberTextFieldState()
            val email = rememberTextFieldState("you@example")
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.l)) {
                WeaveTextField(title, "Title")
                WeaveTextField(notes, "Notes", placeholder = "Add a note", lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 5))
                WeaveTextField(email, "Email", error = if (email.text.endsWith(".com")) null else "Add the ending, such as .com")
                WeaveTextField(rememberTextFieldState("Set by your school"), "Account", enabled = false)
            }
        }
        Part("Password") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.l)) {
                WeavePasswordField(rememberTextFieldState("monsoon"), "New password", strength = ::weaveStrength)
                WeavePasswordField(rememberTextFieldState("monsoon42"), "Password", error = "That isn’t the password for this account")
            }
        }
        Part("Focus: slider and ring") {
            var length by rememberSaveable { mutableIntStateOf(25) }
            var gone by rememberSaveable { mutableIntStateOf(15) }
            WeaveSlider(length, { length = it; gone = gone.coerceAtMost(it) }, 5..90 step 5, "Focus for", text = { "$it min" })
            val left = length - gone
            WeaveRing(
                gone / length.toFloat(), "Focus, $left minutes left", Modifier.padding(vertical = Weave.space.l).align(Alignment.CenterHorizontally),
                title = if (left == 0) "Done" else "$left:00", detail = if (left == 0) "$length minutes" else "left of $length",
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Weave.space.m)) {
                WeaveButton("5 min back", { gone = (gone - 5).coerceAtLeast(0) }, kind = WeaveButtonKind.Quiet, enabled = gone > 0)
                WeaveButton("5 min on", { gone = (gone + 5).coerceAtMost(length) }, kind = WeaveButtonKind.Quiet, enabled = left > 0)
            }
        }
        Part("Stepper") {
            var days by rememberSaveable { mutableIntStateOf(3) }
            WeaveStepper(days, { days = it }, 1..12, "Repeat every", unit = { if (it == 1) "day" else "days" })
        }
        Part("Trouble") {
            WeaveSwitchRow("Offline", Demo.offline, { Demo.offline = it }, detail = "Shows a banner on Today")
            WeaveSwitchRow("Today won’t load", Demo.broken, { Demo.broken = it }, detail = "Shows its error page")
            var stopped by rememberSaveable { mutableStateOf(true) }
            WeaveBanner(stopped, "Sync stopped", "Your password changed. Sign in to go on.", action = "Sign in", serious = true) { stopped = false }
        }
        Part("Progress") {
            var done by rememberSaveable { mutableIntStateOf(3) }
            WeaveHorizon(done / 8f, "$done of 8 done")
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.m)) {
                WeaveButton("Complete one", { done = (done + 1).coerceAtMost(8) }, kind = WeaveButtonKind.Quiet)
                WeaveButton("Undo one", { done = (done - 1).coerceAtLeast(0) }, kind = WeaveButtonKind.Quiet)
            }
        }
        Part("Loading") { WeaveLoadingRows("Loading your day", rows = 4) }
        Part("Notice") {
            WeaveText("In a list, the row itself becomes the notice. With no row to change, it floats.", style = Weave.type.small, color = Weave.colors.textSecondary)
            WeaveButton("Delete something", { Demo.notices.show("Reply to the school", "Moved to Trash", "Undo") {} }, kind = WeaveButtonKind.Quiet)
        }
        Part("Empty state") {
            WeaveEmptyState("All clear for today", "8 done. Tomorrow has 3 waiting.") { WeaveButton("See tomorrow", {}, kind = WeaveButtonKind.Quiet) }
        }
    }
}

@Composable
private fun Part(name: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(top = Weave.space.xxl, bottom = Weave.space.xs)) {
        WeaveText(name.uppercase(), Modifier.padding(bottom = Weave.space.m), Weave.type.overline, Weave.colors.textTertiary)
        content()
    }
}

/** For what reaches the sides of the screen. */
@Composable
private fun Wide(name: String, content: @Composable ColumnScope.() -> Unit) = Part(name) {
    val side = Weave.space.page
    Column(
        Modifier.layout { it, box ->
            val out = side.roundToPx()
            val laid = it.measure(box.copy(minWidth = box.maxWidth + 2 * out, maxWidth = box.maxWidth + 2 * out))
            layout(box.maxWidth, laid.height) { laid.place(-out, 0) }
        },
        content = content,
    )
}
