package app.blobfit.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Small flows a person walks through with keys and taps. */
class FlowTest {
    private val now = at(2026, 11, 30, 18)

    private fun app(p: NoPlatform = NoPlatform()): Pair<App, Db> {
        val db = Db(MemoryStore(), ZONE)
        db.onboarded = true
        db.setRoutines(Templates.routines(Template.FULL_BODY))
        return App(db, p, FakeClock(now), Lang.EN) to db
    }

    private fun App.settingsRow(i: Int) { go(SettingsScreen(this)); repeat(i) { key(Key.DOWN) } }

    @Test fun pickerSearchesByLettersFromAKeyboardAndByKeypadDigits() {
        val (app, _) = app()
        var picked: String? = null
        app.go(PickerScreen(app, PickMode.ROUTINE, onPick = { picked = it.id }))
        "bench".forEach { app.char(it) }
        app.key(Key.OK)
        assertEquals("bench", picked)

        picked = null
        app.go(PickerScreen(app, PickMode.ROUTINE, onPick = { picked = it.id }))
        listOf(2, 3, 6, 2, 4).forEach { app.key(Key.digit(it)) }
        app.key(Key.OK)
        assertEquals("bench", picked)
    }

    @Test fun restoreAsksFirstAndCancelIsTheDefault() {
        val p = NoPlatform()
        val (app, _) = app(p)
        app.settingsRow(9)
        app.key(Key.OK)
        assertTrue(app.screen is ConfirmScreen)
        app.key(Key.OK)
        assertEquals(0, p.importRequests, "a quick OK keeps the data")
        assertTrue(app.screen is SettingsScreen)
        app.key(Key.OK); app.key(Key.DOWN); app.key(Key.OK)
        assertEquals(1, p.importRequests)
    }

    @Test fun loadingATemplateAsksBeforeReplacingRoutines() {
        val (app, db) = app()
        val before = db.routines.map { it.id }
        app.settingsRow(3)
        app.key(Key.OK)
        assertTrue(app.screen is TemplateScreen)
        app.key(Key.DOWN) // PPL
        app.key(Key.OK)
        assertTrue(app.screen is ConfirmScreen)
        app.key(Key.BACK)
        assertEquals(before, db.routines.map { it.id }, "back keeps the old routines")
        app.key(Key.OK); app.key(Key.DOWN); app.key(Key.OK)
        assertTrue(db.routines.map { it.id } != before)
    }

    @Test fun poundClearsANameOnlyOnTheSecondPress() {
        val (app, db) = app()
        db.blobName = "Mochi"
        app.settingsRow(0)
        app.key(Key.OK)
        app.key(Key.POUND)
        app.key(Key.OK)
        assertEquals("Mochi", db.blobName)
        app.settingsRow(0)
        app.key(Key.OK)
        app.key(Key.POUND); app.key(Key.POUND)
        app.key(Key.D2); app.key(Key.OK)
        assertEquals("A", db.blobName)
    }

    @Test fun hintsCanBeSwitchedOffForGood() {
        val (app, db) = app()
        assertTrue(app.showHints)
        app.settingsRow(6)
        app.key(Key.OK)
        assertEquals(false, app.showHints)
        db.launches = 0
        assertEquals(false, app.showHints, "an explicit choice wins over the first launches")
    }

    @Test fun exportFailureIsShown() {
        val p = NoPlatform().apply { exportOk = false }
        val (app, _) = app(p)
        app.settingsRow(8)
        app.key(Key.OK)
        val fb = Fb(); app.render(fb)
        assertTrue(app.screen is SettingsScreen)
    }

    @Test fun aTapOnTheSceneDoesNotLogASet() {
        val (app, db) = app()
        app.key(Key.OK)
        assertTrue(app.screen is SetScreen)
        app.render(Fb())
        app.tap(60, 50)
        assertEquals(0, db.sets.size, "the scene is not a button")
        app.tap(60, 155)
        assertEquals(1, db.sets.size, "the OK key in the bar is")
    }

