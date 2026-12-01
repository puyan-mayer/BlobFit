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
