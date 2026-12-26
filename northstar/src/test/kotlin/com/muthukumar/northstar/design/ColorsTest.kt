package com.muthukumar.northstar.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every ink must be readable on every ground it is used on, in both looks. */
class ColorsTest {
    private fun contrast(ink: Color, ground: Color): Float {
        val a = ink.compositeOver(ground).luminance() + .05f
        val b = ground.luminance() + .05f
        return maxOf(a, b) / minOf(a, b)
    }

    private fun looks() = listOf(true, false).map { it to northstarColors(it) }

    @Test
    fun textReadsOnTheGroundAndInTheBrightestLight() {
        for ((dark, c) in looks()) {
            val lit = c.glowMid.compositeOver(c.background)
            for ((name, ink) in listOf("text" to c.text, "secondary" to c.textSecondary, "tertiary" to c.textTertiary, "accent" to c.accent, "danger" to c.danger)) {
                assertTrue("$name dark=$dark: ${contrast(ink, c.background)}", contrast(ink, c.background) >= 4.5f)
            }
            for ((name, ink) in listOf("text" to c.text, "secondary" to c.textSecondary)) {
                assertTrue("$name in light dark=$dark: ${contrast(ink, lit)}", contrast(ink, lit) >= 4.5f)
            }
        }
    }

    @Test
    fun floatingGlassReadsOverAnyList() {
        for ((dark, c) in looks()) for (glass in listOf(c.floatTop, c.floatBottom)) for (behind in listOf(c.background, c.text)) {
            val ground = glass.compositeOver(behind)
            assertTrue("dark=$dark: ${contrast(c.textSecondary, ground)}", contrast(c.text, ground) >= 4.5f && contrast(c.textSecondary, ground) >= 3f)
        }
    }

    @Test
    fun aProjectsColourShowsAsASmallRing() {
        for ((dark, c) in looks()) for (hue in NorthstarHue.entries) {
            val ring = c.hue(hue).copy(alpha = HUE_RING).compositeOver(c.background)
            assertTrue("$hue dark=$dark: ${contrast(ring, c.background)}", contrast(ring, c.background) >= 3f)
        }
    }
}
