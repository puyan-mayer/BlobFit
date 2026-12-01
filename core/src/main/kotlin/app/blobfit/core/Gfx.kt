package app.blobfit.core

/**
 * Every color in the app, ARGB. The 8 spec colors, then 6 named helpers: blob shade, panel navy,
 * hint text, sky blue (sweat drops and cardio screens) and the three trophy metals besides gold.
 * Nothing outside this object may write a color literal.
 */
object Pal {
    const val NAVY = 0xFF161B33.toInt()
    const val DARK_GREEN = 0xFF2E4A3A.toInt()
    const val SOFT_GREEN = 0xFF79B36B.toInt()
    const val BROWN = 0xFF7A4E33.toInt()
    const val GOLD = 0xFFF2C14E.toInt()
    const val PINK = 0xFFF09AAE.toInt()
    const val WHITE = 0xFFF1E9DA.toInt()
    const val BLACK = 0xFF0D0D16.toInt()
    /** Soft shading for the blob body. */
    const val SHADE = 0xFFCFC3AE.toInt()
    /** Muted navy for panels and disabled text. */
    const val NAVY_LIGHT = 0xFF2B3358.toInt()
    /** Quiet text for key hints: 8:1 on navy, 4.7:1 on the dark green ground (WCAG AA). */
    const val HINT = 0xFFACB4D0.toInt()
    /** Sweat drops and the green-screen glow of cardio consoles. */
    const val SKY = 0xFF8EC9F0.toInt()
    const val BRONZE = 0xFFC07A45.toInt()
    const val SILVER = 0xFFC9CED8.toInt()
    const val PLATINUM = 0xFF9FE3E0.toInt()
    const val CLEAR = 0
}

/** A 120x160 logical pixel framebuffer. */
class Fb(val w: Int = W, val h: Int = H) {
    val px = IntArray(w * h)

    /** Optional clip rectangle. */
    private var cx0 = 0; private var cy0 = 0; private var cx1 = w; private var cy1 = h

    fun clip(x: Int, y: Int, ww: Int, hh: Int) {
        cx0 = maxOf(0, x); cy0 = maxOf(0, y); cx1 = minOf(w, x + ww); cy1 = minOf(h, y + hh)
    }

    fun noClip() { cx0 = 0; cy0 = 0; cx1 = w; cy1 = h }

    fun clear(c: Int) = px.fill(c)

    fun set(x: Int, y: Int, c: Int) {
        if (c == Pal.CLEAR || x < cx0 || y < cy0 || x >= cx1 || y >= cy1) return
        px[y * w + x] = c
    }

    fun get(x: Int, y: Int): Int = if (x in 0 until w && y in 0 until h) px[y * w + x] else Pal.CLEAR

    fun fill(x: Int, y: Int, ww: Int, hh: Int, c: Int) {
        for (yy in y until y + hh) for (xx in x until x + ww) set(xx, yy, c)
    }

    fun hline(x: Int, y: Int, len: Int, c: Int) = fill(x, y, len, 1, c)
    fun vline(x: Int, y: Int, len: Int, c: Int) = fill(x, y, 1, len, c)

    fun rect(x: Int, y: Int, ww: Int, hh: Int, c: Int) {
        hline(x, y, ww, c); hline(x, y + hh - 1, ww, c); vline(x, y, hh, c); vline(x + ww - 1, y, hh, c)
    }

    /** Checkerboard dither fill. */
    fun dither(x: Int, y: Int, ww: Int, hh: Int, c: Int, phase: Int = 0) {
        for (yy in y until y + hh) for (xx in x until x + ww) if ((xx + yy + phase) and 1 == 0) set(xx, yy, c)
    }

    fun fillEllipse(cx: Int, cy: Int, rx: Int, ry: Int, c: Int) {
        for (yy in -ry..ry) for (xx in -rx..rx) {
            val d = (xx * xx).toFloat() / (rx * rx + 0.5f) + (yy * yy).toFloat() / (ry * ry + 0.5f)
            if (d <= 1f) set(cx + xx, cy + yy, c)
        }
    }

