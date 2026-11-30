package app.blobfit.core

// =====================================================================
// Text entry with multi-tap T9
// =====================================================================

class TextEntryScreen(
    app: App,
    val title: String,
    initial: String,
    val maxLen: Int = 18,
    val onDone: (String) -> Unit,
    val onCancel: () -> Unit,
    val hint: String? = null,
) : Screen(app) {
    private var text = initial
    private var lastKey = -1
    private var lastTime = 0L
    private var cycle = 0

    override fun key(k: Key) {
        val d = k.digit
        when {
            d >= 0 -> {
                val letters = T9.letters[('0' + d)] ?: return
                if (d == lastKey && now - lastTime < MULTI_TAP_MS && text.isNotEmpty()) {
                    cycle = (cycle + 1) % letters.length
                    text = text.dropLast(1) + letters[cycle]
                } else {
                    if (text.length >= maxLen) return
                    cycle = 0
                    text += letters[0]
                }
                lastKey = d; lastTime = now
            }
            k == Key.STAR -> { // capitalize toggle is pointless with an uppercase font; use * as space
                if (text.length < maxLen) text += " "; lastKey = -1
            }
            k == Key.RIGHT -> lastKey = -1
            k == Key.BACK -> if (text.isEmpty()) onCancel() else { text = text.dropLast(1); lastKey = -1 }
            k == Key.LEFT -> { text = text.dropLast(1); lastKey = -1 }
            k == Key.OK -> onDone(text.trim())
            k == Key.POUND -> { text = ""; lastKey = -1 }
            else -> {}
        }
    }

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Scene.header(fb, title)
        fb.panel(6, 24, fb.w - 12, 18, Pal.WHITE)
        val shown = Font.fit(text.uppercase(), fb.w - 20)
        val x = Font.draw(fb, shown, 10, 31, Pal.BLACK)
        val pending = now - lastTime < MULTI_TAP_MS && lastKey >= 0
        if (pending) fb.hline(x - 4, 37, 3, Pal.GOLD) else if ((now / 400) % 2 == 0L) fb.vline(x, 29, 7, Pal.BLACK)
        hint?.let { Font.wrap(it, fb.w - 12).forEachIndexed { i, l -> Font.draw(fb, l, 6, 48 + i * 7, Pal.SHADE) } }
        // Keypad reminder.
        val pad = listOf("1 .,!", "2 ABC", "3 DEF", "4 GHI", "5 JKL", "6 MNO", "7 PQRS", "8 TUV", "9 WXYZ")
        pad.forEachIndexed { i, s ->
            val cx = 4 + (i % 3) * 38; val cy = 70 + (i / 3) * 12
            fb.panel(cx, cy, 36, 10, Pal.NAVY_LIGHT)
            Font.draw(fb, s, cx + 3, cy + 3, Pal.WHITE)
            hit(cx, cy, 36, 10, Key.digit(i + 1))
        }
        fb.panel(42, 106, 36, 10, Pal.NAVY_LIGHT); Font.draw(fb, "0 SPACE", 45, 109, Pal.WHITE); hit(42, 106, 36, 10, Key.D0)
        button(fb, 6, 120, fb.w - 12, 14, "OK  SAVE", Key.OK)
        Scene.footer(fb, "BACK DELETE   # CLEAR")
        hit(0, 150, 120, 10, Key.BACK)
    }

    companion object { const val MULTI_TAP_MS = 900L }
}

// =====================================================================
// Onboarding: name, weekly goal, template
// =====================================================================

object Names {
    val list = listOf("Mochi", "Dango", "Pudding", "Bao", "Tofu", "Nugget", "Biscuit", "Pebble", "Muffin", "Gnocchi", "Marsh", "Dumpling")
    fun random(seed: Long) = list[(seed % list.size).toInt().let { if (it < 0) -it else it }]
}

class NameScreen(app: App, val onboarding: Boolean) : Screen(app) {
    private val entry = TextEntryScreen(
        app, if (onboarding) "1/3  NAME YOUR BLOB" else "BLOB NAME",
        if (onboarding) Names.random(app.now / 1000) else db.blobName,
        maxLen = 12,
        hint = if (onboarding) "TYPE A NAME OR PRESS OK TO KEEP THIS ONE." else null,
        onDone = { name ->
            db.blobName = name.ifBlank { Names.random(app.now) }.replaceFirstChar { it.uppercase() }
            if (onboarding) app.go(GoalScreen(app, true)) else app.go(SettingsScreen(app))
        },
        onCancel = { if (!onboarding) app.go(SettingsScreen(app)) },
    )

