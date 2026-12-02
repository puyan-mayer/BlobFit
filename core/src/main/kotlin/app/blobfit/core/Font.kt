package app.blobfit.core

/**
 * A tiny hand made 5px tall pixel font (uppercase only, lowercase is mapped to uppercase).
 * Our own glyphs, free to use under the project license.
 */
object Font {
    const val H = 5
    const val UP = '↑'
    const val DOWN = '↓'
    const val LEFT = '←'
    const val RIGHT = '→'
    const val HEART = '♥'
    const val HEART_EMPTY = '♡'
    const val STAR_EMPTY = '☆'
    const val STAR = '★'
    const val DOT = '•'

    private val glyphs = HashMap<Char, Array<String>>()

    private fun g(c: Char, vararg rows: String) { glyphs[c] = arrayOf(*rows) }

    init {
        g('A', ".#.", "#.#", "###", "#.#", "#.#")
        g('B', "##.", "#.#", "###", "#.#", "###")
        g('C', ".##", "#..", "#..", "#..", ".##")
        g('D', "##.", "#.#", "#.#", "#.#", "##.")
        g('E', "###", "#..", "##.", "#..", "###")
        g('F', "###", "#..", "##.", "#..", "#..")
        g('G', ".##", "#..", "#.#", "#.#", ".##")
        g('H', "#.#", "#.#", "###", "#.#", "#.#")
        g('I', "###", ".#.", ".#.", ".#.", "###")
        g('J', "..#", "..#", "..#", "#.#", ".#.")
        g('K', "#.#", "#.#", "##.", "#.#", "#.#")
        g('L', "#..", "#..", "#..", "#..", "###")
        g('M', "#...#", "##.##", "#.#.#", "#...#", "#...#")
        g('N', "#..#", "##.#", "#.##", "#..#", "#..#")
        g('O', ".#.", "#.#", "#.#", "#.#", ".#.")
        g('P', "##.", "#.#", "##.", "#..", "#..")
        g('Q', ".#.", "#.#", "#.#", "##.", ".##")
        g('R', "##.", "#.#", "##.", "#.#", "#.#")
        g('S', ".##", "#..", ".#.", "..#", "##.")
        g('T', "###", ".#.", ".#.", ".#.", ".#.")
        g('U', "#.#", "#.#", "#.#", "#.#", "###")
        g('V', "#.#", "#.#", "#.#", "#.#", ".#.")
        g('W', "#...#", "#...#", "#.#.#", "##.##", "#...#")
        g('X', "#.#", "#.#", ".#.", "#.#", "#.#")
        g('Y', "#.#", "#.#", ".#.", ".#.", ".#.")
        g('Z', "###", "..#", ".#.", "#..", "###")
        g('0', "###", "#.#", "#.#", "#.#", "###")
        g('1', ".#.", "##.", ".#.", ".#.", "###")
        g('2', "##.", "..#", ".#.", "#..", "###")
        g('3', "##.", "..#", ".#.", "..#", "##.")
        g('4', "#.#", "#.#", "###", "..#", "..#")
        g('5', "###", "#..", "###", "..#", "###")
        g('6', ".##", "#..", "###", "#.#", "###")
        g('7', "###", "..#", ".#.", ".#.", ".#.")
        g('8', "###", "#.#", ".#.", "#.#", "###")
        g('9', "###", "#.#", "###", "..#", "##.")
        g(' ', "..", "..", "..", "..", "..")
        g('.', ".", ".", ".", ".", "#")
        g(',', "..", "..", "..", ".#", "#.")
        g(':', ".", "#", ".", "#", ".")
        g(';', "..", ".#", "..", ".#", "#.")
        g('!', "#", "#", "#", ".", "#")
        g('?', "##.", "..#", ".#.", "...", ".#.")
        g('-', "...", "...", "###", "...", "...")
        g('+', "...", ".#.", "###", ".#.", "...")
        g('=', "...", "###", "...", "###", "...")
        g('/', "..#", "..#", ".#.", "#..", "#..")
        g('*', "...", "#.#", ".#.", "#.#", "...")
        g('#', "#.#", "###", "#.#", "###", "#.#")
        g('(', ".#", "#.", "#.", "#.", ".#")
        g(')', "#.", ".#", ".#", ".#", "#.")
        g('\'', "#", "#", ".", ".", ".")
        g('"', "#.#", "#.#", "...", "...", "...")
        g('%', "#.#", "..#", ".#.", "#..", "#.#")
        g('<', "..#", ".#.", "#..", ".#.", "..#")
        g('>', "#..", ".#.", "..#", ".#.", "#..")
        g('_', "...", "...", "...", "...", "###")
        g('&', ".#.", "#.#", ".#.", "#.#", ".##")
        g('@', ".###.", "#...#", "#.###", "#.##.", ".##..")
        g(UP, ".#.", "###", ".#.", ".#.", ".#.")
        g(DOWN, ".#.", ".#.", ".#.", "###", ".#.")
        g(LEFT, "..#..", ".#...", "#####", ".#...", "..#..")
        g(RIGHT, "..#..", "...#.", "#####", "...#.", "..#..")
        g(HEART, ".....", "##.##", "#####", ".###.", "..#..")
        g(STAR, "..#..", "#####", ".###.", ".#.#.", ".....")
        g(HEART_EMPTY, ".....", "##.##", "#.#.#", ".#.#.", "..#..")
        g(STAR_EMPTY, "..#..", "##.##", ".#.#.", ".#.#.", ".....")
        g(DOT, "...", ".#.", "###", ".#.", "...")
    }

