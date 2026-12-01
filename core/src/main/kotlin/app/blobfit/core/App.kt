package app.blobfit.core

enum class Key {
    UP, DOWN, LEFT, RIGHT, OK, BACK, BACK_LONG, STAR, POUND,
    D0, D1, D2, D3, D4, D5, D6, D7, D8, D9;

    val digit: Int get() = if (ordinal >= D0.ordinal) ordinal - D0.ordinal else -1

    companion object {
        fun digit(d: Int) = entries[D0.ordinal + d]
    }
}

/**
 * Sound kit v2, one WAV per sound in resources/app/blobfit/core/sounds/<file>.wav (see sounds/README.md).
 * One key, rising means good, bigger moments add layers. [tier] orders them: a sound never plays on top of
 * another, a bigger or equal one replaces the one that is playing, a smaller one is dropped. Rest over is the alert.
 */
enum class Fx(val file: String, val tier: Int) {
    CLICK("click", 0),
    SET_OK("set_ok", 1),
    ERROR("error", 1),
    XP("xp", 2),
    LEVEL_UP("level_up", 3),
    PR("pr", 3),
    TROPHY_BRONZE("trophy_bronze", 4),
    TROPHY_SILVER("trophy_silver", 4),
    TROPHY_GOLD("trophy_gold", 4),
    TROPHY_PLATINUM("trophy_platinum", 4),
    EGG_HATCH("egg_hatch", 5),
    REST_OVER("rest_over", 6);

    /** Length of the WAV in ms, read from its header, so the "small never cuts big" rule uses the real tail. */
    val ms: Int get() = lengths[ordinal]

    companion object {
        private val lengths: IntArray by lazy { IntArray(entries.size) { wavMs(entries[it].file) } }

        private fun wavMs(name: String): Int {
            val b = Fx::class.java.getResourceAsStream("sounds/$name.wav")?.use { it.readBytes() } ?: return 0
            fun u32(i: Int) = (b[i].toInt() and 0xFF) or ((b[i + 1].toInt() and 0xFF) shl 8) or ((b[i + 2].toInt() and 0xFF) shl 16) or ((b[i + 3].toInt() and 0xFF) shl 24)
            fun u16(i: Int) = (b[i].toInt() and 0xFF) or ((b[i + 1].toInt() and 0xFF) shl 8)
            var i = 12; var rate = 22050; var align = 2
            while (i + 8 <= b.size) {
                val id = String(b, i, 4, Charsets.US_ASCII); val size = u32(i + 4)
                if (id == "fmt ") { rate = u32(i + 12); align = u16(i + 20) }
                if (id == "data") return (size.toLong() * 1000 / (rate.toLong() * align)).toInt()
                i += 8 + size + (size and 1)
            }
            return 0
        }

        fun byFile(name: String) = entries.firstOrNull { it.file == name }
        fun trophy(t: Tier) = when (t) { Tier.BRONZE -> TROPHY_BRONZE; Tier.SILVER -> TROPHY_SILVER; Tier.GOLD -> TROPHY_GOLD; Tier.PLATINUM -> TROPHY_PLATINUM }
    }
}

/** Vibration patterns as Android takes them: wait, buzz, wait, buzz... in ms. */
enum class Buzz(vararg val pattern: Long) {
    /** Rest is over: double buzz, felt in a pocket. */
    REST_OVER(0, 250, 150, 250),
    /** Superset: straight to the partner exercise. */
    SWITCH(0, 60),
}

/** Everything the core needs from Android. */
interface Platform {
    /** Play [fx], [semitones] higher, stopping any sound that is still playing. The core already decided it may play. */
    fun fx(fx: Fx, semitones: Int = 0)
    /** Vibrate with [buzz]; the platform skips it when the phone is set to never vibrate. */
    fun vibrate(buzz: Buzz)
    /** Close the app (Back on Home). */
    fun exit()
    /** Save JSON and CSV exports. Returns false when saving failed. */
    fun export(json: String, csv: String): Boolean
    /** Ask the user to pick a JSON backup file; the result arrives via [App.importBackup]. */
    fun requestImport()
    /** Open the mail app with [to] and [subject] filled in. */
    fun mail(to: String, subject: String)
    /** Schedule the rest-over alarm for [untilMs] with the system, so it fires with the screen off, or cancel it when null. */
    fun restAlarm(untilMs: Long?)
}

