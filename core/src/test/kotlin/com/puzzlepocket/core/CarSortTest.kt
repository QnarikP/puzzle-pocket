package com.puzzlepocket.core

import com.puzzlepocket.core.cars.CarSolver
import com.puzzlepocket.core.cars.CarSort
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CarSortTest {
    @Test
    fun convoyMovesEveryMatchingFrontCarThatFits() {
        val lot = CarSort(listOf(listOf(2, 1, 1), listOf(1), emptyList()), capacity = 4, baySpots = 1)
        assertEquals(2, lot.drive(0, 1))
        assertEquals(listOf(1, 1, 1), lot.lane(1))
        assertEquals(listOf(2), lot.lane(0))
        assertEquals(1, lot.moves)
    }

    @Test
    fun convoyStopsWhenTheLaneIsFull() {
        val lot = CarSort(listOf(listOf(1, 1, 1), listOf(1, 1), emptyList()), capacity = 4, baySpots = 1)
        assertEquals(1, lot.drive(1, 0))
        assertEquals(listOf(1), lot.lane(1))
    }

    @Test
    fun wrongColourAndFullLanesAreRefused() {
        val lot = CarSort(listOf(listOf(1), listOf(2), listOf(3, 3, 3, 3)), capacity = 4, baySpots = 1)
        assertEquals(0, lot.drive(0, 1))
        assertEquals(0, lot.drive(0, 2))
        assertEquals(0, lot.drive(0, 0))
        assertEquals(0, lot.moves)
    }

    @Test
    fun baySpotHoldsOneCarAndReleasesItToAnyLane() {
        val lot = CarSort(listOf(listOf(2, 1, 1), emptyList()), capacity = 4, baySpots = 1)
        val spot = lot.laneCount // first bay spot
        assertEquals(1, lot.drive(0, spot)) // only one of the two red cars
        assertEquals(1, lot.bay(0))
        assertEquals(0, lot.drive(0, spot)) // spot taken
        assertEquals(0, lot.drive(spot, spot))
        assertEquals(1, lot.drive(spot, 1))
        assertEquals(0, lot.bay(0))
        assertEquals(listOf(1), lot.lane(1))
    }

    @Test
    fun undoRestoresConvoysAndBayCars() {
        val lot = CarSort(listOf(listOf(2, 1, 1), listOf(1), emptyList()), capacity = 4, baySpots = 1)
        lot.drive(0, 1)
        lot.drive(0, lot.laneCount)
        assertTrue(lot.undo())
        assertTrue(lot.undo())
        assertEquals(listOf(2, 1, 1), lot.lane(0))
        assertEquals(listOf(1), lot.lane(1))
        assertEquals(0, lot.bay(0))
        assertFalse(lot.undo())
    }

    @Test
    fun solvedNeedsFullLanesAndAnEmptyBay() {
        val lot = CarSort(listOf(listOf(1, 1, 1, 1), listOf(2, 2, 2), listOf(2)), capacity = 4, baySpots = 1)
        assertFalse(lot.isSolved)
        lot.drive(2, lot.laneCount)
        assertFalse(lot.isSolved) // bay still holds a car
        lot.drive(lot.laneCount, 1)
        assertTrue(lot.isSolved)
        assertTrue(lot.isLaneDone(0) && lot.isLaneDone(1))
    }

    @Test
    fun addedBaySpotWorks() {
        val lot = CarSort(listOf(listOf(1, 2), listOf(3, 4), emptyList()), capacity = 4, baySpots = 1)
        lot.drive(0, lot.laneCount)
        lot.addBaySpot()
        assertEquals(2, lot.baySize)
        assertEquals(1, lot.drive(1, lot.laneCount + 1))
        assertTrue(lot.undo())
        assertEquals(listOf(3, 4), lot.lane(1))
    }

    @Test
    fun generatedLevelsAreSolvableDeterministicAndNotSorted() {
        for (level in listOf(1, 2, 5, 14, 15, 16, 30, 46, 80)) {
            val a = CarSort.forLevel(level)
            val b = CarSort.forLevel(level)
            val lanes = (0 until a.laneCount).map { a.lane(it) }
            assertEquals(lanes, (0 until b.laneCount).map { b.lane(it) })
            assertFalse(a.isSolved, "level $level starts sorted")
            assertEquals(CarSort.colorsForLevel(level) * CarSort.CAPACITY, lanes.sumOf { it.size })
            assertTrue(CarSolver.isSolvable(lanes, a.capacity, a.baySize, nodeLimit = 2_000_000), "level $level")
        }
    }

    @Test
    fun solverRejectsAStuckLot() {
        // no free lane, no bay spot, every front car differs: nothing can move
        assertFalse(CarSolver.isSolvable(listOf(listOf(1, 2), listOf(2, 1)), capacity = 2, baySpots = 0))
    }
}
