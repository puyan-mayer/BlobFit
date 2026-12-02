package app.blobfit.core

/** Shared drawing helpers: night sky scene, bubbles, headers, footers, lists. */
object Scene {
    private val stars = run {
        val r = java.util.Random(7)
        List(26) { Triple(r.nextInt(120), r.nextInt(150), r.nextInt(4)) }
    }

    /** Night sky background with twinkling stars. */
    fun sky(fb: Fb, t: Long, y0: Int = 0, y1: Int = fb.h) {
        fb.fill(0, y0, fb.w, y1 - y0, Pal.NAVY)
        for ((x, y, k) in stars) {
            if (y < y0 || y >= y1) continue
            val on = ((t / 700 + k) % 5).toInt() != 0
            fb.set(x, y, if (on) Pal.NAVY_LIGHT else Pal.NAVY)
            if (k == 0 && on) fb.set(x, y, Pal.WHITE)
        }
    }

    /** Ground strip with a little lantern and a dithered glow. */
    fun ground(fb: Fb, y: Int, t: Long, lanternX: Int = 18) {
        // Glow behind the lantern.
        val gy = y - 12
        for (r in 3 downTo 1) {
            val rad = 6 + r * 5
            for (yy in -rad..rad) for (xx in -rad..rad) {
                if (xx * xx + yy * yy > rad * rad) continue
                val px = lanternX + xx; val py = gy + yy
                if (py >= y) continue
                val density = 4 - r // inner rings denser
                if ((px * 3 + py * 5) % (r + 2) == 0 && density > 0 && fb.get(px, py) == Pal.NAVY) fb.set(px, py, Pal.NAVY_LIGHT)
            }
        }
        fb.fill(0, y, fb.w, fb.h - y, Pal.DARK_GREEN)
        fb.hline(0, y, fb.w, Pal.SOFT_GREEN)
        for (x in 0 until fb.w step 7) fb.set(x + 3, y - 1, Pal.SOFT_GREEN)
        // Lantern on a post.
        fb.vline(lanternX, gy + 3, y - gy - 3, Pal.BROWN)
        fb.fill(lanternX - 2, gy - 2, 5, 5, Pal.BLACK)
        val flick = ((t / 400) % 3).toInt()
        fb.fill(lanternX - 1, gy - 1, 3, 3, if (flick == 0) Pal.WHITE else Pal.GOLD)
        fb.hline(lanternX - 2, gy - 3, 5, Pal.BROWN)
    }

    /** Small speech bubble pointing down to (tx, ty). */
    fun bubble(fb: Fb, text: String, tx: Int, ty: Int) {
        val w = Font.width(text) + 6
        val h = 9
        var x = tx - w / 2
        x = x.coerceIn(1, fb.w - w - 1)
        val y = ty - h - 2
        fb.fill(x + 1, y, w - 2, h, Pal.WHITE)
        fb.fill(x, y + 1, w, h - 2, Pal.WHITE)
        fb.set(tx, y + h, Pal.WHITE); fb.set(tx + 1, y + h, Pal.WHITE); fb.set(tx, y + h + 1, Pal.WHITE)
        Font.draw(fb, text, x + 3, y + 2, Pal.BLACK)
    }

    /** Gold headline bar at the top. */
    /** Top of the soft key bar: everything a screen draws stays above this line. */
    const val BAR_Y = 151

    /**
     * The soft key bar at the bottom of every screen: left is * (or the left soft key), center OK,
     * right BACK (or the right soft key). It never hides, so every key is always labelled.
     * Taps on the bar press the key under the finger.
     */
    fun softbar(app: App, fb: Fb, k: SoftKeys) {
        val y = BAR_Y
        fb.fill(0, y, fb.w, fb.h - y, Pal.BLACK)
        fb.hline(0, y, fb.w, Pal.NAVY_LIGHT)
        if (k.left.isNotEmpty()) {
            Font.draw(fb, k.left, 2, y + 2, Pal.SHADE)
            app.hits += Hit(0, y - 3, 40, fb.h - y + 3, k.leftKey)
        }
        if (k.center.isNotEmpty()) {
            val w = Font.width("OK ") + Font.width(k.center)
            val x = (fb.w - w) / 2
            Font.draw(fb, "OK", x, y + 2, Pal.GOLD)
            Font.draw(fb, k.center, x + Font.width("OK "), y + 2, Pal.WHITE)
            app.hits += Hit(40, y - 3, 40, fb.h - y + 3, Key.OK)
        }
        if (k.right.isNotEmpty()) {
            Font.draw(fb, k.right, fb.w - 2 - Font.width(k.right), y + 2, Pal.SHADE)
            app.hits += Hit(80, y - 3, 40, fb.h - y + 3, k.rightKey)
        }
    }

