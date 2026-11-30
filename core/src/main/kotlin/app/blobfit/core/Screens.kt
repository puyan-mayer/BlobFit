package app.blobfit.core

abstract class Screen(val app: App) {
    val db get() = app.db
    val now get() = app.now
    open fun enter() {}
    abstract fun key(k: Key)
    open fun tapRow(i: Int) {}
    open fun tick() {}
    abstract fun render(fb: Fb)

    fun hit(x: Int, y: Int, w: Int, h: Int, k: Key) { app.hits += Hit(x, y, w, h, k) }

    /** Button that also registers a touch target. */
    fun button(fb: Fb, x: Int, y: Int, w: Int, h: Int, label: String, k: Key, selected: Boolean = true) {
        fb.button(x, y, w, h, label, selected)
        hit(x, y, w, h, k)
    }

    /** Draws the blob (or the egg) standing on [groundY], centered on [cx]. */
    fun drawBlob(fb: Fb, cx: Int, groundY: Int, scale: Int, pose: Pose, look: Look = app.look()) {
        val t = now
        val size = Blob.SIZE * scale
        val x = cx - size / 2
        val y = groundY - size + scale
        if (!app.hatched) {
            val wobble = if ((t / 300) % 6 == 0L) scale else 0
            fb.blit(Blob.egg(0), x + wobble, y, scale)
            return
        }
        val since = t - app.hatchAt
        if (app.hatchAt > 0 && since < 900) {
            fb.blit(Blob.egg(if (since < 450) 1 else 2), x, y, scale)
            return
        }
        fb.blit(Blob.sprite(look, pose), x, y + pose.dy * scale, scale)
    }

    fun idlePose(sleepy: Boolean = false): Pose {
        val t = now
        val blink = (t / 120) % 33 == 0L
        val bob = ((t / 600) % 2).toInt()
        return when {
            sleepy -> Pose(face = Face.SLEEP, dy = bob)
            app.reactUntil > t -> Pose(Arms.FLEX, face = Face.HAPPY, sweat = true, dy = -((t / 200) % 2).toInt())
            else -> Pose(face = if (blink) Face.BLINK else Face.NORMAL, dy = 0, squash = if (bob == 1) 0 else 0)
        }
    }
}

// =====================================================================
// Home
// =====================================================================

class HomeScreen(app: App) : Screen(app) {
    override fun key(k: Key) {
        when (k) {
            Key.OK -> app.startRoutine()
            Key.LEFT -> app.startFree()
            Key.RIGHT -> if (db.routines.size > 1) { db.nextRoutine = (db.nextRoutine + 1).mod(db.routines.size); app.platform.fx(Fx.CLICK) }
            Key.STAR -> app.go(SettingsScreen(app))
            Key.POUND -> app.go(StatsScreen(app))
            Key.BACK -> app.platform.exit()
            else -> {}
        }
    }

    override fun render(fb: Fb) {
        val st = app.stats()
        Scene.sky(fb, now)
        // Top bar: name, level and week progress.
        Font.drawShadow(fb, Font.fit(db.blobName.uppercase(), 70), 3, 3, Pal.GOLD)
        val lv = "LV ${st.level}"
        Font.drawShadow(fb, lv, fb.w - 3 - Font.width(lv), 3, Pal.WHITE)
        val lvStart = Stats.xpFor(st.level); val lvEnd = Stats.xpFor(st.level + 1)
        fb.bar(3, 10, fb.w - 6, 3, (st.xp - lvStart).toFloat() / (lvEnd - lvStart), Pal.GOLD)
        // Week dots.
        val goal = st.goal
        val done = st.doneThisWeek
        Font.draw(fb, "WEEK", 3, 17, Pal.SHADE)
        for (i in 0 until goal) {
            val dx = 23 + i * 7
            if (i < done) fb.fill(dx, 17, 5, 5, Pal.SOFT_GREEN) else fb.rect(dx, 17, 5, 5, Pal.NAVY_LIGHT)
        }
        if (st.streak > 0) {
            val s = "${st.streak}W ${Font.STAR}"
            Font.draw(fb, s, fb.w - 3 - Font.width(s), 17, Pal.GOLD)
        }

        // Scene with blob.
        val groundY = 100
        Scene.ground(fb, groundY, now)
        drawBlob(fb, 64, groundY, 2, idlePose(st.sleepy))
        val bubble = when {
            !app.hatched -> "TRAIN TO HATCH ME"
            st.sleepy -> "ZZZ..."
            (now / 4000) % 3 == 0L -> if (done >= goal) "GOAL DONE!" else "LET'S GO!"
            else -> null
        }
        if (bubble != null) Scene.bubble(fb, bubble, 64, 40)

        // Start button.
        val label = if (db.routines.isEmpty()) "START FREE" else "START " + db.routines[db.nextRoutine.mod(db.routines.size)].name.uppercase()
        button(fb, 6, 108, fb.w - 12, 15, Font.fit(label, fb.w - 20), Key.OK)
        button(fb, 6, 126, 52, 12, "${Font.LEFT} FREE", Key.LEFT, selected = false)
        if (db.routines.size > 1) button(fb, 62, 126, 52, 12, "SWITCH ${Font.RIGHT}", Key.RIGHT, selected = false)
        if (app.showHints) Scene.footer(fb, "* SETTINGS   # STATS")
        else { hit(0, 142, 60, 18, Key.STAR); hit(60, 142, 60, 18, Key.POUND) }
        if (app.showHints) { hit(0, 145, 60, 15, Key.STAR); hit(60, 145, 60, 15, Key.POUND) }
    }
}