    /** A rounded "chunky" button: soft green face with a brown drop edge. */
    fun button(x: Int, y: Int, ww: Int, hh: Int, label: String, selected: Boolean = true) {
        val face = if (selected) Pal.SOFT_GREEN else Pal.NAVY_LIGHT
        val edge = if (selected) Pal.BROWN else Pal.BLACK
        fill(x + 1, y, ww - 2, hh - 1, face)
        fill(x, y + 1, ww, hh - 3, face)
        hline(x + 1, y + hh - 1, ww - 2, edge)
        set(x, y + hh - 2, edge); set(x + ww - 1, y + hh - 2, edge)
        fill(x + 1, y + hh - 2, ww - 2, 1, edge)
        val tc = if (selected) Pal.BLACK else Pal.WHITE
        Font.draw(this, label, x + (ww - Font.width(label)) / 2, y + (hh - 2 - 5) / 2, tc)
    }

    fun panel(x: Int, y: Int, ww: Int, hh: Int, bg: Int = Pal.NAVY_LIGHT) {
        fill(x + 1, y, ww - 2, hh, bg)
        fill(x, y + 1, ww, hh - 2, bg)
    }

    /** Horizontal progress bar. */
    fun bar(x: Int, y: Int, ww: Int, hh: Int, frac: Float, c: Int = Pal.GOLD) {
        fill(x, y, ww, hh, Pal.BLACK)
        val f = (frac.coerceIn(0f, 1f) * (ww - 2)).toInt()
        fill(x + 1, y + 1, f, hh - 2, c)
    }

    /** Draws a sprite (array of ARGB, CLEAR = transparent), optionally scaled and mirrored. */
    fun blit(s: Sprite, x: Int, y: Int, scale: Int = 1, flip: Boolean = false) {
        for (sy in 0 until s.h) for (sx in 0 until s.w) {
            val c = s.px[sy * s.w + (if (flip) s.w - 1 - sx else sx)]
            if (c == Pal.CLEAR) continue
            if (scale == 1) set(x + sx, y + sy, c) else fill(x + sx * scale, y + sy * scale, scale, scale, c)
        }
    }

    companion object {
        const val W = 120
        const val H = 160
    }
}

class Sprite(val w: Int, val h: Int) {
    val px = IntArray(w * h)
    operator fun get(x: Int, y: Int) = if (x in 0 until w && y in 0 until h) px[y * w + x] else Pal.CLEAR
    operator fun set(x: Int, y: Int, c: Int) { if (x in 0 until w && y in 0 until h) px[y * w + x] = c }

    fun fill(x: Int, y: Int, ww: Int, hh: Int, c: Int) {
        for (yy in y until y + hh) for (xx in x until x + ww) this[xx, yy] = c
    }

    fun ellipse(cx: Float, cy: Float, rx: Float, ry: Float, c: Int) {
        for (yy in 0 until h) for (xx in 0 until w) {
            val dx = (xx + 0.5f - cx) / rx
            val dy = (yy + 0.5f - cy) / ry
            if (dx * dx + dy * dy <= 1f) this[xx, yy] = c
        }
    }

    /** Adds a 1px outline of color [c] around all opaque pixels. */
    fun outline(c: Int = Pal.BLACK): Sprite {
        val out = Sprite(w, h)
        System.arraycopy(px, 0, out.px, 0, px.size)
        for (y in 0 until h) for (x in 0 until w) {
            if (this[x, y] != Pal.CLEAR) continue
            if (this[x - 1, y] != Pal.CLEAR || this[x + 1, y] != Pal.CLEAR ||
                this[x, y - 1] != Pal.CLEAR || this[x, y + 1] != Pal.CLEAR
            ) out[x, y] = c
        }
        return out
    }

    companion object {
        /** Builds a sprite from rows of characters using a char to color map. */
        fun parse(rows: List<String>, map: Map<Char, Int>): Sprite {
            val s = Sprite(rows.maxOf { it.length }, rows.size)
            rows.forEachIndexed { y, r -> r.forEachIndexed { x, ch -> s[x, y] = map[ch] ?: Pal.CLEAR } }
            return s
        }
    }
}
