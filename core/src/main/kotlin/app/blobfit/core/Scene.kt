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
    fun header(fb: Fb, title: String, right: String? = null) {
        fb.fill(0, 0, fb.w, 9, Pal.BLACK)
        val maxW = fb.w - 4 - (right?.let { Font.width(it) + 4 } ?: 0)
        Font.draw(fb, Font.fit(title, maxW), 2, 2, Pal.GOLD)
        if (right != null) Font.draw(fb, right, fb.w - 2 - Font.width(right), 2, Pal.WHITE)
    }

    /** Footer key hints (one or two lines). */
    fun footer(fb: Fb, vararg lines: String) {
        val h = lines.size * 7 + 1
        val y = fb.h - h
        fb.fill(0, y, fb.w, h, Pal.BLACK)
        lines.forEachIndexed { i, l -> Font.center(fb, l, y + 1 + i * 7, Pal.SHADE) }
    }

    /** One quiet hint line at the bottom, no bar. */
    fun hint(fb: Fb, text: String, y: Int = fb.h - 8) {
        Font.center(fb, text, y, Pal.HINT)
    }

    /**
     * The one action line at the bottom: "OK <label>" always, "* MENU" only with hints on.
     * It is the only place a tap means OK, so a stray touch on the scene does nothing.
     */
    fun action(app: App, fb: Fb, label: String, menu: Boolean, y: Int = fb.h - 8) {
        Font.draw(fb, "OK", 8, y, Pal.GOLD)
        Font.draw(fb, label, 22, y, Pal.WHITE)
        app.hits += Hit(0, y - 4, 72, 14, Key.OK)
        if (menu) {
            Font.draw(fb, L.menuKey, fb.w - 8 - Font.width(L.menuKey), y, Pal.HINT)
            app.hits += Hit(72, y - 4, fb.w - 72, 14, Key.STAR)
        }
    }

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
