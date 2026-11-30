package app.blobfit.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertFalse

class LogicTest {
    private fun names(keys: String) = Library.builtIn.map { it to T9.score(it.name, keys) }.filter { it.second > 0 }
        .sortedByDescending { it.second }.map { it.first.name }

    @Test fun t9FindsSpecExamples() {
        assertEquals("Leg press", names("53").first { it.startsWith("Leg") && it.contains("press") })
        val r = names("26")
        assertTrue("Bench press" in r, r.toString())
        assertTrue("Cable row" in r, r.toString())
        assertEquals(3, T9.score("Leg press", "53"))
    }

    @Test fun everyExerciseHasHowTo() {
        val missing = Library.builtIn.filter { !HowTos.has(it.id) }.map { it.id }
        assertTrue(missing.isEmpty(), missing.toString())
        for (e in Library.builtIn) {
            val lines = Font.wrap(HowTos.get(e).cues.joinToString(" ").uppercase(), 104)
            assertTrue(lines.size <= 4, "${e.id}: $lines")
        }
    }

    @Test fun germanTextsComplete() {
        val missing = Library.builtIn.filter { !GermanExercises.has(it.id) }.map { it.id }
        assertTrue(missing.isEmpty(), missing.toString())
        assertTrue(Trophies.all.all { trophyHasGerman(it.id) })
        L.lang = Lang.DE
        try {
            for (e in Library.builtIn) {
                val lines = Font.wrap(HowTos.cueText(e).uppercase(), 104)
                assertTrue(lines.size <= 4, "${e.id}: $lines")
            }
            assertEquals(3, T9.score(Library.get("bench")!!.label(), "22"))
        } finally { L.lang = Lang.EN }
    }

    @Test fun progressionAddsWeightWhenAllRepsHit() {
        val db = Db(MemoryStore(), ZONE)
        val ex = Library.get("bench")!!
        db.setConfig(ex.id, ExConfig(reps = 10))
        db.addWorkout(Workout(1, 0, 1000))
        repeat(3) { db.addSet(SetLog(10L + it, 1, ex.id, 5000, 10, 100L + it)) }
        assertEquals(Suggestion(5250, 10, true), Progression.suggest(db, ex))
    }

    @Test fun progressionKeepsWeightOnMissedReps() {
        val db = Db(MemoryStore(), ZONE)
        val ex = Library.get("lateral_raise")!!
        db.setConfig(ex.id, ExConfig(reps = 12))
        db.addWorkout(Workout(1, 0, 1000))
        db.addSet(SetLog(10, 1, ex.id, 800, 12, 100))
        db.addSet(SetLog(11, 1, ex.id, 800, 10, 101))
        assertEquals(800, Progression.suggest(db, ex).weight)
    }

    @Test fun repRangeRaisesRepsFirst() {
        val db = Db(MemoryStore(), ZONE)
        val ex = Library.get("lateral_raise")!!
        db.setConfig(ex.id, ExConfig(repMin = 8, repMax = 12))
        db.addWorkout(Workout(1, 0, 1000))
        db.addSet(SetLog(10, 1, ex.id, 800, 9, 100))
        assertEquals(Suggestion(800, 10, false).weight, Progression.suggest(db, ex).weight)
        assertEquals(10, Progression.suggest(db, ex).reps)
        db.addWorkout(Workout(2, 2000, 3000))
        db.addSet(SetLog(20, 2, ex.id, 800, 12, 2100))
        assertEquals(Suggestion(925, 8, true), Progression.suggest(db, ex))
    }

    @Test fun prDetection() {
        val db = Db(MemoryStore(), ZONE)
        assertFalse(Progression.isPr(db, "bench", 5000, 5))
        db.addSet(SetLog(1, 1, "bench", 5000, 5, 1))
        assertTrue(Progression.isPr(db, "bench", 5250, 1))
        assertTrue(Progression.isPr(db, "bench", 5000, 6))
        assertFalse(Progression.isPr(db, "bench", 4000, 12))
    }

    @Test fun streakAndBody() {
        val now = at(2026, 11, 30, 18)
        val db = Db(MemoryStore(), ZONE)
        seed(db, now - 86_400_000L, 6)
        val st = Stats(db, now)
        assertEquals(6, st.bestStreak)
        assertEquals(2, st.body[Group.LEGS])
        assertFalse(st.sleepy)
    }

    @Test fun workoutFlowWithUndoAndFinish() {
        val clock = FakeClock(at(2026, 11, 30, 18))
        val db = Db(MemoryStore(), ZONE)
        seed(db, clock.t - 86_400_000L, 1)
        val p = NoPlatform()
        val app = App(db, p, clock)
        app.key(Key.OK)
        assertTrue(app.screen is SetScreen)
        app.key(Key.OK)
        assertTrue(app.screen is RestScreen)
        assertEquals(1, app.session!!.item!!.done)
        app.key(Key.OK)
        app.key(Key.STAR)
        app.key(Key.OK) // undo is the first menu entry
        assertEquals(0, app.session!!.item!!.done)
        app.key(Key.OK)
        clock.advance(200_000)
        app.tick()
        assertTrue(app.screen is SetScreen)
        assertTrue(Fx.REST_OVER in p.events)
        app.key(Key.BACK)
        assertTrue(app.screen is HomeScreen)
        assertTrue(app.session != null)
        app.key(Key.OK)
        assertTrue(app.screen is SetScreen)
        app.finishWorkout()
        assertTrue(app.screen is SummaryScreen)
        assertEquals(null, db.get("session"))
        assertTrue(db.workouts.last().end != null)
    }

    @Test fun exportImportRoundTrip() {
        val db = Db(MemoryStore(), ZONE)
        seed(db, at(2026, 11, 30, 18), 2)
        val json = db.exportJson()
        val db2 = Db(MemoryStore(), ZONE)
        db2.importJson(json)
        assertEquals(db.sets.size, db2.sets.size)
        assertEquals(db.routines.size, db2.routines.size)
        assertTrue(db.exportCsv().lines().size > db.sets.size)
    }
}
