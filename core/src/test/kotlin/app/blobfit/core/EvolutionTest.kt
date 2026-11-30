package app.blobfit.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EvolutionTest {
    private val day = 86_400_000L
    private val ids = mapOf(Group.PUSH to "bench", Group.PULL to "lat_pulldown", Group.LEGS to "squat", Group.CORE to "plank")

    /** Adds a finished workout at [t] with [n] sets for each group given. */
    private fun Db.workout(t: Long, vararg groups: Group, n: Int = 3) {
        val w = Workout(newId(), t, t + 3_600_000L)
        addWorkout(w)
        var tt = t
        for (g in groups) repeat(n) { tt += 60_000; addSet(SetLog(newId(), w.id, ids.getValue(g), 2000, 8, tt)) }
    }

    private fun db() = Db(MemoryStore(), ZONE).also { it.weeklyGoal = 3 }
    private val start = at(2026, 1, 5, 18) // a Monday

    @Test fun stagesByWorkoutCount() {
        val db = db()
        assertEquals(Stage.EGG, Evolution(db, start).stage)
        val all = arrayOf(Group.PUSH, Group.PULL, Group.LEGS)
        for (i in 0 until 30) {
            db.workout(start + i * 2 * day, *all)
            val st = Evolution(db, start + i * 2 * day + day).stage
            val n = i + 1
            val want = when { n >= 30 -> Stage.ADULT; n >= 12 -> Stage.TEEN; n >= 4 -> Stage.KID; else -> Stage.BABY }
            assertEquals(want, st, "after $n workouts")
        }
        val evo = Evolution(db, start + 61 * day)
        assertEquals(Form.BALANCED, evo.form)
        assertEquals(listOf(Stage.BABY, Stage.KID, Stage.TEEN, Stage.ADULT), evo.dex.map { it.stage })
    }

    @Test fun formFromLastEightWeeks() {
        val db = db()
        for (i in 0 until 12) db.workout(start + i * 2 * day, Group.LEGS, Group.LEGS, Group.PUSH)
        assertEquals(Form.LEGS, Evolution(db, start + 30 * day).form)
        val db2 = db()
        for (i in 0 until 12) db2.workout(start + i * 2 * day, Group.CORE, Group.CORE, Group.PUSH)
        assertEquals(Form.CARDIO, Evolution(db2, start + 30 * day).form)
    }

    @Test fun adultFormSwitchesOnlyAfterFourStableWeeks() {
        val db = db()
        val all = arrayOf(Group.PUSH, Group.PULL, Group.LEGS)
        for (i in 0 until 30) db.workout(start + i * 2 * day, *all)
        val adultAt = start + 29 * 2 * day
        // Then only push for 2 weeks: not enough to switch.
        for (i in 1..6) db.workout(adultAt + i * 2 * day, Group.PUSH)
        assertEquals(Form.BALANCED, Evolution(db, adultAt + 14 * day).form)
        // Push only for many weeks: the 8 week window turns push and holds, so the blob switches.
        for (i in 7..60) db.workout(adultAt + i * 2 * day, Group.PUSH)
        assertEquals(Form.PUSH, Evolution(db, adultAt + 121 * day).form)
    }

    @Test fun secretsFromLifetimeTotals() {
        val db = db()
        // 25 late workouts, not in a row: one every 5 days.
        for (i in 0 until 25) db.workout(at(2026, 1, 5, 21) + i * 5 * day, Group.PUSH, Group.PULL, Group.LEGS)
        val evo = Evolution(db, at(2026, 1, 5, 21) + 130 * day)
        assertTrue(Form.NIGHT_OWL in evo.secrets)
        assertFalse(Form.EARLY_BIRD in evo.secrets)
        assertTrue(Form.NIGHT_OWL in evo.formsReached)
    }

    @Test fun heartsStarsWishAndSleep() {
        val db = db()
        // Four past weeks with the goal hit.
        for (w in 0 until 4) for (k in 0 until 3) db.workout(start + w * 7 * day + k * 2 * day, Group.PUSH, Group.PULL)
        val monday = start + 4 * 7 * day
        db.workout(monday, Group.PUSH)
        val evo = Evolution(db, monday + 3_600_000L)
        assertEquals(4, evo.stars)
        assertEquals(1, evo.hearts)
        assertEquals(3, evo.heartSlots)
        // Legs were not trained this week: the blob wishes for legs.
        assertEquals(Group.LEGS, evo.wish)
        assertEquals(setOf(Group.PUSH), evo.recovering)
        assertTrue(evo.asleepAt(at(2026, 2, 3, 23)))
        assertTrue(evo.asleepAt(at(2026, 2, 3, 6)))
        assertFalse(evo.asleepAt(at(2026, 2, 3, 7)))
        // Goal met: no wish, a rest day nap instead.
        db.workout(monday + day, Group.LEGS); db.workout(monday + 2 * day, Group.LEGS)
        val done = Evolution(db, monday + 3 * day)
        assertNull(done.wish)
        assertTrue(done.restDay)
    }

    @Test fun missedWeeksNeverShrinkTheBlob() {
        val db = db()
        for (w in 0 until 6) for (k in 0 until 3) db.workout(start + w * 7 * day + k * 2 * day, Group.PUSH, Group.PULL, Group.LEGS)
        val before = Stats(db, start + 6 * 7 * day).body
        val after = Stats(db, start + 12 * 7 * day).body
        assertEquals(before, after)
        assertTrue(Stats(db, start + 12 * 7 * day).sleepy)
    }
}
