package com.muthukumar.weave2

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w400dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // measures text as a phone does, so long names really wrap
class ComponentsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun checkSwitchTagAndTabSayWhatTheyAre() {
        var on by mutableStateOf(false)
        var view by mutableStateOf(0)
        rule.setContent {
            WeaveTheme {
                Column {
                    WeaveCheck(on, { on = it }, "Pay rent")
                    WeaveSwitchRow("Quiet hours", on, { on = it })
                    WeaveFilterTag("Home", on, { on = it })
                    WeaveViewSwitcher(listOf("List", "Board"), view, { view = it })
                }
            }
        }
        rule.onNodeWithContentDescription("Pay rent").assertIsOff().assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithContentDescription("Pay rent").assertIsOn()
        rule.onNodeWithText("Quiet hours").assertIsOn().assertHeightIsAtLeast(48.dp)
        rule.onNodeWithText("Home").assertIsOn().assertHeightIsAtLeast(48.dp)
        rule.onNodeWithText("Board").assertHeightIsAtLeast(48.dp).performClick().assertIsSelected()
    }

    @Test
    fun aWorkingButtonIgnoresTaps() {
        var taps = 0
        rule.mainClock.autoAdvance = false // its light never rests
        rule.setContent { WeaveTheme { WeaveButton("Send", { taps++ }, working = true) } }
        rule.onNodeWithText("Send").performClick()
        assertEquals(0, taps)
    }

    @Test
    fun aFieldReadsItsLabelAndItsError() {
        rule.setContent { WeaveTheme { WeaveTextField(TextFieldState("you@example"), "Email", error = "Add the ending") } }
        rule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.HintText, "Email")).assertExists()
        rule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Add the ending")).assertExists()
    }

    @Test
    fun rowsHeadersAndIconButtonsSayWhatTheyAre() {
        var taps = 0
        var on by mutableStateOf(false)
        rule.setContent {
            WeaveTheme {
                Column {
                    WeaveSectionHeader("From earlier", action = "Move to today", onAction = { taps++ })
                    WeaveRow("Morning reminder", value = "09:00") { taps++ }
                    WeaveIconButton(WeaveIcons.More, "More", { taps++ })
                    WeaveIconButton(WeaveIcons.Close, "Mute", { on = !on }, selected = on)
                }
            }
        }
        rule.onNode(isHeading()).assertTextEquals("FROM EARLIER")
        rule.onNodeWithText("Move to today").assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithText("Morning reminder").assertTextContains("09:00").assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithContentDescription("More").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(3, taps)
        rule.onNodeWithContentDescription("Mute").assertIsOff().performClick().assertIsOn()
    }

    @Test
    fun aLongRowNameWrapsAndItsValueStaysWhole() {
        rule.setContent { WeaveTheme { WeaveRow("Shared with the people who live here and anyone they invite to it", Modifier.width(260.dp), value = "4 people") } }
        val row = rule.onNodeWithText("4 people").assertHeightIsAtLeast(60.dp).getUnclippedBoundsInRoot()
        val value = rule.onNodeWithText("4 people", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val name = rule.onNodeWithText("Shared with", substring = true, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(row.right.value, value.right.value, .6f)
        assertTrue("room for the line", value.left - name.right >= 28.dp)
    }

    @Test
    fun theNavBarSelectsAndAdds() {
        var at by mutableStateOf(0)
        var added = 0
        rule.setContent {
            WeaveTheme { WeaveNavBar(listOf(WeaveNavItem("Today", WeaveIcons.More), WeaveNavItem("Browse", WeaveIcons.Back)), at, { at = it }, addLabel = "New task") { added++ } }
        }
        rule.onNodeWithText("Browse").assertHeightIsAtLeast(48.dp).performClick().assertIsSelected()
        rule.onNodeWithContentDescription("New task").performClick()
        assertEquals(1 to 1, at to added)
    }

    @Test
    fun aPageSaysItsTitleOnce() {
        rule.setContent { WeaveTheme { WeavePage("Browse", onBack = {}) { items(60) { WeaveRow("Row $it") } } } }
        rule.onAllNodesWithText("Browse").assertCountEquals(1)
        rule.onNodeWithContentDescription("Back").assertHeightIsAtLeast(48.dp)
    }

    // ---- what opens over a screen

    private var open by mutableStateOf(true)

    private fun over(content: @Composable (WeaveBackdrop) -> Unit) = rule.setContent {
        WeaveTheme {
            val backdrop = rememberWeaveBackdrop()
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().weaveBackdrop(backdrop)) { WeaveText("Behind") }
                content(backdrop)
            }
        }
    }

    @Test
    fun aSheetHidesWhatIsBehindItUntilATapOutside() {
        over { WeaveSheet(open, { open = false }, "Move to", backdrop = it) { WeaveChoice("Tomorrow", true, {}) } }
        rule.onNodeWithText("Behind").assertDoesNotExist()
        rule.onNodeWithText("Tomorrow").assertIsSelected().assertHeightIsAtLeast(48.dp)
        rule.onNodeWithText("Move to").performClick() // a tap on the sheet itself
        rule.runOnIdle { assertTrue(open) }
        rule.onRoot().performTouchInput { click(Offset(centerX, 60f)) }
        rule.onNodeWithText("Tomorrow").assertDoesNotExist()
        rule.onNodeWithText("Behind").assertExists()
    }

    @Test
    fun aSheetClosesWhenPulledFarAndStaysWhenPulledALittle() {
        over { WeaveSheet(open, { open = false }, "Move to", backdrop = it) { repeat(3) { i -> WeaveChoice("Day $i", false, {}) } } }
        rule.onNodeWithText("Move to").performTouchInput { swipe(center, center + Offset(0f, 40.dp.toPx()), 1_500) }
        rule.runOnIdle { assertTrue(open) }
        rule.onNodeWithText("Day 1").performTouchInput { swipe(center, center + Offset(0f, 160.dp.toPx()), 1_500) } // from its content too
        rule.runOnIdle { assertFalse(open) }
        rule.onNodeWithText("Move to").assertDoesNotExist()
    }

    @Test
    fun backClosesOnlyTheDialog() {
        var deleted = 0
        over { WeaveDialog(open, { open = false }, "Delete 12 tasks?", "Delete", { deleted++ }, "Keep them", danger = true, backdrop = it) }
        rule.onNodeWithText("Delete").assertHeightIsAtLeast(48.dp).performClick()
        rule.runOnIdle { assertEquals(1, deleted) }
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("Delete 12 tasks?").assertDoesNotExist()
        assertFalse(rule.activity.isFinishing)
    }

    @Test
    fun aSentenceShowsTheAnswerForThePartYouTap() {
        var part by mutableStateOf<String?>("what")
        var day by mutableStateOf("today")
        over {
            WeaveFullSheet(open, { open = false }, "New task", "Save task", {}, actionEnabled = false, backdrop = it) {
                WeaveSentence(
                    "Remind me to {what} {day}.",
                    mapOf(
                        "what" to WeaveBlank("", "do something") { WeaveText("Field") },
                        "day" to WeaveBlank(day, "") { WeaveChoice("Tomorrow", false, { day = "tomorrow" }) },
                    ),
                    part, { part = it },
                )
            }
        }
        rule.onNodeWithText("Field").assertExists()
        rule.onNodeWithText("Save task").assertIsNotEnabled()
        rule.onNodeWithText("Remind me to do something today.").performFirstLinkClick { (it.item as? LinkAnnotation.Clickable)?.tag == "day" }
        rule.onNodeWithText("Field").assertDoesNotExist()
        rule.onNodeWithText("Tomorrow").performClick()
        rule.onNodeWithText("Remind me to do something tomorrow.").assertExists()
    }

    @Test
    fun aSentenceUnderlinesItsPartsAndLightsTheActiveOne() {
        val blanks = mapOf("what" to WeaveBlank("buy stamps", "") {}, "day" to WeaveBlank("today", "") {})
        rule.setContent { WeaveTheme(dark = true) { WeaveSentence("Remind me to {what} {day}.", blanks, "day", {}, Modifier.testTag("sentence")) } }
        val pixels = rule.onNodeWithTag("sentence").captureToImage().toPixelMap()
        val colors = weaveColors(dark = true)
        fun count(color: Color) = (0 until pixels.width).sumOf { x -> (0 until pixels.height).count { y -> pixels[x, y] == color } }
        assertTrue("the active part's line", count(colors.accent) > 40)
        assertTrue("the other part's line", count(colors.lineStrong) > 40)
    }

    @Test
    fun compressedArcsReadLikeSpacedOnes() {
        fun same(spacedOut: String, compressed: String) = assertEquals(addPathNodes(spacedOut), addPathNodes(spaced(compressed)))
        same("M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0 -8Z", "M12 8a4 4 0 100 8 4 4 0 000-8Z")
        same("M20 20a2 2 0 0 0 2 -2V8a2 2 0 0 0 -2 -2h-7.9", "M20 20a2 2 0 002-2V8a2 2 0 00-2-2h-7.9")
        same("M6 8a6 6 0 0 1 12 0", "M6 8a6 6 0 0 1 12 0")
        assertNotEquals("Compose can read these itself now: remove spaced()", addPathNodes("M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0 -8"), addPathNodes("M12 8a4 4 0 100 8 4 4 0 000-8"))
    }

    @Test
    fun holdingARowOpensItsActionsAndDoesNothingElse() {
        var open by mutableStateOf(false)
        val done = mutableListOf<String>()
        rule.setContent {
            WeaveTheme {
                WeaveTimelineRow(
                    "Pay rent", "09:30", false, { done += "check" }, onClick = { done += "tap" },
                    actions = listOf(WeaveMenuItem("Edit") { done += "edit" }, WeaveMenuItem("Move to Trash", danger = true) { done += "trash" }),
                    open = open, onOpenChange = { open = it },
                )
            }
        }
        val row = rule.onNode(hasText("Pay rent") and hasClickAction())
        row.performTouchInput { longClick(Offset(centerX, centerY)) }
        rule.onNodeWithText("Move to Trash").assertHeightIsAtLeast(48.dp)
        rule.runOnIdle { assertEquals("holding only opens them", emptyList<String>(), done) }
        row.performTouchInput { click(Offset(centerX, centerY)) } // a tap closes them, and is not the row's own tap
        rule.onNodeWithText("Move to Trash").assertDoesNotExist()
        row.performTouchInput { longClick(Offset(centerX, centerY)) }
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("Move to Trash").assertDoesNotExist()
        row.performTouchInput { longClick(Offset(centerX, centerY)) }
        rule.onNodeWithText("Edit").performClick()
        rule.onNodeWithText("Edit").assertDoesNotExist()
        rule.runOnIdle { assertEquals(listOf("edit"), done) }
        assertEquals(listOf("Edit", "Move to Trash"), row.fetchSemanticsNode().config[SemanticsActions.CustomActions].map { it.label })
    }

    @Test
    fun aRowAtTheBottomShowsItsActionsAboveTheNavBar() = rule.opensAboveTheNavBar()

    // ---- the menu

    private val menu = WeaveMenuState()
    private val did = mutableListOf<String>()

    private fun menu() = over {
        // Its button sits inside what the menu covers, as in a page's bar.
        Box(Modifier.fillMaxSize().weaveBackdrop(it)) {
            WeaveMenuButton(menu, "More", listOf("Edit", "Move", "Trash").map { name -> WeaveMenuItem(name) { did += name } }, Modifier.align(Alignment.TopEnd))
        }
        WeaveMenuHost(menu, backdrop = it)
    }

    @Test
    fun oneSlideFromTheButtonChooses() {
        menu()
        rule.onNodeWithContentDescription("More").performTouchInput { down(center) }
        rule.onNodeWithText("Trash").assertHeightIsAtLeast(48.dp)
        val to = rule.onNodeWithText("Move").fetchSemanticsNode().boundsInRoot.center.y
        rule.onRoot().performTouchInput { moveTo(Offset(centerX, to)) }
        rule.runOnIdle { assertEquals("the star is on it, and nothing has happened yet", 1 to emptyList<String>(), menu.over to did.toList()) }
        rule.onRoot().performTouchInput { up() }
        pass(300) // the star rests on it for a moment first
        rule.runOnIdle { assertEquals(listOf("Move"), did) }
        rule.onNodeWithText("Move").assertDoesNotExist()
    }

    @Test
    fun lettingGoAwayFromTheItemsChoosesNothing() {
        menu()
        rule.onNodeWithContentDescription("More").performTouchInput { down(center) }
        rule.waitForIdle()
        rule.onRoot().performTouchInput { moveTo(Offset(centerX, 150f)); moveTo(Offset(centerX, height - 5f)); up() }
        rule.runOnIdle { assertEquals(emptyList<String>(), did) }
        rule.onNodeWithText("Move").assertExists() // still open, to choose from calmly
        rule.onRoot().performTouchInput { click(Offset(centerX, height - 5f)) }
        rule.onNodeWithText("Move").assertDoesNotExist()
    }

    @Test
    fun tapsAndAScreenReaderChooseToo() {
        menu()
        rule.onNodeWithContentDescription("More").performClick()
        rule.onNodeWithText("Behind").assertDoesNotExist()
        rule.onNodeWithText("Edit").performClick()
        rule.runOnIdle { assertEquals(listOf("Edit"), did) }
        rule.onNodeWithContentDescription("More").performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithText("Trash").performSemanticsAction(SemanticsActions.OnClick)
        rule.runOnIdle { assertEquals(listOf("Edit", "Trash"), did) }
        rule.onNodeWithText("Behind").assertExists()
    }

    // ---- the notice

    private val notices = WeaveNoticeState()
    private val rows = mutableStateListOf<Int>().apply { addAll(1..40) }
    private val trashed = mutableStateListOf<Int>()
    private val list = LazyListState()

    private fun list(lift: Dp = 0.dp) = rule.setContent {
        WeaveTheme {
            Box(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.fillMaxSize(), list) {
                    items(rows.filter { it !in trashed || notices.holds(it) }, key = { it }) { id ->
                        WeaveNoticeSlot(notices, id, "09:00") {
                            WeaveTimelineRow("Task $id", "09:00", false, {}, Modifier.height(56.dp))
                        }
                    }
                }
                WeaveNoticeHost(notices, lift = lift)
            }
        }
    }

    /** Lets [millis] go by. Work that a change has just started gets to begin first, as it does on a phone. */
    private fun pass(millis: Long) {
        repeat(2) {
            rule.mainClock.advanceTimeByFrame()
            rule.waitForIdle()
        }
        rule.mainClock.advanceTimeBy(millis)
        rule.waitForIdle()
    }

    private fun trash(id: Int) = rule.runOnIdle {
        trashed += id
        notices.show("Task $id", "Moved to Trash", "Undo", key = id) { trashed -= id }
    }

    @Test
    fun theRowBecomesTheNoticeAndUndoBringsItBack() {
        list()
        rule.mainClock.autoAdvance = false
        trash(2)
        pass(1_000)
        rule.onAllNodesWithText("Moved to Trash").assertCountEquals(1) // in place only, never twice
        rule.onNodeWithText("Undo").performClick()
        pass(1_000)
        rule.onAllNodesWithText("Moved to Trash").assertCountEquals(0)
        assertEquals(emptyList<Int>(), trashed.toList())
        rule.onNodeWithText("Task 2").assertExists()
    }

    @Test
    fun theNoticeLeavesByItselfAndTakesTheRowWithIt() {
        list()
        rule.mainClock.autoAdvance = false
        trash(2)
        pass(4_000)
        rule.onNodeWithText("Undo").assertExists()
        pass(3_000)
        rule.onAllNodesWithText("Undo").assertCountEquals(0)
        rule.onAllNodesWithText("Task 2").assertCountEquals(0)
        assertEquals(listOf(2), trashed.toList())
    }

    @Test
    fun theNoticeFloatsWhileItsRowIsOutOfSight() {
        list()
        rule.mainClock.autoAdvance = false
        trash(2)
        pass(500)
        rule.runOnUiThread { list.requestScrollToItem(25) }
        pass(1_000)
        rule.onAllNodesWithText("Moved to Trash").assertCountEquals(1)
        rule.onNodeWithText("Undo").performClick()
        pass(1_000)
        assertEquals(emptyList<Int>(), trashed.toList())
    }

    /** An add button stands over the end of the row, where its Undo is. */
    @Test
    fun theNoticeFloatsWhileItsRowIsBehindTheAddButton() {
        list(lift = 80.dp)
        rule.mainClock.autoAdvance = false
        trash(14) // from 728 to 784 of 800
        pass(1_000)
        rule.onNodeWithText("Undo").assertIsEnabled() // one, not two
        assertTrue(rule.onNodeWithText("Undo").getUnclippedBoundsInRoot().bottom < 720.dp)
        rule.onNodeWithText("Undo").performClick()
        pass(1_000)
        assertEquals(emptyList<Int>(), trashed.toList())
    }

    @Test
    fun aSecondNoticeReplacesTheFirst() {
        list()
        rule.mainClock.autoAdvance = false
        trash(2)
        pass(1_000)
        trash(4)
        pass(1_000)
        rule.onAllNodesWithText("Undo").assertCountEquals(1)
        rule.onNodeWithText("Undo").performClick()
        pass(1_000)
        assertEquals(listOf(2), trashed.toList())
    }
}

/** With animations off, or on a phone that drops frames, everything opens in a single frame. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w400dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // measures text as a phone does, so long names really wrap
class NoAnimationTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>(ComposeUiTestConfig(effectContext = object : MotionDurationScale { override val scaleFactor = 0f }))

    @Test
    fun aRowAtTheBottomShowsItsActionsAboveTheNavBar() = rule.opensAboveTheNavBar()
}

private fun ComposeContentTestRule.opensAboveTheNavBar() {
    var open by mutableStateOf<Int?>(null)
    setContent {
        WeaveTheme {
            WeavePage("Today", contentPadding = PaddingValues(bottom = 120.dp)) {
                items(30) { WeaveTimelineRow("Task $it", "09:00", false, {}, actions = listOf(WeaveMenuItem("Edit $it") {}, WeaveMenuItem("Bin $it") {}), open = open == it, onOpenChange = { on -> open = if (on) it else null }) }
            }
        }
    }
    runOnIdle { open = 9 } // the last one above the bar, or near it
    val bottom = onNodeWithText("Bin 9").getUnclippedBoundsInRoot().bottom
    assertTrue("the last action ends at $bottom, behind the bar at 680", bottom <= 681.dp)
}
