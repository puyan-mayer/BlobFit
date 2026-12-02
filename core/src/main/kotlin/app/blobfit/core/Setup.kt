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
    /** Onboarding: which of the three questions this is (pips and the egg), -1 elsewhere. */
    val step: Int = -1,
    /** False when there is nowhere to go back to (the first onboarding question). */
    val canCancel: Boolean = true,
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
            k == Key.BACK -> if (text.isEmpty()) { if (canCancel) onCancel() } else { text = text.dropLast(1); lastKey = -1 }
            k == Key.LEFT -> { text = text.dropLast(1); lastKey = -1 }
            k == Key.OK -> onDone(text.trim())
            k == Key.POUND -> { if (clearArmed || text.isEmpty()) text = ""; clearArmed = !clearArmed && text.isNotEmpty(); lastKey = -1 }
            else -> {}
        }
    }

    override fun char(c: Char) {
        if (text.length < maxLen && (c.isLetterOrDigit() || c in " .,!?-'")) { text += c; lastKey = -1 }
    }

    override val softKeys get() = SoftKeys(
        center = if (step >= 0) L.next else L.save,
        right = if (text.isNotEmpty()) L.skDelete else if (canCancel) L.skBack else "",
    )

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Font.drawShadow(fb, title, 8, 8, Pal.GOLD)
        var fieldY = 34
        if (step >= 0) {
            Scene.pips(fb, fb.w - 8 - Scene.pipsWidth(ONBOARDING_STEPS), 9, step, ONBOARDING_STEPS)
            Scene.ground(fb, 74, now)
            drawAnim(fb, "egg_idle", 0, 64, 74, 2)
            fb.fill(0, 76, fb.w, Scene.BAR_Y - 76, Pal.NAVY)
            fieldY = 86
        }
        fb.fill(8, fieldY, fb.w - 16, 16, Pal.NAVY_LIGHT)
        val shown = Font.fit(text.uppercase(), fb.w - 26)
        val x = Font.draw(fb, shown, 12, fieldY + 6, Pal.WHITE, 1)
        val pending = now - lastTime < MULTI_TAP_MS && lastKey >= 0
        if (pending) fb.hline(x - 4, fieldY + 12, 3, Pal.GOLD) else if ((now / 400) % 2 == 0L) fb.vline(x + 1, fieldY + 4, 7, Pal.WHITE)
        hint?.let { Font.wrap(it, fb.w - 16).forEachIndexed { i, l -> Font.draw(fb, l, 8, fieldY + 24 + i * 8, Pal.SHADE) } }
        if (clearArmed) Font.center(fb, L.poundAgainClears, 142, Pal.PINK)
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
            Key.OK -> { app.setLang(Lang.entries[sel]); app.go(if (onboarding) NameScreen(app, true) else SettingsScreen(app)) }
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
        fb.fill(0, 122, fb.w, Scene.BAR_Y - 122, Pal.DARK_GREEN)
    }

    override val softKeys get() = SoftKeys(center = if (onboarding) L.next else L.save, right = if (onboarding) "" else L.skBack)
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
        step = if (onboarding) 0 else -1,
        canCancel = !onboarding,
    )

    override fun key(k: Key) = entry.key(k)
    override fun char(c: Char) = entry.char(c)
    override fun render(fb: Fb) = entry.render(fb)
    override val softKeys get() = entry.softKeys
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
        if (onboarding) Scene.pips(fb, fb.w - 8 - Scene.pipsWidth(ONBOARDING_STEPS), 11, 1, ONBOARDING_STEPS)
        Font.centerShadow(fb, "$goal", 44, Pal.WHITE, 4)
        Scene.chevrons(fb, 60, 34, 74, Pal.GOLD)
        Font.center(fb, L.workoutsAWeek, 82, Pal.SHADE)
        hit(0, 20, fb.w, 34, Key.UP); hit(0, 56, fb.w, 34, Key.DOWN)
        Font.wrap(L.noDaily, fb.w - 16).forEachIndexed { i, l -> Font.center(fb, l, 100 + i * 8, Pal.HINT) }
    }

    override val softKeys get() = SoftKeys(center = if (onboarding) L.next else L.save, right = L.skBack)
}