// =====================================================================
// Set screen
// =====================================================================

class SetScreen(app: App) : Screen(app) {
    private var field = 0 // 0 weight, 1 reps
    private var typing = ""
    private var w = 0
    private var r = 0
    private var shownEx: String? = null
    private var shownDone = -1

    private fun sync() {
        val item = app.session?.item ?: return
        if (item.exId != shownEx || item.done != shownDone) {
            val d = app.draft(item)
            w = d.first; r = d.second
            shownEx = item.exId; shownDone = item.done
            typing = ""
            field = if (db.exercise(item.exId)?.bodyweight == true && w == 0) 1 else 0
        }
    }

    private fun saveDraft() {
        val s = app.session ?: return
        val item = s.item ?: return
        s.drafts[item.exId] = w to r
    }

    override fun key(k: Key) {
        val s = app.session ?: return app.go(HomeScreen(app))
        if (s.item == null) {
            when (k) {
                Key.OK, Key.D5 -> app.go(PickerScreen(app, PickMode.ADD))
                Key.BACK -> app.endIfEmpty().also { if (app.session != null) app.go(PickerScreen(app, PickMode.ADD)) }
                Key.BACK_LONG -> app.finishWorkout()
                Key.STAR -> app.go(ActionMenu(app))
                else -> {}
            }
            return
        }
        sync()
        when {
            k == Key.OK -> { commitTyping(); app.confirmSet(w, r) }
            k == Key.UP || k == Key.DOWN -> { commitTyping(); field = 1 - field }
            k == Key.LEFT -> { commitTyping(); saveDraft(); app.moveCur(-1) }
            k == Key.RIGHT -> { commitTyping(); saveDraft(); app.moveCur(1) }
            k.digit >= 0 -> typeDigit(k.digit)
            k == Key.POUND -> if (field == 0) {
                if (typing.isEmpty()) typing = Kg.fmt(w)
                if (!typing.contains('.')) typing += "."
                applyTyping()
            }
            k == Key.STAR -> { commitTyping(); saveDraft(); app.go(ActionMenu(app)) }
            k == Key.BACK -> {
                if (typing.isNotEmpty()) { typing = typing.dropLast(1); applyTyping(); if (typing.isEmpty()) typing = "" }
                else if (!app.undoSet()) app.endIfEmpty()
                else shownEx = null
            }
            k == Key.BACK_LONG -> { app.finishWorkout() }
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

    override fun render(fb: Fb) {
        val s = app.session ?: return
        val item = s.item
        fb.clear(Pal.NAVY)
        if (item == null) {
            Scene.sky(fb, now)
            Scene.header(fb, "FREE WORKOUT")
            Scene.ground(fb, 96, now)
            drawBlob(fb, 64, 96, 2, idlePose())
            Font.center(fb, "PICK AN EXERCISE", 104, Pal.WHITE)
            button(fb, 10, 114, 100, 15, "OK: PICK", Key.OK)
            Scene.footer(fb, "BACK EXIT   HOLD BACK END")
            return
        }
        sync()
        val ex = db.exercise(item.exId)!!
        // Header.
        val pos = "${s.cur + 1}/${s.queue.size}"
        Scene.header(fb, ex.name.uppercase(), pos)
        Scene.sky(fb, now, 9, 74)
        hit(0, 0, 30, 20, Key.LEFT); hit(90, 0, 30, 20, Key.RIGHT)

        // Set counter and target.
        val setNo = item.done + 1
        val setText = if (item.open) "SET $setNo" else "SET $setNo OF ${item.planned}"
        Font.drawShadow(fb, setText, 3, 12, Pal.WHITE)
        if (item.pair > 0) {
            val partner = s.queue.firstOrNull { it !== item && it.pair == item.pair }
            val pn = partner?.let { db.exercise(it.exId)?.name?.uppercase() } ?: ""
            Font.draw(fb, Font.fit("SS+ $pn", 64), 3, 19, Pal.PINK)
        }
        val cfg = db.config(ex.id)
        val tgt = if (cfg.hasRange) "${cfg.repMin}-${cfg.repMax}" else "${cfg.reps}"
        Font.draw(fb, "GOAL $tgt", fb.w - 3 - Font.width("GOAL $tgt"), 12, Pal.SHADE)

        // Blob doing the exercise.
        Scene.ground(fb, 74, now, lanternX = 104)
        val frames = Blob.frames(ex.pattern, ex.equip)
        val pose = if (app.reactUntil > now) Pose(Arms.FLEX, face = Face.HAPPY, sweat = true)
        else frames[((now / 700) % frames.size).toInt()]
        drawBlob(fb, 52, 74, 2, pose)
        fb.blit(Blob.badge(ex.equip), 3, 62)
        if (app.reactUntil > now && app.reactText.isNotEmpty()) Scene.bubble(fb, app.reactText, 60, 28)

        // Fields.
        fb.fill(0, 75, fb.w, fb.h - 75, Pal.NAVY)
        val wText = if (field == 0 && typing.isNotEmpty()) typing else if (ex.bodyweight && w == 0) "BW" else Kg.fmt(w)
        val rText = if (field == 1 && typing.isNotEmpty()) typing else "$r"
        field(fb, 4, 80, 54, "KG", wText, field == 0, Key.UP)
        field(fb, 62, 80, 54, if (ex.pattern == Pattern.CARDIO) "MIN" else if (ex.id == "plank") "SEC" else "REPS", rText, field == 1, Key.DOWN)
        if (app.progressed(item) && item.done == 0) Font.draw(fb, "${Font.UP} LEVEL UP!", 4, 108, Pal.SOFT_GREEN)
        else {
            val last = lastTime(ex.id)
            if (last != null) Font.draw(fb, Font.fit("LAST: $last", 112), 4, 108, Pal.SHADE)
        }

        button(fb, 6, 116, fb.w - 12, 15, "OK  DONE", Key.OK)
        if (app.showHints) Scene.footer(fb, "${Font.UP}${Font.DOWN} FIELD  ${Font.LEFT}${Font.RIGHT} EXERCISE", "* MENU  BACK UNDO")
        else Scene.footer(fb, "* MENU")
        hit(0, 135, 60, 25, Key.STAR); hit(60, 135, 60, 25, Key.BACK)
    }

    private fun lastTime(exId: String): String? {
        val s = app.session ?: return null
        val wid = db.sets.lastOrNull { it.exId == exId && it.workoutId != s.workoutId }?.workoutId ?: return null
        return db.sets.filter { it.workoutId == wid && it.exId == exId }
            .joinToString(" ") { if (it.weight == 0) "${it.reps}" else "${Kg.fmt(it.weight)}x${it.reps}" }
    }

    private fun field(fb: Fb, x: Int, y: Int, w: Int, label: String, value: String, sel: Boolean, k: Key) {
        Font.draw(fb, label, x + 1, y, if (sel) Pal.GOLD else Pal.SHADE)
        fb.panel(x, y + 7, w, 17, if (sel) Pal.WHITE else Pal.NAVY_LIGHT)
        if (sel) fb.rect(x, y + 7, w, 17, Pal.GOLD)
        val c = if (sel) Pal.BLACK else Pal.WHITE
        Font.draw(fb, value, x + (w - Font.width(value, 2)) / 2, y + 11, c, 2)
        if (sel && typing.isNotEmpty() && (now / 400) % 2 == 0L) fb.fill(x + (w + Font.width(value, 2)) / 2 + 1, y + 11, 1, 10, c)
        app.hits += Hit(x, y, w, 25, null, if (k == Key.UP) 0 else 1)
    }

    override fun tapRow(i: Int) { commitTyping(); field = i }
}

// =====================================================================
// Rest screen
// =====================================================================

class RestScreen(app: App) : Screen(app) {
    override fun tick() {
        val s = app.session ?: return
        if (s.restUntil in 1..now) app.endRest(alarm = true)
    }

    override fun key(k: Key) {
        val s = app.session ?: return app.go(HomeScreen(app))
        when (k) {
            Key.OK, Key.STAR, Key.BACK -> app.endRest(alarm = false)
            Key.LEFT -> app.moveCur(-1)
            Key.RIGHT -> app.moveCur(1)
            Key.D0 -> app.machineBusy()
            Key.D5 -> app.go(PickerScreen(app, PickMode.ADD, back = { app.go(RestScreen(app)) }, after = { app.go(RestScreen(app)) }))
            Key.D7 -> app.toggleSuperset()
            Key.D4 -> app.adjustRest(-15)
            Key.D6 -> app.adjustRest(15)
            Key.BACK_LONG -> app.finishWorkout()
            else -> {}
        }
        if (app.screen === this && s.restUntil == 0L) app.go(SetScreen(app))
    }

    override fun render(fb: Fb) {
        val s = app.session ?: return
        Scene.sky(fb, now)
        val left = ((s.restUntil - now + 999) / 1000).toInt().coerceAtLeast(0)
        Scene.header(fb, "REST", "${s.cur + 1}/${s.queue.size}")
        // Big countdown.
        val txt = Scene.mmss(left)
        Font.centerShadow(fb, txt, 14, Pal.WHITE, 3)
        fb.bar(10, 32, fb.w - 20, 4, if (s.restTotal > 0) left.toFloat() / s.restTotal else 0f, Pal.SOFT_GREEN)

        Scene.ground(fb, 84, now)
        val breathing = Pose(face = if ((now / 120) % 30 == 0L) Face.BLINK else Face.NORMAL, squash = ((now / 900) % 2).toInt())
        val pose = if (app.reactUntil > now) Pose(Arms.FLEX, face = Face.HAPPY, sweat = true, dy = -((now / 200) % 2).toInt()) else breathing
        drawBlob(fb, 64, 84, 1, pose)
        if (app.reactUntil > now && app.reactText.isNotEmpty()) Scene.bubble(fb, app.reactText, 64, 54)

        // Next up.
        val item = s.item
        fb.fill(0, 88, fb.w, 72, Pal.NAVY)
        if (item != null) {
            val ex = db.exercise(item.exId)
            Font.draw(fb, "NEXT", 4, 90, Pal.GOLD)
            Font.draw(fb, Font.fit((ex?.name ?: "").uppercase(), 92), 24, 90, Pal.WHITE)
            val (w, r) = app.draft(item)
            val setTxt = (if (item.open) "SET ${item.done + 1}" else "SET ${item.done + 1}/${item.planned}") +
                "  " + (if (w == 0) "$r REPS" else "${Kg.fmt(w)}KG x $r") + (if (item.pair > 0) "  SS" else "")
            Font.draw(fb, Font.fit(setTxt, 112), 4, 97, Pal.SHADE)
            hit(0, 86, 20, 18, Key.LEFT); hit(100, 86, 20, 18, Key.RIGHT)
        }
        // Shortcut grid.
        val sc = listOf(
            "0" to "BUSY", "5" to "ADD", "7" to (if ((item?.pair ?: 0) > 0) "UNLINK" else "LINK"),
            "4" to "-15S", "6" to "+15S", "*" to "SKIP",
        )
        val keys = listOf(Key.D0, Key.D5, Key.D7, Key.D4, Key.D6, Key.STAR)
        sc.forEachIndexed { i, (k, l) ->
            val cx = 2 + (i % 3) * 39
            val cy = 106 + (i / 3) * 14
            fb.panel(cx, cy, 37, 12, Pal.NAVY_LIGHT)
            Font.draw(fb, k, cx + 3, cy + 4, Pal.GOLD)
            Font.draw(fb, l, cx + 9, cy + 4, Pal.WHITE)
            hit(cx, cy, 37, 12, keys[i])
        }
        button(fb, 6, 135, fb.w - 12, 13, "OK  NEXT SET", Key.OK)
        Scene.footer(fb, "${Font.LEFT}${Font.RIGHT} EXERCISE  HOLD BACK END")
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
    private var tab = 0
    private var keys = ""
    private var sel = 0
    private val tabs = listOf("RECENT", "PUSH", "PULL", "LEGS", "CORE")

    private fun items(): List<Exercise> {
        val all = db.allExercises()
        if (keys.isNotEmpty()) {
            return all.map { it to T9.score(it.name, keys) }.filter { it.second > 0 }
                .sortedWith(compareByDescending<Pair<Exercise, Int>> { it.second }.thenBy { it.first.name }).map { it.first }
        }
        if (tab == 0) return recent()
        val g = Group.entries[tab - 1]
        return all.filter { it.group == g }
    }

    private fun recent(): List<Exercise> {
        val out = LinkedHashSet<String>()
        // What usually follows the current exercise.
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
            k == Key.BACK -> if (keys.isNotEmpty()) { keys = keys.dropLast(1); sel = 0 } else close()
            else -> {}
        }
    }

    private fun close() { back?.invoke() ?: app.go(SetScreen(app)) }

    private fun pick(ex: Exercise) {
        app.platform.fx(Fx.CLICK)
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
        app.go(TextEntryScreen(app, "NEW EXERCISE", "", onDone = { name ->
            if (name.isBlank()) app.go(this) else pick(db.addCustom(name.trim().replaceFirstChar { it.uppercase() }, g))
        }, onCancel = { app.go(this) }))
    }

    override fun tapRow(i: Int) {
        val list = items()
        if (i == sel) { if (i == list.size) newCustom() else list.getOrNull(i)?.let { pick(it) } } else sel = i
    }

    override fun render(fb: Fb) {
        fb.clear(Pal.NAVY)
        val list = items()
        Scene.header(fb, if (mode == PickMode.SWAP) "SWAP EXERCISE" else "PICK EXERCISE", "${list.size}")
        // Tabs or search.
        if (keys.isEmpty()) {
            Font.center(fb, "${Font.LEFT} ${tabs[tab]} ${Font.RIGHT}", 12, Pal.GOLD)
            for (i in tabs.indices) fb.fill(44 + i * 7, 19, 4, 2, if (i == tab) Pal.GOLD else Pal.NAVY_LIGHT)
            hit(0, 9, 40, 14, Key.LEFT); hit(80, 9, 40, 14, Key.RIGHT)
        } else {
            fb.panel(4, 10, fb.w - 8, 11, Pal.WHITE)
            Font.draw(fb, "T9: $keys", 7, 13, Pal.BLACK)
            Font.draw(fb, "*CLR", fb.w - 24, 13, Pal.BROWN)
        }
        val names = list.map { it.name.uppercase() } + "+ NEW EXERCISE"
        val colors = list.map { if (it.custom) Pal.PINK else Pal.WHITE } + Pal.SOFT_GREEN
        Scene.list(fb, names, sel, 3, 24, fb.w - 7, 14, hits = app.hits, colors = colors)
        if (app.showHints) Scene.footer(fb, "2-9 SEARCH  ${Font.LEFT}${Font.RIGHT} TAB", "OK PICK  BACK CLOSE")
    }
}

// =====================================================================
// Action menu (* on the set screen)
// =====================================================================

class ActionMenu(app: App) : Screen(app) {
    private var sel = 0
    private val entries: List<Pair<String, () -> Unit>> get() {
        val s = app.session
        val item = s?.item
        val l = ArrayList<Pair<String, () -> Unit>>()
        if (item != null) {
            l += "MACHINE BUSY" to { app.machineBusy(); app.go(SetScreen(app)) }
            l += (if (item.pair > 0) "UNLINK SUPERSET" else "SUPERSET WITH NEXT") to { app.toggleSuperset(); app.go(SetScreen(app)) }
        }
        l += "ADD EXERCISE" to { app.go(PickerScreen(app, PickMode.ADD)) }
        if (item != null) {
            l += "SWAP EXERCISE" to { app.go(PickerScreen(app, PickMode.SWAP)) }
            l += "EXTRA SET" to { if (!item.open) item.planned++; app.saveSession(); app.go(SetScreen(app)) }
            if (!item.open && item.planned > item.done + 1) l += "ONE SET LESS" to { item.planned--; app.saveSession(); app.go(SetScreen(app)) }
            l += "EXERCISE SETUP" to { app.go(ExerciseSetupScreen(app, item.exId) { app.go(SetScreen(app)) }) }
        }
        l += "FINISH WORKOUT" to { app.finishWorkout() }
        return l
    }

    override fun key(k: Key) {
        val e = entries
        when (k) {
            Key.UP -> sel = (sel - 1).mod(e.size)
            Key.DOWN -> sel = (sel + 1).mod(e.size)
            Key.OK -> e[sel].second()
            Key.BACK, Key.STAR -> app.go(SetScreen(app))
            else -> {}
        }
    }

    override fun tapRow(i: Int) { if (i == sel) entries[i].second() else sel = i }

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Scene.header(fb, "WORKOUT MENU")
        val e = entries
        fb.panel(6, 14, fb.w - 12, e.size * 11 + 4, Pal.BLACK)
        e.forEachIndexed { i, (label, _) ->
            val y = 16 + i * 11
            if (i == sel) fb.panel(8, y, fb.w - 16, 10, Pal.SOFT_GREEN)
            Font.draw(fb, label, 12, y + 3, if (i == sel) Pal.BLACK else Pal.WHITE)
            app.hits += Hit(8, y, fb.w - 16, 10, null, i)
        }
        Scene.footer(fb, "OK SELECT  BACK CLOSE")
    }
}

class ExerciseSetupScreen(app: App, val exId: String, val done: () -> Unit) : Screen(app) {
    private var sel = 0
    private var cfg = db.config(exId)
    private val ex = db.exercise(exId)!!

