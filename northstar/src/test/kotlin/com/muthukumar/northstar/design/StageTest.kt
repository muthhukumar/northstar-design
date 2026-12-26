package com.muthukumar.northstar.design

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What a page can put in front of everything, and what it is headed and filled with. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "en-rGB-w400dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StageTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun show(content: @Composable () -> Unit) = rule.setContent { NorthstarTheme { content() } }

    @Test
    fun aRowDeepInAPageOpensASheetOverTheWholeScreen() {
        var open by mutableStateOf(false)
        show {
            NorthstarStage {
                NorthstarPage("Tasks") {
                    item {
                        NorthstarRow("Date", onClick = { open = true })
                        NorthstarInFront { NorthstarSheet(open, { open = false }, "When", backdrop = it) { NorthstarText("Tomorrow") } }
                    }
                }
            }
        }
        rule.onNodeWithText("Date").performClick()
        val screen = rule.onRoot().getUnclippedBoundsInRoot()
        assertEquals(screen.bottom, rule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "When")).getUnclippedBoundsInRoot().bottom)
        rule.onNodeWithText("Tomorrow").assertIsDisplayed()
        // A tap outside it closes it.
        rule.onRoot().performTouchInput { click(Offset(20f, 20f)) }
        rule.onNodeWithText("Tomorrow").assertDoesNotExist()
        assertFalse(open)
    }

    @Test
    fun aSheetClosesWithThePageThatOpenedIt() {
        var there by mutableStateOf(true)
        show {
            NorthstarStage {
                if (there) NorthstarInFront {
                    NorthstarSheet(true, {}, "Left open") { NorthstarText("Tomorrow") }
                    NorthstarAnswerBar(true, {}, "When") { NorthstarAnswer("Today", true, {}) }
                }
            }
        }
        rule.onNodeWithText("Tomorrow").assertIsDisplayed()
        rule.onNodeWithText("Today").assertIsDisplayed()
        there = false
        rule.onNodeWithText("Tomorrow").assertDoesNotExist()
        rule.onNodeWithText("Today").assertDoesNotExist()
    }

    @Test
    fun aPageCanBeHeadedByATitleThatCanBeChanged() {
        val title = TextFieldState("Buy stamps")
        show { NorthstarPage("Buy stamps", heading = { NorthstarInlineField(title, "Title", Modifier.testTag("title")) }) { item { NorthstarText("Notes") } } }
        rule.onNodeWithTag("title").performTextInput(" today")
        assertEquals("Buy stamps today", title.text.toString())
        rule.onNodeWithText("Notes").assertIsDisplayed()
    }

    @Test
    fun aStepIsWrittenInPlaceAndItsCrossComesWithTheCursor() {
        val words = TextFieldState("Pack")
        var done by mutableStateOf(false)
        var there by mutableStateOf(true)
        show { if (there) NorthstarStep(words, done, { done = it }, "Step", onRemove = { there = false }, removeLabel = "Remove Pack") }
        rule.onNodeWithContentDescription("Remove Pack").assertDoesNotExist()
        rule.onNode(isToggleable()).performClick()
        assertTrue(done)
        rule.onNode(hasSetTextAction()).performClick().performTextInput(" the books")
        assertEquals("Pack the books", words.text.toString())
        rule.onNodeWithContentDescription("Remove Pack").performClick()
        rule.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun aStepIsAddedByTheKeyboardOrByGoingOn() {
        val added = mutableStateListOf<String>()
        val next = TextFieldState()
        show {
            Column {
                NorthstarAddField("Add a step", { added += it }, Modifier.testTag("add"), next)
                NorthstarInlineField(TextFieldState(), "Other", Modifier.testTag("other"))
            }
        }
        rule.onNodeWithTag("add").performClick().performTextInput("Pack")
        rule.onNodeWithTag("add").performImeAction()
        assertEquals(listOf("Pack"), added.toList())
        assertEquals("", next.text.toString())
        rule.onNodeWithTag("add").performTextInput("  Call  ")
        rule.onNodeWithTag("other").performClick()
        assertEquals(listOf("Pack", "Call"), added.toList())
    }

    @Test
    fun aPlaceIsPickedFromBranchesAndTwigs() {
        var at by mutableStateOf("Move flat")
        show {
            Column {
                NorthstarStop("Home", kind = NorthstarStopKind.Main, onClick = { at = "Home" })
                NorthstarBranch("Move flat", { at = "Move flat" }, progress = .4f, selected = at == "Move flat", last = true)
                NorthstarTwig("Packing", { at = "Packing" }, selected = at == "Packing", closes = true, last = true)
            }
        }
        rule.onNodeWithText("Move flat").assertIsSelected()
        rule.onNodeWithText("Packing").assertIsNotSelected().assertHeightIsAtLeast(44.dp).performClick()
        rule.onNodeWithText("Packing").assertIsSelected()
        rule.onNodeWithText("Move flat").assertIsNotSelected()
    }

    @Test
    fun thePageThatWasOpenedLiesOnTopComingAndGoing() {
        assertEquals(1f, NorthstarMotion.page(forward = true).targetContentZIndex)
        assertEquals(-1f, NorthstarMotion.page(forward = false).targetContentZIndex)
    }

    @Test
    fun aSheetThatIsOpenFromTheStartComesInLikeAnyOther() {
        rule.mainClock.autoAdvance = false
        rule.setContent { NorthstarTheme { NorthstarFullSheet(true, {}, "New task", "Create", {}) { NorthstarText("What") } } }
        rule.mainClock.advanceTimeByFrame()
        val low = rule.onNodeWithText("What").fetchSemanticsNode().positionInRoot.y
        rule.mainClock.advanceTimeBy(2_000)
        assertTrue("it was where it ends up at once", low > rule.onNodeWithText("What").fetchSemanticsNode().positionInRoot.y + 10f)
    }

    @Test
    fun aPageKeepsWhatItHeldWhileAnotherIsShown() {
        var at by mutableStateOf(0)
        show {
            NorthstarTabPages(at) { page ->
                var taps by rememberSaveable { mutableStateOf(0) }
                NorthstarButton("Page $page: $taps", { taps++ })
            }
        }
        rule.onNodeWithText("Page 0: 0").performClick()
        at = 1
        rule.onNodeWithText("Page 1: 0").assertExists()
        at = 0
        rule.onNodeWithText("Page 0: 1").assertExists()
    }
}
