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

    override fun char(c: Char) {
        if (text.length < maxLen && (c.isLetterOrDigit() || c in " .,!?-'")) { text += c; lastKey = -1 }
    }

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Font.drawShadow(fb, title, 8, 10, Pal.GOLD)
        val shown = Font.fit(text.uppercase(), fb.w - 20)
        val x = Font.draw(fb, shown, 8, 40, Pal.WHITE, 1)
        fb.hline(8, 48, fb.w - 16, Pal.NAVY_LIGHT)
        val pending = now - lastTime < MULTI_TAP_MS && lastKey >= 0
        if (pending) fb.hline(x - 4, 47, 3, Pal.GOLD) else if ((now / 400) % 2 == 0L) fb.vline(x, 39, 7, Pal.GOLD)
        hint?.let { Font.wrap(it, fb.w - 16).forEachIndexed { i, l -> Font.draw(fb, l, 8, 60 + i * 8, Pal.HINT) } }
        Font.draw(fb, "OK", 8, 124, Pal.GOLD); Font.draw(fb, "SAVE", 22, 124, Pal.WHITE)
        hit(0, 118, fb.w, 16, Key.OK)
        if (app.showHints) Scene.hint(fb, "BACK DELETE   0 SPACE")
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
        app, if (onboarding) "NAME YOUR BLOB" else "BLOB NAME",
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
        Font.drawShadow(fb, if (onboarding) "WEEKLY GOAL" else "WEEKLY GOAL", 8, 10, Pal.GOLD)
        if (onboarding) Font.draw(fb, "2/3", fb.w - 8 - Font.width("2/3"), 10, Pal.HINT)
        Font.centerShadow(fb, "$goal", 44, Pal.WHITE, 4)
        Scene.chevrons(fb, 60, 34, 74, Pal.GOLD)
        Font.center(fb, "WORKOUTS A WEEK", 82, Pal.SHADE)
        hit(0, 20, fb.w, 34, Key.UP); hit(0, 56, fb.w, 34, Key.DOWN)
        Font.wrap("NO DAILY STREAKS. REST DAYS COUNT.", fb.w - 16).forEachIndexed { i, l -> Font.center(fb, l, 100 + i * 8, Pal.HINT) }
        Font.draw(fb, "OK", 8, 124, Pal.GOLD); Font.draw(fb, "NEXT", 22, 124, Pal.WHITE)
        hit(0, 118, fb.w, 16, Key.OK)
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
        Font.drawShadow(fb, if (onboarding) "STARTER PLAN" else "LOAD TEMPLATE", 8, 10, Pal.GOLD)
        if (onboarding) Font.draw(fb, "3/3", fb.w - 8 - Font.width("3/3"), 10, Pal.HINT)
        opts.forEachIndexed { i, t ->
            val y = 30 + i * 18
            if (i == sel) fb.panel(4, y, fb.w - 8, 14, Pal.SOFT_GREEN)
            Font.draw(fb, t.label, 10, y + 5, if (i == sel) Pal.BLACK else Pal.WHITE)
            app.hits += Hit(4, y, fb.w - 8, 14, null, i)
        }
        val desc = when (opts[sel]) {
            Template.PPL -> "PUSH, PULL, LEGS IN ROTATION."
            Template.FULL_BODY -> "THREE FULL BODY DAYS, A B C."
            Template.FREE -> "NO ROUTINES. PICK AS YOU GO."
        }
        Font.wrap(desc, fb.w - 16).forEachIndexed { i, l -> Font.draw(fb, l, 8, 94 + i * 8, Pal.SHADE) }
        if (!onboarding) Font.draw(fb, "REPLACES YOUR ROUTINES", 8, 110, Pal.PINK)
        Font.draw(fb, "OK", 8, 124, Pal.GOLD); Font.draw(fb, "START", 22, 124, Pal.WHITE)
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
        Scene.sky(fb, now)
        Font.drawShadow(fb, "SETTINGS", 8, 10, Pal.GOLD)
        rows.forEachIndexed { i, (l, v) ->
            val y = 24 + i * 13
            if (i == sel) fb.panel(4, y, fb.w - 8, 11, Pal.SOFT_GREEN)
            val c = if (i == sel) Pal.BLACK else Pal.WHITE
            Font.draw(fb, l, 9, y + 3, c)
            if (v.isNotEmpty()) Font.draw(fb, v, fb.w - 9 - Font.width(v), y + 3, if (i == sel) Pal.BLACK else Pal.SHADE)
            app.hits += Hit(4, y, fb.w - 8, 11, null, i)
        }
        status?.let { st -> Font.wrap(st, fb.w - 16).take(2).forEachIndexed { i, l -> Font.draw(fb, l, 8, 144 + i * 7, Pal.SOFT_GREEN) } }
    }
}

