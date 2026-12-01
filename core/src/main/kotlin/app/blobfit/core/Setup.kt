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
    /** # clears the whole text only on a second press, so one stray key cannot wipe a name. */
    private var clearArmed = false

    override fun key(k: Key) {
        val d = k.digit
        if (k != Key.POUND) clearArmed = false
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
            k == Key.POUND -> { if (clearArmed || text.isEmpty()) text = ""; clearArmed = !clearArmed && text.isNotEmpty(); lastKey = -1 }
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
        Font.draw(fb, "OK", 8, 124, Pal.GOLD); Font.draw(fb, L.save, 22, 124, Pal.WHITE)
        hit(0, 118, fb.w, 16, Key.OK)
        if (clearArmed) Scene.hint(fb, L.poundAgainClears)
        else if (app.showHints) Scene.hint(fb, L.textHint)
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

class LanguageScreen(app: App, val onboarding: Boolean) : Screen(app) {
    override val animated get() = false
    private var sel = L.lang.ordinal

    override fun key(k: Key) {
        when (k) {
            Key.UP, Key.LEFT -> { sel = (sel - 1).mod(Lang.entries.size); app.setLang(Lang.entries[sel]) }
            Key.DOWN, Key.RIGHT -> { sel = (sel + 1).mod(Lang.entries.size); app.setLang(Lang.entries[sel]) }
            Key.OK -> { app.setLang(Lang.entries[sel]); app.go(if (onboarding) SafetyScreen(app) else SettingsScreen(app)) }
            Key.BACK -> if (!onboarding) app.go(SettingsScreen(app))
            else -> {}
        }
    }

    override fun tapRow(i: Int) { if (i == sel) key(Key.OK) else { sel = i; app.setLang(Lang.entries[i]) } }

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Font.drawShadow(fb, if (onboarding) "LANGUAGE / SPRACHE" else L.language, 8, 10, Pal.GOLD)
        Lang.entries.forEachIndexed { i, l ->
            val y = 34 + i * 18
            if (i == sel) fb.panel(4, y, fb.w - 8, 14, Pal.SOFT_GREEN)
            Font.draw(fb, l.label, 10, y + 5, if (i == sel) Pal.BLACK else Pal.WHITE)
            app.hits += Hit(4, y, fb.w - 8, 14, null, i)
        }
        Scene.ground(fb, 120, now, lanternX = 200)
        Font.draw(fb, "OK", 8, 136, Pal.GOLD); Font.draw(fb, L.next, 22, 136, Pal.WHITE)
        hit(0, 130, fb.w, 14, Key.OK)
    }
}

class NameScreen(app: App, val onboarding: Boolean) : Screen(app) {
    private val entry = TextEntryScreen(
        app, if (onboarding) L.nameYourBlob else L.blobName,
        if (onboarding) Names.random(app.now / 1000) else db.blobName,
        maxLen = 12,
        hint = if (onboarding) L.nameHint else null,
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
    override val animated get() = false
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
        Font.drawShadow(fb, L.weeklyGoal, 8, 10, Pal.GOLD)
        if (onboarding) Font.draw(fb, "2/4", fb.w - 8 - Font.width("2/4"), 10, Pal.HINT)
        Font.centerShadow(fb, "$goal", 44, Pal.WHITE, 4)
        Scene.chevrons(fb, 60, 34, 74, Pal.GOLD)
        Font.center(fb, L.workoutsAWeek, 82, Pal.SHADE)
        hit(0, 20, fb.w, 34, Key.UP); hit(0, 56, fb.w, 34, Key.DOWN)
        Font.wrap(L.noDaily, fb.w - 16).forEachIndexed { i, l -> Font.center(fb, l, 100 + i * 8, Pal.HINT) }
        Font.draw(fb, "OK", 8, 124, Pal.GOLD); Font.draw(fb, L.next, 22, 124, Pal.WHITE)
        hit(0, 118, fb.w, 16, Key.OK)
    }
}