class NoPlatform : Platform {
    val events = ArrayList<Fx>()
    var exited = false
    val buzzes = ArrayList<Buzz>()
    val pitches = ArrayList<Int>()
    override fun fx(fx: Fx, semitones: Int) { events += fx; pitches += semitones }
    override fun vibrate(buzz: Buzz) { buzzes += buzz }
    override fun exit() { exited = true }
    var exportOk = true
    override fun export(json: String, csv: String) = exportOk
    var importRequests = 0
    override fun requestImport() { importRequests++ }
    val mails = ArrayList<String>()
    override fun mail(to: String, subject: String) { mails += to }
    override fun restAlarm(untilMs: Long?) {}
}

/** One exercise in the workout queue. pair > 0 links two items into a superset. */
class QItem(var exId: String, var planned: Int, var done: Int = 0, var pair: Int = 0) {
    /** Free workout items have no fixed number of sets. */
    val open get() = planned <= 0
    val finished get() = !open && done >= planned
}

class Session(
    val workoutId: Long,
    val routineId: String?,
    val queue: MutableList<QItem>,
    var cur: Int = 0,
    var restUntil: Long = 0,
    var restTotal: Int = 0,
    var supersets: Int = 0,
    var lastActive: Long = 0,
) {
    val free get() = routineId == null
    val item: QItem? get() = queue.getOrNull(cur)
    /** Unsaved edits per exercise on the set screen. */
    val drafts = HashMap<String, Pair<Int, Int>>()

    fun toJson(): String = Json.write(mapOf(
        "w" to workoutId, "r" to routineId, "cur" to cur, "ru" to restUntil, "rt" to restTotal,
        "ss" to supersets, "la" to lastActive,
        "q" to queue.map { mapOf("ex" to it.exId, "p" to it.planned, "d" to it.done, "pair" to it.pair) },
    ))

    companion object {
        fun fromJson(s: String): Session? = runCatching {
            val m = Json.parse(s).obj()
            Session(m.long("w"), m.str("r"),
                m["q"].list().map { val o = it.obj(); QItem(o.str("ex")!!, o.int("p"), o.int("d"), o.int("pair")) }.toMutableList(),
                m.int("cur"), m.long("ru"), m.int("rt"), m.int("ss"), m.long("la"))
        }.getOrNull()
    }
}

/** Short message shown at the top for about a second. */
class Toast(val text: String, val color: Int, val trophy: Boolean, var until: Long = 0, val label: String = "", var shown: Long = 0)

/**
 * The whole app state machine. Pure Kotlin, so it runs and renders on the JVM for tests.
 */
