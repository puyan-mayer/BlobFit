package app.blobfit.core

/** The labels of the three soft keys. Empty means the key does nothing special here. */
data class SoftKeys(
    val left: String = "", val center: String = "", val right: String = "",
    val rightKey: Key = Key.BACK, val leftKey: Key = Key.STAR,
)

abstract class Screen(val app: App) {
    val db get() = app.db
    val now get() = app.now
    open fun enter() {}
    abstract fun key(k: Key)
    /** A letter from a keyboard that sends real characters. */
    open fun char(c: Char) {}
    open fun tapRow(i: Int) {}
    open fun tick() {}
    abstract fun render(fb: Fb)
    /** What the soft key bar shows. Every screen has one; most only say BACK. */
    open val softKeys: SoftKeys get() = SoftKeys(right = L.skBack)

    /** True when this screen moves on its own (a blob, a timer, a cursor) and needs steady redraws. */
    open val animated: Boolean get() = true

    fun hit(x: Int, y: Int, w: Int, h: Int, k: Key) { app.hits += Hit(x, y, w, h, k) }

    /** Draws a still blob standing on [groundY], centered on [cx]. */
    fun drawBlob(fb: Fb, cx: Int, groundY: Int, scale: Int, pose: Pose, look: Look = app.look()) {
        val spr = Blob.sprite(look, pose)
        fb.blit(spr, cx - spr.w * scale / 2, groundY - spr.h * scale + scale + pose.dy * scale, scale)
    }

    /** The one-shot (reaction, hatch, celebration) that is playing right now, if any. */
    fun shot(): Player? = app.oneShot?.takeIf { !it.done(now) }

    /** Draws loop [id] started at [since]. Returns the head's screen y. */
    fun drawLoop(fb: Fb, id: String, since: Long, cx: Int, groundY: Int, scale: Int, ctx: AnimCtx = app.blobCtx()): Int {
        val a = Anims[id]
        return Anims.draw(fb, a, a.index(now - since), cx, groundY, scale, ctx)
    }

    /** Draws the running one-shot, otherwise loop [id]. Returns the head's screen y. */
    fun drawAnim(fb: Fb, id: String, since: Long, cx: Int, groundY: Int, scale: Int, ctx: AnimCtx = app.blobCtx()): Int {
        val p = shot() ?: return drawLoop(fb, id, since, cx, groundY, scale, ctx)
        return Anims.draw(fb, p.anim, p.index(now), cx, groundY, scale, app.oneShotCtx)
    }

    /** The demo for an exercise and what the blob holds. [weight] in hundredths of a kg, -1 for the default. */
    fun demoOf(ex: Exercise, weight: Int): Pair<Anim, AnimCtx> {
        val item = Anims.itemFor(ex.equip, ex.pattern)
        // Machines, cables and bars for pull ups show a plain bar: the stack is not on screen.
        val kg = when {
            ex.equip == Equip.MACHINE || ex.equip == Equip.CABLE || ex.equip == Equip.BODYWEIGHT -> 20
            weight < 0 -> when (item) { Item.DB, Item.DB1 -> 10; Item.KB -> 20; else -> 60 }
            else -> weight / 100
        }
        var a = Anims.demoFor(ex.pattern, ex.equip, ex.id)
        if (a.id == "demo_press" && item == Item.BAR && kg >= 100) a = Anims["demo_press_heavy"]
        return a to app.blobCtx().copy(item = item, kg = kg)
    }

    /** The one-shot if one runs, else the exercise demo: 3 reps, then it holds the start pose ([loop] keeps going). */
    fun drawDemo(fb: Fb, ex: Exercise, weight: Int, since: Long, cx: Int, groundY: Int, scale: Int, loop: Boolean = false): Int {
        shot()?.let { return Anims.draw(fb, it.anim, it.index(now), cx, groundY, scale, app.oneShotCtx) }
        val (a, ctx) = demoOf(ex, weight)
        val t = now - since
        val idx = if (loop || a.id == "demo_cardio" || t < a.total * 3L) a.index(t) else 0
        return Anims.draw(fb, a, idx, cx, groundY, scale, ctx)
    }

    /**
     * The exercise in its gym scene: machine or bench behind, the blob, then the front parts, with the
     * stack or plates drawn from [weight] (centi kg). Falls back to [drawDemo] when there is no scene.
     * [cx] is the blob center, the scene spans 120 px around it at scale 2.
     */
    fun drawScene(fb: Fb, ex: Exercise, weight: Int, since: Long, cx: Int, groundY: Int, scale: Int = 2): Int {
        val scene = Equipment.of(ex.id) ?: return drawDemo(fb, ex, weight, since, cx, groundY, scale)
        shot()?.let { return Anims.draw(fb, it.anim, it.index(now), cx, groundY, scale, app.oneShotCtx) }
        val kg = if (weight > 0) weight / 100 else scene.startKg
        val a = Equipment.anim(scene, demoOf(ex, weight).first)
        val t = now - since
        val idx = if (t < a.total * 3L || ex.pattern == Pattern.CARDIO) a.index(t) else 0
        Equipment.draw(fb, scene, a, idx, cx, groundY, scale, app.blobCtx().copy(kg = kg), kg)
        return groundY - 32 * scale
    }

    /** Idle, with the strong-arms flex fidget mixed in when the arms are strong. Returns the head's screen y. */
    fun drawIdle(fb: Fb, since: Long, cx: Int, groundY: Int, scale: Int, ctx: AnimCtx = app.blobCtx()): Int {
        val idle = Anims["idle"]
        if (ctx.look.arms < 2) return Anims.draw(fb, idle, idle.index(now - since), cx, groundY, scale, ctx)
        val flex = Anims["idle_strong"]
        val t = Math.floorMod(now - since, (idle.total + flex.total).toLong())
        return if (t < idle.total) Anims.draw(fb, idle, idle.index(t), cx, groundY, scale, ctx)
        else Anims.draw(fb, flex, flex.index(t - idle.total), cx, groundY, scale, ctx)
    }
}

// =====================================================================
// Generic menu (used for the workout menu, rest options, routine options)
// =====================================================================

class MenuEntry(val label: String, val hotkey: Key? = null, val run: () -> Unit)

class MenuScreen(app: App, val title: String, val entries: () -> List<MenuEntry>, val back: () -> Unit) : Screen(app) {
    override val animated get() = false
    private var sel = 0

    override fun key(k: Key) {
        val e = entries()
        e.firstOrNull { it.hotkey == k }?.let { return it.run() }
        when (k) {
            Key.UP -> sel = (sel - 1).mod(e.size)
            Key.DOWN -> sel = (sel + 1).mod(e.size)
            Key.OK, Key.RIGHT -> e[sel].run()
            Key.BACK, Key.STAR, Key.LEFT -> back()
            else -> {}
        }
    }

    override fun tapRow(i: Int) { if (i == sel) entries()[i].run() else sel = i }

    override val softKeys get() = SoftKeys(center = L.pick, right = L.skBack)

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Font.drawShadow(fb, title, 8, 10, Pal.GOLD)
        val e = entries()
        sel = sel.coerceIn(0, e.size - 1)
        val rowH = if (e.size > 8) 12 else 14
        e.forEachIndexed { i, m ->
            val y = 24 + i * rowH
            if (i == sel) fb.panel(4, y, fb.w - 8, rowH - 2, Pal.SOFT_GREEN)
            val c = if (i == sel) Pal.BLACK else Pal.WHITE
            val ty = y + (rowH - 2 - 5) / 2
            m.hotkey?.digit?.takeIf { it >= 0 }?.let { Font.draw(fb, "$it", 9, ty, if (i == sel) Pal.BLACK else Pal.GOLD) }
            Font.draw(fb, m.label, 18, ty, c)
            app.hits += Hit(4, y, fb.w - 8, rowH - 2, null, i)
        }
    }
}

/**
 * The one workout menu, the same from the set and the rest screen (A7).
 * Every item keeps its digit; an item that cannot be used right now greys out instead of vanishing.
 */
class WorkoutMenuScreen(app: App, val fromRest: Boolean) : Screen(app) {
    override val animated get() = false
    private var sel = 0

    private class Item(val digit: Int, val label: String, val enabled: Boolean, val run: () -> Unit)