    override fun key(k: Key) {
        val d = when (k) { Key.LEFT -> -1; Key.RIGHT -> 1; else -> 0 }
        when (k) {
            Key.UP -> sel = (sel - 1).mod(4)
            Key.DOWN -> sel = (sel + 1).mod(4)
            Key.LEFT, Key.RIGHT -> cfg = when (sel) {
                0 -> cfg.copy(reps = (cfg.reps + d).coerceIn(1, 100))
                1 -> cfg.copy(repMin = (cfg.repMin + d).coerceIn(0, 50))
                2 -> cfg.copy(repMax = (cfg.repMax + d).coerceIn(0, 60))
                else -> cfg.copy(rest = ((if (cfg.rest == 0) ex.rest else cfg.rest) + d * 15).coerceIn(15, 600))
            }
            Key.OK, Key.BACK -> { db.setConfig(exId, cfg); done() }
            else -> {}
        }
    }

    override fun render(fb: Fb) {
        fb.clear(Pal.NAVY)
        Scene.header(fb, ex.name.uppercase())
        val rows = listOf(
            "GOAL REPS" to "${cfg.reps}",
            "RANGE MIN" to if (cfg.repMin == 0) "OFF" else "${cfg.repMin}",
            "RANGE MAX" to if (cfg.repMax == 0) "OFF" else "${cfg.repMax}",
            "REST" to Scene.mmss(if (cfg.rest == 0) ex.rest else cfg.rest),
        )
        rows.forEachIndexed { i, (l, v) ->
            val y = 14 + i * 16
            if (i == sel) fb.panel(4, y, fb.w - 8, 14, Pal.NAVY_LIGHT)
            Font.draw(fb, l, 8, y + 5, if (i == sel) Pal.GOLD else Pal.WHITE)
            val vv = "${Font.LEFT} $v ${Font.RIGHT}"
            Font.draw(fb, vv, fb.w - 8 - Font.width(vv), y + 5, Pal.WHITE)
            app.hits += Hit(4, y, fb.w - 8, 14, null, i)
        }
        val help = if (cfg.hasRange) "REPS RISE FIRST. AT ${cfg.repMax} REPS ON ALL SETS THE WEIGHT GOES UP." else
            "HIT THE GOAL ON ALL SETS AND THE WEIGHT GOES UP +${Kg.fmt(Progression.increment(ex))} KG."
        Font.wrap(help, fb.w - 12).forEachIndexed { i, l -> Font.draw(fb, l, 6, 84 + i * 7, Pal.SHADE) }
        Scene.footer(fb, "${Font.LEFT}${Font.RIGHT} CHANGE  OK SAVE")
    }