class App(
    val db: Db,
    val platform: Platform,
    private val clock: () -> Long = System::currentTimeMillis,
    systemLang: Lang = Lang.EN,
) {
    var now: Long = clock()
        private set
    var screen: Screen = HomeScreen(this)
        private set
    var session: Session? = null
        private set
    val hits = ArrayList<Hit>()
    private val toasts = ArrayDeque<Toast>()
    /** The running one-shot animation (reaction, hatch, celebration) and what it shows. */
    var oneShot: Player? = null
        private set
    var oneShotCtx = AnimCtx()
        private set
    private val shotQueue = ArrayDeque<Pair<String, AnimCtx>>()
    /** Pokes in a row on Home, for the HEY! bubble. */
    var pokes = 0
    /** Welcome back plays once per app start. */
    var welcomed = false
    /** Show footer key hints for the first few app starts. */
    val showHints get() = db.hints ?: (db.launches <= HINT_LAUNCHES)

    /** When the app was opened: the blob wakes up and makes a wish right after. */
    val launchAt = clock()

    init {
        L.lang = Lang.entries.firstOrNull { it.code == db.get("lang") } ?: systemLang
        db.launches = db.launches + 1
        restoreSession()
        screen = when {
            !db.onboarded -> LanguageScreen(this, onboarding = true)
            session != null -> if (session!!.restUntil > now) RestScreen(this) else SetScreen(this)
            else -> HomeScreen(this)
        }
    }

    private fun restoreSession() {
        val s = db.get("session")?.let { Session.fromJson(it) } ?: return
        val w = db.workouts.firstOrNull { it.id == s.workoutId }
        if (w == null || w.end != null) { db.put("session", null); return }
        // A workout left alone for 6 hours is closed quietly.
        if (now - maxOf(s.lastActive, w.start) > Rules.STALE_WORKOUT_HOURS * 3_600_000L) {
            session = s
            finishWorkout(quiet = true)
            return
        }
        session = s
    }

    fun go(s: Screen) { screen = s; s.enter() }

    /** Back to the open workout from Home. */
    fun resume() {
        val s = session ?: return
        go(if (s.restUntil > now) RestScreen(this) else SetScreen(this))
    }

    /** * on the set screen. */
    fun workoutMenu(): Screen = MenuScreen(this, L.workout, {
        val s = session
        val item = s?.item
        buildList {
            val ex = item?.let { db.exercise(it.exId) }
            val howTo = ex?.let { e -> MenuEntry(L.howToDoIt) { go(HowToScreen(this@App, listOf(e), 0, L.backToSet, onOk = { go(SetScreen(this@App)) }, back = { go(SetScreen(this@App)) })) } }
            val newToYou = ex != null && db.sets.none { it.exId == ex.id }
            if (howTo != null && newToYou) add(howTo)
            if (s != null && db.setsOf(s.workoutId).isNotEmpty()) add(MenuEntry(L.undoLastSet) { undoSet(); go(SetScreen(this@App)) })
            if (item != null && s.queue.size > 1) add(MenuEntry(L.nextExercise) { moveCur(1); go(SetScreen(this@App)) })
            if (item != null) {
                add(MenuEntry(L.machineBusy, Key.D0) { machineBusy(); go(SetScreen(this@App)) })
                add(MenuEntry(if (item.pair > 0) L.unlinkSuperset else L.supersetWithNext, Key.D7) { toggleSuperset(); go(SetScreen(this@App)) })
            }
            add(MenuEntry(L.addExercise, Key.D5) { go(PickerScreen(this@App, PickMode.ADD)) })
            if (item != null) {
                add(MenuEntry(L.swapExercise) { go(PickerScreen(this@App, PickMode.SWAP)) })
                if (!item.open) add(MenuEntry(L.extraSet) { item.planned++; saveSession(); go(SetScreen(this@App)) })
                if (howTo != null && !newToYou) add(howTo)
                add(MenuEntry(L.exerciseSetup) { go(ExerciseSetupScreen(this@App, item.exId) { go(SetScreen(this@App)) }) })
            }
            add(MenuEntry(L.finishWorkout) { finishWorkout() })
        }
    }, back = { go(SetScreen(this)) })

    /** * on the rest screen. Digits work there directly too. */
    fun restMenu(): Screen = MenuScreen(this, L.restOptions, {
        val item = session?.item
        listOf(
            MenuEntry(L.machineBusy, Key.D0) { machineBusy(); go(RestScreen(this)) },
            MenuEntry(L.addExercise, Key.D5) { restShortcut(Key.D5) },
            MenuEntry(if ((item?.pair ?: 0) > 0) L.unlinkSuperset else L.supersetWithNext, Key.D7) { toggleSuperset(); go(RestScreen(this)) },
            MenuEntry(L.lessRest, Key.D4) { adjustRest(-15); go(RestScreen(this)) },
            MenuEntry(L.moreRest, Key.D6) { adjustRest(15); go(RestScreen(this)) },
            MenuEntry(L.finishWorkout) { finishWorkout() },
        )
    }, back = { go(RestScreen(this)) })

    /** Number shortcuts on the rest screen. Returns true when handled. */
    fun restShortcut(k: Key): Boolean {
        when (k) {
            Key.D0 -> machineBusy()
            Key.D5 -> go(PickerScreen(this, PickMode.ADD, back = { go(RestScreen(this)) }, after = { go(RestScreen(this)) }))
            Key.D7 -> toggleSuperset()
            Key.D4 -> adjustRest(-15)
            Key.D6 -> adjustRest(15)
            else -> return false
        }
        return true
    }

    fun setLang(lang: Lang) {
        L.lang = lang
        db.put("lang", lang.code)
    }

    fun char(c: Char) { now = clock(); screen.char(c) }

    fun key(k: Key) {
        now = clock()
        db.bumpLater(Counters.KEYS)
        if (db.count(Counters.KEYS) == 1000L) checkTrophies(stats())
        // Any key during a one-shot jumps to its last frame, then is handled normally.
        // On the summary the first key only skips, a second one closes.
        val skipped = oneShot?.skip(now) == true
        if (skipped && screen is SummaryScreen) return
        screen.key(k)
    }

    // ---- animations ----
    fun play(id: String, ctx: AnimCtx = blobCtx()) {
        oneShot = Player(Anims[id], now)
        oneShotCtx = ctx
        shotQueue.clear()
    }

    /** Plays after the current one-shot (celebrations queue on the summary). */
    fun queue(id: String, ctx: AnimCtx = blobCtx()) {
        if (oneShot == null || oneShot!!.done(now)) play(id, ctx) else shotQueue.addLast(id to ctx)
    }

    val shotRunning get() = oneShot?.let { !it.done(now) || shotQueue.isNotEmpty() } ?: false

    private fun tickShots() {
        val p = oneShot ?: return
        p.sounds(now) { sound(it.fx, it.semitones) }
        if (p.done(now) && shotQueue.isNotEmpty()) {
            val (id, ctx) = shotQueue.removeFirst()
            oneShot = Player(Anims[id], now); oneShotCtx = ctx
        }
    }

    // ---- growth, cached per minute and per change ----
    private var evoKey = ""
    private var evoCache: Evolution? = null
    private var lookCache = Look()
    fun evo(): Evolution {
        val key = "${db.version}/${now / 60_000}"
        if (key != evoKey || evoCache == null) { evoCache = Evolution(db, now); lookCache = look(); evoKey = key }
        return evoCache!!
    }

    /** The blob as it is now, for animations. */
    fun blobCtx(): AnimCtx {
        val e = evo()
        return AnimCtx(look = lookCache, stage = e.stage, form = e.shownForm)
    }

    /** Tap at logical pixel coordinates. */
    fun tap(x: Int, y: Int) {
        now = clock()
        val h = hits.lastOrNull { it.contains(x, y) } ?: return
        if (h.row >= 0) screen.tapRow(h.row) else h.key?.let { screen.key(it) }
    }

    /** Called often by the platform. Returns true while it should keep redrawing (see [busy]). */
    fun tick(): Boolean {
        now = clock()
        tickShots()
        // The rest alarm does not depend on the screen: the menu, the picker or Home may be open.
        session?.let { s -> if (s.restUntil in 1..now) endRest(alarm = true) }
        screen.tick()
        return busy
    }

    /** The app goes to the background: write what is only in memory. */
    fun pause() { db.flush() }

    fun render(fb: Fb) {
        hits.clear()
        fb.noClip()
        screen.render(fb)
        drawToast(fb)
    }

    // ---- toasts ----
    fun toast(text: String, color: Int = Pal.GOLD, trophy: Boolean = false, label: String = "") {
        toasts.addLast(Toast(text, color, trophy, label = label))
    }

    private fun drawToast(fb: Fb) {
        val t = toasts.firstOrNull() ?: return
        if (t.trophy) {
            // Spec motion: slide in 6, 6, 4 px, hold with a glint, slide out; 200 ms gap to the next one.
            if (t.shown == 0L) t.shown = now
            val el = now - t.shown
            val m = Anims.toastAt(el)
            if (m == null) { if (el > Anims["trophy_toast"].total + TOAST_GAP_MS) { toasts.removeFirst(); return drawToast(fb) }; return }
            val (y, glint) = m
            fb.fill(0, y, fb.w, 14, Pal.BLACK)
            fb.fill(0, y + 13, fb.w, 1, t.color)
            Scene.cup(fb, 4, y + 2, t.color)
            Font.draw(fb, t.label, 17, y + 1, Pal.HINT)
            Font.draw(fb, Font.fit(t.text, fb.w - 20), 17, y + 7, Pal.WHITE)
            if (glint >= 0 && (t.color == Pal.GOLD || t.color == Tier.PLATINUM.color)) {
                val gx = 5 + glint * 3; val gy = y + 2 + glint
                fb.set(gx, gy, Pal.WHITE); fb.set(gx + 1, gy + 1, Pal.WHITE)
            }
            return
        }
        if (t.until == 0L) t.until = now + TOAST_MS
        if (now > t.until) { toasts.removeFirst(); return drawToast(fb) }
        fb.fill(4, 3, fb.w - 8, 15, Pal.BLACK)
        fb.rect(4, 3, fb.w - 8, 15, t.color)
        if (t.trophy) Scene.cup(fb, 8, 6, t.color)
        val x = if (t.trophy) 20 else 8
        val lines = Font.wrap(t.text, fb.w - x - 8).take(2)
        if (lines.size == 1) Font.draw(fb, lines[0], x, 8, Pal.WHITE)
        else lines.forEachIndexed { i, l -> Font.draw(fb, l, x, 5 + i * 6, Pal.WHITE) }
    }

    val toastShowing get() = toasts.isNotEmpty()
    fun clearToasts() = toasts.clear()

    // ---- blob look ----
    private var statsKey = ""
    private var statsCache: Stats? = null
    /** Stats for now, rebuilt only when the data changes or a minute passes. */
    fun stats(): Stats {
        val key = "${db.version}/${now / 60_000}"
        if (key != statsKey || statsCache == null) { statsCache = Stats(db, now); statsKey = key }
        return statsCache!!
    }

    fun look(st: Stats = stats()): Look {
        val b = st.body
        return Look(arms = b[Group.PUSH] ?: 1, shape = b[Group.PULL] ?: 1, legs = b[Group.LEGS] ?: 1)
    }

    val hatched get() = db.sets.isNotEmpty()

    // ---- workouts ----
    fun startRoutine() {
        if (db.routines.isEmpty()) return startFree()
        val idx = db.nextRoutine.mod(db.routines.size)
        val r = db.routines[idx]
        val q = r.items.filter { db.exercise(it.exId) != null }.map { QItem(it.exId, it.sets.coerceAtLeast(1)) }.toMutableList()
        if (q.isEmpty()) return startFree()
        begin(r.id, q)
        go(SetScreen(this))
    }

    fun startFree() {
        begin(null, ArrayList())
        go(PickerScreen(this, PickMode.ADD, back = { endIfEmpty() }))
    }

    private fun begin(routineId: String?, q: MutableList<QItem>) {
        val w = Workout(db.newId(), now, null, routineId)
        db.addWorkout(w)
        session = Session(w.id, routineId, q, lastActive = now)
        trophiesThisWorkout = 0
        saveSession()
    }

    /** Leaves a workout that has no sets yet without a trace. */
    fun endIfEmpty() {
        val s = session ?: return go(HomeScreen(this))
        if (db.setsOf(s.workoutId).isEmpty()) {
            db.deleteWorkout(s.workoutId)
            session = null
            db.put("session", null)
            platform.restAlarm(null)
            go(HomeScreen(this))
        } else go(SetScreen(this))
    }

    fun saveSession() {
        val s = session ?: return
        s.lastActive = now
        db.put("session", s.toJson())
    }

    /** Values to show for the current set. */
    fun draft(item: QItem): Pair<Int, Int> {
        val s = session!!
        s.drafts[item.exId]?.let { return it }
        val ex = db.exercise(item.exId) ?: return 0 to 10
        val sug = Progression.suggest(db, ex, excludeWorkout = s.workoutId)
        val inSession = db.sets.lastOrNull { it.workoutId == s.workoutId && it.exId == item.exId }
        return if (inSession != null) inSession.weight to sug.reps else sug.weight to sug.reps
    }

    fun progressed(item: QItem): Boolean {
        val s = session ?: return false
        if (db.sets.any { it.workoutId == s.workoutId && it.exId == item.exId }) return false
        val ex = db.exercise(item.exId) ?: return false
        return Progression.suggest(db, ex, excludeWorkout = s.workoutId).progressed
    }

    /** Confirms a set with the given values and moves on. */
    fun confirmSet(weight: Int, reps: Int) {
        val s = session ?: return
        val item = s.item ?: return
        if (reps <= 0) { sound(Fx.ERROR); return }
        val ex = db.exercise(item.exId) ?: return
        val before = stats()
        val levelBefore = before.level
        val firstEver = db.sets.isEmpty()
        // The first set after a missed week wakes the blob up.
        if (db.setsOf(s.workoutId).isEmpty() && (before.sleepy || before.tired)) db.bump(Counters.WAKEUPS)
        val pr = Progression.isPr(db, ex, weight, reps)
        db.addSet(SetLog(db.newId(), s.workoutId, ex.id, weight, reps, now, pr))
        item.done++
        s.drafts.remove(item.exId)

        // One reaction, by priority: hatch > PR > last set > hard set > hop. Sounds come from the animation.
        val cfg = db.config(ex.id)
        val target = if (cfg.hasRange) cfg.repMin else cfg.reps
        val reaction = when {
            firstEver -> "egg_hatch"
            db.minimal -> "react_hop"
            pr -> "pr_flash"
            item.finished -> "react_flex"
            reps < target -> "react_phew"
            else -> "react_hop"
        }
        play(reaction, blobCtx().copy(label = if (weight > 0) "${Kg.show(weight)} ${L.kg}" else "$reps", bubble = if (firstEver) L.hello else null))
        if (pr && !firstEver) toast(L.newPr(Font.fit(ex.label().uppercase(), 56), Kg.show(weight)), Pal.GOLD)

        val after = stats()
        if (after.level > levelBefore) toast(L.level(after.level), Pal.GOLD)
        checkTrophies(after)

        // Superset: A then B without rest, then one rest for the round, then A again.
        if (item.pair > 0) {
            val partnerIdx = s.queue.indexOfFirst { it !== item && it.pair == item.pair }
            val partner = s.queue.getOrNull(partnerIdx)
            val partnerEx = partner?.let { db.exercise(it.exId) }
            if (partner != null && !partner.finished && partner.done < item.done) {
                // First half of the round: straight to the partner.
                s.cur = partnerIdx
                sound(Fx.CLICK)
                platform.vibrate(Buzz.SWITCH)
                saveSession()
                go(SetScreen(this))
                return
            }
            if (partner != null && (!partner.finished || !item.finished)) {
                // Round done: rest the longer of the two rest times, then start the next round.
                val myIdx = s.queue.indexOf(item)
                val first = listOf(myIdx, partnerIdx).filter { !s.queue[it].finished }.minOf { it }
                s.cur = first
                if (s.queue[first].finished || partner.finished || item.finished) s.queue.forEach { if (it.pair == item.pair) it.pair = 0 }
                startRest(ex, partnerEx)
                return
            }
            // Pair finished.
            s.queue.forEach { if (it.pair == item.pair) it.pair = 0 }
        }

        if (item.finished) {
            val next = nextUnfinished(s.cur)
            if (next < 0) { finishWorkout(); return }
            s.cur = next
        }
        startRest(ex)
    }

    private fun startRest(ex: Exercise, partner: Exercise? = null) {
        val s = session!!
        s.restTotal = maxOf(db.restFor(ex), partner?.let { db.restFor(it) } ?: 0)
        s.restUntil = now + s.restTotal * 1000L
        platform.restAlarm(s.restUntil)
        saveSession()
        go(RestScreen(this))
    }

    fun adjustRest(deltaSec: Int) {
        val s = session ?: return
        s.restUntil = maxOf(now, s.restUntil + deltaSec * 1000L)
        s.restTotal = maxOf(15, s.restTotal + deltaSec)
        platform.restAlarm(s.restUntil)
        saveSession()
    }

    fun endRest(alarm: Boolean) {
        val s = session ?: return
        s.restUntil = 0
        platform.restAlarm(null)
        if (alarm) { sound(Fx.REST_OVER); platform.vibrate(Buzz.REST_OVER); db.bump(Counters.RESTS) }
        saveSession()
        // From the rest screen straight to the next set; elsewhere (menu, picker, Home) stay put.
        if (screen is RestScreen) go(SetScreen(this))
    }

    fun nextUnfinished(from: Int): Int {
        val s = session ?: return -1
        val n = s.queue.size
        for (i in 1..n) {
            val j = (from + i) % n
            if (!s.queue[j].finished) return j
        }
        return -1
    }

    /** Move to the previous or next exercise in the queue. */
    fun moveCur(dir: Int) {
        val s = session ?: return
        if (s.queue.size < 2) return
        s.cur = (s.cur + dir).mod(s.queue.size)
        sound(Fx.CLICK)
        saveSession()
    }

    /** Machine busy: move the current exercise to the end of the queue. */
    fun machineBusy() {
        val s = session ?: return
        val item = s.item ?: return
        if (s.queue.size < 2) { toast(L.nothingToSwap, Pal.PINK); return }
        if (item.pair > 0) s.queue.forEach { if (it.pair == item.pair) it.pair = 0 }
        s.queue.removeAt(s.cur)
        s.queue.add(item)
        if (s.cur >= s.queue.size - 1) s.cur = 0
        if (s.queue[s.cur].finished) nextUnfinished(s.cur).takeIf { it >= 0 }?.let { s.cur = it }
        toast(L.movedToEnd, Pal.SOFT_GREEN)
        saveSession()
    }

    /** Link the current exercise with the next one, or unlink an existing pair. */
    fun toggleSuperset() {
        val s = session ?: return
        val item = s.item ?: return
        if (item.pair > 0) {
            s.queue.forEach { if (it.pair == item.pair) it.pair = 0 }
            toast(L.supersetOff, Pal.SOFT_GREEN)
        } else {
            val nextIdx = (s.cur + 1 until s.queue.size).firstOrNull { !s.queue[it].finished }
                ?: (0 until s.cur).firstOrNull { !s.queue[it].finished }
            if (nextIdx == null) { toast(L.addFirst, Pal.PINK); return }
            val partner = s.queue[nextIdx]
            if (partner.pair > 0) s.queue.forEach { if (it.pair == partner.pair) it.pair = 0 }
            // Keep partners next to each other.
            s.queue.removeAt(nextIdx)
            val at = s.queue.indexOf(item) + 1
            s.queue.add(at, partner)
            val id = (s.queue.maxOf { it.pair }) + 1
            item.pair = id; partner.pair = id
            s.supersets++
            db.putInt("maxSupersets", maxOf(db.int("maxSupersets", 0), s.supersets))
            checkTrophies(stats())
            toast(L.supersetWith(Font.fit(db.exercise(partner.exId)?.label()?.uppercase() ?: "", 60)), Pal.SOFT_GREEN)
        }
        saveSession()
    }

    fun addExercise(ex: Exercise) {
        val s = session ?: return
        val existing = s.queue.indexOfFirst { it.exId == ex.id }
        if (existing >= 0) {
            val it = s.queue[existing]
            if (it.finished) it.planned = it.done + if (s.free) 0 else 1
            s.cur = existing
        } else {
            val at = if (s.queue.isEmpty()) 0 else minOf(s.cur + 1, s.queue.size)
            s.queue.add(at, QItem(ex.id, if (s.free) 0 else 3))
            s.cur = at
        }
        saveSession()
    }

    fun swapExercise(ex: Exercise) {
        val s = session ?: return
        val item = s.item ?: return addExercise(ex)
        if (item.done > 0) {
            // Keep logged sets, add the new one with the remaining sets.
            val remaining = if (item.open) 0 else (item.planned - item.done).coerceAtLeast(1)
            item.planned = item.done
            s.queue.add(s.cur + 1, QItem(ex.id, remaining))
            s.cur += 1
        } else item.exId = ex.id
        saveSession()
    }

    /** Removes the last confirmed set of this workout. */
    fun undoSet(): Boolean {
        val s = session ?: return false
        val last = db.sets.lastOrNull { it.workoutId == s.workoutId } ?: return false
        db.deleteSet(last.id)
        db.bump(Counters.UNDOS)
        val idx = s.queue.indexOfFirst { it.exId == last.exId && it.done > 0 }
        if (idx >= 0) { s.queue[idx].done--; s.cur = idx }
        s.drafts[last.exId] = last.weight to last.reps
        s.restUntil = 0
        platform.restAlarm(null)
        toast(L.undone, Pal.SOFT_GREEN)
        saveSession()
        return true
    }

    class Summary(
        val xp: Int, val sets: Int, val prs: Int, val volumeKg: Long, val level: Int, val levelUp: Boolean,
        val lookBefore: Look = Look(), val lookAfter: Look = Look(),
        val stageBefore: Stage? = null, val stageAfter: Stage = Stage.TEEN, val form: Form = Form.BALANCED,
        val formName: String = "", val weekDone: Int = 0, val goal: Int = 3,
    )

    fun finishWorkout(quiet: Boolean = false) {
        val s = session ?: return
        val sets = db.setsOf(s.workoutId)
        platform.restAlarm(null)
        if (sets.isEmpty()) {
            db.deleteWorkout(s.workoutId)
            session = null
            db.put("session", null)
            if (!quiet) go(HomeScreen(this))
            return
        }
        val before = stats()
        val xpBefore = before.xp - sets.size * Stats.XP_SET - sets.count { it.pr } * Stats.XP_PR
        val evoBefore = Evolution(db, now)
        val lookBefore = look(before)
        val w = db.workouts.first { it.id == s.workoutId }
        db.updateWorkout(w.copy(end = maxOf(now, sets.maxOf { it.time })))
        if (s.routineId != null && db.routines.isNotEmpty()) {
            val idx = db.routines.indexOfFirst { it.id == s.routineId }
            if (idx >= 0) db.nextRoutine = (idx + 1) % db.routines.size
        }
        session = null
        db.put("session", null)
        val after = stats()
        val levelUp = after.level > Stats.levelFor(xpBefore)
        checkTrophies(after)
        if (quiet) return
        val evoAfter = Evolution(db, now)
        val stageBefore = evoBefore.stage.takeIf { evoBefore.stage != evoAfter.stage && evoBefore.stage != Stage.EGG }
        go(SummaryScreen(this, Summary(after.xp - xpBefore, sets.size, sets.count { it.pr }, after.volume(s.workoutId), after.level, levelUp,
            lookBefore, look(after), stageBefore, evoAfter.stage, evoAfter.shownForm,
            evoAfter.form?.let { L.form(it) } ?: "", after.doneThisWeek, after.goal)))
    }

    private var soundFx: Fx? = null
    private var soundUntil = 0L

    /** The one place sounds go out: never two at once, a smaller sound never cuts a bigger one. */
    fun sound(fx: Fx, semitones: Int = 0) {
        if (!db.soundOn) return
        val t = clock()
        val cur = soundFx
        if (cur != null && t < soundUntil && fx.tier < cur.tier) return
        soundFx = fx; soundUntil = t + fx.ms
        platform.fx(fx, semitones)
    }

    /** Trophies unlocked since the workout started (Triple Toast). */
    private var trophiesThisWorkout = 0

    fun checkTrophies(st: Stats) {
        // Unlocking can unlock more (Trophy Shelf, Triple Toast), so check until nothing new comes.
        repeat(4) {
            val got = Trophies.newlyEarned(db, st)
            if (got.isEmpty()) return
            for (t in got) {
                db.unlockTrophy(t.id, now)
                // Minimal mode: trophies unlock quietly and wait in Stats.
                if (!db.minimal) {
                    toast(t.title().uppercase(), t.tier.color, trophy = true, label = L.trophyLabel(t.tier))
                    sound(Fx.trophy(t.tier))
                }
            }
            trophiesThisWorkout += got.size
            db.best(Counters.TROPHIES_IN_WORKOUT, trophiesThisWorkout)
        }
    }

    fun importBackup(text: String) {
        runCatching { db.importJson(text) }
            .onSuccess { session = null; toast(L.backupRestored, Pal.SOFT_GREEN); go(HomeScreen(this)) }
            .onFailure { toast(if (it is BackupError.TooNew) L.backupTooNew else L.notBackup, Pal.PINK) }
    }

    /** True when the app needs frequent redraws: a one-shot, a toast, a running rest timer or an idle blob on screen. */
    val busy get() = shotRunning || toastShowing || (session?.restUntil ?: 0) > 0 || screen.animated

    companion object {
        const val TOAST_MS = 1300L
        const val TOAST_GAP_MS = 200L
        const val HINT_LAUNCHES = 6
    }
}
