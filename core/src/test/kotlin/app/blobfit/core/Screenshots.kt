package app.blobfit.core

import java.awt.image.BufferedImage
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import javax.imageio.ImageIO

/** Test clock that we can move forward by hand. */
class FakeClock(var t: Long) : () -> Long {
    override fun invoke() = t
    fun advance(ms: Long) { t += ms }
}

fun savePng(fb: Fb, file: File, scale: Int = 3) {
    val img = BufferedImage(fb.w * scale, fb.h * scale, BufferedImage.TYPE_INT_ARGB)
    for (y in 0 until fb.h * scale) for (x in 0 until fb.w * scale) img.setRGB(x, y, fb.px[(y / scale) * fb.w + x / scale])
    file.parentFile.mkdirs()
    ImageIO.write(img, "png", file)
}

val ZONE: ZoneId = ZoneId.of("Europe/Berlin")
fun at(y: Int, m: Int, d: Int, h: Int, min: Int = 0) = LocalDateTime.of(y, m, d, h, min).atZone(ZONE).toInstant().toEpochMilli()

/** Fills a database with [weeks] weeks of Push/Pull/Legs history ending before [end]. */
fun seed(db: Db, end: Long, weeks: Int, perWeek: Int = 3, skipLastWeek: Boolean = false) {
    db.onboarded = true
    db.blobName = "Mochi"
    db.weeklyGoal = 3
    db.setRoutines(Templates.routines(Template.PPL))
    val base = mapOf(
        "bench" to 4000, "db_shoulder_press" to 1400, "db_incline" to 1600, "lateral_raise" to 600, "pushdown" to 2000,
        "lat_pulldown" to 4000, "cable_row" to 4000, "face_pull" to 1500, "db_curl" to 1000, "hammer_curl" to 1000,
        "leg_press" to 8000, "rdl" to 4000, "leg_curl" to 3000, "leg_ext" to 3000, "calf_raise" to 4000,
    )
    val day = 86_400_000L
    var routine = 0
    val start = end - weeks * 7 * day
    for (w in 0 until weeks) {
        if (skipLastWeek && w == weeks - 1) continue
        for (k in 0 until perWeek) {
            val t0 = start + w * 7 * day + k * 2 * day + 18 * 3_600_000L
            val r = db.routines[routine % 3]; routine++
            val wo = Workout(db.newId(), t0, null, r.id)
            db.addWorkout(wo)
            var t = t0
            for (item in r.items) {
                val ex = db.exercise(item.exId)!!
                val weight = (base[ex.id] ?: 2000) + (w / 2) * db.stepFor(ex)
                repeat(item.sets) { i ->
                    t += 150_000
                    val reps = if (i == 2 && w % 2 == 0) 9 else 10
                    val pr = Progression.isPr(db, ex, weight, reps)
                    db.addSet(SetLog(db.newId(), wo.id, ex.id, weight, reps, t, pr))
                }
            }
            db.updateWorkout(wo.copy(end = t + 60_000))
        }
        db.nextRoutine = routine % 3
    }
}

/** Renders every screen to PNG so the UI can be reviewed without a phone. */
fun main(args: Array<String>) {
    val dir = File(args.firstOrNull() ?: "build/screens")
    dir.mkdirs()
    dir.listFiles()?.forEach { it.delete() }
    renderAll(dir, Lang.DE, "de-")
    renderAll(dir, Lang.EN, "")
}