    override fun tapRow(i: Int) { sel = i }
}

// =====================================================================
// Summary
// =====================================================================

class SummaryScreen(app: App, val sum: App.Summary) : Screen(app) {
    private var start = 0L
    private var closed = false
    override fun enter() { start = now; app.platform.fx(if (sum.levelUp) Fx.LEVEL_UP else Fx.TROPHY) }
    override fun tick() { if (!closed && now - start > DURATION && !app.toastShowing) close() }
    override fun key(k: Key) { if (now - start > 400) close() }
    private fun close() { closed = true; app.go(HomeScreen(app)); app.platform.exit() }

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Font.centerShadow(fb, "WORKOUT", 10, Pal.GOLD, 2)
        Font.centerShadow(fb, "DONE!", 23, Pal.GOLD, 2)
        Scene.ground(fb, 92, now)
        drawBlob(fb, 64, 92, 2, Pose(Arms.FLEX, face = Face.HAPPY, sweat = true, dy = -((now / 250) % 2).toInt()))
        fb.fill(0, 96, fb.w, 64, Pal.NAVY)
        Font.centerShadow(fb, "+${sum.xp} XP", 100, Pal.WHITE, 2)
        val line = "${sum.sets} SET${if (sum.sets == 1) "" else "S"}  ${if (sum.volumeKg >= 1000) "%.1f T".format(sum.volumeKg / 1000.0) else "${sum.volumeKg} KG"}"
        Font.center(fb, line, 116, Pal.SHADE)
        if (sum.prs > 0) Font.center(fb, "${sum.prs} NEW PR${if (sum.prs > 1) "S" else ""}!", 125, Pal.PINK)
        if (sum.levelUp) Font.center(fb, "LEVEL ${sum.level}!", 134, Pal.GOLD)
        Font.center(fb, "SEE YOU NEXT TIME", 150, Pal.NAVY_LIGHT)
    }