    /** Umlauts are the base letter with two dots one row above the cap line, so Ä never reads as X. */
    private val umlauts = mapOf('Ä' to 'A', 'Ö' to 'O', 'Ü' to 'U')

    fun glyph(c: Char): Array<String> = c.uppercaseChar().let { u -> glyphs[umlauts[u] ?: u] } ?: glyphs['?']!!

    private fun norm(s: String) = if (s.indexOf('ß') >= 0) s.replace("ß", "SS") else s

    fun width(str: String, scale: Int = 1): Int {
        val s = norm(str)
        if (s.isEmpty()) return 0
        var w = 0
        for (c in s) w += glyph(c)[0].length + 1
        return (w - 1) * scale
    }

    fun draw(fb: Fb, str: String, x: Int, y: Int, c: Int, scale: Int = 1): Int {
        val s = norm(str)
        var cx = x
        for (ch in s) {
            val g = glyph(ch)
            if (ch.uppercaseChar() in umlauts) for (col in listOf(0, g[0].length - 1)) {
                if (scale == 1) fb.set(cx + col, y - 2, c) else fb.fill(cx + col * scale, y - 2 * scale, scale, scale, c)
            }
            for (row in 0 until H) for (col in g[row].indices) {
                if (g[row][col] == '#') {
                    if (scale == 1) fb.set(cx + col, y + row, c) else fb.fill(cx + col * scale, y + row * scale, scale, scale, c)
                }
            }
            cx += (g[0].length + 1) * scale
        }
        return cx
    }

    /** Draws text with a 1px drop shadow. */
    fun drawShadow(fb: Fb, s: String, x: Int, y: Int, c: Int, scale: Int = 1, shadow: Int = Pal.BLACK) {
        draw(fb, s, x + scale.coerceAtMost(1), y + scale.coerceAtMost(1), shadow, scale)
        draw(fb, s, x, y, c, scale)
    }

    fun center(fb: Fb, s: String, y: Int, c: Int, scale: Int = 1, cx: Int = fb.w / 2) =
        draw(fb, s, cx - width(s, scale) / 2, y, c, scale)

    fun centerShadow(fb: Fb, s: String, y: Int, c: Int, scale: Int = 1, cx: Int = fb.w / 2) =
        drawShadow(fb, s, cx - width(s, scale) / 2, y, c, scale)

    /** Cuts [s] so it fits into [maxW] pixels, adding "." when cut. */
    fun fit(s: String, maxW: Int): String {
        if (width(s) <= maxW) return s
        var t = s
        while (t.isNotEmpty() && width("$t.") > maxW) t = t.dropLast(1)
        return "$t."
    }

    /** Word wraps text into lines that fit [maxW]. */
    fun wrap(s: String, maxW: Int): List<String> {
        val out = ArrayList<String>()
        var line = ""
        for (word in s.split(' ')) {
            val cand = if (line.isEmpty()) word else "$line $word"
            if (width(cand) <= maxW) line = cand else { if (line.isNotEmpty()) out += line; line = word }
        }
        if (line.isNotEmpty()) out += line
        return out
    }
}