    /** Back where the menu was opened: the rest screen while rest runs, else the set screen. */
    private fun back() {
        val s = app.session
        app.go(if (fromRest && s != null && s.restUntil > now) RestScreen(app) else SetScreen(app))
    }

    private fun items(): List<Item> {
        val s = app.session
        val item = s?.item
        val hasSet = s != null && db.setsOf(s.workoutId).isNotEmpty()
        val others = s != null && s.queue.count { !it.finished && it !== item } > 0
        return listOf(
            Item(1, L.undoLastSet, hasSet) { app.undoSet(); app.go(SetScreen(app)) },
            Item(2, L.doItLater, item != null && others) { app.machineBusy(); back() },
            Item(3, L.swapExercise, item != null) { app.go(PickerScreen(app, PickMode.SWAP, back = { app.go(this) }, after = { back() })) },
            Item(4, L.addExercise, s != null) { app.go(PickerScreen(app, PickMode.ADD, back = { app.go(this) }, after = { back() })) },
            Item(5, if ((item?.pair ?: 0) > 0) L.unlinkSuperset else L.supersetWithNext, item != null && (item.pair > 0 || others)) { app.toggleSuperset(); back() },
            Item(6, L.thisExercise, item != null) { app.go(exerciseMenu()) },
            Item(9, L.finishWorkout, s != null) { app.finishWorkout() },
        )
    }

    /** 6: what belongs to the current exercise only. */
    private fun exerciseMenu(): Screen {
        val again = { app.go(WorkoutMenuScreen(app, fromRest)) }
        return MenuScreen(app, L.thisExercise.trimEnd('.'), {
            val s = app.session
            val item = s?.item
            val ex = item?.let { db.exercise(it.exId) }
            buildList {
                if (item != null && !item.open) add(MenuEntry(L.extraSet) { item.planned++; app.saveSession(); back() })
                if (ex != null) add(MenuEntry(L.howToDoIt) { app.go(HowToScreen(app, listOf(ex), 0, L.backToSet, onOk = { back() }, back = again)) })
                if (item != null) add(MenuEntry(L.exerciseSetup) { app.go(ExerciseSetupScreen(app, item.exId) { back() }) })
            }
        }, back = again)
    }

    private fun move(d: Int) {
        val list = items()
        repeat(list.size) {
            sel = (sel + d).mod(list.size)
            if (list[sel].enabled) return
        }
    }

    override fun enter() { if (!items()[sel].enabled) move(1) }

    override fun key(k: Key) {
        val list = items()
        list.firstOrNull { it.digit == k.digit }?.let { if (it.enabled) it.run(); return }
        when (k) {
            Key.UP -> move(-1)
            Key.DOWN -> move(1)
            Key.OK -> list[sel].takeIf { it.enabled }?.run?.invoke()
            Key.BACK, Key.STAR -> back()
            else -> {}
        }
    }

    override fun tapRow(i: Int) {
        val it = items()[i]
        if (!it.enabled) return
        if (i == sel) it.run() else sel = i
    }

    override val softKeys get() = SoftKeys(center = L.pick, right = L.skBack)

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Font.drawShadow(fb, L.workout, 8, 8, Pal.GOLD)
        items().forEachIndexed { i, m ->
            val y = 22 + i * 15 + (if (m.digit == 9) 6 else 0)
            val on = i == sel && m.enabled
            if (on) fb.panel(4, y, fb.w - 8, 13, Pal.SOFT_GREEN)
            fb.fill(8, y + 2, 9, 9, if (on) Pal.DARK_GREEN else Pal.NAVY_LIGHT)
            Font.draw(fb, "${m.digit}", 11, y + 4, if (!m.enabled) Pal.HINT else if (on) Pal.WHITE else Pal.GOLD)
            Font.draw(fb, Font.fit(m.label, fb.w - 30), 22, y + 4, if (!m.enabled) Pal.HINT else if (on) Pal.BLACK else Pal.WHITE)
            app.hits += Hit(4, y, fb.w - 8, 13, null, i)
        }
    }
}

// =====================================================================
// Home
// =====================================================================

class HomeScreen(app: App) : Screen(app) {
    companion object {
        /** The wish bubble shows for this long after opening. */
        const val WISH_MS = 6000L
    }

    private var since = 0L
    /** At night the blob dozes until the first key. */
    private var woke = false
    private var heyUntil = 0L
    private var code = ""

    private var entered = false

    override fun enter() {
        entered = true
        since = now
        val st = app.stats()
        // First Home view after 8 or more days away: once per app start.
        if (app.hatched && !app.welcomed && st.daysAway >= Rules.WELCOME_BACK_DAYS) { app.welcomed = true; app.play("welcome_back") }
        app.welcomed = true
        if (db.get("tipMinimal") == "1") { db.put("tipMinimal", "2"); app.toast(L.minimalTip, Pal.SOFT_GREEN) }
    }

    /** Key 0 pokes the blob. Every 10th poke in a row it says HEY!. */
    private fun poke() {
        if (!app.hatched || db.minimal) return
        app.pokes++
        db.bump(Counters.POKES)
        if (db.count(Counters.POKES) == 10L) app.checkTrophies(app.stats())
        app.play("poke")
        if (app.pokes % 10 == 0) heyUntil = now + 600
    }

    override fun key(k: Key) {
        val active = app.session != null
        woke = true
        if (k != Key.D0) app.pokes = 0
        // B-L-O-B on the keypad.
        if (k.digit >= 0) { code = (code + k.digit).takeLast(4); if (code == "2562") { db.bump(Counters.CODE); app.checkTrophies(app.stats()); app.play("poke") } }
        when (k) {
            Key.D0 -> poke()
            Key.OK -> if (active) app.resume() else app.startRoutine()
            Key.LEFT -> if (!active) app.startFree()
            Key.RIGHT -> if (!active && db.routines.size > 1) { db.nextRoutine = (db.nextRoutine + 1).mod(db.routines.size); app.sound(Fx.CLICK) }
            Key.STAR -> app.go(SettingsScreen(app))
            Key.POUND -> app.go(StatsScreen(app))
            Key.BACK -> app.platform.exit()
            else -> {}
        }
    }

    override fun render(fb: Fb) {
        if (!entered) enter()
        val st = app.stats()
        Scene.sky(fb, now)
        // Name and level, then one line for the week. Stars and stage live in Stats.
        Font.drawShadow(fb, Font.fit(db.blobName.uppercase(), 80), 8, 8, Pal.GOLD)
        val lv = "${L.lv} ${st.level}"
        Font.draw(fb, lv, fb.w - 8 - Font.width(lv), 8, Pal.SHADE)
        val evo = app.evo()
        val playful = !db.minimal
        var wx = 8
        if (playful) {
            for (i in 0 until evo.heartSlots) Font.draw(fb, if (i < evo.hearts) "${Font.HEART}" else "${Font.HEART_EMPTY}", 8 + i * 7, 18, if (i < evo.hearts) Pal.PINK else Pal.HINT)
            wx = 8 + evo.heartSlots * 7 + 2
        }
        Font.draw(fb, Font.fit(L.weekLine(st.doneThisWeek, st.goal), fb.w - wx - 4), wx, 18, Pal.SHADE)

        val groundY = 104
        Scene.ground(fb, groundY, now)
        val night = evo.asleepAt(now)
        val sinceOpen = now - app.launchAt
        val active = app.session != null
        val dozing = night && !woke && app.hatched
        val ctx = app.blobCtx().let { c ->
            // Body parts trained in the last Rules.RECOVERY_HOURS glow softly.
            val g = when {
                Group.PUSH in evo.recovering -> GlowPart.ARMS
                Group.LEGS in evo.recovering -> GlowPart.LEGS
                Group.PULL in evo.recovering -> GlowPart.POSTURE
                else -> null
            }
            if (g != null && !dozing) c.copy(glow = g, glowPhase = ((now / 500) % 2).toInt()) else c
        }
        val look = ctx.look
        val headY = when {
            !app.hatched -> drawAnim(fb, "egg_idle", since, 64, groundY, 2, ctx)
            dozing -> drawAnim(fb, "doze_night", since, 64, groundY, 2, ctx)
            night -> drawAnim(fb, "mood_sleepy", since, 64, groundY, 2, ctx)
            !active && evo.restDay && sinceOpen > WISH_MS -> drawAnim(fb, "rest_day", since, 64, groundY, 2, ctx)
            st.tired -> drawAnim(fb, "mood_tired", since, 64, groundY, 2, ctx)
            st.sleepy -> drawAnim(fb, "mood_sleepy", since, 64, groundY, 2, ctx)
            look.shape == 0 -> drawAnim(fb, "mood_slouch", since, 64, groundY, 2, ctx)
            shot() != null -> drawAnim(fb, "idle", since, 64, groundY, 2, ctx)
            else -> drawIdle(fb, since, 64, groundY, 2, ctx)
        }
        val busy = shot() != null
        val bubble = when {
            now < heyUntil -> L.hey
            busy -> null
            !app.hatched -> L.hatchMe
            dozing -> null
            night -> null
            active -> null
            !playful -> null
            sinceOpen < WISH_MS -> evo.wish?.let { L.wish(it) } ?: L.restWish
            evo.restDay -> L.napBubble
            st.sleepy || st.tired -> "..."
            else -> null
        }
        if (bubble != null) Scene.bubble(fb, bubble, 64, minOf(50, headY - 4))

        // One clear action as a button, the alternatives named under it.
        val label = when {
            app.session != null -> L.continueWorkout
            db.routines.isEmpty() -> L.startFree
            else -> L.startRoutine(routineLabel(db.nextRoutine))
        }
        fb.button(6, 114, fb.w - 12, 15, Font.fit(label, fb.w - 46))
        Font.draw(fb, "OK", 10, 119, Pal.BLACK)
        hit(4, 112, fb.w - 8, 19, Key.OK)
        if (app.session == null) {
            Font.draw(fb, "${Font.LEFT} ${L.freeShort}", 8, 137, Pal.SHADE)
            hit(0, 133, 50, 14, Key.LEFT)
            if (db.routines.size > 1) {
                val nx = "${Font.fit(routineLabel(db.nextRoutine + 1), 56)} ${Font.RIGHT}"
                Font.draw(fb, nx, fb.w - 8 - Font.width(nx), 137, Pal.SHADE)
                hit(60, 133, 60, 14, Key.RIGHT)
            }
        }
    }