    companion object { const val DURATION = 2500L }
}

// =====================================================================
// Stats and trophies (#)
// =====================================================================

class StatsScreen(app: App) : Screen(app) {
    private var tab = 0
    private var sel = 0
    private val tabs = listOf("STATS", "EXERCISES", "TROPHIES")

    override fun key(k: Key) {
        when (k) {
            Key.LEFT -> { tab = (tab - 1).mod(3); sel = 0 }
            Key.RIGHT -> { tab = (tab + 1).mod(3); sel = 0 }
            Key.UP -> sel = maxOf(0, sel - 1)
            Key.DOWN -> sel = minOf(count() - 1, sel + 1).coerceAtLeast(0)
            Key.BACK, Key.POUND, Key.OK -> app.go(HomeScreen(app))
            else -> {}
        }
    }

    private fun exercises() = db.sets.map { it.exId }.distinct().mapNotNull { db.exercise(it) }.sortedBy { it.name }
    private fun count() = when (tab) { 1 -> exercises().size; 2 -> Trophies.all.size; else -> 0 }
    override fun tapRow(i: Int) { sel = i }

    override fun render(fb: Fb) {
        fb.clear(Pal.NAVY)
        Scene.header(fb, "${Font.LEFT} ${tabs[tab]} ${Font.RIGHT}")
        hit(0, 0, 60, 10, Key.LEFT); hit(60, 0, 60, 10, Key.RIGHT)
        val st = app.stats()
        when (tab) {
            0 -> overview(fb, st)
            1 -> exercisesTab(fb, st)
            else -> trophiesTab(fb, st)
        }
    }