    override fun key(k: Key) = entry.key(k)
    override fun render(fb: Fb) = entry.render(fb)
}

class GoalScreen(app: App, val onboarding: Boolean) : Screen(app) {
    private var goal = db.weeklyGoal

    override fun key(k: Key) {
        when (k) {
            Key.LEFT, Key.DOWN -> goal = (goal - 1).coerceIn(2, 6)
            Key.RIGHT, Key.UP -> goal = (goal + 1).coerceIn(2, 6)
            Key.OK -> { db.weeklyGoal = goal; app.go(if (onboarding) TemplateScreen(app, true) else SettingsScreen(app)) }
            Key.BACK -> app.go(if (onboarding) NameScreen(app, true) else SettingsScreen(app))
            else -> {}
        }
        if (k.digit in 2..6) goal = k.digit
    }

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Scene.header(fb, if (onboarding) "2/3  WEEKLY GOAL" else "WEEKLY GOAL")
        Font.center(fb, "WORKOUTS PER WEEK", 22, Pal.WHITE)
        Font.centerShadow(fb, "$goal", 36, Pal.GOLD, 4)
        Font.draw(fb, "${Font.LEFT}", 20, 44, Pal.WHITE, 2); Font.draw(fb, "${Font.RIGHT}", 90, 44, Pal.WHITE, 2)
        hit(0, 30, 40, 40, Key.LEFT); hit(80, 30, 40, 40, Key.RIGHT)
        for (i in 0 until 6) fb.fill(30 + i * 10, 64, 7, 7, if (i < goal) Pal.SOFT_GREEN else Pal.NAVY_LIGHT)
        Font.wrap("REST DAYS COUNT AS HEALTHY. THERE ARE NO DAILY STREAKS. YOUR BLOB ONLY GETS A BIT SLEEPY IF YOU MISS A WEEK.", fb.w - 12)
            .forEachIndexed { i, l -> Font.draw(fb, l, 6, 80 + i * 7, Pal.SHADE) }
        button(fb, 6, 124, fb.w - 12, 14, "OK  NEXT", Key.OK)
        Scene.footer(fb, "${Font.LEFT}${Font.RIGHT} CHANGE")
    }
}

class TemplateScreen(app: App, val onboarding: Boolean) : Screen(app) {
    private var sel = 0
    private val opts = Template.entries

    override fun key(k: Key) {
        when (k) {
            Key.UP -> sel = (sel - 1).mod(opts.size)
            Key.DOWN -> sel = (sel + 1).mod(opts.size)
            Key.OK -> choose()
            Key.BACK -> app.go(if (onboarding) GoalScreen(app, true) else SettingsScreen(app))
            else -> {}
        }
    }

    private fun choose() {
        val t = opts[sel]
        if (onboarding || t != Template.FREE) {
            db.setRoutines(Templates.routines(t))
            db.nextRoutine = 0
        }
        if (onboarding) { db.onboarded = true; app.go(HomeScreen(app)) }
        else { app.toast("ROUTINES LOADED", Pal.SOFT_GREEN); app.go(SettingsScreen(app)) }
    }

    override fun tapRow(i: Int) { if (i == sel) choose() else sel = i }

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Scene.header(fb, if (onboarding) "3/3  STARTER PLAN" else "LOAD TEMPLATE")
        opts.forEachIndexed { i, t ->
            val y = 16 + i * 22
            fb.button(6, y, fb.w - 12, 18, t.label, i == sel)
            app.hits += Hit(6, y, fb.w - 12, 18, null, i)
        }
        val desc = when (opts[sel]) {
            Template.PPL -> "THREE ROUTINES IN ROTATION: PUSH, PULL, LEGS."
            Template.FULL_BODY -> "THREE FULL BODY ROUTINES, A B C."
            Template.FREE -> "NO ROUTINES. PICK EXERCISES AS YOU GO."
        }
        Font.wrap(desc, fb.w - 12).forEachIndexed { i, l -> Font.draw(fb, l, 6, 88 + i * 7, Pal.SHADE) }
        if (!onboarding) Font.wrap("REPLACES YOUR CURRENT ROUTINES.", fb.w - 12).forEachIndexed { i, l -> Font.draw(fb, l, 6, 106 + i * 7, Pal.PINK) }
        Scene.footer(fb, "${Font.UP}${Font.DOWN} CHOOSE  OK START")
    }
}

