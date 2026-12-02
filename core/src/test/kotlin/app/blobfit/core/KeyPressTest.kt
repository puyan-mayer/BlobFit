package app.blobfit.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The key press targets of the UX deep dive (A1 to A9), checked on the real app. */
class KeyPressTest {
    private val now = at(2026, 11, 30, 18)

    private fun started(): Triple<App, Db, FakeClock> {
        val clock = FakeClock(now)
        val db = Db(MemoryStore(), ZONE)
        seed(db, now - 86_400_000L, 3)
        db.minimal = true // no reactions in the way of counting keys
        val app = App(db, NoPlatform(), clock, Lang.EN)
        app.key(Key.OK)
        assertTrue(app.screen is SetScreen)
        return Triple(app, db, clock)
    }

    @Test fun lowerRepsOnLaterSetsIsTwoPresses() {
        val (app, db, _) = started()
        val reps = app.draft(app.session!!.item!!).second
        app.key(Key.RIGHT); app.key(Key.DOWN); app.key(Key.OK) // set 1: reps, one less, log
        app.key(Key.OK) // skip rest
        val before = db.sets.size
        app.key(Key.DOWN); app.key(Key.OK) // set 2 opens on reps (A4)
        assertEquals(before + 1, db.sets.size)
        assertEquals(reps - 1, db.sets.last().reps, "set 2 starts from the plan again and opens on reps")
    }

    @Test fun fixAWrongSetIsOnePress() {
        val (app, db, _) = started()
        val n = db.sets.size
        app.key(Key.OK)
        assertTrue(app.screen is RestScreen)
        app.key(Key.BACK)
        assertEquals(n, db.sets.size, "BACK on rest undoes the set")
        assertTrue(app.screen is SetScreen)
    }

    @Test fun doThisExerciseLaterIsTwoPresses() {
        val (app, _, _) = started()
        val first = app.session!!.item!!.exId
        app.key(Key.STAR); app.key(Key.D2)
        assertTrue(app.screen is SetScreen)
        assertTrue(app.session!!.item!!.exId != first)
        assertEquals(first, app.session!!.queue.last().exId)
    }

    @Test fun finishEarlyIsTwoPresses() {
        val (app, _, _) = started()
        app.key(Key.OK) // one set, so there is something to finish
        app.key(Key.STAR); app.key(Key.D9)
        assertTrue(app.screen is SummaryScreen)
    }

    @Test fun cancelAnAccidentalStartIsOnePress() {
        val (app, db, _) = started()
        val workouts = db.workouts.size
        app.key(Key.BACK)
        assertTrue(app.screen is HomeScreen)
        assertNull(app.session)
        assertEquals(workouts - 1, db.workouts.size, "the empty workout leaves no trace")
    }

    @Test fun moreRestIsOnePress() {
        val (app, _, _) = started()
        app.key(Key.OK)
        val until = app.session!!.restUntil
        app.key(Key.RIGHT)
        assertEquals(until + 15_000, app.session!!.restUntil)
        app.key(Key.LEFT); app.key(Key.LEFT)
        assertEquals(until - 15_000, app.session!!.restUntil)
    }

    @Test fun greyedMenuItemsDoNothing() {
        val (app, _, _) = started()
        app.key(Key.STAR)
        app.key(Key.D1) // nothing logged yet: undo is grey
        assertTrue(app.screen is WorkoutMenuScreen)
    }

    @Test fun everyPrGetsItsOwnBeatAndTheSummaryWaits() {
        val clock = FakeClock(now)
        val db = Db(MemoryStore(), ZONE)
        seed(db, now - 86_400_000L, 3)
        val app = App(db, NoPlatform(), clock, Lang.EN)
        app.startRoutine()
        repeat(2) {
            val s = app.session!!
            val ex = db.exercise(s.item!!.exId)!!
            val best = db.sets.filter { it.exId == ex.id }.maxOf { it.weight }
            app.confirmSet(best + db.stepFor(ex), 8)
            s.cur = app.nextUnfinished(s.cur)
        }
        app.finishWorkout()
        val sum = app.screen as SummaryScreen
        assertEquals(2, sum.sum.prList.size)
        var prBeats = 0
        var last: Player? = null
        var n = 0
        while (!sum.final && n++ < 100) {
            clock.advance(100); app.tick()
            val p = app.oneShot
            if (p !== last && p?.anim?.id == "pr_flash") prBeats++
            last = p
        }
        assertEquals(2, prBeats)
        clock.advance(10_000); app.tick()
        assertTrue(app.screen is SummaryScreen, "waits for a key")
        app.key(Key.POUND)
        assertTrue(app.screen is StatsScreen)
    }
}