    private fun overview(fb: Fb, st: Stats) {
        fb.panel(4, 12, fb.w - 8, 60, Pal.NAVY_LIGHT)
        Font.draw(fb, "LEVEL", 8, 16, Pal.SHADE)
        Font.draw(fb, "${st.level}", 8, 23, Pal.GOLD, 2)
        val lo = Stats.xpFor(st.level); val hi = Stats.xpFor(st.level + 1)
        fb.bar(36, 24, 76, 5, (st.xp - lo).toFloat() / (hi - lo))
        Font.draw(fb, "${st.xp - lo}/${hi - lo} XP", 36, 16, Pal.WHITE)
        Font.draw(fb, "STREAK", 8, 38, Pal.SHADE); Font.draw(fb, "${st.streak} WEEKS", 50, 38, Pal.WHITE)
        Font.draw(fb, "BEST", 8, 46, Pal.SHADE); Font.draw(fb, "${st.bestStreak} WEEKS", 50, 46, Pal.WHITE)
        Font.draw(fb, "WORKOUTS", 8, 54, Pal.SHADE); Font.draw(fb, "${st.finished.size}", 50, 54, Pal.WHITE)
        Font.draw(fb, "THIS WEEK", 8, 62, Pal.SHADE); Font.draw(fb, "${st.doneThisWeek}/${st.goal}", 50, 62, Pal.WHITE)

        Font.draw(fb, "LAST 12 WEEKS", 4, 78, Pal.GOLD)
        st.grid().forEachIndexed { i, (_, n) ->
            val x = 4 + i * 9 + 1
            val y = 86
            val hit = n >= st.goal
            if (hit) fb.fill(x, y, 7, 7, Pal.SOFT_GREEN)
            else if (n > 0) { fb.fill(x, y, 7, 7, Pal.NAVY_LIGHT); fb.fill(x + 2, y + 2, 3, 3, Pal.SOFT_GREEN) }
            else fb.rect(x, y, 7, 7, Pal.NAVY_LIGHT)
        }
        Font.draw(fb, "BODY", 4, 100, Pal.GOLD)
        val names = listOf("ARMS (PUSH)" to Group.PUSH, "SHAPE (PULL)" to Group.PULL, "LEGS" to Group.LEGS)
        val lvls = listOf("WEAK", "NORMAL", "STRONG")
        names.forEachIndexed { i, (n, g) ->
            val l = st.body[g] ?: 1
            Font.draw(fb, n, 4, 108 + i * 8, Pal.SHADE)
            Font.draw(fb, lvls[l], 70, 108 + i * 8, if (l == 2) Pal.GOLD else if (l == 0) Pal.PINK else Pal.WHITE)
        }
        Scene.footer(fb, "${Font.LEFT}${Font.RIGHT} TABS  BACK HOME")
    }

