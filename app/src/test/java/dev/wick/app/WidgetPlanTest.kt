package dev.wick.app

import dev.wick.app.domain.WidgetPlan
import dev.wick.app.domain.WidgetShortcut
import dev.wick.app.domain.WidgetSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetPlanTest {

    @Test
    fun default4x2ShowsFiveShortcutsAndParksNone() {
        val plan = WidgetPlan()
        assertEquals(WidgetSize.COMMAND_4X2, plan.size)
        assertEquals(5, plan.shown.size)
        assertTrue(plan.parked.isEmpty())
    }

    @Test
    fun switchingTo2x2ShowsFourAndParksFifth() {
        val plan = WidgetPlan(size = WidgetSize.COMPACT_2X2)
        assertEquals(4, plan.shown.size)
        assertEquals(listOf(WidgetShortcut.BRIGHTER), plan.parked)
    }

    @Test
    fun switchingTo4x1PinsDimmerAndBrighterAndParksMoods() {
        val plan = WidgetPlan(size = WidgetSize.STRIP_4X1)
        assertEquals(listOf(WidgetShortcut.DIMMER, WidgetShortcut.BRIGHTER), plan.shown)
        assertEquals(listOf(WidgetShortcut.DAY, WidgetShortcut.NIGHT, WidgetShortcut.COZY), plan.parked)
    }

    @Test
    fun switchingTo4x4AutoJoinsMovieUntilExplicitlyTouched() {
        val plan = WidgetPlan(size = WidgetSize.DECK_4X4)
        assertEquals(6, plan.shown.size)
        assertTrue(WidgetShortcut.MOVIE in plan.shown)

        // User explicitly toggles Movie -> adds or touches movieTouched so user choice is respected
        val (added, changed1) = plan.toggleShortcut(WidgetShortcut.MOVIE)
        assertTrue(changed1)
        assertTrue(added.movieTouched)
        assertTrue(WidgetShortcut.MOVIE in added.picks)

        // Toggling Movie off again keeps it off even in 4x4
        val (removed, changed2) = added.toggleShortcut(WidgetShortcut.MOVIE)
        assertTrue(changed2)
        assertFalse(WidgetShortcut.MOVIE in removed.shown)
        assertEquals(5, removed.shown.size)
    }

    @Test
    fun toggleShortcutEnforcesMinimumOfTwoShortcuts() {
        val plan = WidgetPlan(picks = listOf(WidgetShortcut.DAY, WidgetShortcut.NIGHT))
        val (same, changed) = plan.toggleShortcut(WidgetShortcut.DAY)
        assertFalse(changed)
        assertEquals(2, same.picks.size)
    }
}
