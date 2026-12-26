package com.muthukumar.northstar.design

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpreadTest {
    @Test fun placesThatAllFitAreAllClear() {
        val five = Spread(5, 400f, 64f)
        for (at in 0..4) for (i in 0..4) assertEquals(1f, five.clear(i, at.toFloat()), .001f)
    }

    @Test fun aPlaceAtTheSideFadesOnlyWhileThereAreMoreBeyondIt() {
        val eight = Spread(8, 400f, 64f)
        assertEquals("the first, chosen", 1f, eight.clear(0, 0f), .001f)
        assertTrue("the last one in view says there are more", eight.clear(5, 0f) < .8f)
        assertEquals("the last, chosen", 1f, eight.clear(7, 7f), .001f)
        assertTrue("there are more before it", eight.clear(2, 7f) < .8f)
        assertEquals("one that is cut by the side", 0f, eight.clear(1, 4f), .001f)
        for (at in 0..7) assertEquals("the chosen one is always clear", 1f, eight.clear(at, at.toFloat()), .001f)
    }
}