class TemplateScreen(app: App, val onboarding: Boolean) : Screen(app) {
    override val animated get() = false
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
        if (!onboarding && t != Template.FREE && db.routines.isNotEmpty()) {
            app.go(ConfirmScreen(app, L.loadTemplate + "?", L.replacesRoutinesBody(db.routines.size), L.replace,
                onYes = { load(t) }, onNo = { app.go(this) }))
        } else load(t)
    }

    private fun load(t: Template) {
        if (onboarding || t != Template.FREE) {
            db.setRoutines(Templates.routines(t))
            db.nextRoutine = 0
        }
        if (onboarding) app.go(StyleScreen(app, true))
        else { app.toast(L.routinesLoaded, Pal.SOFT_GREEN); app.go(SettingsScreen(app)) }
    }

    override fun tapRow(i: Int) { if (i == sel) choose() else sel = i }

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Font.drawShadow(fb, if (onboarding) L.starterPlan else L.loadTemplate, 8, 10, Pal.GOLD)
        if (onboarding) Font.draw(fb, "3/4", fb.w - 8 - Font.width("3/4"), 10, Pal.HINT)
        opts.forEachIndexed { i, t ->
            val y = 30 + i * 18
            if (i == sel) fb.panel(4, y, fb.w - 8, 14, Pal.SOFT_GREEN)
            Font.draw(fb, L.template(t), 10, y + 5, if (i == sel) Pal.BLACK else Pal.WHITE)
            app.hits += Hit(4, y, fb.w - 8, 14, null, i)
        }
        val desc = L.templateDesc(opts[sel])
        Font.wrap(desc, fb.w - 16).forEachIndexed { i, l -> Font.draw(fb, l, 8, 94 + i * 8, Pal.SHADE) }
        if (!onboarding) Font.draw(fb, L.replacesRoutines, 8, 110, Pal.PINK)
        Font.draw(fb, "OK", 8, 124, Pal.GOLD); Font.draw(fb, if (onboarding) L.next else L.start, 22, 124, Pal.WHITE)
    }
}

// =====================================================================
// Settings (*)
// =====================================================================

class SettingsScreen(app: App) : Screen(app) {
    override val animated get() = false
    private var sel = 0
    private var status: Pair<String, Int>? = null

    /** One settings row: what it shows, what OK does, and what LEFT and RIGHT do (if anything). */
    private class Row(val label: String, val value: String = "", val step: ((Int) -> Unit)? = null, val run: () -> Unit)

    private fun toggle(label: String, on: Boolean, set: (Boolean) -> Unit) =
        Row(label, if (on) L.on else L.off, step = { set(!on) }) { set(!on) }

    private val rows: List<Row> get() = listOf(
        Row(L.blobName, db.blobName.uppercase()) { app.go(NameScreen(app, false)) },
        Row(L.weeklyGoal, "${db.weeklyGoal}", step = { db.weeklyGoal = (db.weeklyGoal + it).coerceIn(2, 6) }) { app.go(GoalScreen(app, false)) },
        Row(L.routines, "${db.routines.size}") { app.go(RoutinesScreen(app)) },
        Row(L.loadTemplate) { app.go(TemplateScreen(app, false)) },
        Row(L.language, if (L.de) "DE" else "EN", step = { app.setLang(if (L.de) Lang.EN else Lang.DE) }) { app.go(LanguageScreen(app, false)) },
        toggle(L.sound, db.soundOn) { db.soundOn = it },
        toggle(L.keyHints, app.showHints) { db.hints = it },
        toggle(L.minimalMode, db.minimal) { db.minimal = it },
        Row(L.exportData) {
            status = if (app.platform.export(db.exportJson(), db.exportCsv())) L.exported to Pal.SOFT_GREEN else L.exportFailed to Pal.PINK
        },
        Row(L.restoreBackup) {
            app.go(ConfirmScreen(app, L.restoreBackup + "?", L.restoreBody, L.pickFile,
                onYes = { app.go(this); app.platform.requestImport() }, onNo = { app.go(this) }))
        },
        Row(L.about) { app.go(AboutScreen(app)) },
    )

