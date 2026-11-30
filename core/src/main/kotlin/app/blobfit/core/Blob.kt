package app.blobfit.core

/** Body levels: 0 weak, 1 normal, 2 strong. */
data class Look(val arms: Int = 1, val shape: Int = 1, val legs: Int = 1)

enum class Arms { DOWN, UP, OUT, BENT, CHEST, FLEX }
enum class Item { NONE, BAR, DB, KB }
enum class Face { NORMAL, BLINK, HAPPY, SLEEPY, EFFORT, SLEEP }

data class Pose(
    val arms: Arms = Arms.DOWN,
    val item: Item = Item.NONE,
    val dy: Int = 0,
    val squash: Int = 0,
    val walk: Int = 0,
    val dx: Int = 0,
    val face: Face = Face.NORMAL,
    val sweat: Boolean = false,
    /** How heavy the held item looks: 0 empty bar up to 5 bending bar. */
    val load: Int = 2,
)

/**
 * Code generated placeholder sprites for the blob, built from layered parts on a 32x32 grid.
 * Real art can later replace this with a sprite sheet of the same layout.
 */
object Blob {
    const val SIZE = 32
    private val cache = HashMap<Any, Sprite>()

    fun sprite(look: Look, pose: Pose): Sprite = cache.getOrPut(look to pose) { build(look, pose) }

    private class BodyShape(val cx: Float, val cy: Float, val rx: Float, val ry: Float, val shape: Int) {
        fun inside(x: Float, y: Float): Boolean {
            val dx = (x - cx) / rx
            val dy = (y - cy) / ry
            return when (shape) {
                0 -> { // droopy pear: wider at the bottom
                    val widen = 1f + 0.3f * dy
                    (dx / widen) * (dx / widen) + dy * dy <= 1f
                }
                2 -> { // V-mochi: wide shoulders, narrower base
                    val widen = 1f - 0.28f * dy
                    (dx / widen) * (dx / widen) + dy * dy <= 1f
                }
                else -> dx * dx + dy * dy <= 1f
            }
        }
    }

    /** Extra room around the 32x32 body so big plates fit: PAD on the sides and on top. */
    const val PAD = 12

    private fun build(look: Look, p: Pose): Sprite {
        val (body, hands) = buildBody(look, p)
        if (p.item == Item.NONE) return body
        val out = Sprite(SIZE + 2 * PAD, SIZE + PAD)
        for (y in 0 until SIZE) for (x in 0 until SIZE) out[x + PAD, y + PAD] = body[x, y]
        drawItem(out, p.item, p.load, intArrayOf(hands[0] + PAD, hands[1] + PAD, hands[2] + PAD))
        return out
    }

