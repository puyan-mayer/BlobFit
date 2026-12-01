package app.blobfit.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MinimalTest {
    private val now = at(2026, 11, 30, 18)

    @Test fun newBlobStartsWeakEverywhere() {
        val st = Stats(Db(MemoryStore(), ZONE), now)
        assertEquals(mapOf(Group.PUSH to 0, Group.PULL to 0, Group.LEGS to 0), st.body)
    }

    @Test fun minimalTrophiesUnlockQuietly() {
        val clock = FakeClock(now)
        val db = Db(MemoryStore(), ZONE)
        db.onboarded = true
        db.minimal = true
        val p = NoPlatform()
        val app = App(db, p, clock)
        app.startFree()
        app.addExercise(db.exercise("bench")!!)
        app.go(SetScreen(app))
        app.confirmSet(4000, 8)
        app.checkTrophies(app.stats())
        assertTrue(db.trophies.isNotEmpty(), "the first set unlocks a trophy")
        assertTrue(p.events.none { it.tier == 4 }, "no trophy jingle in minimal mode")
        assertEquals(false, app.toastShowing)
    }
}

class AlarmAndBusyTest {
    private val now = at(2026, 11, 30, 18)

    @Test fun restAlarmFiresAwayFromTheRestScreen() {
        val clock = FakeClock(now)
        val db = Db(MemoryStore(), ZONE)
        db.onboarded = true
        db.setRoutines(listOf(Routine("r", "R", listOf(RoutineItem("bench", 3)))))
        val p = NoPlatform()
        val app = App(db, p, clock)
        app.key(Key.OK)
        app.confirmSet(4000, 8)
        assertTrue(app.screen is RestScreen)
        app.key(Key.STAR)                  // rest menu open
        val menu = app.screen
        clock.advance(400_000)
        app.tick()
        assertTrue(Fx.REST_OVER in p.events)
        assertTrue(Buzz.REST_OVER in p.buzzes)
        assertTrue(app.screen === menu, "the alarm does not pull you out of the menu")
        assertEquals(0L, app.session!!.restUntil)
    }

    @Test fun idleListScreensDoNotRedraw() {
        val clock = FakeClock(now)
        val db = Db(MemoryStore(), ZONE)
        db.onboarded = true
        val app = App(db, NoPlatform(), clock)
        app.go(SettingsScreen(app))
        clock.advance(5000)
        assertEquals(false, app.tick())
    }

    @Test fun keyCounterWaitsForFlush() {
        val store = MemoryStore()
        val db = Db(store, ZONE)
        db.onboarded = true
        val app = App(db, NoPlatform(), FakeClock(now))
        repeat(5) { app.key(Key.DOWN) }
        assertEquals(null, store.kv[Counters.KEYS])
        app.pause()
        assertEquals("5", store.kv[Counters.KEYS])
    }
}
