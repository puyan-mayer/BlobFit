package app.blobfit.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TrophyTest {
    private val now = at(2026, 11, 30, 18, 0)

    @Test fun fortyNineUniqueTrophiesWithinTheTextRules() {
        assertEquals(49, Trophies.all.size)
        assertEquals(49, Trophies.all.map { it.id }.toSet().size)
        for (t in Trophies.all) {
            assertTrue(t.name.length <= 16, t.id)
            assertTrue(t.how.length <= 51, t.id)
            assertTrue(!t.secret || t.teaser.isNotEmpty(), t.id)
            assertTrue(trophyHasGerman(t.id), t.id)
        }
    }

    @Test fun historyUnlocksTheUsualOnes() {
        val db = Db(MemoryStore(), ZONE)
        seed(db, now - 86_400_000L, 7)
        val got = Trophies.newlyEarned(db, Stats(db, now)).map { it.id }.toSet()
        for (id in listOf("first_sweat", "regular", "week_won", "four_in_a_row", "one_tonne", "explorer", "hello_world", "balanced_week", "leg_day_survivor"))
            assertTrue(id in got, id)
        assertTrue("boop" !in got)
    }

    @Test fun pokesAndTheCheatCodeCount() {
        val clock = FakeClock(now)
        val db = Db(MemoryStore(), ZONE)
        seed(db, now - 86_400_000L, 2)
        val app = App(db, NoPlatform(), clock, Lang.EN)
        app.render(Fb())
        repeat(10) { app.key(Key.D0); clock.advance(50) }
        assertTrue("boop" in db.trophies)
        for (k in listOf(Key.D2, Key.D5, Key.D6, Key.D2)) app.key(k)
        assertTrue("cheat_code" in db.trophies)
    }
}