    override fun key(k: Key) {
        val r = rows
        when (k) {
            Key.UP -> sel = (sel - 1).mod(r.size)
            Key.DOWN -> sel = (sel + 1).mod(r.size)
            Key.LEFT -> r[sel].step?.invoke(-1)
            Key.RIGHT -> r[sel].step?.invoke(1)
            Key.OK -> r[sel].run()
            Key.BACK, Key.STAR -> app.go(HomeScreen(app))
            else -> {}
        }
    }

    override fun tapRow(i: Int) { if (i == sel) rows[i].run() else sel = i }

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Font.drawShadow(fb, L.settings, 8, 10, Pal.GOLD)
        rows.forEachIndexed { i, row ->
            val y = 22 + i * 12
            if (i == sel) fb.panel(4, y, fb.w - 8, 11, Pal.SOFT_GREEN)
            val c = if (i == sel) Pal.BLACK else Pal.WHITE
            Font.draw(fb, row.label, 9, y + 3, c)
            if (row.value.isNotEmpty()) Font.draw(fb, row.value, fb.w - 9 - Font.width(row.value), y + 3, if (i == sel) Pal.BLACK else Pal.SHADE)
            app.hits += Hit(4, y, fb.w - 8, 11, null, i)
        }
        status?.let { (st, c) -> Font.draw(fb, Font.fit(st, fb.w - 16), 8, 154, c) }
    }
}

/**
 * Asks before a step that replaces data. The safe answer is selected first,
 * so a quick OK out of habit changes nothing.
 */
class ConfirmScreen(
    app: App, val title: String, val body: String, val yes: String,
    val onYes: () -> Unit, val onNo: () -> Unit,
) : Screen(app) {
    override val animated get() = false
    private var sel = 0

    override fun key(k: Key) {
        when (k) {
            Key.UP, Key.DOWN, Key.LEFT, Key.RIGHT -> sel = 1 - sel
            Key.OK -> if (sel == 1) onYes() else onNo()
            Key.BACK, Key.STAR -> onNo()
            else -> {}
        }
    }

    override fun tapRow(i: Int) { if (i == sel) key(Key.OK) else sel = i }

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Font.drawShadow(fb, Font.fit(title, fb.w - 16), 8, 10, Pal.GOLD)
        Font.wrap(body, fb.w - 16).forEachIndexed { i, l -> Font.draw(fb, l, 8, 30 + i * 8, Pal.SHADE) }
        listOf(L.cancel, yes).forEachIndexed { i, t ->
            val y = 92 + i * 18
            if (i == sel) fb.panel(4, y, fb.w - 8, 14, if (i == 1) Pal.PINK else Pal.SOFT_GREEN)
            Font.draw(fb, t, 10, y + 5, if (i == sel) Pal.BLACK else Pal.WHITE)
            app.hits += Hit(4, y, fb.w - 8, 14, null, i)
        }
    }
}

/** Last onboarding step: playful or minimal. Settings has the same switch. */
class StyleScreen(app: App, val onboarding: Boolean) : Screen(app) {
    override val animated get() = false
    private var sel = if (db.minimal) 1 else 0

    override fun key(k: Key) {
        when (k) {
            Key.UP, Key.DOWN -> sel = 1 - sel
            Key.OK -> choose()
            Key.BACK -> app.go(TemplateScreen(app, true))
            else -> {}
        }
    }

    private fun choose() {
        db.minimal = sel == 1
        db.onboarded = true
        app.go(HomeScreen(app))
    }