    private fun routineLabel(i: Int) = db.routines[i.mod(db.routines.size)].let { L.routineName(it.id, it.name) }.uppercase()

    override val softKeys get() = SoftKeys(left = L.skMenu, right = L.skStats, rightKey = Key.POUND)
}

// =====================================================================
// Set screen
// =====================================================================

class SetScreen(app: App) : Screen(app) {
    private var field = 0 // 0 weight, 1 reps
    private var typing = ""
    private var w = 0

    /** The weight the blob should be holding: what is being typed, else the stepper value. */
    private fun liveWeight(): Int =
        if (field == 0 && typing.isNotEmpty()) ((typing.toDoubleOrNull() ?: 0.0) * 100).toInt() else w
    private var r = 0
    /** The demo restarts when the screen opens or a value changes. */
    private var demoSince = 0L
    private var demoKey = ""
    private var shownEx: String? = null
    private var shownDone = -1

    private fun sync() {
        val s = app.session ?: return
        val item = s.item ?: return
        if (item.exId != shownEx || item.done != shownDone) {
            val d = app.draft(item)
            w = d.first; r = d.second
            shownEx = item.exId; shownDone = item.done
            typing = ""
            // The next set opens on the field changed last for this exercise (A4).
            field = s.focus[item.exId]
                ?: db.exercise(item.exId).let { if (it != null && (it.bodyweight || it.timed) && w == 0) 1 else 0 }
        }
    }

    private fun saveDraft() {
        val s = app.session ?: return
        val item = s.item ?: return
        s.drafts[item.exId] = w to r
    }

    /** Remembers which value the person changes for this exercise. */
    private fun touched() {
        val s = app.session ?: return
        val item = s.item ?: return
        s.focus[item.exId] = field
    }

    override fun key(k: Key) {
        val s = app.session ?: return app.go(HomeScreen(app))
        val item = s.item
        if (item == null) {
            when (k) {
                Key.OK -> app.go(PickerScreen(app, PickMode.ADD))
                Key.BACK -> app.endIfEmpty().also { if (app.session != null) app.go(HomeScreen(app)) }
                Key.STAR -> app.go(WorkoutMenuScreen(app, fromRest = false))
                else -> {}
            }
            return
        }
        sync()
        val ex = db.exercise(item.exId) ?: return
        when {
            k == Key.OK -> { commitTyping(); app.confirmSet(w, r) }
            k == Key.UP || k == Key.DOWN -> {
                commitTyping()
                val d = if (k == Key.UP) 1 else -1
                if (field == 0) w = (w + d * db.stepFor(ex)).coerceIn(0, 99_900)
                else r = (r + d).coerceIn(0, 999)
                touched()
                saveDraft()
            }
            k == Key.LEFT -> { commitTyping(); field = 0 }
            k == Key.RIGHT -> { commitTyping(); field = 1 }
            k.digit >= 0 -> { typeDigit(k.digit); touched() }
            k == Key.POUND -> if (field == 0) {
                if (typing.isEmpty()) typing = Kg.fmt(w)
                if (!typing.contains('.')) typing += "."
                applyTyping()
            }
            k == Key.STAR -> { commitTyping(); saveDraft(); app.go(WorkoutMenuScreen(app, fromRest = false)) }
            k == Key.BACK -> when {
                typing.isNotEmpty() -> { typing = typing.dropLast(1); applyTyping() }
                // Nothing logged yet: an accidental start leaves no trace (A5).
                db.setsOf(s.workoutId).isEmpty() -> app.endIfEmpty()
                else -> { saveDraft(); app.go(HomeScreen(app)) }
            }
        }
    }

    private fun typeDigit(d: Int) {
        if (typing.length >= 6) return
        typing += d
        applyTyping()
    }

    private fun applyTyping() {
        if (field == 0) {
            val t = typing.ifEmpty { "0" }
            val parts = t.split('.')
            val whole = parts[0].ifEmpty { "0" }.toIntOrNull() ?: 0
            val frac = parts.getOrNull(1)?.take(2) ?: ""
            val fracCg = when (frac.length) { 0 -> 0; 1 -> frac.toInt() * 10; else -> frac.toInt() }
            w = (whole.coerceAtMost(999)) * 100 + fracCg
        } else {
            r = (typing.ifEmpty { "0" }.toIntOrNull() ?: 0).coerceAtMost(999)
        }
        saveDraft()
    }

    private fun commitTyping() { if (typing.isNotEmpty()) { typing = ""; saveDraft() } }

    override val softKeys get() = SoftKeys(left = L.skMenu, center = if (app.session?.item == null) L.pick else L.skLog,
        right = if (typing.isNotEmpty()) L.skDelete else "")