    @Test fun t9IgnoresSmallWords() {
        // "the" is 843 and "mit" is 648: neither should count as a word start.
        assertEquals(0, T9.score("Row with the cable", "843"))
        assertEquals(3, T9.score("Row with the cable", "222"))
        assertEquals(0, T9.score("Rudern mit Kabel", "648"))
        assertEquals(3, T9.score("The", "843"), "a name of only small words still matches")
    }

    @Test fun customExerciseAsksForGroupAndEquipment() {
        val (app, db) = app()
        var picked: Exercise? = null
        app.go(CustomKindScreen(app, "Sled push", Group.LEGS, onDone = { g, e -> picked = db.addCustom("Sled push", g, e) }, onCancel = {}))
        app.key(Key.DOWN); app.key(Key.RIGHT) // MACHINE -> CABLE
        app.key(Key.OK)
        assertEquals(Group.LEGS, picked?.group)
        assertEquals(Equip.CABLE, picked?.equip)
        // It survives a reload.
        val again = Db(db.store, ZONE)
        assertEquals(Equip.CABLE, again.exercise(picked!!.id)?.equip)
    }

    @Test fun firstLaunchToFirstSetIsSixPresses() {
        val db = Db(MemoryStore(), ZONE)
        val app = App(db, NoPlatform(), FakeClock(now), Lang.DE)
        assertTrue(app.screen is NameScreen, "no language screen: the phone's language is used")
        repeat(3) { app.key(Key.OK) } // name, goal, template
        assertTrue(app.screen is RoutinesScreen, "the plan is shown before the first workout")
        app.key(Key.STAR) // start with the plan as it is
        assertTrue(app.screen is HomeScreen)
        assertEquals(false, db.minimal, "everyone starts playful")
        app.key(Key.OK) // start
        app.key(Key.OK) // log
        assertEquals(1, db.sets.size)
    }

    @Test fun onboardingLetsYouFixThePlanBeforeTheFirstWorkout() {
        val db = Db(MemoryStore(), ZONE)
        val app = App(db, NoPlatform(), FakeClock(now), Lang.EN)
        repeat(3) { app.key(Key.OK) }
        app.key(Key.OK) // open day A
        assertTrue(app.screen is RoutineEditScreen)
        val first = db.routines[0].items[0].exId
        app.key(Key.D0) // the gym has no squat rack: remove it
        assertTrue(db.routines[0].items.none { it.exId == first })
        app.key(Key.BACK)
        assertTrue(app.screen is RoutinesScreen && (app.screen as RoutinesScreen).onboarding, "back lands on the plan, not Settings")
        assertEquals(false, db.onboarded)
        app.key(Key.STAR)
        assertTrue(db.onboarded && app.screen is HomeScreen)
    }

    @Test fun buildMyOwnStartsEmptyAndDropsEmptyDays() {
        val db = Db(MemoryStore(), ZONE)
        val app = App(db, NoPlatform(), FakeClock(now), Lang.EN)
        app.key(Key.OK); app.key(Key.OK)
        repeat(Template.entries.indexOf(Template.CUSTOM)) { app.key(Key.DOWN) }
        app.key(Key.OK)
        assertTrue(db.routines.isEmpty())
        app.key(Key.OK) // + new day
        "Arms".forEach { app.char(it) }
        app.key(Key.OK)
        assertTrue(app.screen is RoutineEditScreen)
        app.key(Key.BACK)
        app.key(Key.STAR)
        assertTrue(db.routines.isEmpty(), "a day without exercises is not kept")
        assertTrue(app.screen is HomeScreen)
    }

    @Test fun aboutHasTheSafetyNote() {
        val (app, _) = app()
        app.go(AboutScreen(app))
        app.key(Key.DOWN); app.key(Key.DOWN)
        app.key(Key.OK)
        assertEquals(listOf("hi@puyan.de"), (app.platform as NoPlatform).mails, "OK on the last About page opens the mail app")
    }
}