    override fun tapRow(i: Int) { if (i == sel) choose() else sel = i }

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Font.drawShadow(fb, L.style, 8, 10, Pal.GOLD)
        Font.draw(fb, "4/4", fb.w - 8 - Font.width("4/4"), 10, Pal.HINT)
        listOf(L.playful, L.minimal).forEachIndexed { i, t ->
            val y = 30 + i * 18
            if (i == sel) fb.panel(4, y, fb.w - 8, 14, Pal.SOFT_GREEN)
            Font.draw(fb, t, 10, y + 5, if (i == sel) Pal.BLACK else Pal.WHITE)
            app.hits += Hit(4, y, fb.w - 8, 14, null, i)
        }
        val desc = if (sel == 0) L.playfulDesc else L.minimalDesc
        Font.wrap(desc.uppercase(), fb.w - 16).forEachIndexed { i, l -> Font.draw(fb, l, 8, 72 + i * 8, Pal.SHADE) }
        Font.wrap(L.changeLater.uppercase(), fb.w - 16).forEachIndexed { i, l -> Font.draw(fb, l, 8, 100 + i * 8, Pal.HINT) }
        Font.draw(fb, "OK", 8, 124, Pal.GOLD); Font.draw(fb, L.start, 22, 124, Pal.WHITE)
        hit(0, 118, fb.w, 16, Key.OK)
    }
}

/** Shown once before the name, and again in About: BlobFit is no medical advice. */
class SafetyScreen(app: App) : Screen(app) {
    override val animated get() = false
    override fun key(k: Key) {
        when (k) {
            Key.OK -> app.go(NameScreen(app, true))
            Key.BACK -> app.go(LanguageScreen(app, true))
            else -> {}
        }
    }
    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Font.drawShadow(fb, L.safetyTitle, 8, 10, Pal.GOLD)
        Font.wrap(L.safetyText, fb.w - 16).forEachIndexed { i, l -> Font.draw(fb, l, 8, 26 + i * 9, Pal.SHADE) }
        Font.draw(fb, "OK", 8, 136, Pal.GOLD); Font.draw(fb, L.understood, 22, 136, Pal.WHITE)
        hit(0, 130, fb.w, 14, Key.OK)
    }
}

class AboutScreen(app: App) : Screen(app) {
    override val animated get() = page == 0
    private var page = 0
    override fun key(k: Key) {
        when (k) {
            Key.DOWN, Key.RIGHT -> {
                page = minOf(page + 1, 2)
                if (db.count(Counters.ABOUT) == 0L) { db.bump(Counters.ABOUT); app.checkTrophies(app.stats()) }
            }
            Key.UP, Key.LEFT -> page = maxOf(page - 1, 0)
            Key.OK -> if (page == 2 && CONTACT_EMAIL.isNotEmpty()) app.platform.mail(CONTACT_EMAIL, "BlobFit $VERSION") else if (page > 0) page = 0 else app.go(SettingsScreen(app))
            Key.BACK -> if (page > 0) page = 0 else app.go(SettingsScreen(app))
            else -> {}
        }
    }
    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        if (page == 1) {
            Font.drawShadow(fb, L.growTitle, 8, 10, Pal.GOLD)
            Font.wrap(L.growRules, fb.w - 16).forEachIndexed { i, l -> Font.draw(fb, l, 8, 26 + i * 9, Pal.SHADE) }
            Font.center(fb, L.aboutSafety, 150, Pal.SHADE)
            return
        }
        if (page == 2) {
            Font.drawShadow(fb, L.safetyTitle, 8, 10, Pal.GOLD)
            val lines = Font.wrap(L.safetyText, fb.w - 16)
            lines.forEachIndexed { i, l -> Font.draw(fb, l, 8, 24 + i * 8, Pal.SHADE) }
            if (CONTACT_EMAIL.isNotEmpty()) {
                val y = 32 + lines.size * 8
                Font.drawShadow(fb, L.feedback, 8, y, Pal.GOLD)
                Font.draw(fb, Font.fit(CONTACT_EMAIL.uppercase(), fb.w - 16), 8, y + 12, Pal.WHITE)
                Font.draw(fb, "OK", 8, 150, Pal.GOLD); Font.draw(fb, L.writeMail, 22, 150, Pal.WHITE)
                hit(0, 144, fb.w, 14, Key.OK)
            }
            return
        }
        Font.centerShadow(fb, "BLOBFIT", 18, Pal.GOLD, 2)
        Font.center(fb, "T9 GYM BUDDY  $VERSION", 34, Pal.SHADE)
        Scene.ground(fb, 100, now)
        drawBlob(fb, 64, 100, 2, Pose(Arms.FLEX, face = Face.HAPPY))
        fb.fill(0, 102, fb.w, 58, Pal.NAVY)
        Font.wrap(L.aboutText, fb.w - 16)
            .forEachIndexed { i, l -> Font.center(fb, l, 108 + i * 7, Pal.HINT) }
        Font.wrap(L.license, fb.w - 16).forEachIndexed { i, l -> Font.center(fb, l, 132 + i * 7, Pal.HINT) }
        Font.center(fb, L.aboutMore, 150, Pal.SHADE)
    }

    companion object {
        const val VERSION = BuildInfo.VERSION_NAME
        /** Public feedback address. Empty hides the feedback lines until it is decided. */
        const val CONTACT_EMAIL = ""
    }
}