    override fun render(fb: Fb) {
        val s = app.session ?: return
        val item = s.item
        Scene.sky(fb, now)
        if (item == null) {
            Font.drawShadow(fb, L.freeWorkout, 8, 8, Pal.GOLD)
            Scene.ground(fb, 100, now)
            drawAnim(fb, "idle", 0, 64, 100, 2)
            fb.fill(0, 102, fb.w, Scene.BAR_Y - 102, Pal.NAVY)
            Font.center(fb, L.pickExercise, 120, Pal.SHADE)
            return
        }
        sync()
        val ex = db.exercise(item.exId)!!

        // Line 1: the exercise and where it sits in the queue. Line 2: the set and its pips.
        val pos = "${s.cur + 1}/${s.queue.size}"
        Font.draw(fb, pos, fb.w - 5 - Font.width(pos), 4, Pal.HINT)
        Font.drawShadow(fb, Font.fit(ex.label().uppercase(), fb.w - 14 - Font.width(pos)), 5, 4, Pal.GOLD)
        Font.draw(fb, if (item.open) L.set(item.done + 1) else L.setOf(item.done + 1, item.planned), 5, 13, Pal.SHADE)
        if (item.pair > 0) Font.draw(fb, L.superset, fb.w - 5 - Font.width(L.superset), 13, Pal.PINK)
        else if (!item.open && item.planned <= 8) Scene.pips(fb, fb.w - 5 - Scene.pipsWidth(item.planned), 13, item.done, item.planned)

        // The blob doing the exercise in its gym scene.
        val groundY = 76
        val key = "${ex.id}/$field/${liveWeight()}/$r/${item.done}"
        if (key != demoKey) { demoKey = key; demoSince = now }
        drawScene(fb, ex, liveWeight(), demoSince, 60, groundY - 2)
        fb.hline(0, groundY, fb.w, Pal.SOFT_GREEN)
        fb.fill(0, groundY + 2, fb.w, Scene.BAR_Y - groundY - 2, Pal.NAVY)

        // Two value boxes: the focused one is white with a gold edge.
        val wText = when {
            field == 0 && typing.isNotEmpty() -> Kg.showTyped(typing)
            ex.timed && w == 0 -> "-"
            ex.bodyweight && w == 0 -> L.bodyweightShort
            else -> Kg.show(w)
        }
        val rText = if (field == 1 && typing.isNotEmpty()) typing else "$r"
        val unit = when (ex.unit) { Measure.MIN -> L.min; Measure.SEC -> L.sec; Measure.REPS -> L.reps }
        val up = item.done == 0 && app.progressed(item)
        val kgLabel = (if (ex.assisted) L.assistKg else L.kg) + if (up) " ${Font.UP}" else ""
        valueBox(fb, 6, 82, 52, kgLabel, wText, field == 0, 0)
        valueBox(fb, 62, 82, 52, unit, rText, field == 1, 1)

        // What to compare with: last time on the first set, the previous set after that.
        val note = when {
            item.done == 0 && db.sets.none { it.exId == ex.id } -> L.newHowTo to Pal.SOFT_GREEN
            item.done == 0 -> app.lastTime(ex.id)?.let { L.lastTime(setText(it.weight, it.reps)) to Pal.SHADE }
            else -> app.lastInWorkout(ex.id)?.let { L.prevSet(item.done, setText(it.weight, it.reps)) to Pal.SHADE }
        }
        note?.let { (t, c) -> Font.center(fb, Font.fit(t, fb.w - 8), 116, c) }
        if (app.showHints) Font.center(fb, L.setTeach, 130, Pal.HINT)
    }

    private fun setText(weight: Int, reps: Int) = if (weight == 0) "$reps" else "${Kg.show(weight)} X $reps"

    private fun valueBox(fb: Fb, x: Int, y: Int, bw: Int, label: String, value: String, focused: Boolean, idx: Int) {
        Font.center(fb, label, y, if (focused) Pal.GOLD else Pal.SHADE, cx = x + bw / 2)
        val by = y + 7
        if (focused) {
            fb.fill(x, by, bw, 20, Pal.GOLD)
            fb.fill(x + 1, by + 1, bw - 2, 18, Pal.WHITE)
            Font.center(fb, value, by + 5, Pal.BLACK, 2, cx = x + bw / 2)
            Scene.chevrons(fb, x + bw - 7, by + 3, by + 16, Pal.GOLD)
            if (typing.isNotEmpty() && (now / 400) % 2 == 0L) fb.vline(x + bw / 2 + Font.width(value, 2) / 2 + 2, by + 5, 10, Pal.BLACK)
            app.hits += Hit(x, by, bw, 10, Key.UP)
            app.hits += Hit(x, by + 10, bw, 10, Key.DOWN)
        } else {
            fb.panel(x, by, bw, 20, Pal.NAVY_LIGHT)
            Font.center(fb, value, by + 5, Pal.SHADE, 2, cx = x + bw / 2)
            app.hits += Hit(x, y, bw, 27, null, idx)
        }
    }

    override fun tapRow(i: Int) { commitTyping(); field = i }
}

// =====================================================================
// Rest screen
// =====================================================================

class RestScreen(app: App) : Screen(app) {
    override fun key(k: Key) {
        val s = app.session ?: return app.go(HomeScreen(app))
        when (k) {
            Key.OK -> app.endRest(alarm = false)
            // BACK undoes the set just logged, back to the set screen with its values (A5).
            Key.BACK -> { app.undoSet(); app.go(SetScreen(app)); return }
            Key.LEFT, Key.D4 -> app.adjustRest(-15)
            Key.RIGHT, Key.D6 -> app.adjustRest(15)
            Key.STAR -> app.go(WorkoutMenuScreen(app, fromRest = true))
            else -> {}
        }
        if (app.screen === this && s.restUntil == 0L) app.go(SetScreen(app))
    }

    override val softKeys get() = SoftKeys(left = L.skMenu, center = L.skSkip, right = L.skUndo)

    override fun render(fb: Fb) {
        val s = app.session ?: return
        Scene.sky(fb, now)
        val left = ((s.restUntil - now + 999) / 1000).toInt().coerceAtLeast(0)
        Font.draw(fb, L.rest, 8, 6, Pal.SHADE)
        Font.centerShadow(fb, Scene.mmss(left), 16, Pal.WHITE, 3)
        fb.bar(30, 36, fb.w - 60, 3, if (s.restTotal > 0) left.toFloat() / s.restTotal else 0f, Pal.SOFT_GREEN)
        Font.draw(fb, "${Font.LEFT}-15", 4, 35, Pal.HINT)
        val plus = "+15${Font.RIGHT}"
        Font.draw(fb, plus, fb.w - 4 - Font.width(plus), 35, Pal.HINT)
        hit(0, 28, 30, 18, Key.LEFT); hit(fb.w - 30, 28, 30, 18, Key.RIGHT)

        val groundY = 92
        Scene.ground(fb, groundY, now)
        drawAnim(fb, "idle", 0, 64, groundY, 1)

        fb.fill(0, groundY + 2, fb.w, Scene.BAR_Y - groundY - 2, Pal.NAVY)
        s.item?.let { item ->
            val ex = db.exercise(item.exId)
            Font.draw(fb, L.nextUp, 8, 102, Pal.HINT)
            if (!item.open && item.planned <= 8) Scene.pips(fb, fb.w - 8 - Scene.pipsWidth(item.planned), 102, item.done, item.planned)
            Font.draw(fb, Font.fit((ex?.label() ?: "").uppercase(), fb.w - 16), 8, 111, Pal.WHITE)
            val (w, r) = app.draft(item)
            val txt = (if (w == 0) L.repsOnly(r) else "${Kg.show(w)} ${L.kg} X $r") + "   " +
                (if (item.open) L.set(item.done + 1) else L.setOf(item.done + 1, item.planned))
            Font.draw(fb, Font.fit(txt, fb.w - 16), 8, 120, Pal.SHADE)
        }
    }
}

// =====================================================================
// Picker
// =====================================================================

enum class PickMode { ADD, SWAP, ROUTINE }