class TemplateScreen(app: App, val onboarding: Boolean) : Screen(app) {
    override val animated get() = false
    /** Settings can load a template; building your own happens in Routines there. */
    private val opts = if (onboarding) Template.entries else Template.entries - Template.CUSTOM
    // Start on the template that fits the weekly goal: few days full body, many days push/pull/legs.
    private var sel = if (onboarding && db.weeklyGoal >= 5) opts.indexOf(Template.PPL) else 0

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
        if (onboarding) {
            // A plan only fits when it was checked: the last step opens each day before the first workout.
            if (t == Template.FREE) finishOnboarding(app) else app.go(RoutinesScreen(app, onboarding = true))
        } else { app.toast(L.routinesLoaded, Pal.SOFT_GREEN); app.go(SettingsScreen(app)) }
    }

    override fun tapRow(i: Int) { if (i == sel) choose() else sel = i }

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Font.drawShadow(fb, if (onboarding) L.starterPlan else L.loadTemplate, 8, 10, Pal.GOLD)
        if (onboarding) Scene.pips(fb, fb.w - 8 - Scene.pipsWidth(ONBOARDING_STEPS), 11, 2, ONBOARDING_STEPS)
        opts.forEachIndexed { i, t ->
            val y = 26 + i * 16
            if (i == sel) fb.panel(4, y, fb.w - 8, 13, Pal.SOFT_GREEN)
            Font.draw(fb, L.template(t), 10, y + 4, if (i == sel) Pal.BLACK else Pal.WHITE)
            app.hits += Hit(4, y, fb.w - 8, 13, null, i)
        }
        val desc = L.templateDesc(opts[sel])
        Font.wrap(desc, fb.w - 16).forEachIndexed { i, l -> Font.draw(fb, l, 8, 94 + i * 8, Pal.SHADE) }
        if (!onboarding) Font.draw(fb, L.replacesRoutines, 8, 118, Pal.PINK)
        // The health note, once, before the first workout. The full text is in About.
        else Font.wrap(L.safetyShort, fb.w - 16).forEachIndexed { i, l -> Font.draw(fb, l, 8, 126 + i * 8, Pal.HINT) }
    }

    override val softKeys get() =
        SoftKeys(center = if (!onboarding) L.pick else if (opts[sel] == Template.FREE) L.start else L.skNext, right = L.skBack)
}

/** Onboarding steps shown as pips: name, goal, template, plan. */
const val ONBOARDING_STEPS = 4

/** Last onboarding step done: empty days are dropped and Home waits with the egg. */
fun finishOnboarding(app: App) {
    val db = app.db
    db.setRoutines(db.routines.filter { it.items.isNotEmpty() })
    db.nextRoutine = 0
    db.onboarded = true
    app.go(HomeScreen(app))
}

// =====================================================================
// Settings (*)
// =====================================================================

class SettingsScreen(app: App) : Screen(app) {
    override val animated get() = false
    private var sel = 0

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
            if (app.platform.export(db.exportJson(), db.exportCsv())) app.toast(L.exported, Pal.SOFT_GREEN) else app.toast(L.exportFailed, Pal.PINK)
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
            val y = 22 + i * 11
            if (i == sel) fb.panel(4, y, fb.w - 8, 10, Pal.SOFT_GREEN)
            val c = if (i == sel) Pal.BLACK else Pal.WHITE
            Font.draw(fb, row.label, 9, y + 3, c)
            if (row.value.isNotEmpty()) Font.draw(fb, row.value, fb.w - 9 - Font.width(row.value), y + 3, if (i == sel) Pal.BLACK else Pal.SHADE)
            app.hits += Hit(4, y, fb.w - 8, 11, null, i)
        }
    }

    override val softKeys get() = SoftKeys(center = L.pick, right = L.skBack)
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

    override val softKeys get() = SoftKeys(center = L.pick, right = L.skBack)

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



class AboutScreen(app: App) : Screen(app) {
    override val animated get() = page == 0
    override val softKeys get() = SoftKeys(center = if (page == 2 && CONTACT_EMAIL.isNotEmpty()) L.writeMail else "", right = L.skBack)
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
            Font.center(fb, L.aboutSafety, 142, Pal.SHADE)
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
            }
            return
        }
        Font.centerShadow(fb, "BLOBFIT", 18, Pal.GOLD, 2)
        Font.center(fb, "T9 GYM BUDDY  $VERSION", 34, Pal.SHADE)
        Scene.ground(fb, 100, now)
        drawBlob(fb, 64, 100, 2, Pose(Arms.FLEX, face = Face.HAPPY))
        fb.fill(0, 102, fb.w, Scene.BAR_Y - 102, Pal.NAVY)
        var y = 106
        Font.wrap(L.aboutText, fb.w - 16).forEach { l -> Font.center(fb, l, y, Pal.HINT); y += 7 }
        y += 1
        Font.wrap(L.license, fb.w - 16).forEach { l -> Font.center(fb, l, y, Pal.HINT); y += 7 }
        Font.center(fb, L.aboutMore, maxOf(y + 1, 144), Pal.SHADE)
    }

    companion object {
        const val VERSION = BuildInfo.VERSION_NAME
        /** Public feedback address. Empty hides the feedback lines until it is decided. */
        const val CONTACT_EMAIL = "hi@puyan.de"
    }
}