    private fun buildBody(look: Look, p: Pose): Pair<Sprite, IntArray> {
        val out = Sprite(SIZE, SIZE)
        val legH = intArrayOf(2, 4, 5)[look.legs]
        val ground = 31
        // Body size from shape level.
        val baseRx = floatArrayOf(10.5f, 9.5f, 10.5f)[look.shape]
        val baseRy = floatArrayOf(8.5f, 9.5f, 10f)[look.shape]
        val rx = baseRx + p.squash * 0.7f
        val ry = baseRy - p.squash * 0.8f
        val bottom = ground - legH + 2 + (if (p.squash > 0) 1 else 0)
        val cy = bottom - ry + p.dy.coerceAtLeast(0) * 0f
        val cx = 16f + p.dx
        val body = BodyShape(cx, cy + (if (look.shape == 0) 1f else 0f), rx, ry, look.shape)

        // Legs layer.
        val legs = Sprite(SIZE, SIZE)
        val legW = intArrayOf(3, 3, 5)[look.legs]
        val gap = intArrayOf(3, 3, 2)[look.legs]
        val lx = (cx - gap / 2f - legW).toInt()
        val rxLeg = (cx + gap / 2f + (if (gap % 2 == 1) 1 else 0)).toInt()
        val legTop = ground - legH - 1
        val lh1 = legH + 1 - (if (p.walk > 0) 1 else 0)
        val lh2 = legH + 1 - (if (p.walk < 0) 1 else 0)
        legs.fill(lx, ground - lh1 + 1, legW, lh1, Pal.WHITE)
        legs.fill(rxLeg, ground - lh2 + 1, legW, lh2, Pal.WHITE)
        if (look.legs == 2) { // stompers get a darker sole
            legs.fill(lx - 1, ground, legW + 1, 1, Pal.SHADE)
            legs.fill(rxLeg, ground, legW + 1, 1, Pal.SHADE)
        }
        if (legTop < 0) Unit
        composite(out, legs.outline())

        // Body layer with soft shading on the lower right.
        val bodyS = Sprite(SIZE, SIZE)
        for (y in 0 until SIZE) for (x in 0 until SIZE) {
            val fx = x + 0.5f; val fy = y + 0.5f
            if (body.inside(fx, fy)) {
                bodyS[x, y] = if (!body.inside(fx + 1.6f, fy + 1.6f)) Pal.SHADE else Pal.WHITE
            }
        }
        // Little highlight.
        bodyS[(cx - rx * 0.5f).toInt(), (cy - ry * 0.55f).toInt()].let { }
        composite(out, bodyS.outline())

        // Face.
        val ex = cx.toInt()
        val ey = (cy - ry * 0.15f).toInt() + (if (look.shape == 0) 2 else 0)
        val eyeDx = intArrayOf(4, 4, 4)[look.shape]
        drawFace(out, ex, ey, eyeDx, p.face, look.shape)

        // Arms layer, drawn on top with its own outline.
        val arms = Sprite(SIZE, SIZE)
        val shoulderY = (cy + ry * 0.2f).toInt()
        val leftX = (cx - rx).toInt() + 1
        val rightX = (cx + rx).toInt() - 1
        val hands = drawArms(arms, look.arms, p.arms, leftX, rightX, shoulderY, cx.toInt())
        composite(out, arms.outline())

        if (p.sweat) {
            val sx = (cx + rx * 0.6f).toInt() + 2
            val sy = (cy - ry).toInt() + 1
            out[sx, sy] = Pal.WHITE; out[sx, sy + 1] = 0xFF8EC9F0.toInt(); out[sx - 1, sy + 2] = 0xFF8EC9F0.toInt()
            out[sx, sy + 2] = 0xFF8EC9F0.toInt(); out[sx + 1, sy + 2] = 0xFF8EC9F0.toInt(); out[sx, sy + 3] = 0xFF8EC9F0.toInt()
        }
        return out to hands
    }

    private fun composite(dst: Sprite, src: Sprite) {
        for (i in src.px.indices) if (src.px[i] != Pal.CLEAR) dst.px[i] = src.px[i]
    }

    private fun drawFace(s: Sprite, cx: Int, ey: Int, dx: Int, face: Face, shape: Int) {
        val l = cx - dx
        val r = cx + dx - 1
        val k = Pal.BLACK
        when (face) {
            Face.NORMAL -> {
                s.fill(l - 1, ey, 2, 2, k); s.fill(r, ey, 2, 2, k)
                s[l - 1, ey] = Pal.WHITE.let { k }
            }
            Face.BLINK, Face.SLEEPY -> { s.fill(l - 1, ey + 1, 2, 1, k); s.fill(r, ey + 1, 2, 1, k) }
            Face.SLEEP -> { s.fill(l - 2, ey + 1, 3, 1, k); s.fill(r, ey + 1, 3, 1, k) }
            Face.HAPPY -> {
                s[l - 1, ey + 1] = k; s[l, ey] = k; s[l + 1, ey + 1] = k
                s[r - 1, ey + 1] = k; s[r, ey] = k; s[r + 1, ey + 1] = k
            }
            Face.EFFORT -> {
                s[l - 1, ey] = k; s[l, ey + 1] = k; s[l - 1, ey + 2] = k
                s[r + 1, ey] = k; s[r, ey + 1] = k; s[r + 1, ey + 2] = k
            }
        }
        // Cheeks.
        s.fill(l - 3, ey + 2, 2, 1, Pal.PINK)
        s.fill(r + 2, ey + 2, 2, 1, Pal.PINK)
        // Mouth.
        val my = ey + 2
        when (face) {
            Face.EFFORT -> { s.fill(cx - 1, my, 2, 2, k) }
            Face.HAPPY -> { s[cx - 1, my] = k; s[cx, my + 1] = k; s[cx - 2, my - 0] = Pal.CLEAR.let { s[cx - 2, my] } ; s[cx + 1, my] = k }
            Face.SLEEP, Face.SLEEPY -> s.fill(cx - 1, my + 1, 2, 1, k)
            else -> { s[cx - 1, my] = k; s[cx, my] = k }
        }
        if (shape == 0 && face == Face.NORMAL) Unit
    }