class PickerScreen(
    app: App,
    val mode: PickMode,
    val back: (() -> Unit)? = null,
    val after: (() -> Unit)? = null,
    val onPick: ((Exercise) -> Unit)? = null,
) : Screen(app) {
    override val animated get() = false
    private var tab = 0
    private var keys = ""
    private var sel = 0
    private val tabs get() = L.tabs

    private fun items(): List<Exercise> {
        val all = db.allExercises()
        if (keys.isNotEmpty()) {
            return all.map { it to maxOf(T9.score(it.name, keys), T9.score(it.label(), keys)) }.filter { it.second > 0 }
                .sortedWith(compareByDescending<Pair<Exercise, Int>> { it.second }.thenBy { it.first.label() }).map { it.first }
        }
        if (tab == 0) return recent()
        val g = Group.entries[tab - 1]
        return all.filter { it.group == g }.sortedBy { it.label() }
    }

    private fun recent(): List<Exercise> {
        val out = LinkedHashSet<String>()
        val cur = app.session?.item?.exId
        if (cur != null) {
            val follows = HashMap<String, Int>()
            for ((_, sets) in db.sets.groupBy { it.workoutId }) {
                val order = sets.map { it.exId }.distinct()
                val i = order.indexOf(cur)
                if (i >= 0 && i + 1 < order.size) follows[order[i + 1]] = (follows[order[i + 1]] ?: 0) + 1
            }
            follows.entries.sortedByDescending { it.value }.take(3).forEach { out += it.key }
        }
        db.sets.asReversed().forEach { if (out.size < 20) out += it.exId }
        if (out.size < 6) listOf("bench", "lat_pulldown", "leg_press", "chest_press", "cable_row", "squat", "db_curl", "lateral_raise").forEach { out += it }
        val inQueue = app.session?.queue?.map { it.exId }?.toSet() ?: emptySet()
        return out.mapNotNull { db.exercise(it) }.sortedBy { if (it.id in inQueue && mode == PickMode.ADD) 1 else 0 }
    }

    override fun key(k: Key) {
        val list = items()
        when {
            k == Key.UP -> sel = (sel - 1).mod(maxOf(1, list.size + 1))
            k == Key.DOWN -> sel = (sel + 1).mod(maxOf(1, list.size + 1))
            k == Key.LEFT && keys.isEmpty() -> { tab = (tab - 1).mod(tabs.size); sel = 0 }
            k == Key.RIGHT && keys.isEmpty() -> { tab = (tab + 1).mod(tabs.size); sel = 0 }
            k.digit in 2..9 -> { keys += k.digit; sel = 0 }
            k == Key.STAR || k == Key.D0 || k == Key.D1 -> { keys = ""; sel = 0 }
            k == Key.OK -> {
                if (sel == list.size) return newCustom()
                val ex = list.getOrNull(sel) ?: return
                pick(ex)
            }
            k == Key.POUND -> if (sel < list.size) app.go(HowToScreen(app, list, sel, L.pick, onOk = { pick(it) }, back = { app.go(this) }))
            k == Key.BACK -> if (keys.isNotEmpty()) { keys = keys.dropLast(1); sel = 0 } else close()
            else -> {}
        }
    }

    /** A hardware keyboard types letters: search with their keypad digits, the same as T9. */
    override fun char(c: Char) {
        val d = T9.digits(c.toString())
        if (d.isNotEmpty()) { keys += d; sel = 0 }
    }

    /** The search as letters: the start of the best match ("236" on Bench press shows BEN), else the digits. */
    private fun shownSearch(list: List<Exercise>): String {
        val ex = list.firstOrNull() ?: return keys
        for (name in listOf(ex.label(), ex.name)) {
            val word = name.split(' ', '-', '(', ')').firstOrNull { it.length >= keys.length && T9.digits(it).startsWith(keys) }
            if (word != null && T9.digits(word.take(keys.length)).length == keys.length) return word.take(keys.length).uppercase()
        }
        return keys
    }

    private fun close() { back?.invoke() ?: app.go(SetScreen(app)) }

    private fun pick(ex: Exercise) {
        app.sound(Fx.CLICK)
        if (onPick != null) { onPick.invoke(ex); return }
        when (mode) {
            PickMode.ADD -> app.addExercise(ex)
            PickMode.SWAP -> app.swapExercise(ex)
            PickMode.ROUTINE -> {}
        }
        after?.invoke() ?: app.go(SetScreen(app))
    }

    private fun newCustom() {
        val g = if (tab in 1..4) Group.entries[tab - 1] else Group.PUSH
        app.go(TextEntryScreen(app, L.newExerciseTitle, "", onDone = { name ->
            if (name.isBlank()) app.go(this)
            else {
                val clean = name.trim().replaceFirstChar { it.uppercase() }
                // Group and equipment decide the scene, the weight step and the stats, so ask once.
                app.go(CustomKindScreen(app, clean, g, onDone = { grp, eq -> pick(db.addCustom(clean, grp, eq)) }, onCancel = { app.go(this) }))
            }
        }, onCancel = { app.go(this) }))
    }

    override fun tapRow(i: Int) {
        val list = items()
        if (i == sel) { if (i == list.size) newCustom() else list.getOrNull(i)?.let { pick(it) } } else sel = i
    }

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        val list = items()
        if (keys.isEmpty()) {
            Font.drawShadow(fb, tabs[tab], 8, 10, Pal.GOLD)
            for (i in tabs.indices) fb.fill(fb.w - 8 - (tabs.size - i) * 6, 11, 4, 3, if (i == tab) Pal.GOLD else Pal.NAVY_LIGHT)
            hit(0, 0, 60, 22, Key.LEFT); hit(60, 0, 60, 22, Key.RIGHT)
        } else {
            Font.draw(fb, L.search, 8, 10, Pal.HINT)
            Font.drawShadow(fb, shownSearch(list), 12 + Font.width(L.search), 10, Pal.GOLD)
        }
        val names = list.map { it.label().uppercase() } + L.newExercise
        val colors = list.map { if (it.custom) Pal.PINK else Pal.WHITE } + Pal.HINT
        val rows = if (app.showHints) 9 else 10
        Scene.list(fb, names, sel, 4, 24, fb.w - 9, rows, rowH = 12, hits = app.hits, colors = colors) { i, x, y ->
            list.getOrNull(i)?.let { Equipment.drawBadge(fb, Equipment.badgeOf(it), x, y); true } ?: false
        }
        if (app.showHints) Font.center(fb, L.pickerHint, 138, Pal.HINT)
    }

    override val softKeys get() =
        if (keys.isEmpty()) SoftKeys(center = L.pick, right = L.skBack)
        else SoftKeys(left = L.skClear, center = L.pick, right = L.skDelete)
}

/** Second step of a new exercise: which group and which equipment. */
class CustomKindScreen(
    app: App, val name: String, startGroup: Group,
    val onDone: (Group, Equip) -> Unit, val onCancel: () -> Unit,
) : Screen(app) {
    override val animated get() = false
    private var sel = 0
    private var group = startGroup
    private var equip = Equip.MACHINE

    override fun key(k: Key) {
        val d = when (k) { Key.LEFT -> -1; Key.RIGHT -> 1; else -> 0 }
        when (k) {
            Key.UP, Key.DOWN -> sel = 1 - sel
            Key.LEFT, Key.RIGHT ->
                if (sel == 0) group = Group.entries[(group.ordinal + d).mod(Group.entries.size)]
                else equip = Equip.entries[(equip.ordinal + d).mod(Equip.entries.size)]
            Key.OK -> onDone(group, equip)
            Key.BACK -> onCancel()
            else -> {}
        }
    }

    override fun tapRow(i: Int) { if (i == sel) key(Key.RIGHT) else sel = i }

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Font.wrap(name.uppercase(), fb.w - 16).take(2).forEachIndexed { i, l -> Font.drawShadow(fb, l, 8, 10 + i * 7, Pal.GOLD) }
        listOf(L.groupWord to L.group(group), L.equipWord to L.equip(equip)).forEachIndexed { i, (l, v) ->
            val y = 32 + i * 26
            Font.draw(fb, l, 9, y, Pal.HINT)
            if (i == sel) fb.panel(4, y + 6, fb.w - 8, 13, Pal.SOFT_GREEN)
            val vv = if (i == sel) "${Font.LEFT} $v ${Font.RIGHT}" else v
            Font.center(fb, vv, y + 10, if (i == sel) Pal.BLACK else Pal.WHITE)
            app.hits += Hit(4, y, fb.w - 8, 20, null, i)
        }
    }

    override val softKeys get() = SoftKeys(center = L.save, right = L.skBack)
}

class ExerciseSetupScreen(app: App, val exId: String, val done: () -> Unit) : Screen(app) {
    override val animated get() = false
    companion object {
        /** Weight steps that real plates, dumbbells and stacks can make. */
        val STEPS = listOf(50, 100, 200, 250, 400, 500, 1000)
    }
    private var sel = 0
    private var cfg = db.config(exId)
    private val ex = db.exercise(exId)!!