// =====================================================================
// Routine editing
// =====================================================================

class RoutinesScreen(app: App) : Screen(app) {
    override val animated get() = false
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
            app.go(TextEntryScreen(app, L.newRoutineTitle, "", 14, onDone = { name ->
                if (name.isNotBlank()) {
                    val r = Routine("r${db.newId()}", name.trim().replaceFirstChar { it.uppercase() }, emptyList())
                    db.setRoutines(db.routines + r)
                    db.bump(Counters.ROUTINES)
                    app.checkTrophies(app.stats())
                    app.go(RoutineEditScreen(app, db.routines.size - 1))
                } else app.go(this)
            }, onCancel = { app.go(this) }))
        } else app.go(RoutineEditScreen(app, sel))
    }

    override fun tapRow(i: Int) { if (i == sel) open() else sel = i }

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Font.drawShadow(fb, L.routines, 8, 10, Pal.GOLD)
        val names = db.routines.map { L.routineName(it.id, it.name).uppercase() + "  " + it.items.size } + L.newRoutine
        val colors = db.routines.mapIndexed { i, _ -> if (i == db.nextRoutine.mod(maxOf(1, db.routines.size))) Pal.GOLD else Pal.WHITE } + Pal.HINT
        Scene.list(fb, names, sel, 4, 24, fb.w - 9, 10, rowH = 13, hits = app.hits, colors = colors)
        if (app.showHints) Scene.hint(fb, L.goldNext)
    }
}

class RoutineEditScreen(app: App, val index: Int) : Screen(app) {
    override val animated get() = false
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
            Key.STAR -> app.go(MenuScreen(app, L.routineName(routine.id, routine.name).uppercase(), {
                val list = routine.items.toMutableList()
                buildList {
                    add(MenuEntry(L.addExercise, Key.D5) { pickFor(-1) })
                    if (sel < list.size) {
                        add(MenuEntry(L.removeExercise, Key.D0) { list.removeAt(sel); update(list); sel = sel.coerceAtMost(list.size); app.go(this@RoutineEditScreen) })
                        if (sel > 0) add(MenuEntry(L.moveUp, Key.D2) { list.add(sel - 1, list.removeAt(sel)); sel--; update(list); app.go(this@RoutineEditScreen) })
                        if (sel < list.size - 1) add(MenuEntry(L.moveDown, Key.D8) { list.add(sel + 1, list.removeAt(sel)); sel++; update(list); app.go(this@RoutineEditScreen) })
                    }
                    add(MenuEntry(L.deleteRoutine) { confirmDelete = true; app.go(this@RoutineEditScreen) })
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
        Font.drawShadow(fb, L.routineName(routine.id, routine.name).uppercase(), 8, 10, Pal.GOLD)
        val names = routine.items.map { "${it.sets}X  " + (db.exercise(it.exId)?.label()?.uppercase() ?: "?") } + L.addExerciseRow
        val colors = routine.items.map { Pal.WHITE } + Pal.HINT
        Scene.list(fb, names, sel, 4, 24, fb.w - 9, 9, rowH = 13, hits = app.hits, colors = colors)
        if (confirmDelete) Scene.hint(fb, L.pressToDelete, fb.h - 10)
        else if (app.showHints) Scene.hint(fb, L.routineHint)
    }
}