class AboutScreen(app: App) : Screen(app) {
    override fun key(k: Key) { if (k == Key.BACK || k == Key.OK) app.go(SettingsScreen(app)) }
    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Font.centerShadow(fb, "BLOBFIT", 18, Pal.GOLD, 2)
        Font.center(fb, "T9 GYM BUDDY  $VERSION", 34, Pal.SHADE)
        Scene.ground(fb, 100, now)
        drawBlob(fb, 64, 100, 2, Pose(Arms.FLEX, face = Face.HAPPY))
        fb.fill(0, 102, fb.w, 58, Pal.NAVY)
        Font.wrap("NO INTERNET. NO ACCOUNTS. YOUR DATA STAYS ON THIS PHONE.", fb.w - 16)
            .forEachIndexed { i, l -> Font.center(fb, l, 114 + i * 8, Pal.HINT) }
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
        Scene.sky(fb, now)
        Font.drawShadow(fb, "ROUTINES", 8, 10, Pal.GOLD)
        val names = db.routines.map { it.name.uppercase() + "  " + it.items.size } + "+ NEW ROUTINE"
        val colors = db.routines.mapIndexed { i, _ -> if (i == db.nextRoutine.mod(maxOf(1, db.routines.size))) Pal.GOLD else Pal.WHITE } + Pal.HINT
        Scene.list(fb, names, sel, 4, 24, fb.w - 9, 10, rowH = 13, hits = app.hits, colors = colors)
        if (app.showHints) Scene.hint(fb, "GOLD = NEXT UP")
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
            Key.STAR -> app.go(MenuScreen(app, routine.name.uppercase(), {
                val list = routine.items.toMutableList()
                buildList {
                    add(MenuEntry("ADD EXERCISE", Key.D5) { pickFor(-1) })
                    if (sel < list.size) {
                        add(MenuEntry("REMOVE EXERCISE", Key.D0) { list.removeAt(sel); update(list); sel = sel.coerceAtMost(list.size); app.go(this@RoutineEditScreen) })
                        if (sel > 0) add(MenuEntry("MOVE UP", Key.D2) { list.add(sel - 1, list.removeAt(sel)); sel--; update(list); app.go(this@RoutineEditScreen) })
                        if (sel < list.size - 1) add(MenuEntry("MOVE DOWN", Key.D8) { list.add(sel + 1, list.removeAt(sel)); sel++; update(list); app.go(this@RoutineEditScreen) })
                    }
                    add(MenuEntry("DELETE ROUTINE") { confirmDelete = true; app.go(this@RoutineEditScreen) })
                }
            }, back = { app.go(this) }))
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
        Scene.sky(fb, now)
        Font.drawShadow(fb, routine.name.uppercase(), 8, 10, Pal.GOLD)
        val names = routine.items.map { "${it.sets}X  " + (db.exercise(it.exId)?.name?.uppercase() ?: "?") } + "+ ADD EXERCISE"
        val colors = routine.items.map { Pal.WHITE } + Pal.HINT
        Scene.list(fb, names, sel, 4, 24, fb.w - 9, 9, rowH = 13, hits = app.hits, colors = colors)
        if (confirmDelete) Scene.hint(fb, "PRESS # TO DELETE", fb.h - 10)
        else if (app.showHints) Scene.hint(fb, "OK SWAP  ${Font.LEFT}${Font.RIGHT} SETS  * MORE")
    }
}