    override fun key(k: Key) {
        val d = when (k) { Key.LEFT -> -1; Key.RIGHT -> 1; else -> 0 }
        when (k) {
            Key.UP -> sel = (sel - 1).mod(5)
            Key.DOWN -> sel = (sel + 1).mod(5)
            Key.LEFT, Key.RIGHT -> cfg = when (sel) {
                0 -> cfg.copy(reps = (cfg.reps + d).coerceIn(1, 600))
                1 -> cfg.copy(repMin = (cfg.repMin + d).coerceIn(0, 50))
                2 -> cfg.copy(repMax = (cfg.repMax + d).coerceIn(0, 60))
                3 -> {
                    val cur = STEPS.indexOf(db.stepFor(ex)).takeIf { it >= 0 } ?: STEPS.indexOfFirst { it >= db.stepFor(ex) }.coerceAtLeast(0)
                    cfg.copy(step = STEPS[(cur + d).coerceIn(0, STEPS.lastIndex)])
                }
                else -> cfg.copy(rest = ((if (cfg.rest == 0) ex.rest else cfg.rest) + d * 15).coerceIn(15, 600))
            }
            Key.OK, Key.BACK -> { db.setConfig(exId, cfg); done() }
            else -> {}
        }
    }

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Font.wrap(ex.label().uppercase(), fb.w - 16).take(2).forEachIndexed { i, l -> Font.drawShadow(fb, l, 8, 10 + i * 7, Pal.GOLD) }
        val rows = listOf(
            L.goalReps to "${cfg.reps}",
            L.rangeMin to if (cfg.repMin == 0) L.off else "${cfg.repMin}",
            L.rangeMax to if (cfg.repMax == 0) L.off else "${cfg.repMax}",
            L.stepKg to Kg.show(cfg.step.takeIf { it > 0 } ?: ex.defaultStep),
            L.rest to Scene.mmss(if (cfg.rest == 0) ex.rest else cfg.rest),
        )
        rows.forEachIndexed { i, (l, v) ->
            val y = 28 + i * 15
            if (i == sel) fb.panel(4, y, fb.w - 8, 13, Pal.SOFT_GREEN)
            val c = if (i == sel) Pal.BLACK else Pal.WHITE
            Font.draw(fb, l, 9, y + 4, c)
            val vv = if (i == sel) "${Font.LEFT} $v ${Font.RIGHT}" else v
            Font.draw(fb, vv, fb.w - 9 - Font.width(vv), y + 4, if (i == sel) Pal.BLACK else Pal.SHADE)
            app.hits += Hit(4, y, fb.w - 8, 14, null, i)
        }
        val help = when {
            ex.assisted -> L.assistHelp
            cfg.hasRange -> L.rangeHelp(cfg.repMax)
            else -> L.goalHelp(Kg.show(cfg.step.takeIf { it > 0 } ?: ex.defaultStep))
        }
        Font.wrap(help, fb.w - 16).forEachIndexed { i, l -> Font.draw(fb, l, 8, 108 + i * 8, Pal.HINT) }
    }

    override fun tapRow(i: Int) { sel = i }

    override val softKeys get() = SoftKeys(center = L.save, right = L.skBack)
}

// =====================================================================
// Summary
// =====================================================================

class SummaryScreen(app: App, val sum: App.Summary) : Screen(app) {
    /** One beat of the summary: an animation, held at least [minMs]. [pr] >= 0 marks a PR beat. */
    private class Step(val anim: String, val ctx: AnimCtx, val minMs: Long = 0, val pr: Int = -1)

    private val steps = ArrayList<Step>()
    private var cur = 0
    private var stepAt = 0L
    private var finalAt = 0L
    /** The blob as it was before this workout; later animations change it step by step. */
    private val before = AnimCtx(look = sum.lookBefore, stage = sum.stageBefore ?: sum.stageAfter, form = sum.form)
    private val done = before.copy(
        xp = sum.xp, pips = sum.weekDone, pipTotal = sum.goal, goalHit = sum.weekDone >= sum.goal, stamp = L.doneStamp,
    )

    /** True once every beat has played: the card waits for a key. */
    val final get() = cur >= steps.size

    override fun enter() {
        if (db.minimal) {
            steps += Step("react_hop", before.copy(look = sum.lookAfter))
        } else {
            steps += Step("workout_done", done)
            // Each new record gets its own moment (A8): the highlight of the workout.
            sum.prList.take(MAX_PR_BEATS).forEachIndexed { i, p ->
                steps += Step("pr_flash", before.copy(label = weightText(p)), PR_BEAT_MS, pr = i)
            }
            if (sum.levelUp) steps += Step("level_up", before.copy(text = "${L.lv} ${sum.level}"))
            val a = sum.lookBefore; val b = sum.lookAfter
            if (b != a) {
                val part = when { b.arms != a.arms -> GlowPart.ARMS; b.legs != a.legs -> GlowPart.LEGS; else -> GlowPart.POSTURE }
                steps += Step("glow_up", before.copy(look = b, oldLook = a, glow = part))
            }
            val old = sum.stageBefore
            if (old != null && old != sum.stageAfter) {
                val after = before.copy(look = b, stage = sum.stageAfter, oldStage = old)
                steps += if (sum.stageAfter == Stage.ADULT) Step("evolve_adult", after.copy(bubble = "${sum.formName}!"))
                else Step("stage_up", after.copy(bubble = "${L.stage(sum.stageAfter)}!"))
            }
        }
        startStep(0)
    }

    private fun startStep(i: Int) {
        cur = i
        stepAt = now
        if (i < steps.size) app.play(steps[i].anim, steps[i].ctx) else finalAt = now
    }

    private fun stepDone(): Boolean {
        val st = steps.getOrNull(cur) ?: return false
        return now - stepAt >= maxOf(Anims[st.anim].total.toLong(), st.minMs)
    }

    override fun tick() {
        if (!final && stepDone()) startStep(cur + 1)
        // Nobody looking: close after a while, as an untouched phone should.
        if (final && now - finalAt > CLOSE_AFTER_MS && !app.toastShowing) close()
    }

    override fun key(k: Key) {
        if (!final) { app.oneShot?.skip(now); startStep(cur + 1); return }
        if (now - finalAt < 400) return
        when (k) {
            Key.POUND -> app.go(StatsScreen(app))
            Key.OK, Key.BACK -> close()
            else -> {}
        }
    }

    private fun close() { app.go(HomeScreen(app)); app.platform.exit() }

    override val softKeys get() =
        if (!final) SoftKeys(center = L.next) else SoftKeys(center = L.skClose, right = L.skStats, rightKey = Key.POUND)