    /** Draws both arms and returns the hand positions (left x, right x, y). */
    private fun drawArms(s: Sprite, lvl: Int, arms: Arms, lx: Int, rx: Int, sy: Int, cx: Int): IntArray {
        val t = intArrayOf(2, 3, 3)[lvl]
        val len = intArrayOf(2, 5, 6)[lvl]
        val c = Pal.WHITE
        fun bump(x: Int, y: Int) { if (lvl == 2) s.fill(x, y, 2, 2, c) }
        when (arms) {
            Arms.DOWN -> {
                s.fill(lx - t, sy, t, len, c); s.fill(rx + 1, sy, t, len, c)
                if (lvl == 2) { s.fill(lx - t - 1, sy + 1, 1, 3, c); s.fill(rx + 1 + t, sy + 1, 1, 3, c) }
                return intArrayOf(lx - t / 2 - 1, rx + 1 + t / 2, sy + len - 1)
            }
            Arms.OUT -> {
                s.fill(lx - len - 1, sy - 1, len + 1, t, c); s.fill(rx + 1, sy - 1, len + 1, t, c)
                bump(lx - 4, sy - 2); bump(rx + 3, sy - 2)
                return intArrayOf(lx - len - 1, rx + len + 1, sy - 1 + t / 2)
            }
            Arms.UP -> {
                val top = sy - len - 3
                s.fill(lx - t, top, t, len + 3, c); s.fill(rx + 1, top, t, len + 3, c)
                bump(lx - t - 1, top + 3); bump(rx + t, top + 3)
                return intArrayOf(lx - t / 2 - 1, rx + 1 + t / 2, top)
            }
            Arms.CHEST -> {
                val top = sy
                s.fill(lx - t, top, t, 4, c); s.fill(rx + 1, top, t, 4, c)
                return intArrayOf(lx - t / 2 - 1, rx + 1 + t / 2, top)
            }
            Arms.BENT -> {
                // Upper arm down, forearm folded up in front of the body.
                s.fill(lx - t, sy, t, 3, c); s.fill(rx + 1, sy, t, 3, c)
                s.fill(lx - t + 1, sy - 2, t, 3, c); s.fill(rx, sy - 2, t, 3, c)
                bump(lx - t - 1, sy); bump(rx + t, sy)
                return intArrayOf(lx - t / 2, rx + t / 2, sy - 2)
            }
            Arms.FLEX -> {
                // Upper arm out, forearm up, with a bicep bump on strong blobs.
                val up = len - 1
                s.fill(lx - up - 1, sy - 1, up + 1, t, c); s.fill(rx + 1, sy - 1, up + 1, t, c)
                s.fill(lx - up - 1, sy - 1 - up, t, up + 1, c); s.fill(rx + up + 1 - t + 1, sy - 1 - up, t, up + 1, c)
                if (lvl >= 1) { s.fill(lx - up + 1, sy - 3, 2, 2, c); s.fill(rx + up - 2, sy - 3, 2, 2, c) }
                return intArrayOf(lx - up, rx + up, sy - 1 - up)
            }
        }
    }

    /** Plate sizes (half height) from the inside out, per load level. */
    private val barPlates = arrayOf(intArrayOf(), intArrayOf(2), intArrayOf(3), intArrayOf(4, 2), intArrayOf(5, 4, 2), intArrayOf(6, 5, 4, 2))
    private val plateColors = intArrayOf(Pal.BROWN, Pal.DARK_GREEN, Pal.BROWN, Pal.GOLD)