fun renderAll(dir: File, lang: Lang, prefix: String) {
    val fb = Fb()
    val now = at(2026, 11, 30, 18, 0)

    fun shot(app: App, name: String, keepToast: Boolean = false) {
        if (!keepToast) app.clearToasts()
        app.tick(); app.render(fb)
        savePng(fb, File(dir, "$prefix$name.png"))
    }

    fun press(app: App, clock: FakeClock, vararg keys: Key) { for (k in keys) { app.key(k); clock.advance(50) } }

    // ---- Onboarding and first run ----
    run {
        val clock = FakeClock(now)
        val app = App(Db(MemoryStore(), ZONE), NoPlatform(), clock, lang)
        shot(app, "onboard-1-name")
        press(app, clock, Key.OK)
        shot(app, "onboard-2-goal")
        press(app, clock, Key.OK)
        shot(app, "onboard-3-template")
        press(app, clock, Key.OK)
        shot(app, "onboard-4-plan")
        press(app, clock, Key.OK)
        shot(app, "onboard-4-plan-day")
        press(app, clock, Key.BACK, Key.STAR)
        clock.advance(4000)
        shot(app, "home-egg")
        // First set hatches the egg.
        press(app, clock, Key.OK)
        shot(app, "set-first-time")
        press(app, clock, Key.D4, Key.D0, Key.OK)
        clock.advance(300)
        shot(app, "hatch")
        clock.advance(500)
        shot(app, "hatch-split")
    }

    // ---- Minimal mode ----
    run {
        val clock = FakeClock(now)
        val db = Db(MemoryStore(), ZONE)
        seed(db, now - 86_400_000L, 7)
        db.minimal = true
        val app = App(db, NoPlatform(), clock, lang)
        db.launches = 9
        clock.advance(1500)
        shot(app, "minimal-home")
        app.go(SettingsScreen(app))
        repeat(7) { press(app, clock, Key.DOWN) }
        shot(app, "minimal-settings")
    }

    // ---- Set screens in their gym scenes ----
    run {
        val clock = FakeClock(now)
        val db = Db(MemoryStore(), ZONE)
        seed(db, now - 86_400_000L, 7)
        val app = App(db, NoPlatform(), clock, lang)
        db.launches = 9
        app.startFree()
        for ((id, kg) in listOf("chest_press" to 0, "leg_press" to 0, "lat_pulldown" to 0, "rower" to 0, "stairs" to 0, "squat" to 0)) {
            app.addExercise(db.exercise(id)!!)
            app.go(SetScreen(app))
            if (kg > 0) press(app, clock, *"$kg".map { Key.valueOf("D$it") }.toTypedArray())
            clock.advance(900)
            shot(app, "set-scene-$id")
        }
    }

    // ---- Trained blob: home, workout, stats ----
    run {
        val clock = FakeClock(now)
        val db = Db(MemoryStore(), ZONE)
        seed(db, now - 86_400_000L, 7)
        val app = App(db, NoPlatform(), clock, lang)
        db.launches = 1
        clock.advance(1500)
        shot(app, "home-wish")
        clock.advance(6620)
        shot(app, "home")
        press(app, clock, Key.D0)
        clock.advance(120)
        shot(app, "home-poke")
        repeat(9) { press(app, clock, Key.D0) }
        clock.advance(100)
        shot(app, "home-hey")
        clock.advance(2000)
        app.toast("SILVER: FOUR IN A ROW", Tier.SILVER.color, trophy = true)
        shot(app, "toast-trophy", keepToast = true)
        app.clearToasts()

        press(app, clock, Key.OK)
        shot(app, "set")
        press(app, clock, Key.RIGHT)
        shot(app, "set-reps")
        press(app, clock, Key.LEFT, Key.UP)
        shot(app, "set-stepper")
        press(app, clock, Key.D0)
        shot(app, "set-weight-0")
        press(app, clock, Key.BACK, Key.D1, Key.D2, Key.D0)
        clock.advance(700)
        shot(app, "set-weight-120")
        press(app, clock, Key.BACK, Key.BACK, Key.BACK)
        press(app, clock, Key.OK)
        clock.advance(400)
        shot(app, "rest-reaction")
        clock.advance(25_000)
        shot(app, "rest")
        press(app, clock, Key.STAR)
        shot(app, "rest-menu")
        press(app, clock, Key.D4)
        shot(app, "picker-recent")
        press(app, clock, Key.RIGHT)
        shot(app, "picker-push")
        press(app, clock, Key.POUND)
        shot(app, "howto-bench")
        press(app, clock, Key.BACK)
        press(app, clock, Key.D2, Key.D3, Key.D6)
        shot(app, "picker-t9")
        press(app, clock, Key.BACK, Key.BACK, Key.BACK, Key.BACK)
        // Superset with the next exercise: menu digit 5, then skip the rest.
        press(app, clock, Key.STAR, Key.D5)
        press(app, clock, Key.OK)
        shot(app, "set-superset")
        press(app, clock, Key.STAR)
        shot(app, "action-menu")
        press(app, clock, Key.D6)
        shot(app, "menu-exercise")
        press(app, clock, Key.DOWN, Key.DOWN, Key.OK)
        shot(app, "exercise-setup")
        press(app, clock, Key.BACK)
        press(app, clock, Key.BACK)
        shot(app, "home-workout-open")
        press(app, clock, Key.OK, Key.STAR, Key.D9)
        clock.advance(250)
        shot(app, "summary-jump")
        clock.advance(650)
        shot(app, "summary-xp")
        clock.advance(600)
        shot(app, "summary")
        // Level up and growth play after, then the summary waits for OK.
        var n = 0
        while (!(app.screen as SummaryScreen).final && n++ < 60) {
            clock.advance(250); app.tick()
            if (n == 3) shot(app, "summary-after")
        }
        clock.advance(500)
        shot(app, "summary-end")
        press(app, clock, Key.OK)
        check(app.screen is HomeScreen) { "summary did not close" }
        press(app, clock, Key.POUND)
        shot(app, "stats")
        press(app, clock, Key.RIGHT, Key.DOWN, Key.DOWN)
        shot(app, "stats-exercises")
        press(app, clock, Key.RIGHT, Key.DOWN, Key.DOWN, Key.DOWN, Key.DOWN, Key.DOWN)
        shot(app, "stats-trophies")
        press(app, clock, Key.RIGHT)
        shot(app, "stats-blobdex")
        press(app, clock, Key.BACK, Key.STAR)
        shot(app, "settings")
        press(app, clock, Key.DOWN, Key.DOWN, Key.OK)
        shot(app, "routines")
        press(app, clock, Key.OK)
        shot(app, "routine-edit")
        press(app, clock, Key.BACK, Key.BACK, Key.UP, Key.OK)
        shot(app, "about")
        press(app, clock, Key.DOWN)
        shot(app, "about-grow")
        press(app, clock, Key.DOWN)
        shot(app, "about-safety")
    }

    // ---- A workout with new records: each PR gets its own beat ----
    run {
        val clock = FakeClock(now)
        val db = Db(MemoryStore(), ZONE)
        seed(db, now - 86_400_000L, 7)
        val app = App(db, NoPlatform(), clock, lang)
        db.launches = 20
        clock.advance(9000)
        app.startRoutine()
        val s = app.session!!
        for (i in 0 until 2) {
            val ex = db.exercise(s.item!!.exId)!!
            val best = db.sets.filter { it.exId == ex.id }.maxOfOrNull { it.weight } ?: 4000
            app.confirmSet(best + db.stepFor(ex), 8)
            clock.advance(2000); app.tick()
            if (app.screen is RestScreen) press(app, clock, Key.OK)
            app.session?.let { ss -> ss.cur = app.nextUnfinished(ss.cur).coerceAtLeast(0) }
        }
        app.clearToasts()
        app.finishWorkout()
        clock.advance(2300); app.tick()
        shot(app, "summary-pr")
        var n = 0
        while (!(app.screen as SummaryScreen).final && n++ < 80) { clock.advance(250); app.tick() }
        clock.advance(500)
        shot(app, "summary-prs")
    }

    // ---- Free workout and custom exercise ----
    run {
        val clock = FakeClock(now)
        val db = Db(MemoryStore(), ZONE)
        seed(db, now - 86_400_000L, 2)
        val app = App(db, NoPlatform(), clock, lang)
        press(app, clock, Key.LEFT)
        press(app, clock, Key.UP)
        press(app, clock, Key.OK)
        press(app, clock, Key.D2, Key.D2)
        clock.advance(1000)
        press(app, clock, Key.D6, Key.D6, Key.D6)
        clock.advance(1000)
        press(app, clock, Key.D9, Key.D9)
        clock.advance(1000)
        shot(app, "text-entry")
        press(app, clock, Key.OK, Key.DOWN, Key.RIGHT)
        shot(app, "custom-kind")
        press(app, clock, Key.POUND)
        // Confirms before replacing data.
        app.go(SettingsScreen(app))
        repeat(9) { press(app, clock, Key.DOWN) }
        press(app, clock, Key.OK)
        shot(app, "confirm-restore")
    }

    // ---- How-to previews for a few exercise types ----
    run {
        val clock = FakeClock(now)
        val db = Db(MemoryStore(), ZONE)
        seed(db, now - 86_400_000L, 1)
        val app = App(db, NoPlatform(), clock, lang)
        for (id in listOf("lat_pulldown", "rdl", "treadmill", "leg_press", "adductor", "assisted_pullup", "side_plank")) {
            app.go(HowToScreen(app, listOf(db.exercise(id)!!), 0, L.pick, onOk = {}, back = {}))
            shot(app, "howto-$id")
        }
        // A new exercise in a workout: the set screen offers the how-to.
        app.go(HomeScreen(app))
        press(app, clock, Key.LEFT)
        app.addExercise(db.exercise("goblet_squat")!!)
        app.go(SetScreen(app))
        shot(app, "set-new-exercise")
        press(app, clock, Key.STAR, Key.D6)
        shot(app, "menu-how-to")
    }

    // ---- Sleepy blob after a missed week ----
    run {
        val clock = FakeClock(now)
        val db = Db(MemoryStore(), ZONE)
        seed(db, now - Rules.WELCOME_BACK_DAYS * 86_400_000L, 3, perWeek = 1)
        val app = App(db, NoPlatform(), clock, lang)
        clock.advance(400)
        shot(app, "home-welcome-back")
        clock.advance(8000)
        shot(app, "home-tired")
    }

    // ---- Night: asleep when opened, then awake and drowsy ----
    run {
        val night = at(2026, 11, 30, 23, 30)
        val clock = FakeClock(night)
        val db = Db(MemoryStore(), ZONE)
        seed(db, night - 86_400_000L, 7)
        val app = App(db, NoPlatform(), clock, lang)
        clock.advance(500)
        shot(app, "home-night")
    }

    // ---- Adult with a form, a few years of training ----
    run {
        val clock = FakeClock(now)
        val db = Db(MemoryStore(), ZONE)
        seed(db, now - 3 * 86_400_000L, 14, perWeek = 3)
        val app = App(db, NoPlatform(), clock, lang)
        clock.advance(8000)
        shot(app, "home-adult")
        press(app, clock, Key.POUND, Key.LEFT)
        shot(app, "stats-blobdex-adult")
    }

    if (lang != Lang.EN) return
    // ---- Component and sprite sheets ----
    val sheet = Fb(3 * 40 + 8, 4 * 38 + 4)
    sheet.clear(Pal.NAVY)
    for (a in 0..2) {
        val x = 4 + a * 40 - Blob.OX
        sheet.blit(Blob.sprite(Look(a, 1, 1), Pose()), x, 2 - Blob.OY + 4)
        sheet.blit(Blob.sprite(Look(1, a, 1), Pose()), x, 40 - Blob.OY + 2)
        sheet.blit(Blob.sprite(Look(1, 1, a), Pose()), x, 78 - Blob.OY)
        sheet.blit(Blob.sprite(Look(a, a, a), Pose(Arms.FLEX, face = Face.HAPPY, sweat = if (a == 2) 1 else 0)), x, 116 - Blob.OY - 2)
    }
    savePng(sheet, File(dir, "sprite-body-levels.png"), 4)

    val faces = Fb(Face.entries.size * 40 + 8, 40)
    faces.clear(Pal.NAVY)
    Face.entries.forEachIndexed { i, f -> faces.blit(Blob.sprite(Look(), Pose(face = f)), 4 + i * 40 - Blob.OX, 4 - Blob.OY + 2) }
    savePng(faces, File(dir, "sprite-faces.png"), 4)

    val eggs = Fb(3 * 40 + 8, 40)
    eggs.clear(Pal.NAVY)
    for (c in 0..2) eggs.blit(Blob.egg(c), 4 + c * 40 - Blob.OX, 4 - Blob.OY + 2)
    savePng(eggs, File(dir, "sprite-egg.png"), 4)

    val poses = Fb(2 * 116, 5 * 46)
    poses.clear(Pal.NAVY)
    Pattern.entries.forEachIndexed { i, p ->
        val eq = when (p) { Pattern.PRESS, Pattern.SQUAT, Pattern.HINGE -> Equip.BARBELL; Pattern.ROW, Pattern.PULL -> Equip.CABLE; Pattern.CARDIO -> Equip.MACHINE; Pattern.CORE -> Equip.BODYWEIGHT; else -> Equip.DUMBBELL }
        Blob.frames(p, eq).forEachIndexed { f, pose ->
            val spr = Blob.sprite(Look(), pose)
            poses.blit(spr, (i % 2) * 116 + f * 56 + (56 - spr.w) / 2, (i / 2) * 46 + 45 - spr.h)
        }
    }
    savePng(poses, File(dir, "sprite-poses.png"), 4)

    // Load levels: barbell, dumbbell and kettlebell at growing weights.
    val rows = listOf(
        Triple(Pattern.PRESS, Equip.BARBELL, intArrayOf(0, 15, 30, 50, 80, 120)),
        Triple(Pattern.CURL, Equip.DUMBBELL, intArrayOf(0, 4, 10, 16, 26, 40)),
        Triple(Pattern.RAISE, Equip.KETTLEBELL, intArrayOf(0, 6, 12, 20, 28, 40)),
    )
    val loads = Fb(6 * 60, rows.size * 54)
    loads.clear(Pal.NAVY)
    rows.forEachIndexed { r, (pat, eq, kgs) ->
        kgs.forEachIndexed { c, kg ->
            val pose = Blob.frames(pat, eq, kg * 100)[0]
            val spr = Blob.sprite(Look(), pose)
            loads.blit(spr, c * 60 + (60 - spr.w) / 2, r * 54 + 45 - spr.h)
            Font.center(loads, "$kg KG", r * 54 + 47, Pal.GOLD, cx = c * 60 + 30)
        }
    }
    savePng(loads, File(dir, "sprite-loads.png"), 4)

    // Every animation from the spec, one strip per animation, each frame on the 120x120 preview stage.
    for (a in Anims.all()) {
        val strip = Fb(a.frames.size * 120, 120)
        var ctx = AnimCtx(look = a.look, xp = 180, pips = 3, pipTotal = 3, goalHit = true, label = "60 KG")
        if (a.id == "stage_up") ctx = ctx.copy(stage = Stage.KID, oldStage = Stage.BABY)
        if (a.id == "evolve_adult") ctx = ctx.copy(stage = Stage.ADULT, oldStage = Stage.TEEN, form = Form.LEGS)
        if (a.id == "glow_up") ctx = ctx.copy(look = Look(2, 1, 1), oldLook = Look(1, 1, 1))
        a.frames.indices.forEach { i ->
            val cell = Fb(120, 120)
            cell.clear(Pal.NAVY)
            cell.fill(0, 101, 120, 19, Pal.NAVY_LIGHT)
            Anims.draw(cell, a, i, 60, 100, 2, ctx)
            for (y in 0 until 120) System.arraycopy(cell.px, y * 120, strip.px, y * strip.w + i * 120, 120)
        }
        savePng(strip, File(dir, "anim-${a.id}.png"), 2)
    }

    // Fixed bars: the bar stays, the blob moves.
    val fixedIds = listOf("pullup", "chinup", "dips", "assisted_dips", "assisted_pullup", "hanging_raise", "inverted_row")
    val fixedSheet = Fb(2 * 60, fixedIds.size * 60)
    fixedSheet.clear(Pal.NAVY)
    fixedIds.forEachIndexed { r, id ->
        val a = Anims.fixed(id)!!
        for (i in a.frames.indices) {
            val cell = Fb(60, 60)
            cell.clear(Pal.NAVY)
            Anims.draw(cell, a, i, 30, 52, 1, AnimCtx())
            for (y in 0 until 60) System.arraycopy(cell.px, y * 60, fixedSheet.px, (r * 60 + y) * fixedSheet.w + i * 60, 60)
        }
    }
    savePng(fixedSheet, File(dir, "sprite-fixed-bars.png"), 3)

    // Equipment: every scene, both frames, at its start weight (scale 1, the blob center at 30).
    val scenes = Equipment.all()
    val perRow = 5
    val eqSheet = Fb(perRow * 2 * 62, ((scenes.size + perRow - 1) / perRow) * 44)
    eqSheet.clear(Pal.NAVY)
    scenes.forEachIndexed { n, sc ->
        val a = Equipment.anim(sc, Anims["idle"])
        for (i in 0..1) {
            val cell = Fb(62, 44)
            cell.clear(if ((n / perRow + n % perRow) % 2 == 0) Pal.NAVY else Pal.NAVY_LIGHT)
            Equipment.draw(cell, sc, a, i, 31, 41, 1, AnimCtx(kg = sc.startKg), sc.startKg)
            val cx = (n % perRow) * 124 + i * 62; val cy = (n / perRow) * 44
            for (y in 0 until 44) System.arraycopy(cell.px, y * 62, eqSheet.px, (cy + y) * eqSheet.w + cx, 62)
        }
    }
    savePng(eqSheet, File(dir, "sprite-equipment.png"), 2)

    // Loads follow the kg: a stack machine and a plate-loaded machine at five weights.
    val loadRows = listOf("chest_press" to listOf(5, 20, 45, 70, 105), "leg_press" to listOf(20, 60, 100, 140, 200))
    val loadSheet = Fb(5 * 124, loadRows.size * 96)
    loadSheet.clear(Pal.NAVY)
    loadRows.forEachIndexed { r, (id, kgs) ->
        val sc = Equipment.of(id)!!
        val a = Equipment.anim(sc, Anims["idle"])
        kgs.forEachIndexed { c, kg ->
            val cell = Fb(124, 96)
            cell.clear(Pal.NAVY)
            Equipment.draw(cell, sc, a, 0, 62, 82, 2, AnimCtx(kg = kg), kg)
            cell.hline(0, 84, 124, Pal.SOFT_GREEN)
            Font.center(cell, "$kg KG", 87, Pal.GOLD, cx = 62)
            for (y in 0 until 96) System.arraycopy(cell.px, y * 124, loadSheet.px, (r * 96 + y) * loadSheet.w + c * 124, 124)
        }
    }
    savePng(loadSheet, File(dir, "sprite-equipment-loads.png"), 2)

    // The trophy list for the review page.
    fun js(v: String) = "\"" + v.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    File(dir, "${prefix}trophies.json").writeText(Trophies.all.joinToString(",\n", "[\n", "\n]") {
        "[${js(it.name)},${js(it.tier.name)},${js(it.how)},${it.secret},${js(it.teaser ?: "")}]"
    })

    val badges = Fb(Equip.entries.size * 14 + 2, 12)
    badges.clear(Pal.NAVY)
    Equip.entries.forEachIndexed { i, e -> badges.blit(Blob.badge(e), 2 + i * 14, 1) }
    savePng(badges, File(dir, "sprite-badges.png"), 6)

    // Components.
    val comp = Fb(120, 160)
    comp.clear(Pal.NAVY)
    // The action line: the one place a tap means OK.
    Font.draw(comp, "OK", 8, 8, Pal.GOLD); Font.draw(comp, "DONE", 22, 8, Pal.WHITE)
    Font.draw(comp, "* MENU", comp.w - 8 - Font.width("* MENU"), 8, Pal.HINT)
    Font.center(comp, "${Font.LEFT} FREE WORKOUT", 22, Pal.HINT)
    Font.draw(comp, "KG", 5, 38, Pal.GOLD)
    comp.panel(4, 45, 54, 17, Pal.WHITE); comp.rect(4, 45, 54, 17, Pal.GOLD)
    Font.draw(comp, "42.5", 4 + (54 - Font.width("42.5", 2)) / 2, 49, Pal.BLACK, 2)
    Font.draw(comp, "REPS", 63, 38, Pal.SHADE)
    comp.panel(62, 45, 54, 17, Pal.NAVY_LIGHT)
    Font.draw(comp, "10", 62 + (54 - Font.width("10", 2)) / 2, 49, Pal.WHITE, 2)
    comp.panel(4, 68, 112, 10, Pal.SOFT_GREEN); Font.draw(comp, "SELECTED ROW", 7, 71, Pal.BLACK)
    Font.draw(comp, "LIST ROW", 7, 81, Pal.WHITE)
    comp.bar(4, 92, 112, 5, 0.6f, Pal.GOLD)
    comp.bar(4, 99, 112, 4, 0.35f, Pal.SOFT_GREEN)
    Scene.bubble(comp, "ONE MORE!", 30, 120)
    Scene.cup(comp, 70, 108, Tier.BRONZE.color); Scene.cup(comp, 81, 108, Tier.SILVER.color)
    Scene.cup(comp, 92, 108, Tier.GOLD.color); Scene.cup(comp, 103, 108, Tier.PLATINUM.color)
    comp.panel(4, 124, 37, 12, Pal.NAVY_LIGHT); Font.draw(comp, "0", 7, 128, Pal.GOLD); Font.draw(comp, "BUSY", 13, 128, Pal.WHITE)
    savePng(comp, File(dir, "components.png"), 4)

    // Font specimen.
    val font = Fb(120, 52)
    font.clear(Pal.NAVY)
    Font.draw(font, "ABCDEFGHIJKLMNOPQRSTU", 3, 3, Pal.WHITE)
    Font.draw(font, "VWXYZ ÄÖÜ 0123456789", 3, 11, Pal.WHITE)
    Font.draw(font, ".,:;!?-+=/*#()'\"%<>_&", 3, 19, Pal.WHITE)
    Font.draw(font, "${Font.UP}${Font.DOWN}${Font.LEFT}${Font.RIGHT} ${Font.HEART}${Font.STAR}${Font.DOT}", 3, 27, Pal.GOLD)
    Font.draw(font, "62.5", 3, 36, Pal.GOLD, 2)
    Font.draw(font, "1:30", 50, 36, Pal.WHITE, 2)
    savePng(font, File(dir, "font.png"), 5)

    println("Wrote ${dir.listFiles()!!.size} images to $dir")
}