    private fun weightText(p: App.PrInfo) = if (p.weight == 0) L.repsOnly(p.reps) else "${Kg.show(p.weight)} ${L.kg} X ${p.reps}"
    private fun exName(p: App.PrInfo) = (db.exercise(p.exId)?.label() ?: "").uppercase()

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        val st = steps.getOrNull(cur)
        when {
            st == null -> renderFinal(fb)
            st.pr >= 0 -> renderPr(fb, sum.prList[st.pr])
            else -> renderBeat(fb)
        }
    }

    /** Workout done, level up, growth: the blob big in the middle. */
    private fun renderBeat(fb: Fb) {
        Scene.ground(fb, 100, now)
        val p = app.oneShot
        if (p != null) {
            // The XP bar, dots and stamp stay up while level up and growth play.
            if (p.anim.id != "workout_done" && !db.minimal) {
                val wd = Anims["workout_done"]
                Anims.drawEffects(fb, wd, wd.frames.lastIndex, 60, 100, 2, done, 0, setOf("pips", "xp", "stamp"))
            }
            Anims.draw(fb, p.anim, p.index(now), 60, 100, 2, app.oneShotCtx)
        } else drawBlob(fb, 60, 100, 2, Pose(Arms.FLEX, face = Face.HAPPY), sum.lookAfter)
        fb.fill(0, 120, fb.w, Scene.BAR_Y - 120, Pal.NAVY)
        Font.center(fb, statsLine(), 128, Pal.SHADE)
    }

    /** A PR gets the whole screen: cups, the new best big in gold, and what it beat. */
    private fun renderPr(fb: Fb, p: App.PrInfo) {
        Scene.cup(fb, 14, 8, Pal.GOLD); Scene.cup(fb, fb.w - 23, 8, Pal.GOLD)
        Font.centerShadow(fb, L.newPrBig, 7, Pal.GOLD, 2)
        Scene.ground(fb, 92, now)
        val shot = app.oneShot
        if (shot != null) Anims.draw(fb, shot.anim, shot.index(now), 60, 92, 2, app.oneShotCtx)
        // Sparkles twinkle in turn around the blob.
        val sparks = listOf(16 to 40, 104 to 34, 24 to 70, 98 to 64, 10 to 56, 110 to 50)
        sparks.forEachIndexed { i, (x, y) ->
            if (((now - stepAt) / 150 + i) % 3 != 0L) {
                val c = if (i % 2 == 0) Pal.GOLD else Pal.WHITE
                fb.set(x, y, c); fb.set(x - 1, y, c); fb.set(x + 1, y, c); fb.set(x, y - 1, c); fb.set(x, y + 1, c)
            }
        }
        fb.fill(0, 94, fb.w, Scene.BAR_Y - 94, Pal.NAVY)
        Font.center(fb, Font.fit(exName(p), fb.w - 8), 100, Pal.WHITE)
        val big = weightText(p)
        if (Font.width(big, 2) <= fb.w - 4) Font.centerShadow(fb, big, 110, Pal.GOLD, 2)
        else Font.centerShadow(fb, big, 113, Pal.GOLD)
        Font.center(fb, Font.fit(p.delta, fb.w - 4), 128, Pal.SOFT_GREEN)
        Font.center(fb, L.xpPlus(Stats.XP_PR), 138, Pal.GOLD)
    }

    /** The card that stays: DONE!, the records, XP, the numbers and the week. */
    private fun renderFinal(fb: Fb) {
        Font.centerShadow(fb, L.doneStamp, 6, Pal.GOLD, 2)
        Scene.ground(fb, 74, now)
        drawBlob(fb, 60, 74, 2, Pose(Arms.FLEX, face = Face.HAPPY), sum.lookAfter)
        fb.fill(0, 76, fb.w, Scene.BAR_Y - 76, Pal.NAVY)
        var y = 80
        val prs = sum.prList
        if (prs.isNotEmpty()) {
            val shown = prs.take(MAX_PR_BEATS)
            val more = prs.size - shown.size
            val h = if (shown.size == 1) 30 else 13 + shown.size * 8 + (if (more > 0) 8 else 0)
            fb.fill(4, y, fb.w - 8, h, Pal.GOLD)
            fb.fill(5, y + 1, fb.w - 10, h - 2, Pal.BLACK)
            Scene.cup(fb, 9, y + 4, Pal.GOLD)
            if (shown.size == 1) {
                val p = shown[0]
                Font.draw(fb, L.newPrCard, 22, y + 4, Pal.GOLD)
                Font.draw(fb, Font.fit(exName(p), fb.w - 30), 22, y + 12, Pal.WHITE)
                val d = p.short
                Font.draw(fb, Font.fit(weightText(p), fb.w - 36 - Font.width(d)), 22, y + 20, Pal.GOLD)
                Font.draw(fb, d, fb.w - 9 - Font.width(d), y + 20, Pal.SOFT_GREEN)
            } else {
                Font.draw(fb, L.newPrs(prs.size).trimEnd('!'), 22, y + 4, Pal.GOLD)
                shown.forEachIndexed { i, p ->
                    val ry = y + 13 + i * 8
                    val wt = if (p.weight == 0) "${p.reps}" else "${Kg.show(p.weight)}X${p.reps}"
                    Font.draw(fb, wt, fb.w - 9 - Font.width(wt), ry, Pal.GOLD)
                    Font.draw(fb, Font.fit(exName(p), fb.w - 22 - Font.width(wt)), 9, ry, Pal.WHITE)
                }
                if (more > 0) Font.draw(fb, L.morePrs(more), 9, y + 13 + shown.size * 8, Pal.SHADE)
            }
            y += h + 6
        }
        if (!db.minimal) {
            fb.bar(8, y, fb.w - 50, 4, sum.levelFrac.coerceIn(0f, 1f))
            Font.draw(fb, L.xpPlus(sum.xp), fb.w - 38, y - 1, Pal.GOLD)
            y += 10
        }
        Font.draw(fb, Font.fit(statsLine(), fb.w - 16), 8, y, Pal.WHITE)
        y += 13
        if (!db.minimal && y < Scene.BAR_Y - 8) {
            for (i in 0 until sum.goal) Font.draw(fb, if (i < sum.weekDone) "${Font.HEART}" else "${Font.HEART_EMPTY}", 8 + i * 7, y, if (i < sum.weekDone) Pal.PINK else Pal.HINT)
            val wx = 8 + sum.goal * 7 + 2
            Font.draw(fb, Font.fit(if (sum.weekDone >= sum.goal) L.weekGoalHit else L.weekLine(sum.weekDone, sum.goal), fb.w - wx - 4), wx, y, Pal.SHADE)
        }
    }

    /** "48 MIN  15 SETS  3.2 T": volume only when something was lifted. */
    private fun statsLine(): String {
        val volume = when {
            sum.volumeKg <= 0 -> ""
            sum.volumeKg >= 1000 -> "  " + Kg.show(((sum.volumeKg + 50) / 100 * 10).toInt()) + " T"
            else -> "  ${sum.volumeKg} ${L.kg}"
        }
        val min = if (sum.minutes > 0) L.minutes(sum.minutes) + "  " else ""
        return min + L.sets(sum.sets) + volume
    }

    companion object {
        const val MAX_PR_BEATS = 3
        const val PR_BEAT_MS = 1800L
        const val CLOSE_AFTER_MS = 20_000L
    }
}

// =====================================================================
// Stats and trophies (#)
// =====================================================================

class StatsScreen(app: App) : Screen(app) {
    override val animated get() = false
    private var tab = 0
    private var sel = 0
    private val tabs get() = L.statTabs

    override fun key(k: Key) {
        when (k) {
            Key.LEFT -> { tab = (tab - 1).mod(tabs.size); sel = 0 }
            Key.RIGHT -> { tab = (tab + 1).mod(tabs.size); sel = 0 }
            Key.UP -> sel = maxOf(0, sel - 1)
            Key.DOWN -> sel = minOf(count() - 1, sel + 1).coerceAtLeast(0)
            // Trophy grid: 2 and 8 jump a whole row.
            Key.D2 -> if (tab == 2) sel = maxOf(0, sel - 7)
            Key.D8 -> if (tab == 2) sel = minOf(count() - 1, sel + 7)
            Key.BACK, Key.POUND, Key.OK -> app.go(HomeScreen(app))
            else -> {}
        }
    }