// =====================================================================
// Settings (*)
// =====================================================================

class SettingsScreen(app: App) : Screen(app) {
    private var sel = 0
    private var status: String? = null

    private val rows: List<Pair<String, String>> get() = listOf(
        "BLOB NAME" to db.blobName.uppercase(),
        "WEEKLY GOAL" to "${db.weeklyGoal}",
        "ROUTINES" to "${db.routines.size}",
        "LOAD TEMPLATE" to "",
        "SOUND" to if (db.soundOn) "ON" else "OFF",
        "KEY HINTS" to if (app.showHints) "ON" else "OFF",
        "EXPORT DATA" to "",
        "RESTORE BACKUP" to "",
        "ABOUT" to "",
    )

    override fun key(k: Key) {
        val n = rows.size
        when (k) {
            Key.UP -> sel = (sel - 1).mod(n)
            Key.DOWN -> sel = (sel + 1).mod(n)
            Key.LEFT, Key.RIGHT -> if (sel == 1) db.weeklyGoal = db.weeklyGoal + if (k == Key.LEFT) -1 else 1 else if (sel == 4 || sel == 5) activate()
            Key.OK -> activate()
            Key.BACK, Key.STAR -> app.go(HomeScreen(app))
            else -> {}
        }
    }

    private fun activate() {
        when (sel) {
            0 -> app.go(NameScreen(app, false))
            1 -> app.go(GoalScreen(app, false))
            2 -> app.go(RoutinesScreen(app))
            3 -> app.go(TemplateScreen(app, false))
            4 -> db.soundOn = !db.soundOn
            5 -> db.launches = if (app.showHints) App.HINT_LAUNCHES + 1 else 0
            6 -> status = app.platform.export(db.exportJson(), db.exportCsv())
            7 -> app.platform.requestImport()
            8 -> app.go(AboutScreen(app))
        }
    }

    override fun tapRow(i: Int) { if (i == sel) activate() else sel = i }

    override fun render(fb: Fb) {
        fb.clear(Pal.NAVY)
        Scene.header(fb, "SETTINGS")
        rows.forEachIndexed { i, (l, v) ->
            val y = 12 + i * 12
            if (i == sel) fb.panel(3, y, fb.w - 6, 11, Pal.SOFT_GREEN)
            val c = if (i == sel) Pal.BLACK else Pal.WHITE
            Font.draw(fb, l, 7, y + 3, c)
            if (v.isNotEmpty()) Font.draw(fb, v, fb.w - 7 - Font.width(v), y + 3, if (i == sel) Pal.BLACK else Pal.GOLD)
            app.hits += Hit(3, y, fb.w - 6, 11, null, i)
        }
        status?.let { s -> Font.wrap(s, fb.w - 10).take(2).forEachIndexed { i, l -> Font.draw(fb, l, 5, 124 + i * 7, Pal.SOFT_GREEN) } }
        Scene.footer(fb, "OK SELECT  BACK HOME")
    }
}

class AboutScreen(app: App) : Screen(app) {
    override fun key(k: Key) { if (k == Key.BACK || k == Key.OK) app.go(SettingsScreen(app)) }
    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Scene.header(fb, "ABOUT")
        Font.centerShadow(fb, "BLOBFIT", 16, Pal.GOLD, 2)
        Font.center(fb, "T9 GYM BUDDY", 30, Pal.WHITE)
        Font.center(fb, "VERSION $VERSION", 38, Pal.SHADE)
        Scene.ground(fb, 90, now)
        drawBlob(fb, 64, 90, 2, Pose(Arms.FLEX, face = Face.HAPPY))
        fb.fill(0, 92, fb.w, 68, Pal.NAVY)
        Font.wrap("OPEN SOURCE. NO INTERNET, NO ACCOUNTS, NO TRACKING. YOUR DATA STAYS ON THIS PHONE.", fb.w - 10)
            .forEachIndexed { i, l -> Font.draw(fb, l, 5, 96 + i * 7, Pal.SHADE) }
        Scene.footer(fb, "BACK")
    }

    companion object { const val VERSION = "1.0" }
}

// =====================================================================
// Routine editing
// =====================================================================

class RoutinesScreen(app: App) : Screen(app) {
    private var sel = 0

    override fun key(k: Key) {
        val n = db.routines.size + 1
        when (k) {
            Key.UP -> sel = (sel - 1).mod(n)
            Key.DOWN -> sel = (sel + 1).mod(n)
            Key.OK -> open()
            Key.BACK -> app.go(SettingsScreen(app))
            else -> {}
        }
    }

