package app.blobfit.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AnimTest {
    private val now = at(2026, 11, 30, 18, 0)

    @Test fun everySpecAnimationLoadsAndDraws() {
        val ids = Anims.all().map { it.id }.toSet()
        for (id in listOf("idle", "idle_strong", "react_hop", "react_flex", "react_phew", "pr_flash", "poke", "egg_idle", "egg_hatch",
            "level_up", "glow_up", "trophy_toast", "workout_done", "welcome_back", "mood_sleepy", "mood_tired", "mood_slouch",
            "stage_up", "evolve_adult", "doze_night", "rest_day", "demo_press_heavy")) assertTrue(id in ids, "missing $id")
        val fb = Fb()
        for (a in Anims.all()) for (i in a.frames.indices) Anims.draw(fb, a, i, 60, 100, 2, AnimCtx())
    }

    @Test fun everyExerciseHasADemo() {
        for (ex in Library.builtIn) assertTrue(Anims.demoFor(ex.pattern, ex.equip, ex.id).id.startsWith("demo_"), ex.id)
        assertEquals("demo_bench_lie", Anims.demoFor(Pattern.PRESS, Equip.BARBELL, "bench").id)
    }

    @Test fun oneShotsEndAndKeysSkipThem() {
        val p = Player(Anims["workout_done"], 0)
        assertTrue(!p.done(1000))
        assertTrue(p.skip(1000))
        assertTrue(p.done(1000))
        assertEquals(Anims["workout_done"].frames.lastIndex, p.index(1000))
    }

    @Test fun summaryPlaysTheCelebrationThenCloses() {
        val clock = FakeClock(now)
        val db = Db(MemoryStore(), ZONE)
        seed(db, now - 86_400_000L, 2)
        val app = App(db, NoPlatform(), clock, Lang.EN)
        app.key(Key.OK)
        app.key(Key.OK)
        app.key(Key.BACK_LONG)
        if (app.screen !is SummaryScreen) app.finishWorkout()
        assertTrue(app.screen is SummaryScreen)
        assertEquals("workout_done", app.oneShot?.anim?.id)
        var n = 0
        val fb = Fb()
        while (!(app.screen as SummaryScreen).final && n++ < 200) { clock.advance(250); app.tick(); app.render(fb) }
        clock.advance(1000); app.tick()
        assertTrue(app.screen is SummaryScreen, "summary waits for a key")
        app.key(Key.OK)
        assertTrue(app.screen is HomeScreen, "OK closes")
        assertTrue((app.platform as NoPlatform).exited, "close leaves the app, as on a real phone")
    }

    @Test fun pokeEveryTenthSaysHey() {
        val clock = FakeClock(now)
        val db = Db(MemoryStore(), ZONE)
        seed(db, now - 86_400_000L, 2)
        val app = App(db, NoPlatform(), clock, Lang.EN)
        app.render(Fb())
        repeat(10) { app.key(Key.D0); clock.advance(50) }
        assertEquals("poke", app.oneShot?.anim?.id)
        assertEquals(10, app.pokes)
    }

    @Test fun twoMissedWeeksMakeItTired() {
        val db = Db(MemoryStore(), ZONE)
        seed(db, now - 15 * 86_400_000L, 3)
        val st = Stats(db, now)
        assertEquals(2, st.missedWeeks)
        assertTrue(st.tired)
        assertTrue(st.daysAway >= 8)
    }
}