// =====================================================================
// Routine editing
// =====================================================================

/** The list of routines. During onboarding it is "Your plan": check each day, then start. */
class RoutinesScreen(app: App, val onboarding: Boolean = false) : Screen(app) {
    override val animated get() = false
    private var sel = 0
    private val rows get() = db.routines.size + if (onboarding) 2 else 1

    override fun key(k: Key) {
        when (k) {
            Key.UP -> sel = (sel - 1).mod(rows)
            Key.DOWN -> sel = (sel + 1).mod(rows)
            Key.OK -> open()
            Key.STAR -> if (onboarding) finishOnboarding(app)
            Key.BACK -> app.go(if (onboarding) TemplateScreen(app, true) else SettingsScreen(app))
            else -> {}
        }
    }

    private fun edit(i: Int) = app.go(RoutineEditScreen(app, i, back = { app.go(RoutinesScreen(app, onboarding).also { it.sel = i }) }))

    private fun open() {
        if (sel == db.routines.size + 1) { finishOnboarding(app); return }
        if (sel == db.routines.size) {
            app.go(TextEntryScreen(app, L.newRoutineTitle, "", 14, onDone = { name ->
                if (name.isNotBlank()) {
                    val r = Routine("r${db.newId()}", name.trim().replaceFirstChar { it.uppercase() }, emptyList())
                    db.setRoutines(db.routines + r)
                    db.bump(Counters.ROUTINES)
                    app.checkTrophies(app.stats())
                    edit(db.routines.size - 1)
                } else app.go(this)
            }, onCancel = { app.go(this) }))
        } else edit(sel)
    }

    override fun tapRow(i: Int) { if (i == sel) open() else sel = i }

    override fun render(fb: Fb) {
        Scene.sky(fb, now)
        Font.drawShadow(fb, if (onboarding) L.yourPlan else L.routines, 8, 10, Pal.GOLD)
        if (onboarding) Scene.pips(fb, fb.w - 8 - Scene.pipsWidth(ONBOARDING_STEPS), 11, 3, ONBOARDING_STEPS)
        val days = db.routines.map { L.routineName(it.id, it.name).uppercase() + "  " + it.items.size }
        if (onboarding) {
            val names = days + L.newDay + L.planReady
            val colors = db.routines.map { Pal.WHITE } + Pal.HINT + Pal.GOLD
            Scene.list(fb, names, sel, 4, 24, fb.w - 9, 7, rowH = 13, hits = app.hits, colors = colors)
            Font.wrap(L.planTeach, fb.w - 16).forEachIndexed { i, l -> Font.draw(fb, l, 8, 124 + i * 8, Pal.HINT) }
            return
        }
        val names = days + L.newRoutine
        val colors = db.routines.mapIndexed { i, _ -> if (i == db.nextRoutine.mod(maxOf(1, db.routines.size))) Pal.GOLD else Pal.WHITE } + Pal.HINT
        Scene.list(fb, names, sel, 4, 24, fb.w - 9, 9, rowH = 13, hits = app.hits, colors = colors)
        if (app.showHints) Font.center(fb, L.goldNext, 144, Pal.HINT)
    }

    override val softKeys get() =
        if (onboarding) SoftKeys(left = L.start, center = if (sel == db.routines.size + 1) L.start else L.skEdit, right = L.skBack)
        else SoftKeys(center = L.pick, right = L.skBack)
}

class RoutineEditScreen(app: App, val index: Int, val back: () -> Unit = { app.go(RoutinesScreen(app)) }) : Screen(app) {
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
                back()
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
            Key.BACK -> back()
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
        if (confirmDelete) Font.center(fb, L.pressToDelete, 144, Pal.PINK)
        else if (app.showHints) Font.center(fb, L.routineHint, 144, Pal.HINT)
    }

    override val softKeys get() = SoftKeys(left = L.skMenu, center = L.skSwap, right = L.skBack)
}
