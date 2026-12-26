package com.muthukumar.northstar.design

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.SnapSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What Northstar's features are made of: places, words, branches and days. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "en-rGB-w400dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FeaturesTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.of(2026, 12, 25)

    private fun show(font: Float = 1f, content: @Composable () -> Unit) = rule.setContent {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, font)) { NorthstarTheme { content() } }
    }

    @After
    fun moveAgain() {
        NorthstarMotion.reduced = false
    }

    // ---- places

    @Test
    fun placesAreTappedOrSlidTo() {
        var at by mutableIntStateOf(1)
        show { NorthstarPlaces(listOf("Before", "Packing", "Move day"), at, { at = it }, Modifier.testTag("sky")) }
        rule.onNodeWithText("Packing").assertIsSelected().assertHeightIsAtLeast(48.dp)
        rule.onNodeWithText("Move day").performClick()
        assertEquals(2, at)
        fun slide(x: Float) = rule.onNodeWithTag("sky").performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(x.dp.toPx() / 10, 0f)) }
            up()
        }
        slide(120f)
        assertEquals("a slide to the right goes back", 1, at)
        slide(20f)
        assertEquals("a small one stays", 1, at)
        slide(-120f)
        slide(-120f)
        assertEquals("nothing past the last", 2, at)
    }

    @Test
    fun theChosenOneOfManyPlacesIsWhole() {
        var at by mutableIntStateOf(0)
        val names = List(9) { "Stage ${it + 1}" }
        show(font = 1.5f) { Box(Modifier.width(320.dp)) { NorthstarPlaces(names, at, { at = it }) } }
        for (i in listOf(0, 4, 8)) {
            at = i
            rule.waitForIdle()
            val box = rule.onNodeWithText(names[i]).getUnclippedBoundsInRoot()
            assertTrue("$i: $box", box.left >= (-1).dp && box.right <= 321.dp)
        }
    }

    @Test
    fun aLongWordInAPlaceGetsSmallerAndIsNotBroken() {
        show { Box(Modifier.width(320.dp)) { NorthstarPlaces(listOf("Waiting for the photographer", "B", "C", "D", "E"), 0, {}) } }
        val texts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        val node = rule.onNodeWithText("Waiting for the photographer", useUnmergedTree = true).fetchSemanticsNode()
        assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action!!(texts))
        val layout = texts.first()
        for (line in 0 until layout.lineCount - 1) assertEquals(' ', layout.layoutInput.text[layout.getLineEnd(line) - 1])
    }

    @Test
    fun weekdaysLightUpFromTheReadersFirstDay() {
        var days by mutableStateOf(setOf(DayOfWeek.MONDAY))
        show { NorthstarWeekdays(days, { days = it }, firstDay = DayOfWeek.SUNDAY) }
        rule.onNodeWithContentDescription("Monday").assertIsOn().assertHeightIsAtLeast(48.dp)
        rule.onNodeWithContentDescription("Wednesday").assertIsOff().performClick()
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), days)
        rule.onNodeWithContentDescription("Monday").performClick()
        assertEquals(setOf(DayOfWeek.WEDNESDAY), days)
        assertTrue(rule.onNodeWithContentDescription("Sunday").getUnclippedBoundsInRoot().left < rule.onNodeWithContentDescription("Monday").getUnclippedBoundsInRoot().left)
    }

    @Test
    fun questionsMoveOnWhenAnswered() {
        var at by mutableIntStateOf(0)
        val said = mutableListOf<String>()
        show {
            NorthstarQuestions(
                listOf(
                    NorthstarQuestion("When") { NorthstarAnswer("Tomorrow", false, { said += "Tomorrow"; at = 1 }) },
                    NorthstarQuestion("Where") { NorthstarAnswer("Home", true, { said += "Home" }) },
                ),
                at, { at = it },
            )
        }
        rule.onNodeWithText("Tomorrow").assertIsNotSelected().assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithText("Home").assertIsSelected().performClick()
        assertEquals(listOf("Tomorrow", "Home"), said)
        rule.onNodeWithText("When").performClick()
        rule.onNodeWithText("Tomorrow").assertExists()
    }

    // ---- words

    @Test
    fun aWordOfTheProseIsPressedAndItsAnswersRise() {
        var asked by mutableStateOf(false)
        var day by mutableStateOf("Today")
        show {
            Box(Modifier.fillMaxSize()) {
                NorthstarProse("{day}, in {place}.", mapOf("day" to NorthstarSaid(day) { asked = true }, "place" to NorthstarSaid("Home") {}))
                NorthstarAnswerBar(asked, { asked = false }, "When", Modifier.align(Alignment.BottomCenter)) {
                    NorthstarAnswer("Tomorrow", false, { day = "Tomorrow"; asked = false })
                }
            }
        }
        fun press() {
            rule.onNodeWithText("$day, in Home.").performFirstLinkClick { (it.item as? LinkAnnotation.Clickable)?.tag == "day" }
        }
        rule.onNodeWithText("Tomorrow").assertDoesNotExist()
        press()
        rule.onNodeWithText("Tomorrow").assertExists()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("Tomorrow").assertDoesNotExist()
        assertEquals("Back only closes it", "Today", day)
        press()
        rule.onNodeWithText("Tomorrow").performClick()
        rule.onNodeWithText("Tomorrow, in Home.").assertExists()
        assertFalse(asked)
    }

    @Test
    fun aTitleStaysOneParagraphAndItsWordsLightUp() {
        val state = TextFieldState()
        var lit by mutableStateOf(emptyList<TextRange>())
        var done = 0
        show { NorthstarInlineField(state, "Title", placeholder = "What needs doing?", lit = lit, onKeyboardAction = { done++ }) }
        rule.onNodeWithText("What needs doing?", useUnmergedTree = true).assertDoesNotExist() // said once, by the field
        val field = rule.onNode(hasSetTextAction()).assertHeightIsAtLeast(48.dp)
        field.assert(SemanticsMatcher.expectValue(SemanticsProperties.HintText, "Title, What needs doing?"))
        field.performTextInput("Pay rent \ntomorrow\n")
        assertEquals("Pay rent tomorrow", state.text.toString())
        lit = listOf(TextRange(9, 17), TextRange(40, 50)) // one of them is for text that is gone already
        rule.waitForIdle()
        field.performImeAction()
        assertEquals(1, done)
        assertEquals("the look never changes the text", "Pay rent tomorrow", state.text.toString())
    }

    @Test
    fun aNoteKeepsItsLines() {
        val state = TextFieldState()
        show { NorthstarInlineField(state, "Notes", breaks = true) }
        rule.onNode(hasSetTextAction()).performTextInput("One\nTwo")
        assertEquals("One\nTwo", state.text.toString())
    }

    @Test
    fun aFullSheetCanEndInTwoWays() {
        val done = mutableListOf<String>()
        var can by mutableStateOf(false)
        show {
            NorthstarFullSheet(true, {}, "New task", "Create", { done += "create" }, actionEnabled = can, other = "Save and new", onOther = { done += "new" }, foot = { NorthstarText("Foot") }) {}
        }
        rule.onNodeWithText("Foot").assertExists()
        rule.onNodeWithText("Save and new").assertIsNotEnabled()
        can = true
        rule.onNodeWithText("Save and new").assertIsEnabled().performClick()
        rule.onNodeWithText("Create").performClick()
        assertEquals(listOf("new", "create"), done)
    }

    // ---- branches

    @Test
    fun aStopOpensItsBranchesAndTellsAScreenReader() {
        var open by mutableStateOf(false)
        var went = ""
        show {
            Column {
                NorthstarStop("Inbox", kind = NorthstarStopKind.Star, place = NorthstarLinePlace.First, value = "5 to sort") { went = "Inbox" }
                NorthstarStop("Home", kind = NorthstarStopKind.Main, open = open) { open = !open }
                if (open) NorthstarBranch("Move flat", { went = "Move flat" }, value = "5 of 12", progress = 5 / 12f, color = Northstar.colors.hue(NorthstarHue.Crimson))
                NorthstarStop("Read later", place = NorthstarLinePlace.Last)
            }
        }
        fun has(action: androidx.compose.ui.semantics.SemanticsPropertyKey<*>) = SemanticsMatcher.keyIsDefined(action)
        rule.onNodeWithText("Home").assertHeightIsAtLeast(48.dp).assert(has(SemanticsActions.Expand)).performClick()
        rule.onNodeWithText("Home").assert(has(SemanticsActions.Collapse))
        rule.onNodeWithText("Move flat").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "42%")).performClick()
        assertEquals("Move flat", went)
        rule.onNodeWithText("Inbox").performClick()
        assertEquals("Inbox", went)
        assertFalse("nowhere to go", SemanticsActions.OnClick in rule.onNodeWithText("Read later").fetchSemanticsNode().config)
    }

    @Test
    fun aForkHasRoomForEachAnswer() {
        val done = mutableListOf<String>()
        show(font = 1.5f) {
            Column(Modifier.width(320.dp)) {
                NorthstarFork(listOf(NorthstarMenuItem("Another day") { done += "day" }, NorthstarMenuItem("Someday") { done += "someday" }), strong = true)
                NorthstarFork(listOf(NorthstarMenuItem("Trash", danger = true) { done += "trash" }), last = true)
            }
        }
        for (name in listOf("Another day", "Someday", "Trash")) rule.onNodeWithText(name).assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(listOf("day", "someday", "trash"), done)
    }

    @Test
    fun aRowWithoutTimesStandsAtTheEdgeAndItsRingIsNotReadOut() {
        show {
            Column {
                NorthstarTimelineRow("Pay rent", "09:30", false, {})
                NorthstarTimelineRow("Pack books", null, false, {}, detail = "Move flat", progress = .4f, color = Northstar.colors.hue(NorthstarHue.Teal))
            }
        }
        val timed = rule.onNodeWithContentDescription("Pay rent").getUnclippedBoundsInRoot()
        val bare = rule.onNodeWithContentDescription("Pack books").getUnclippedBoundsInRoot()
        assertEquals("the check stands on the page's margin", 32f, ((bare.left + bare.right) / 2).value, 1f)
        assertTrue(timed.left > bare.left)
        rule.onNodeWithText("Move flat", substring = true).assertExists()
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).assertDoesNotExist()
    }

    // ---- days

    private fun said(parts: List<NorthstarAgendaPart>) = parts.joinToString(" ") {
        when (it) {
            is NorthstarAgendaPart.Month -> it.month.toString()
            is NorthstarAgendaPart.Day -> "${it.date.dayOfMonth}"
            is NorthstarAgendaPart.Free -> "(${it.from.dayOfMonth}-${it.to.dayOfMonth}: ${it.days})"
        }
    }

    @Test
    fun anAgendaIsBusyDaysAndTheStretchesBetweenThem() {
        val busy = setOf(today, today.plusDays(1), today.plusDays(4), LocalDate.of(2027, 1, 31), today.minusDays(3))
        assertEquals("2026-12 25 26 (27-28: 2) 29 (30-31: 2) 2027-01 (1-30: 30) 31 2027-02 (1-3: 3)", said(northstarAgenda(today, LocalDate.of(2027, 2, 3), busy)))
        assertEquals("2026-12 (25-25: 1)", said(northstarAgenda(today, today, emptySet())))
        assertEquals("", said(northstarAgenda(today, today.minusDays(1), emptySet())))
    }

    @Test
    fun aFreeStretchOpensIntoItsDays() {
        var picked: LocalDate? = null
        show { NorthstarFreeDays(LocalDate.of(2027, 1, 6), LocalDate.of(2027, 1, 16), { picked = it }) }
        rule.onNodeWithContentDescription("Thursday 7 January").assertDoesNotExist()
        rule.onNodeWithText("11 free days").assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithContentDescription("Tuesday 5 January").assertDoesNotExist()
        rule.onNodeWithContentDescription("Thursday 7 January").assertHeightIsAtLeast(44.dp).performClick()
        assertEquals(LocalDate.of(2027, 1, 7), picked)
    }

    @Test
    fun aSingleFreeDayIsPickedAtOnce() {
        var picked: LocalDate? = null
        val day = LocalDate.of(2027, 1, 6)
        show { NorthstarFreeDays(day, day, { picked = it }) }
        rule.onNodeWithText("Wed 6 is free").performClick()
        assertEquals(day, picked)
    }

    @Test
    @Config(qualifiers = "en-rUS-w400dp-h800dp")
    fun aDayStartsWithItsWeekdayInAmericaToo() {
        val day = LocalDate.of(2027, 1, 6)
        show { NorthstarFreeDays(day, day, {}) }
        rule.onNodeWithText("Wed 6 is free").assertExists()
    }

    @Test
    fun aProjectsRingStaysWithItsNameAtTheEndOfALine() {
        var wide by mutableStateOf(320.dp)
        show { Box(Modifier.width(wide)) { NorthstarTimelineRow("Pack", null, false, {}, alert = "2 days ago", detail = "Move flat  ·  #calls", progress = .4f) } }
        for (dp in 320 downTo 160 step 4) {
            rule.runOnIdle { wide = dp.dp }
            val found = mutableListOf<TextLayoutResult>()
            rule.onNodeWithText("Move flat", substring = true, useUnmergedTree = true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(found)) }
            val text = found.single()
            val name = text.layoutInput.text.text.indexOf("Move")
            assertEquals("at $dp dp", text.getLineForOffset(name), text.getLineForOffset(name - 2))
        }
    }

    @Test
    fun aFarDayIsPickedByWhatIsAroundIt() {
        var date by mutableStateOf<LocalDate?>(null)
        val busy = mapOf(LocalDate.of(2027, 3, 12) to listOf("Wedding", "Buy flowers", "Iron the shirt"))
        show { Column(Modifier.verticalScroll(rememberScrollState())) { NorthstarFarDatePicker(date, { date = it }, busy, today = today, months = 4) } }
        rule.onNodeWithText("February 2027").assertExists()
        rule.onNodeWithText("Wedding\nBuy flowers\n+1").performScrollTo().assertIsNotSelected().performClick()
        assertEquals(LocalDate.of(2027, 3, 12), date)
        rule.onNodeWithText("Wedding\nBuy flowers\n+1").assertIsSelected()
        rule.onNodeWithText("19 free days").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Saturday 20 March").performScrollTo().performClick()
        assertEquals(LocalDate.of(2027, 3, 20), date)
        rule.onNodeWithText("Nothing planned").assertIsSelected()
        assertEquals(YearMonth.of(2027, 3), YearMonth.from(date))
    }

    // ---- colour and motion

    @Test
    fun aHueIsPickedByItsName() {
        var hue by mutableStateOf<NorthstarHue?>(NorthstarHue.Crimson)
        show { NorthstarHuePicker(hue, { hue = it }) }
        rule.onNodeWithText("Crimson").assertIsSelected()
        rule.onNodeWithText("Graphite").assertIsNotSelected().assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(NorthstarHue.Graphite, hue)
    }

    @Test
    fun lessMotionMeansNothingTravels() {
        var less by mutableStateOf(true)
        rule.setContent { NorthstarTheme(reduceMotion = less) { NorthstarLoadingRows("Loading") } }
        rule.waitForIdle()
        assertTrue(NorthstarMotion.gentle<Float>() is SnapSpec && NorthstarMotion.snappy<Float>() is SnapSpec)
        assertFalse("colour and light still fade", NorthstarMotion.fade<Float>() is SnapSpec)
        less = false
        rule.waitForIdle()
        assertFalse(NorthstarMotion.gentle<Float>() is SnapSpec)
    }
}