    /** Pixel boxes for sets: done filled green, the current one gold, the rest dim. */
    fun pips(fb: Fb, x: Int, y: Int, done: Int, total: Int) {
        for (i in 0 until total) {
            val px = x + i * 6
            when {
                i < done -> fb.fill(px, y, 4, 4, Pal.SOFT_GREEN)
                i == done -> fb.rect(px, y, 4, 4, Pal.GOLD)
                else -> fb.rect(px, y, 4, 4, Pal.NAVY_LIGHT)
            }
        }
    }

    /** Width of [total] pips. */
    fun pipsWidth(total: Int) = if (total <= 0) 0 else total * 6 - 2

    /** Small gold up and down chevrons around a value. */
    fun chevrons(fb: Fb, cx: Int, top: Int, bottom: Int, c: Int) {
        for (i in 0..2) { fb.hline(cx - i, top + i, 1 + i * 2, c); fb.hline(cx - i, bottom - i, 1 + i * 2, c) }
    }

    /** A trophy cup icon (9x9). */
    fun cup(fb: Fb, x: Int, y: Int, c: Int) {
        val rows = listOf("#########", "#.#####.#", "#.#####.#", ".#.###.#.", "..#####..", "...###...", "....#....", "...###...", "..#####..")
        rows.forEachIndexed { yy, r -> r.forEachIndexed { xx, ch -> if (ch == '#') fb.set(x + xx, y + yy, c) } }
        fb.set(x + 3, y + 1, Pal.WHITE)
    }

    /** Scrollable list. Returns the first visible index used. */
    fun list(
        fb: Fb, items: List<String>, sel: Int, x: Int, y: Int, w: Int, rows: Int,
        rowH: Int = 8, hits: MutableList<Hit>? = null, colors: List<Int>? = null,
        /** Draws an 11 px icon for row i at (x, y); the text moves right to make room. */
        icon: ((i: Int, x: Int, y: Int) -> Boolean)? = null,
    ): Int {
        val first = (sel - rows / 2).coerceIn(0, maxOf(0, items.size - rows))
        for (i in first until minOf(items.size, first + rows)) {
            val ry = y + (i - first) * rowH
            val s = i == sel
            if (s) fb.panel(x, ry, w, rowH - 1, Pal.SOFT_GREEN)
            val c = if (s) Pal.BLACK else colors?.getOrNull(i) ?: Pal.WHITE
            val ix = if (icon?.invoke(i, x + 1, ry + (rowH - 12) / 2) == true) 13 else 0
            Font.draw(fb, Font.fit(items[i], w - 6 - ix), x + 3 + ix, ry + (rowH - 6) / 2, c)
            hits?.add(Hit(x, ry, w, rowH, null, i))
        }
        if (items.size > rows) {
            // Scroll bar.
            val bh = maxOf(4, (rows * (rows * rowH)) / items.size)
            val by = y + (first * (rows * rowH - bh)) / maxOf(1, items.size - rows)
            fb.fill(x + w, y, 1, rows * rowH, Pal.NAVY_LIGHT)
            fb.fill(x + w, by, 1, bh, Pal.GOLD)
        }
        return first
    }

    fun mmss(sec: Int): String {
        val s = maxOf(0, sec)
        return "${s / 60}:${"%02d".format(s % 60)}"
    }
}

/** A touch target registered while rendering. Either sends a key or selects a list row. */
data class Hit(val x: Int, val y: Int, val w: Int, val h: Int, val key: Key?, val row: Int = -1) {
    fun contains(px: Int, py: Int) = px >= x && py >= y && px < x + w && py < y + h
}