    private fun exercisesTab(fb: Fb, st: Stats) {
        val list = exercises()
        if (list.isEmpty()) { Font.center(fb, "NO SETS YET", 60, Pal.SHADE); return }
        sel = sel.coerceIn(0, list.size - 1)
        Scene.list(fb, list.map { it.name.uppercase() }, sel, 3, 12, fb.w - 7, 9, hits = app.hits)
        val ex = list[sel]
        val sets = db.sets.filter { it.exId == ex.id }
        val lastW = sets.last().workoutId
        val last = sets.filter { it.workoutId == lastW }.maxByOrNull { it.weight }!!
        val best = sets.maxWith(compareBy<SetLog> { it.weight }.thenBy { it.reps })
        val y = 86
        fb.panel(3, y, fb.w - 6, 56, Pal.NAVY_LIGHT)
        Font.draw(fb, "LAST", 7, y + 3, Pal.SHADE); Font.draw(fb, fmtSet(last), 30, y + 3, Pal.WHITE)
        Font.draw(fb, "BEST", 7, y + 11, Pal.SHADE); Font.draw(fb, fmtSet(best), 30, y + 11, Pal.GOLD)
        // Sparkline of top weight over 3 months.
        val pts = st.topWeights(ex.id)
        val gx = 7; val gy = y + 20; val gw = fb.w - 14; val gh = 30
        fb.fill(gx, gy, gw, gh, Pal.NAVY)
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
        } else Font.center(fb, "MORE DATA SOON", gy + 12, Pal.NAVY_LIGHT)
        Scene.footer(fb, "${Font.UP}${Font.DOWN} SELECT  ${Font.LEFT}${Font.RIGHT} TABS")
    }

    private fun fmtSet(s: SetLog) = if (s.weight == 0) "${s.reps} REPS" else "${Kg.fmt(s.weight)} KG x ${s.reps}"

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
        Font.draw(fb, "${got.size} OF ${all.size} UNLOCKED", 4, 12, Pal.SHADE)
        // Grid of cups, 6 per row.
        all.forEachIndexed { i, t ->
            val x = 5 + (i % 6) * 19
            val y = 21 + (i / 6) * 17
            val unlocked = t.id in got
            if (i == sel) fb.rect(x - 2, y - 2, 17, 15, Pal.WHITE)
            fb.panel(x, y, 13, 11, Pal.NAVY_LIGHT)
            Scene.cup(fb, x + 2, y + 1, if (unlocked) t.tier.color else Pal.NAVY)
            if (!unlocked && t.secret) Font.draw(fb, "?", x + 5, y + 3, Pal.SHADE)
            app.hits += Hit(x - 2, y - 2, 17, 15, null, i)
        }
        val t = all[sel]
        val unlocked = t.id in got
        val y = 76
        fb.panel(3, y, fb.w - 6, 64, Pal.NAVY_LIGHT)
        val hidden = t.secret && !unlocked
        Font.draw(fb, if (hidden) "SECRET TROPHY" else t.name.uppercase(), 7, y + 4, if (unlocked) t.tier.color else Pal.WHITE)
        Font.draw(fb, t.tier.label, 7, y + 12, t.tier.color)
        if (unlocked) Font.draw(fb, "UNLOCKED", fb.w - 7 - Font.width("UNLOCKED"), y + 12, Pal.SOFT_GREEN)
        val how = if (hidden) "KEEP TRAINING AND FIND OUT." else t.how.uppercase()
        Font.wrap("HOW: $how", fb.w - 14).take(3).forEachIndexed { i, l -> Font.draw(fb, l, 7, y + 22 + i * 7, Pal.SHADE) }
        if (!hidden) {
            val (c, g) = t.progress(st)
            fb.bar(7, y + 46, fb.w - 14, 5, c.toFloat() / g, t.tier.color)
            Font.draw(fb, "${fmtNum(minOf(c, g))} OF ${fmtNum(g)}", 7, y + 54, Pal.WHITE)
        }
        Scene.footer(fb, "${Font.UP}${Font.DOWN} SELECT  ${Font.LEFT}${Font.RIGHT} TABS")
    }

    private fun fmtNum(n: Long) = if (n >= 10_000) "${n / 1000}K" else "$n"

    override fun tick() {}
}