    private fun drawItem(s: Sprite, item: Item, load: Int, hands: IntArray) {
        val (l, r, y) = Triple(hands[0], hands[1], hands[2])
        val lv = load.coerceIn(0, 5)
        when (item) {
            Item.NONE -> {}
            Item.BAR -> {
                val plates = barPlates[lv]
                val shape = HashMap<Pair<Int, Int>, Int>()
                // A very heavy bar bends: it slopes down from the hands to the sleeves,
                // and the whole plate stack hangs there, upright and centered on the bar.
                val gap = if (lv == 5) 6 else 3
                val drop = if (lv == 5) 3 else 0
                val reach = gap + plates.size * 2 + 1
                fun off(d: Int) = if (d >= gap) drop else d * drop / gap
                for (x in l - reach..r + reach) {
                    val d = when { x < l -> l - x; x > r -> x - r; else -> 0 }
                    shape[x to y + off(d)] = Pal.SHADE
                }
                plates.forEachIndexed { i, h ->
                    val c = plateColors[i]
                    for (d in listOf(gap + i * 2, gap + 1 + i * 2)) {
                        for (yy in y - h..y + h) { shape[(l - d) to (yy + drop)] = c; shape[(r + d) to (yy + drop)] = c }
                    }
                }
                stamp(s, shape)
            }
            Item.DB -> for (hx in listOf(l, r)) {
                val shape = HashMap<Pair<Int, Int>, Int>()
                val h = intArrayOf(0, 1, 2, 2, 3, 4)[lv]
                val thick = intArrayOf(1, 2, 2, 3, 3, 3)[lv]
                for (x in hx - 1..hx + 1) shape[x to y] = Pal.SHADE
                for (k in 0 until thick) for (yy in y - h..y + h) {
                    shape[(hx - 2 - k) to yy] = Pal.BROWN; shape[(hx + 2 + k) to yy] = Pal.BROWN
                }
                stamp(s, shape)
            }
            Item.KB -> {
                val mx = (l + r) / 2
                val w = intArrayOf(3, 5, 7, 7, 9, 11)[lv]
                val h = intArrayOf(3, 4, 6, 7, 8, 9)[lv]
                s.fill(mx - w / 2 - 1, y + 1, w + 2, h, Pal.BLACK)
                s.fill(mx - w / 2, y + 2, w, h - 2, Pal.BROWN)
                s[mx - 1, y] = Pal.BLACK; s[mx + 1, y] = Pal.BLACK
            }
        }
    }

    /** Load level 0 to 5 for a weight in hundredths of a kg, scaled for the kind of item. */
    fun loadFor(item: Item, weight: Int): Int {
        val kg = weight / 100.0
        val steps = when (item) {
            Item.DB -> doubleArrayOf(6.0, 12.0, 20.0, 32.0)
            Item.KB -> doubleArrayOf(8.0, 16.0, 24.0, 32.0)
            else -> doubleArrayOf(20.0, 40.0, 60.0, 100.0)
        }
        if (kg <= 0.0) return 0
        return 1 + steps.count { kg >= it }
    }