    private fun exercises() = db.sets.map { it.exId }.distinct().mapNotNull { db.exercise(it) }.sortedBy { it.label() }
    private fun count() = when (tab) { 1 -> exercises().size; 2 -> Trophies.all.size; 3 -> Form.entries.count { it.secret }; else -> 0 }
    override fun tapRow(i: Int) { sel = i }

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Font.drawShadow(fb, tabs[tab], 8, 10, Pal.GOLD)
        for (i in tabs.indices) fb.fill(fb.w - 8 - (tabs.size - i) * 6, 11, 4, 3, if (i == tab) Pal.GOLD else Pal.NAVY_LIGHT)
        hit(0, 0, 60, 22, Key.LEFT); hit(60, 0, 60, 22, Key.RIGHT)
        val st = app.stats()
        when (tab) {
            0 -> overview(fb, st)
            1 -> exercisesTab(fb, st)
            2 -> trophiesTab(fb, st)
            else -> blobdexTab(fb)
        }
    }

    private fun overview(fb: Fb, st: Stats) {
        Font.draw(fb, L.levelWord, 8, 28, Pal.HINT)
        Font.drawShadow(fb, "${st.level}", 8, 36, Pal.WHITE, 3)
        val lo = Stats.xpFor(st.level); val hi = Stats.xpFor(st.level + 1)
        fb.bar(40, 44, fb.w - 48, 4, (st.xp - lo).toFloat() / (hi - lo))
        Font.draw(fb, L.xpToGo(hi - st.xp), 40, 36, Pal.SHADE)

        Font.draw(fb, L.weeklyStreak, 8, 66, Pal.HINT)
        Font.draw(fb, "${st.streak}", 8, 74, Pal.WHITE, 2)
        Font.draw(fb, L.best(st.bestStreak), 30, 79, Pal.SHADE)
        Font.draw(fb, L.workouts, 72, 66, Pal.HINT)
        Font.draw(fb, "${st.finished.size}", 72, 74, Pal.WHITE, 2)

        Font.draw(fb, L.last12, 8, 102, Pal.HINT)
        st.grid().forEachIndexed { i, (_, n) ->
            val x = 8 + i * 9
            val y = 111
            if (n >= st.goal) fb.fill(x, y, 7, 7, Pal.SOFT_GREEN)
            else if (n > 0) { fb.rect(x, y, 7, 7, Pal.SOFT_GREEN) }
            else fb.rect(x, y, 7, 7, Pal.NAVY_LIGHT)
        }
        // Stars for the last 4 weeks and the stage live here in both modes (A10), never on Home.
        if (app.hatched) {
            val evo = app.evo()
            for (i in 0 until 4) Font.draw(fb, if (i < evo.stars) "${Font.STAR}" else "${Font.STAR_EMPTY}", 8 + i * 7, 124, if (i < evo.stars) Pal.GOLD else Pal.HINT)
            val f = evo.form
            val tag = L.stage(evo.stage) + (if (f != null) " ${Font.DOT} " + L.form(f) else "")
            Font.draw(fb, Font.fit(tag, fb.w - 44), 40, 124, if (f?.secret == true) Pal.GOLD else Pal.SHADE)
        }
        if (app.showHints) Font.center(fb, L.statsHint, 138, Pal.HINT)
    }

    private fun exercisesTab(fb: Fb, st: Stats) {
        val list = exercises()
        if (list.isEmpty()) { Font.center(fb, L.noSets, 60, Pal.SHADE); return }
        sel = sel.coerceIn(0, list.size - 1)
        Scene.list(fb, list.map { it.label().uppercase() }, sel, 4, 24, fb.w - 9, 5, rowH = 12, hits = app.hits)
        val ex = list[sel]
        val sets = db.sets.filter { it.exId == ex.id }
        val lastW = sets.last().workoutId
        val last = sets.filter { it.workoutId == lastW }.maxByOrNull { it.weight }!!
        val best = sets.maxWith(compareBy<SetLog> { it.weight }.thenBy { it.reps })
        val y = 90
        Font.draw(fb, L.last, 8, y, Pal.HINT); Font.draw(fb, fmtSet(last), 48, y, Pal.WHITE)
        Font.draw(fb, L.bestWord, 8, y + 9, Pal.HINT); Font.draw(fb, fmtSet(best), 48, y + 9, Pal.GOLD)
        // Sparkline of top weight over 3 months.
        val pts = st.topWeights(ex.id)
        val gx = 8; val gy = y + 22; val gw = fb.w - 16; val gh = 36
        fb.hline(gx, gy + gh, gw, Pal.NAVY_LIGHT)
        if (pts.size >= 2) {
            val minW = pts.minOf { it.second }; val maxW = pts.maxOf { it.second }
            val t0 = pts.first().first; val t1 = pts.last().first
            var px = -1; var py = -1
            for ((t, w) in pts) {
                val x = gx + 1 + ((t - t0).toFloat() / maxOf(1L, t1 - t0) * (gw - 3)).toInt()
                val yy = gy + gh - 2 - if (maxW == minW) (gh - 3) / 2 else ((w - minW).toFloat() / (maxW - minW) * (gh - 4)).toInt()
                if (px >= 0) line(fb, px, py, x, yy, Pal.SOFT_GREEN)
                px = x; py = yy
            }
            for ((t, w) in pts) {
                val x = gx + 1 + ((t - t0).toFloat() / maxOf(1L, t1 - t0) * (gw - 3)).toInt()
                val yy = gy + gh - 2 - if (maxW == minW) (gh - 3) / 2 else ((w - minW).toFloat() / (maxW - minW) * (gh - 4)).toInt()
                fb.set(x, yy, Pal.GOLD)
            }
        } else Font.center(fb, L.moreData, gy + 14, Pal.HINT)
    }

    private fun fmtSet(s: SetLog) = if (s.weight == 0) L.repsOnly(s.reps) else "${Kg.show(s.weight)} ${L.kg} x ${s.reps}"

    private fun line(fb: Fb, x0: Int, y0: Int, x1: Int, y1: Int, c: Int) {
        var x = x0; var y = y0
        val dx = Math.abs(x1 - x0); val dy = -Math.abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1; val sy = if (y0 < y1) 1 else -1
        var err = dx + dy
        while (true) {
            fb.set(x, y, c)
            if (x == x1 && y == y1) break
            val e2 = 2 * err
            if (e2 >= dy) { err += dy; x += sx }
            if (e2 <= dx) { err += dx; y += sy }
        }
    }

    private fun trophiesTab(fb: Fb, st: Stats) {
        val all = Trophies.all
        sel = sel.coerceIn(0, all.size - 1)
        val got = db.trophies
        Font.draw(fb, "${got.size}/${all.size}", 8, 19, Pal.HINT)
        // 7 cups per row, 3 rows visible; the row with the selection stays in view.
        val cols = 7; val rows = 3
        val rowSel = sel / cols
        val first = (rowSel - 1).coerceIn(0, maxOf(0, (all.size + cols - 1) / cols - rows))
        for (i in first * cols until minOf(all.size, (first + rows) * cols)) {
            val t = all[i]
            val x = 7 + (i % cols) * 16
            val y = 30 + (i / cols - first) * 16
            val unlocked = t.id in got
            if (i == sel) fb.rect(x - 3, y - 3, 15, 15, Pal.WHITE)
            Scene.cup(fb, x, y, if (unlocked) t.tier.color else Pal.NAVY_LIGHT)
            if (t.secret && !unlocked) Font.draw(fb, "?", x + 2, y + 1, Pal.HINT)
            app.hits += Hit(x - 3, y - 3, 15, 15, null, i)
        }
        val t = all[sel]
        val unlocked = t.id in got
        val hidden = t.secret && !unlocked
        val y = 84
        Font.drawShadow(fb, if (hidden) L.secret else Font.fit(t.title().uppercase(), fb.w - 16), 8, y, if (unlocked) t.tier.color else Pal.WHITE)
        Font.draw(fb, L.tier(t.tier), 8, y + 9, if (unlocked) t.tier.color else Pal.HINT)
        // Locked secrets show their teaser and no progress bar.
        val how = if (hidden) t.teaserText().uppercase() else t.howText().uppercase()
        Font.wrap(how, fb.w - 16).take(3).forEachIndexed { i, l -> Font.draw(fb, l, 8, y + 21 + i * 8, Pal.SHADE) }
        if (!hidden && !unlocked) {
            val (c, g) = Trophies.progress(t, st)
            fb.bar(8, y + 48, fb.w - 40, 4, c.toFloat() / g, t.tier.color)
            Font.draw(fb, "${fmtNum(minOf(c, g))}/${fmtNum(g)}", fb.w - 28, y + 47, Pal.HINT)
        }
    }

    /** Every stage and form reached, with dates. Secret forms show as silhouettes with a hint. */
    private fun blobdexTab(fb: Fb) {
        val evo = app.evo()
        val fmt = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yy").withZone(db.zone)
        val rows = evo.dex.reversed().take(5)
        if (rows.isEmpty()) Font.draw(fb, L.hatchMe, 8, 30, Pal.HINT)
        rows.forEachIndexed { i, e ->
            val y = 26 + i * 10
            val name = L.stage(e.stage) + (e.form?.let { " ${Font.DOT} " + L.form(it) } ?: "")
            Font.draw(fb, Font.fit(name, 80), 8, y, if (i == 0) Pal.GOLD else if (e.form?.secret == true) Pal.GOLD else Pal.WHITE)
            val d = if (i == 0) L.dexNow else fmt.format(java.time.Instant.ofEpochMilli(e.time))
            Font.draw(fb, d, fb.w - 8 - Font.width(d), y, Pal.HINT)
        }
        Font.draw(fb, L.dexSecrets, 8, 82, Pal.SHADE)
        val secrets = Form.entries.filter { it.secret }
        sel = sel.coerceIn(0, secrets.size - 1)
        secrets.forEachIndexed { i, f ->
            val x = 4 + i * 29
            val got = f in evo.formsReached
            if (i == sel) fb.rect(x - 1, 89, 30, 33, Pal.WHITE)
            // The adult form's own sprite; an unknown shape in flat navy until it is reached.
            val pose = Pose(face = Face.HAPPY, stage = Stage.ADULT, form = if (got) f else Form.UNKNOWN)
            val spr = Blob.sprite(Look(), pose)
            for (yy in 0 until spr.h) for (xx in 0 until spr.w) {
                val c = spr[xx, yy]
                if (c == Pal.CLEAR) continue
                val px = x - 2 + xx - Blob.OX; val py = 89 + yy - Blob.OY
                if (px !in x until x + 28 || py !in 90 until 121) continue
                fb.set(px, py, if (got) c else if (c == Pal.BLACK) Pal.NAVY_LIGHT else Pal.NAVY)
            }
            app.hits += Hit(x - 1, 89, 30, 33, null, i)
        }
        val f = secrets[sel]
        val got = f in evo.formsReached
        Font.draw(fb, if (got) L.form(f) else "???", 8, 126, if (got) Pal.GOLD else Pal.WHITE)
        Font.wrap(L.formHint(f), fb.w - 16).take(2).forEachIndexed { i, l -> Font.draw(fb, l, 8, 136 + i * 8, Pal.HINT) }
    }

    private fun fmtNum(n: Long) = if (n >= 10_000) "${n / 1000}K" else "$n"

    override fun tick() {}
}
