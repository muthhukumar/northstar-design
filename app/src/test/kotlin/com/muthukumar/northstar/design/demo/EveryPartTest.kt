package com.muthukumar.northstar.design.demo

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.northstar.design.testing.assertA11y
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Tall enough for every part at the largest text: what is scrolled out of sight has no tap target to measure. */
private const val ALL_OF_IT = "w400dp-h20000dp"

/** The demo shows every part in every state, so what holds here holds for the whole design system. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w400dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // measures text as a phone does
abstract class EveryPart(fontScale: Float) {
    @get:Rule(order = 0) // before the activity starts
    val text = object : ExternalResource() {
        override fun before() = RuntimeEnvironment.setFontScale(fontScale)
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    @After
    fun closeEverything() = with(Demo) {
        reset()
        adding = false
        editing = null
        moving = null
        emptying = false
        searching = false
        broken = false
        offline = false
    }

    private fun check(change: Demo.() -> Unit) {
        rule.runOnIdle { Demo.change() }
        rule.assertA11y()
    }

    @Test
    @Config(qualifiers = ALL_OF_IT)
    fun parts() {
        rule.onNodeWithText("Parts").performClick()
        rule.assertA11y()
    }

    @Test
    @Config(qualifiers = ALL_OF_IT)
    fun aDay() = rule.assertA11y()

    @Test
    @Config(qualifiers = ALL_OF_IT)
    fun branches() {
        rule.onNodeWithText("Browse").performClick()
        rule.assertA11y()
    }

    @Test
    fun trouble() = check {
        offline = true
        broken = true
    }

    @Test
    fun picking() = check { picked = setOf(2, 3) }

    @Test
    fun aNewTask() = check { adding = true }

    @Test
    fun aSentence() = check { editing = tasks[1] }

    @Test
    fun aSheet() = check { moving = tasks[1] }

    @Test
    fun aDialog() = check { emptying = true }

    @Test
    fun search() = check { searching = true }
}

class EveryPartTest : EveryPart(1f)

class EveryPartInLargeTextTest : EveryPart(2f)