    /** Draws pixels with a 1px black outline around them. */
    private fun stamp(s: Sprite, shape: Map<Pair<Int, Int>, Int>) {
        for ((p, _) in shape) for ((dx, dy) in listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)) {
            val q = (p.first + dx) to (p.second + dy)
            if (q !in shape) s[q.first, q.second] = Pal.BLACK
        }
        for ((p, c) in shape) s[p.first, p.second] = c
    }

    /** Animation frames for an exercise movement pattern. */
    fun frames(pattern: Pattern, equip: Equip, weight: Int = -1): List<Pose> {
        val base = framesFor(pattern, equip)
        // A pull-up bar never carries plates.
        if (equip == Equip.BODYWEIGHT) return base.map { it.copy(load = 0) }
        if (weight < 0) return base
        return base.map { p ->
            if (p.item == Item.NONE) p
            else {
                val lv = loadFor(p.item, weight)
                p.copy(load = lv, sweat = p.sweat || (lv == 5 && p.face == Face.EFFORT))
            }
        }
    }

    private fun framesFor(pattern: Pattern, equip: Equip): List<Pose> {
        val held = when (equip) {
            Equip.BARBELL -> Item.BAR
            Equip.DUMBBELL -> Item.DB
            Equip.KETTLEBELL -> Item.KB
            else -> Item.NONE
        }
        val hand = if (held == Item.NONE && equip != Equip.BODYWEIGHT) Item.BAR else held
        return when (pattern) {
            Pattern.PRESS -> listOf(Pose(Arms.CHEST, hand), Pose(Arms.UP, hand, face = Face.EFFORT))
            Pattern.PULL -> listOf(Pose(Arms.UP, if (equip == Equip.BODYWEIGHT) Item.BAR else hand), Pose(Arms.CHEST, if (equip == Equip.BODYWEIGHT) Item.BAR else hand, dy = -1, face = Face.EFFORT))
            Pattern.SQUAT -> listOf(Pose(Arms.CHEST, hand), Pose(Arms.CHEST, hand, squash = 2, face = Face.EFFORT))
            Pattern.HINGE -> listOf(Pose(Arms.DOWN, hand), Pose(Arms.DOWN, hand, squash = 1, dx = 1, face = Face.EFFORT))
            Pattern.CURL -> listOf(Pose(Arms.DOWN, if (held == Item.NONE) Item.NONE else held), Pose(Arms.BENT, if (held == Item.NONE) Item.NONE else held, face = Face.EFFORT))
            Pattern.ROW -> listOf(Pose(Arms.OUT, held), Pose(Arms.BENT, held, face = Face.EFFORT))
            Pattern.RAISE -> listOf(Pose(Arms.DOWN, held), Pose(Arms.OUT, held, face = Face.EFFORT))
            Pattern.CORE -> listOf(Pose(Arms.CHEST), Pose(Arms.CHEST, squash = 2, face = Face.EFFORT))
            Pattern.CARRY -> listOf(Pose(Arms.DOWN, Item.DB, walk = 1), Pose(Arms.DOWN, Item.DB, walk = -1, face = Face.EFFORT))
            Pattern.CARDIO -> listOf(Pose(Arms.BENT, walk = 1, sweat = true), Pose(Arms.BENT, walk = -1, dy = -1, face = Face.EFFORT, sweat = true))
        }
    }

    // ---- egg ----
    fun egg(crack: Int): Sprite = cache.getOrPut("egg$crack") {
        val s = Sprite(SIZE, SIZE)
        for (y in 0 until SIZE) for (x in 0 until SIZE) {
            val dx = (x + 0.5f - 16f) / 9f
            val yy = y + 0.5f - 20f
            val dy = yy / (if (yy < 0) 12f else 10f)
            if (dx * dx + dy * dy <= 1f) {
                val sh = run {
                    val dx2 = (x + 2.1f - 16f) / 9f; val yy2 = y + 2.1f - 20f
                    val dy2 = yy2 / (if (yy2 < 0) 12f else 10f)
                    dx2 * dx2 + dy2 * dy2 > 1f
                }
                s[x, y] = if (sh) Pal.SHADE else Pal.WHITE
            }
        }
        // Spots.
        for ((x, y) in listOf(12 to 14, 13 to 14, 12 to 15, 19 to 18, 20 to 18, 20 to 19, 14 to 24, 15 to 24)) s[x, y] = Pal.SOFT_GREEN
        val o = s.outline()
        if (crack >= 1) for ((x, y) in listOf(9 to 19, 10 to 18, 11 to 19, 12 to 18, 13 to 19, 14 to 18)) o[x, y] = Pal.BLACK
        if (crack >= 2) for ((x, y) in listOf(15 to 19, 16 to 18, 17 to 19, 18 to 18, 19 to 19, 20 to 18, 21 to 19, 22 to 18)) o[x, y] = Pal.BLACK
        o
    }

    /** Small 9x7 equipment badge. */
    fun badge(equip: Equip): Sprite = cache.getOrPut("badge$equip") {
        val k = Pal.BLACK
        val rows = when (equip) {
            Equip.BARBELL -> listOf(".........", "#.......#", "##.....##", "#########", "##.....##", "#.......#", ".........")
            Equip.DUMBBELL -> listOf(".........", ".##...##.", ".##...##.", ".#######.", ".##...##.", ".##...##.", ".........")
            Equip.KETTLEBELL -> listOf("...###...", "..#...#..", "..#####..", ".#######.", ".#######.", ".#######.", "..#####..")
            Equip.MACHINE -> listOf("#######..", "#.....#..", "#.###.#..", "#.###.#..", "#.....###", "#.......#", "#########")
            Equip.CABLE -> listOf("#########", "....#....", "....#....", "....#....", "...###...", "..#...#..", "...###...")
            Equip.BODYWEIGHT -> listOf("...##....", "...##....", ".######..", "...##....", "...##....", "..#..#...", ".#....#..")
        }
        Sprite.parse(rows, mapOf('#' to k)).let { inner ->
            val s = Sprite(11, 9)
            s.fill(1, 0, 9, 9, Pal.GOLD); s.fill(0, 1, 11, 7, Pal.GOLD)
            for (y in 0 until 7) for (x in 0 until 9) if (inner[x, y] != Pal.CLEAR) s[x + 1, y + 1] = k
            s
        }
    }
}
