package app.blobfit.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SoundTest {
    private fun app(): Triple<App, NoPlatform, FakeClock> {
        val clock = FakeClock(at(2026, 11, 30, 18))
        val p = NoPlatform()
        return Triple(App(Db(MemoryStore(), ZONE), p, clock, Lang.EN), p, clock)
    }

    @Test fun everySoundHasItsWav() {
        for (fx in Fx.entries) assertNotNull(Fx::class.java.getResource("sounds/${fx.file}.wav"), fx.file)
    }

    @Test fun animationCuesAreAllV2Sounds() {
        // Every cue in the spec resolves to a v2 sound (an unknown name would be dropped silently).
        val text = Anims::class.java.getResourceAsStream("animations.json")!!.bufferedReader().readText()
        val cues = Regex("\\[\"([a-z_]+)[^\"]*\", *\\d+]").findAll(text).map { it.groupValues[1] }.toSet()
        for (c in cues) assertNotNull(Fx.byFile(c), c)
    }

    @Test fun neverTwoAtOnceAndSmallNeverCutsBig() {
        val (app, p, clock) = app()
        app.sound(Fx.SET_OK)
        app.sound(Fx.PR)          // bigger replaces set_ok
        app.sound(Fx.CLICK)       // smaller is dropped while PR plays
        assertEquals(listOf(Fx.SET_OK, Fx.PR), p.events)
        clock.advance(Fx.PR.ms + 1L)
        app.sound(Fx.CLICK)       // after it ends, anything plays
        app.sound(Fx.REST_OVER)   // the alert beats everything
        assertEquals(listOf(Fx.SET_OK, Fx.PR, Fx.CLICK, Fx.REST_OVER), p.events)
        app.db.soundOn = false
        app.sound(Fx.EGG_HATCH)
        assertEquals(4, p.events.size)
    }

    @Test fun lengthsComeFromTheWavFiles() {
        assertTrue(Fx.TROPHY_GOLD.ms in 1050..1200, "${Fx.TROPHY_GOLD.ms}")
        assertTrue(Fx.EGG_HATCH.ms > Fx.TROPHY_PLATINUM.ms)
        for (fx in Fx.entries) assertTrue(fx.ms > 0, fx.file)
    }

    @Test fun xpTicksClimbCEG() {
        val ticks = Anims["workout_done"].sounds.filter { it.fx == Fx.CLICK && it.frame >= 8 }.map { it.semitones }
        assertEquals(listOf(0, 4, 7, 12, 16, 19), ticks)
        for (t in ticks) assertTrue(t % 12 in setOf(0, 4, 7), "only C, E and G")
    }
}
