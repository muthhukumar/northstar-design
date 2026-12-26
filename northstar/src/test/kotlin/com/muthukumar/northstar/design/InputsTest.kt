package com.muthukumar.northstar.design

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "en-rGB-w400dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class InputsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.of(2026, 12, 24)

    private fun show(content: @Composable () -> Unit) = rule.setContent { NorthstarTheme { content() } }

    /** A slow drag with nothing left over: the finger stops before it lifts. */
    private fun SemanticsNodeInteraction.drag(from: TouchInjectionScope.() -> Offset, x: Float) = performTouchInput {
        down(from())
        repeat(20) { moveBy(Offset(x.dp.toPx() / 20, 0f)) }
        advanceEventTime(200)
        up()
    }

    private fun SemanticsNodeInteraction.says(text: String) = assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text))

    // ---- search

    @Test
    fun theBestMatchComesFirst() {
        val tasks = listOf("Fix the shed", "Read more", "Send the rent receipt", "Reply", "Career talk")
        assertEquals(listOf("Read more", "Reply", "Send the rent receipt", "Career talk"), northstarBestMatches(tasks, " RE ", { it }))
        assertEquals(listOf("Fix the shed"), northstarBestMatches(tasks, "home", { it }, { if (it.startsWith("Fix")) "Home" else "Work" }))
        assertEquals(emptyList<String>(), northstarBestMatches(tasks, "  ", { it }))
        assertEquals("a word's start before an earlier middle", 7, bestAt("career rent", "re"))
    }

    @Test
    fun searchStacksFromTheThumbAndOpensTheBest() {
        val state = TextFieldState()
        var opened = ""
        var open by mutableStateOf(true)
        show {
            Box(Modifier.fillMaxSize()) {
                val found = northstarBestMatches(listOf("Send the rent", "Read more"), state.text.toString(), { it })
                NorthstarSearch(open, { open = false }, state, found.map { NorthstarSearchResult(it) { opened = it } }, "Search tasks", "Type a word")
            }
        }
        val field = rule.onNode(hasSetTextAction())
        field.assertIsFocused()
        rule.onNodeWithText("Type a word").assertExists()
        field.performTextInput("zz")
        rule.onNodeWithText("Nothing matches “zz”.").assertExists()
        rule.onNodeWithContentDescription("Clear").performClick()
        assertEquals("", state.text.toString())

        field.performTextInput("re")
        val best = rule.onNodeWithText("Read more").assertHeightIsAtLeast(48.dp).getUnclippedBoundsInRoot()
        assertTrue("the best match is the lowest", best.top >= rule.onNodeWithText("Send the rent").getUnclippedBoundsInRoot().bottom)
        field.performImeAction()
        assertEquals("Read more", opened)

        rule.onNodeWithContentDescription("Clear").performClick()
        rule.onNodeWithContentDescription("Close").performClick()
        rule.waitForIdle()
        assertFalse(open)
        rule.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun closingSearchLeavesTheFocusToWhatItOpened() {
        var open by mutableStateOf(true)
        show {
            Box(Modifier.fillMaxSize()) {
                val next = remember { FocusRequester() }
                if (!open) {
                    NorthstarTextField(remember { TextFieldState() }, "Title", Modifier.testTag("next").focusRequester(next))
                    LaunchedEffect(Unit) { next.requestFocus() }
                }
                NorthstarSearch(open, {}, remember { TextFieldState() }, emptyList(), "Search tasks", "Type a word")
            }
        }
        open = false
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).assertIsFocused()
    }

    // ---- amounts

    @Test
    fun aStepperFollowsTheFingerAndStopsAtItsEnds() {
        var days by mutableStateOf(3)
        val seen = mutableListOf<Int>()
        show { NorthstarStepper(days, { days = it; seen += it }, 1..12, "Repeat every", unit = { if (it == 1) "day" else "days" }) }
        val scale = rule.onNodeWithContentDescription("Repeat every").assertHeightIsAtLeast(48.dp).says("3 days")
        scale.drag({ Offset(width * .7f, height - 30f) }, -100f) // two steps and a bit, less the slop
        assertEquals(5, days)
        assertEquals("each step once, in order", listOf(4, 5), seen)
        scale.drag({ Offset(width * .2f, height - 30f) }, 300f)
        assertEquals(1, days)
        scale.says("1 day")
        scale.performTouchInput { click(Offset(width / 2 + 88.dp.toPx(), height - 30f)) }
        assertEquals("a tap goes to the number under it", 3, days)
        scale.performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(11f)) }
        assertEquals(12, days)
    }

    @Test
    fun aStepperOnlyGoesWhereItIsAllowed() {
        show { NorthstarStepper(3, {}, 1..12, "Kept") }
        val kept = rule.onNodeWithContentDescription("Kept")
        kept.drag({ Offset(width * .7f, height - 30f) }, -100f)
        kept.says("3")
    }

    @Test
    fun aSliderMovesInItsOwnSteps() {
        var minutes by mutableStateOf(27)
        show { NorthstarSlider(minutes, { minutes = it }, 5..90 step 5, "Focus for", text = { "$it min" }) }
        val slider = rule.onNodeWithContentDescription("Focus for").says("27 min")
        slider.assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(4f, 0f..17f, 16)))
        slider.performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(4f)) }
        assertEquals("from between two steps to the nearest", 25, minutes)
        slider.drag({ Offset(width / 2f, height - 20f) }, 400f)
        assertEquals(90, minutes)
        slider.performTouchInput { click(Offset(0f, height - 20f)) }
        assertEquals(5, minutes)
    }

    @Test
    fun whatIsOffDoesNotMove() {
        var moved = false
        show { NorthstarSlider(25, { moved = true }, 5..90 step 5, "Focus for", enabled = false) }
        rule.onNodeWithContentDescription("Focus for").assertIsNotEnabled().performTouchInput { click(Offset(0f, height - 20f)) }
        assertFalse(moved)
    }

    // ---- date and time

    @Test
    fun aDayIsPickedFromTheWeek() {
        var date by mutableStateOf<LocalDate?>(today)
        show { NorthstarDatePicker(date, { date = it }, today = today, onNoDate = { date = null }) }
        rule.onNodeWithText("Thursday 24 December").assertExists()
        rule.onNodeWithText("21 Dec to 27 Dec").assertExists()
        rule.onNodeWithContentDescription("Thursday 24 December").assertIsSelected().assertHeightIsAtLeast(48.dp)
        rule.onNodeWithContentDescription("Saturday 26 December").assertIsNotSelected().performClick()
        assertEquals(today.plusDays(2), date)

        // The next week, by hand. The day stays as it was.
        rule.onNodeWithContentDescription("Saturday 26 December").drag({ center }, -120f)
        rule.onNodeWithText("28 Dec to 3 Jan").assertExists()
        assertEquals(today.plusDays(2), date)
        rule.onNodeWithContentDescription("Week before").performClick()
        rule.onNodeWithText("21 Dec to 27 Dec").assertExists()

        // Looked away from, a quick choice of the same day still brings its week back.
        rule.onNodeWithText("Today").performClick()
        rule.onNodeWithContentDescription("Week after").performClick()
        rule.onNodeWithText("Today").performClick()
        rule.onNodeWithText("21 Dec to 27 Dec").assertExists()

        rule.onNodeWithText("Next week").performClick()
        assertEquals(LocalDate.of(2026, 12, 28), date)
        rule.onNodeWithText("28 Dec to 3 Jan").assertExists()
        rule.onNodeWithText("No date").performClick()
        assertEquals(null, date)
        rule.onNodeWithText("21 Dec to 27 Dec").assertExists()
    }

    @Test
    fun aTimeGoesByQuartersAndFives() {
        var time by mutableStateOf(LocalTime.of(23, 58))
        show { NorthstarTimePicker(time, { time = it }, "Time") }
        val arc = rule.onNodeWithContentDescription("Time").says("23:58")
        rule.onNodeWithText("5 min more").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals("on past midnight", LocalTime.of(0, 3), time)
        arc.performTouchInput { click(Offset(width / 2f, height - 50.dp.toPx())) }
        assertEquals(LocalTime.NOON, time)
        rule.onNodeWithText("5 min less").performClick()
        arc.drag({ Offset(width / 2f, height - 50.dp.toPx()) }, 400f)
        assertEquals("the end of the same day", LocalTime.of(23, 45), time)
        arc.performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(0f)) }
        assertEquals(LocalTime.MIDNIGHT, time)
    }

    @Test
    fun pickersFitASmallPhoneWithLargeText() {
        show {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.5f)) {
                Column(Modifier.width(320.dp).testTag("phone")) {
                    NorthstarDatePicker(LocalDate.of(2026, 9, 23), {}, today = today)
                    NorthstarTimePicker(LocalTime.of(22, 45), {}, "Time")
                    NorthstarStepper(30, {}, 1..30, "Repeat every", unit = { "months" })
                }
            }
        }
        for (text in listOf("Wednesday 23 September", "In a month", "5 min more")) {
            val box = rule.onNodeWithText(text).getUnclippedBoundsInRoot()
            assertTrue("$text ends at ${box.right}", box.right <= 320.dp && box.left >= 0.dp)
        }
        val day = rule.onNodeWithContentDescription("Sunday 27 September").getUnclippedBoundsInRoot()
        val under = rule.onNodeWithText("21 Sept to 27 Sept").getUnclippedBoundsInRoot()
        assertTrue("the days end at ${day.bottom}, above ${under.top}", day.bottom <= under.top)
    }

    // ---- password

    @Test
    fun aPasswordIsStrongWhenItIsLong() {
        fun hint(text: String) = northstarStrength(text).also { assertEquals(it.enough, it.progress == 1f) }.hint
        assertEquals("At least 10 characters", hint(""))
        assertEquals("3 more characters", hint("monsoon"))
        assertEquals("1 more character", hint("monsoon42"))
        assertEquals("Add a number or a capital, or 2 more letters", hint("monsoonsky"))
        assertEquals("Add a number or a capital, or 1 more letter", hint("monsoonskyx"))
        assertEquals("Strong enough", hint("monsoonsky4"))
        assertEquals("Strong enough", hint("monsoonskyxy"))
    }

    @Test
    fun aPasswordHidesUntilAskedFor() {
        val state = TextFieldState("monsoon")
        show { NorthstarPasswordField(state, "New password", strength = ::northstarStrength) }
        // The dots are drawn, and what is read out is masked, wherever Compose says it is hidden.
        fun hidden() = rule.onNode(hasSetTextAction()).fetchSemanticsNode().config.first { it.key.name == "IsPasswordObfuscated" }.value
        rule.onNodeWithText("3 more characters").assertExists()
        assertEquals(true, hidden())
        rule.onNodeWithText("Show").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(false, hidden())
        rule.onNodeWithText("Hide").performClick()
        assertEquals(true, hidden())
        rule.runOnIdle { state.setTextAndPlaceCursorAtEnd("monsoonsky42") }
        rule.onNodeWithText("Strong enough").assertExists()
    }

    // ---- ring, banner, error page

    @Test
    fun aRingSaysHowFar() {
        show {
            Column {
                NorthstarRing(.6f, "Focus, 10 minutes left", title = "10:00", detail = "left of 25")
                NorthstarRow("Home", value = "5", progress = .25f) {}
            }
        }
        rule.onNodeWithContentDescription("Focus, 10 minutes left")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(.6f, 0f..1f)))
        rule.onNodeWithText("Home").says("25%")
    }

    @Test
    fun aBannerStaysUntilItIsNoLongerTrue() {
        var offline by mutableStateOf(true)
        show { NorthstarBanner(offline, "Offline", "Changes are saved here.", action = "Try again") { offline = false } }
        rule.onNodeWithText("Try again").assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithText("Changes are saved here.").assertDoesNotExist()
    }

    @Test
    fun anErrorPageTriesOnceAtATime() {
        var tries = 0
        var working by mutableStateOf(false)
        rule.mainClock.autoAdvance = false // its button never rests while it works
        show { NorthstarErrorPage("Your tasks didn’t load", "Nothing is lost.", "Try again", { tries++; working = true }, working = working) }
        rule.onNodeWithText("Try again").performClick()
        rule.mainClock.advanceTimeBy(300)
        rule.onNodeWithText("Try again").performClick()
        assertEquals(1, tries)
    }

    // ---- swipe

    @Test
    fun aSwipeActsOnlyWhenItGoesFarEnough() {
        val done = mutableListOf<String>()
        show {
            NorthstarSwipeRow(right = NorthstarSwipe("Done") { done += "done" }, left = NorthstarSwipe("Tomorrow") { done += "tomorrow" }) {
                NorthstarTimelineRow("Pay rent", "09:30", false, {}, Modifier.testTag("row"), onClick = { done += "open" })
            }
        }
        val row = rule.onNodeWithTag("row")
        val rest = row.getUnclippedBoundsInRoot()
        row.drag({ center }, 80f)
        assertEquals("not far enough", emptyList<String>(), done)
        assertEquals("and it goes back", rest, row.getUnclippedBoundsInRoot())
        row.drag({ center }, 160f)
        row.drag({ center }, -170f)
        assertEquals(listOf("done", "tomorrow"), done)
        assertEquals(rest, row.getUnclippedBoundsInRoot())
    }

    @Test
    fun aSwipeCanBeTakenBack() {
        var done = 0
        show { NorthstarSwipeRow(right = NorthstarSwipe("Done") { done++ }) { NorthstarRow("Pay rent", Modifier.testTag("row")) {} } }
        val row = rule.onNodeWithTag("row")
        row.performTouchInput {
            down(center)
            repeat(20) { moveBy(Offset(10.dp.toPx(), 0f)) }
            repeat(20) { moveBy(Offset(-9.dp.toPx(), 0f)) }
            up()
        }
        assertEquals("pulled back before letting go", 0, done)
        val rest = row.getUnclippedBoundsInRoot()
        row.performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(-20.dp.toPx(), 0f)) }
        }
        assertEquals("nothing that way", rest, row.getUnclippedBoundsInRoot())
        row.performTouchInput { up() }
        assertEquals(0, done)
    }

    @Test
    fun aScreenReaderGetsTheSwipesByName() {
        val done = mutableListOf<String>()
        show {
            Column {
                NorthstarSwipeRow(right = NorthstarSwipe("Done") { done += "done" }, left = NorthstarSwipe("Tomorrow") { done += "tomorrow" }) {
                    NorthstarTimelineRow("Pay rent", "09:30", false, {}, onClick = {}, actions = listOf(NorthstarMenuItem("Edit") { done += "edit" }))
                }
                NorthstarSwipeRow(right = NorthstarSwipe("Done") {}) { NorthstarRow("Travel", value = "3") {} }
                NorthstarSwipeRow(right = NorthstarSwipe("Done") {}) { NorthstarTimelineRow("Read only", "10:00", false, {}) }
                NorthstarSwipeRow(right = NorthstarSwipe("Done") {}, enabled = false) { NorthstarRow("Off") {} }
            }
        }
        fun actions(title: String) = rule.onNodeWithText(title).fetchSemanticsNode().config.getOrElse(SemanticsActions.CustomActions) { emptyList() }
        assertEquals(listOf("Done", "Tomorrow", "Edit"), actions("Pay rent").map { it.label })
        actions("Pay rent").forEach { assertTrue(it.action()) }
        assertEquals(listOf("done", "tomorrow", "edit"), done)
        assertEquals(listOf("Done"), actions("Travel").map { it.label })
        assertEquals("a row that opens nothing can still be swiped", listOf("Done"), actions("Read only").map { it.label })
        assertEquals(emptyList<String>(), actions("Off").map { it.label })
    }

    @Test
    fun aBlankCanHoldMoreThanOneThing() {
        show {
            NorthstarSentence("Remind me {day}.", mapOf("day" to NorthstarBlank("today", "") { NorthstarText("One"); NorthstarText("Two") }), "day", {})
        }
        assertTrue(rule.onNodeWithText("Two").getUnclippedBoundsInRoot().top >= rule.onNodeWithText("One").getUnclippedBoundsInRoot().bottom)
        rule.onRoot().assertExists()
    }
}