    private fun open() {
        if (sel == db.routines.size) {
            app.go(TextEntryScreen(app, "NEW ROUTINE", "", 14, onDone = { name ->
                if (name.isNotBlank()) {
                    val r = Routine("r${db.newId()}", name.trim().replaceFirstChar { it.uppercase() }, emptyList())
                    db.setRoutines(db.routines + r)
                    app.go(RoutineEditScreen(app, db.routines.size - 1))
                } else app.go(this)
            }, onCancel = { app.go(this) }))
        } else app.go(RoutineEditScreen(app, sel))
    }

    override fun tapRow(i: Int) { if (i == sel) open() else sel = i }

    override fun render(fb: Fb) {
        fb.clear(Pal.NAVY)
        Scene.header(fb, "ROUTINES")
        val names = db.routines.mapIndexed { i, r ->
            (if (i == db.nextRoutine.mod(maxOf(1, db.routines.size))) "${Font.RIGHT} " else "  ") + r.name.uppercase() + " (${r.items.size})"
        } + "+ NEW ROUTINE"
        Scene.list(fb, names, sel, 3, 12, fb.w - 7, 15, rowH = 9, hits = app.hits)
        Scene.footer(fb, "OK EDIT  BACK")
    }
}

class RoutineEditScreen(app: App, val index: Int) : Screen(app) {
    private var sel = 0
    private var confirmDelete = false
    private val routine get() = db.routines[index]

    private fun update(items: List<RoutineItem>) {
        val l = db.routines.toMutableList()
        l[index] = routine.copy(items = items)
        db.setRoutines(l)
    }

    override fun key(k: Key) {
        val items = routine.items.toMutableList()
        val n = items.size + 1
        if (k != Key.POUND) confirmDelete = false
        when (k) {
            Key.UP -> sel = (sel - 1).mod(n)
            Key.DOWN -> sel = (sel + 1).mod(n)
            Key.LEFT, Key.RIGHT -> if (sel < items.size) {
                val d = if (k == Key.LEFT) -1 else 1
                items[sel] = items[sel].copy(sets = (items[sel].sets + d).coerceIn(1, 10)); update(items)
            }
            Key.OK -> pickFor(if (sel < items.size) sel else -1)
            Key.D5 -> pickFor(-1)
            Key.D0 -> if (sel < items.size) { items.removeAt(sel); update(items); sel = sel.coerceAtMost(items.size) }
            Key.D2 -> if (sel in 1 until items.size) { items.add(sel - 1, items.removeAt(sel)); sel--; update(items) }
            Key.D8 -> if (sel < items.size - 1) { items.add(sel + 1, items.removeAt(sel)); sel++; update(items) }
            Key.POUND -> if (confirmDelete) {
                val l = db.routines.toMutableList(); l.removeAt(index); db.setRoutines(l)
                db.nextRoutine = 0
                app.go(RoutinesScreen(app))
            } else confirmDelete = true
            Key.BACK -> app.go(RoutinesScreen(app))
            else -> {}
        }
    }

    private fun pickFor(slot: Int) {
        app.go(PickerScreen(app, PickMode.ROUTINE, back = { app.go(this) }, onPick = { ex ->
            val items = routine.items.toMutableList()
            if (slot >= 0) items[slot] = items[slot].copy(exId = ex.id) else { items += RoutineItem(ex.id); sel = items.size - 1 }
            update(items)
            app.go(this)
        }))
    }

    override fun tapRow(i: Int) { if (i == sel) pickFor(if (i < routine.items.size) i else -1) else sel = i }

    override fun render(fb: Fb) {
        fb.clear(Pal.NAVY)
        Scene.header(fb, routine.name.uppercase(), "${routine.items.size}")
        val names = routine.items.map { "${it.sets}x " + (db.exercise(it.exId)?.name?.uppercase() ?: "?") } + "+ ADD EXERCISE"
        Scene.list(fb, names, sel, 3, 12, fb.w - 7, 12, rowH = 9, hits = app.hits)
        if (confirmDelete) Scene.footer(fb, "PRESS # AGAIN TO DELETE", "THIS ROUTINE")
        else Scene.footer(fb, "OK SWAP  ${Font.LEFT}${Font.RIGHT} SETS  0 DEL", "2/8 MOVE  # DELETE ROUTINE")
    }
}
