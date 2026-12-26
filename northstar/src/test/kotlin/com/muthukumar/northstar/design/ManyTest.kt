package com.muthukumar.northstar.design

import androidx.activity.ComponentActivity
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Rows as a group: put in order by hand, and picked several at a time. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w400dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ManyTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val tasks = mutableStateListOf<String>()
    private val orders = mutableListOf<List<String>>()
    private var open by mutableStateOf<String?>(null)
    private var taps = 0
    private var swipes = 0
    private val list = LazyListState()

    private fun showTasks(vararg names: String, others: List<String> = emptyList(), more: Int = 0, grip: Boolean = false) {
        tasks += names
        rule.setContent {
            NorthstarTheme {
                val order = rememberNorthstarOrder(list)
                LazyColumn(Modifier.fillMaxSize(), list) {
                    val shown = order.sorted(tasks) { it }
                    items(shown, key = { it }) { task ->
                        NorthstarOrderRow(order, task, shown, { new -> orders += new.map { "$it" }; tasks.clear(); tasks += new.map { "$it" } }, grip = grip) {
                            NorthstarSwipeRow(right = NorthstarSwipe("Done") { swipes++ }) {
                                NorthstarTimelineRow(
                                    task, "", false, {}, onClick = { taps++ }, actions = listOf(NorthstarMenuItem("Delete $task") {}) + List(more) { NorthstarMenuItem("More $it") {} },
                                    open = open == task, onOpenChange = { open = if (it) task else null },
                                )
                            }
                        }
                    }
                    items(others, key = { it }) { NorthstarTimelineRow(it, "", false, {}) }
                }
            }
        }
    }

    /** Holds a row, moves in small steps as a hand does, and lets go. */
    private fun holdAndDrag(name: String, by: TouchInjectionScope.() -> Offset) = rule.onNodeWithText(name).performTouchInput {
        down(Offset(centerX, 20.dp.toPx()))
        advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
        val step = by() / 20f
        repeat(20) { moveBy(step, 16) }
        up()
    }

    private fun top(name: String) = rule.onNodeWithText(name).getUnclippedBoundsInRoot().top

    /** Takes a row by its grip and drags it, with no hold first. */
    private fun dragByGrip(name: String, by: TouchInjectionScope.() -> Offset) = rule.onNodeWithText(name).performTouchInput {
        down(Offset(right - 20.dp.toPx(), 20.dp.toPx()))
        val step = by() / 20f
        repeat(20) { moveBy(step, 16) }
        up()
    }

    @Test
    fun theGripMovesARowAtOnce() {
        showTasks(*Array(30) { "Task $it" }, grip = true)
        dragByGrip("Task 0") { Offset(0f, 120.dp.toPx()) }
        rule.waitForIdle()
        assertEquals(listOf("Task 1", "Task 2", "Task 0", "Task 3"), orders.single().take(4))
        assertEquals("the list stays where it is", 0, list.firstVisibleItemIndex)
        dragByGrip("Task 3") { Offset(0f, 1f) } // a tap on it
        rule.waitForIdle()
        assertEquals("nothing moved, opened or was pressed", 1, orders.size + taps + swipes)
        assertEquals(null, open)
        rule.onNodeWithText("Task 3").performClick()
        assertEquals("beside the grip the row is a row", 1, taps)
    }

    @Test
    fun withoutAGripThatPlaceIsPartOfTheRow() {
        showTasks(*Array(30) { "Task $it" })
        dragByGrip("Task 9") { Offset(0f, -200.dp.toPx()) }
        rule.waitForIdle()
        assertEquals(emptyList<List<String>>(), orders)
        assertTrue("the list scrolled", list.firstVisibleItemIndex > 0)
    }

    @Test
    fun whatIsPickedInAnOrderSaysItsNumber() {
        var rank by mutableStateOf<Int?>(null)
        rule.setContent { NorthstarTheme { NorthstarTimelineRow("Pay rent", null, false, {}, onClick = { rank = if (rank == null) 4 else null }, selected = rank != null, rank = rank) } }
        val said = { number: String -> hasText("Pay rent") and SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, number) }
        rule.onNode(said("4")).assertDoesNotExist()
        rule.onNodeWithText("Pay rent").performClick()
        rule.onNode(said("4")).assertExists()
        rule.onNodeWithText("Pay rent").assertIsOn().performClick().assertIsOff()
        rule.onNode(said("4")).assertDoesNotExist()
    }

    @Test
    fun theLineFoldsWhatIsBehindAndGoesOnAhead() {
        var behind by mutableStateOf(false)
        var more = 0
        rule.setContent {
            NorthstarTheme {
                Column {
                    NorthstarLineBehind("2 done", behind, { behind = it })
                    NorthstarLineAhead("Add from your tasks", { more++ })
                }
            }
        }
        rule.onNode(hasText("2 done") and SemanticsMatcher.keyIsDefined(SemanticsActions.Expand)).performClick()
        assertTrue(behind)
        rule.onNode(hasText("2 done") and SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse)).performClick()
        assertTrue(!behind)
        rule.onNodeWithText("Add from your tasks").performClick()
        assertEquals(1, more)
    }

    @Test
    fun holdingAndDraggingPutsARowSomewhereElse() {
        showTasks("One", "Two", "Three", "Four")
        holdAndDrag("One") { Offset(0f, 120.dp.toPx()) }
        rule.waitForIdle()
        assertEquals(listOf(listOf("Two", "Three", "One", "Four")), orders)
        assertTrue(top("One") > top("Three") && top("One") < top("Four"))
        assertEquals("its actions close as it is picked up", null, open)
        holdAndDrag("Four") { Offset(0f, -600.dp.toPx()) }
        rule.waitForIdle()
        assertEquals("past the top is the top", listOf("Four", "Two", "Three", "One"), orders.last())
        assertEquals(0, taps + swipes)
    }

    @Test
    fun holdingAloneOnlyShowsTheActions() {
        showTasks("One", "Two", "Three")
        rule.onNodeWithText("Two").performTouchInput {
            down(Offset(centerX, 20.dp.toPx()))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveBy(Offset(0f, 2f)) // a hand is never quite still
            up()
        }
        rule.onNodeWithText("Delete Two").assertIsDisplayed()
        assertEquals(emptyList<List<String>>(), orders)
        assertEquals(0, taps + swipes)
    }

    @Test
    fun aRowPutBackWhereItWasIsNoNewOrder() {
        showTasks("One", "Two", "Three")
        rule.onNodeWithText("One").performTouchInput {
            down(Offset(centerX, 20.dp.toPx()))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            repeat(10) { moveBy(Offset(0f, 10.dp.toPx()), 16) }
            repeat(10) { moveBy(Offset(0f, -10.dp.toPx()), 16) }
            up()
        }
        rule.waitForIdle()
        assertEquals(emptyList<List<String>>(), orders)
    }

    @Test
    fun aQuickDragStillScrollsAndASwipeStillSwipes() {
        showTasks(*Array(30) { "Task $it" })
        rule.onNodeWithText("Task 9").performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, -20.dp.toPx()), 16) }
            up()
        }
        rule.waitForIdle()
        assertTrue(list.firstVisibleItemIndex > 0)
        assertEquals(emptyList<List<String>>(), orders)
        rule.onNodeWithText("Task 9").performTouchInput {
            down(centerLeft)
            repeat(10) { moveBy(Offset(16.dp.toPx(), 0f), 16) }
            up()
        }
        rule.waitForIdle()
        assertEquals(1, swipes)
    }

    @Test
    fun aRowNeverLeavesItsGroup() {
        showTasks("One", "Two", others = listOf("Other 1", "Other 2", "Other 3"))
        holdAndDrag("One") { Offset(0f, 260.dp.toPx()) }
        rule.waitForIdle()
        assertEquals(listOf(listOf("Two", "One")), orders)
        assertTrue(top("One") < top("Other 1"))
    }

    @Test
    fun aRowTakenToTheEdgeTakesTheListWithIt() {
        showTasks(*Array(40) { "Task $it" })
        rule.onNodeWithText("Task 2").performTouchInput {
            down(Offset(centerX, 20.dp.toPx()))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            repeat(30) { moveBy(Offset(0f, 21.dp.toPx()), 16) } // to just above the bottom of the screen
            repeat(60) { moveBy(Offset(0f, if (it % 2 == 0) 1f else -1f), 16) }
        }
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithText("Task 2").performTouchInput { up() }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertTrue("the list moved", list.firstVisibleItemIndex > 0)
        assertTrue("so the row went further than the screen is high", orders.single().indexOf("Task 2") > 14)
    }

    @Test
    fun aRowTakenFromTheTopDoesNotTakeTheListWithIt() {
        showTasks(*Array(40) { "Task $it" })
        rule.runOnIdle { runBlocking { list.scrollBy(56f * 5 * rule.density.density) } }
        val first = list.firstVisibleItemIndex
        holdAndDrag("Task $first") { Offset(0f, 250.dp.toPx()) }
        rule.waitForIdle()
        assertEquals("the rest of the list stays where it is", first, list.firstVisibleItemIndex)
        assertEquals(1, orders.size)
    }

    @Test
    fun theListMovesWhileTheActionsOpenNotAfter() {
        showTasks(*Array(40) { "Task $it" })
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { open = "Task 13" } // the last one on the screen
        val tops = List(100) {
            rule.mainClock.advanceTimeByFrame()
            rule.waitForIdle()
            top("Task 13")
        }
        assertTrue("it had to move", tops.last() < tops.first() - 20.dp)
        // By then a finger is on its way to one of them.
        assertEquals("at rest within 0.4 s", tops.last().value, tops[24].value, 1f)
    }

    @Test
    fun theTitleStaysWhenTheActionsAreMoreThanFits() {
        rule.setContent {
            NorthstarTheme {
                NorthstarPage("Today", contentPadding = PaddingValues(bottom = 160.dp)) {
                    items(30) { NorthstarTimelineRow("Task $it", "", false, {}, actions = List(16) { n -> NorthstarMenuItem("Act $n") {} }, open = open == "$it") }
                }
            }
        }
        rule.runOnIdle { open = "9" }
        val title = top("Task 9")
        assertTrue("the title at $title is just below the bar at 56", title in 56.dp..80.dp)
    }

    @Test
    fun aNoticeWhoseRowIsUnderTheTopBarFloats() {
        val notices = NorthstarNoticeState()
        val list = LazyListState(firstVisibleItemIndex = 5) // Task 4 is the first, half of it behind the bar
        rule.setContent {
            NorthstarTheme {
                NorthstarPage("Today", state = list, actions = {}) {
                    items(30, key = { it }) { NorthstarNoticeSlot(notices, it, "") { NorthstarTimelineRow("Task $it", "", false, {}) } }
                }
                NorthstarNoticeHost(notices)
            }
        }
        rule.waitForIdle()
        val hidden = (0..29).first { runCatching { top("Task $it") }.getOrNull()?.let { y -> y > 0.dp } == true }
        assertTrue(top("Task $hidden") < 56.dp)
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { notices.show("Task $hidden", "Moved", "Undo", key = hidden) }
        repeat(60) { rule.mainClock.advanceTimeByFrame(); rule.waitForIdle() }
        val undo = rule.onAllNodesWithText("Undo").fetchSemanticsNodes().map { it.boundsInRoot.top }
        assertTrue("an Undo that can be reached, not only $undo", undo.any { it > with(rule.density) { 600.dp.toPx() } })
    }

    @Test
    fun aRowThatMovedAwayWhileItOpenedComesBackToTheFinger() {
        showTasks(*Array(40) { "Task $it" }, more = 5)
        val before = top("Task 13")
        rule.onNodeWithText("Task 13").performTouchInput {
            down(Offset(centerX, 20.dp.toPx()))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveBy(Offset(0f, 1f)) // time only passes with an event
        }
        rule.waitForIdle() // open, and higher up than it was
        val started = 56.dp * 13 + 20.dp
        assertTrue("the finger is not on it any more", top("Task 13") < before - 100.dp)
        rule.onNodeWithText("Task 13").performTouchInput { repeat(20) { moveBy(Offset(0f, -10.dp.toPx()), 16) } }
        rule.waitForIdle()
        val finger = started - 200.dp
        val row = top("Task 13")
        assertTrue("the row at $row is under the finger at $finger", finger > row - 8.dp && finger < row + 64.dp)
        rule.onNodeWithText("Task 13").performTouchInput { up() }
        rule.waitForIdle()
        val scrolled = with(rule.density) { 56.dp * list.firstVisibleItemIndex + list.firstVisibleItemScrollOffset.toDp() }
        assertEquals("its new place is the one the finger is over", ((scrolled + finger) / 56.dp).toInt(), orders.single().indexOf("Task 13"))
    }

    @Test
    fun aScreenReaderMovesARowUpAndDown() {
        showTasks("One", "Two", "Three")
        fun actions(name: String) = rule.onNode(hasText(name) and hasClickAction()).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(listOf("Move down", "Done", "Delete One"), actions("One").map { it.label })
        assertEquals(listOf("Move up", "Move down", "Done", "Delete Two"), actions("Two").map { it.label })
        rule.runOnIdle { actions("Two").first().action() }
        assertEquals(listOf("Two", "One", "Three"), tasks.toList())
    }

    @Test
    fun whilePickingTheWholeRowIsTheButton() {
        var picked by mutableStateOf<Boolean?>(null)
        var done = 0
        rule.setContent {
            NorthstarTheme { NorthstarTimelineRow("Pay rent", "", false, { done++ }, onClick = { picked = picked != true }, actions = listOf(NorthstarMenuItem("Delete") {}), selected = picked) }
        }
        rule.onNodeWithContentDescription("Pay rent").assertIsDisplayed() // its check
        rule.runOnIdle { picked = false }
        rule.onNodeWithContentDescription("Pay rent").assertDoesNotExist()
        rule.onNodeWithText("Pay rent").assertIsOff().performClick().assertIsOn()
        rule.onNodeWithText("Pay rent").performTouchInput { click(Offset(72.dp.toPx(), 19.dp.toPx())) } // where the check was
        rule.onNodeWithText("Pay rent").assertIsOff()
        assertEquals(0, done)
    }

    @Test
    fun theSelectionBarSaysHowManyAndActsOnThem() {
        val did = mutableListOf<String>()
        rule.setContent {
            NorthstarTheme {
                NorthstarSelectionBar("3 selected", listOf(NorthstarSelectionAction("Done", NorthstarIcons.Add) { did += "done" }, NorthstarSelectionAction("Delete", NorthstarIcons.Close, danger = true) { did += "delete" }), { did += "close" })
            }
        }
        rule.onNodeWithText("3 selected").assertIsDisplayed()
        rule.onNodeWithText("Done").performClick()
        rule.onNodeWithText("Delete").performClick()
        rule.onNodeWithContentDescription("Stop selecting").performClick()
        assertEquals(listOf("done", "delete", "close"), did)
    }

    @Test
    fun whatIsWrongComesFirst() {
        rule.setContent { NorthstarTheme { NorthstarTimelineRow("Book the van", "", false, {}, detail = "Move flat", alert = "2 days ago") } }
        rule.onNodeWithText("2 days ago  ·  Move flat").assertIsDisplayed()
    }

    @Test
    fun aPlaceSaysItsNews() {
        rule.setContent {
            NorthstarTheme { NorthstarNavBar(listOf(NorthstarNavItem("Inbox", NorthstarIcons.Add, news = "Something has waited for days"), NorthstarNavItem("Today", NorthstarIcons.Add)), 1, {}) }
        }
        rule.onNode(hasText("Inbox") and SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Something has waited for days")).assertExists()
    }

    @Test
    fun aNoticeWithNothingToUndoHasNoButton() {
        val notices = NorthstarNoticeState()
        rule.mainClock.autoAdvance = false
        rule.setContent { NorthstarTheme { Box(Modifier.fillMaxSize()) { NorthstarNoticeHost(notices) } } }
        rule.runOnUiThread { notices.show("Kept as a draft") }
        repeat(2) { // its countdown gets to start first, as it does on a phone
            rule.mainClock.advanceTimeByFrame()
            rule.waitForIdle()
        }
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
        rule.onNodeWithText("Kept as a draft").assertIsDisplayed()
        rule.onAllNodesWithText("Undo").assertCountEquals(0)
        rule.mainClock.advanceTimeBy(6_000)
        rule.waitForIdle()
        rule.onNodeWithText("Kept as a draft").assertDoesNotExist()
    }
}
