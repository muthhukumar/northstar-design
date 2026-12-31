package com.muthukumar.northstar.design

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Where the stars of a day stand. */
class FigureTest {
    private fun check(hours: List<Float>, gap: Float) {
        val places = figurePlaces(hours, 154f, 12f)
        assertTrue("they stay inside: ${places.toList()}", places.all { it in -.01f..154.01f })
        assertTrue("they stay apart: ${places.toList()}", places.toList().zipWithNext().all { (a, b) -> b - a >= gap - .01f })
    }

    @Test
    fun oneAndNone() {
        assertEquals(0, figurePlaces(emptyList(), 154f, 12f).size)
        assertEquals(77f, figurePlaces(listOf(.5f), 154f, 12f).single(), .01f)
    }

    @Test
    fun withRoomEachStandsAtItsHour() = assertEquals(listOf(0f, 77f, 154f), figurePlaces(listOf(0f, .5f, 1f), 154f, 12f).toList())

    @Test
    fun allAtOneHourStandSideBySide() {
        check(List(8) { 0f }, 12f)
        check(List(8) { .9f }, 12f)
        check(List(8) { 1f }, 12f)
    }

    @Test
    fun aVeryFullDayStillFits() = check(List(60) { it / 59f }, 154f / 59)
}
