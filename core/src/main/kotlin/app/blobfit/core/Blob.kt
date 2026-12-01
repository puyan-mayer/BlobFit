package app.blobfit.core

/** Body levels: 0 weak, 1 normal, 2 strong. */
data class Look(val arms: Int = 1, val shape: Int = 1, val legs: Int = 1)

enum class Arms { DOWN, UP, OUT, BENT, CHEST, FLEX, HALF, LOW, HANG, TILT, NUP, NCHEST, NBENT }
enum class Item { NONE, BAR, DB, DB1, KB }
enum class Face { NORMAL, BLINK, HAPPY, SLEEPY, EFFORT, SLEEP, LOOK, WOW, YAWN, CONTENT }
enum class Base { STAND, SEAT, KNEEL, LIE }
enum class LifeStage { BABY, KID, TEEN, ADULT }
enum class GlowPart { ARMS, LEGS, POSTURE }

/** Silhouette deltas per evolution form: rx, ry, widen factor, extra leg width. Teen gets half, adult the full delta. */
enum class BodyForm(val drx: Float, val dry: Float, val k: Float, val lw: Int) {
    MOCHI(0f, 0f, 0f, 0), BULWARK(1.5f, -0.5f, -0.22f, 0), ARROW(-0.5f, 1.2f, -0.3f, 0), SPROUT(1.0f, -1.0f, 0.22f, 1),
    BREEZE(-1.5f, 0.3f, 0f, 0), GOLDEN(0f, 0f, 0f, 0), OWL(0.5f, -0.3f, 0.05f, 0), BIRD(-0.5f, 0f, 0f, 0),
    ELDER(0.5f, 0f, 0.1f, 0), UNKNOWN(0f, 0f, 0f, 0),
}

data class Pose(
    val arms: Arms = Arms.DOWN,
    val item: Item = Item.NONE,
    val dy: Int = 0,
    val squash: Int = 0,
    val walk: Int = 0,
    val dx: Int = 0,
    val face: Face = Face.NORMAL,
    /** Sweat drop position 0 (none) to 3, sliding down 2 px per step. */
    val sweat: Int = 0,
    /** Total barbell weight in kg; also sizes dumbbells and kettlebells. */
    val kg: Int = 60,
    /** Extra end droop for one frame (whip). */
    val lag: Int = 0,
    /** Right arm, when it differs from the left one. */
    val armsR: Arms? = null,
    val look: Int = 0,
    val stage: LifeStage = LifeStage.TEEN,
    val form: BodyForm = BodyForm.MOCHI,
    val base: Base = Base.STAND,
    val kick: Int = 0,
    val slouch: Int = 0,
    val eyeDy: Int = 0,
    val glow: GlowPart? = null,
    val glowPhase: Int = 0,
)

/**
 * Code generated blob sprites, a 1:1 port of the animation spec's reference renderer (tools/gfx.py).
 * The 32x32 body cell sits at (OX, OY) inside a 48x40 cell, so bars and plates can stick out.
 */
object Blob {
    const val SIZE = 32
    const val OX = 8
    const val OY = 8
    const val CW = 48
    const val CH = 40
    const val SKY = 0xFF8EC9F0.toInt()
    private val cache = HashMap<Any, Sprite>()

    /** Head anchor of the last built sprite per key: top of the body in cell coordinates. */
    private val anchors = HashMap<Any, Int>()

    fun sprite(look: Look, pose: Pose): Sprite = cache.getOrPut(look to pose) { build(look, pose) }
    fun headTop(look: Look, pose: Pose): Int { sprite(look, pose); return anchors[look to pose] ?: 12 }

    private fun inside(cx: Float, cy: Float, rx: Float, ry: Float, shape: Int, x: Float, y: Float, k: Float): Boolean {
        val dx = (x - cx) / rx
        val dy = (y - cy) / ry
        val widen = 1f + ((when (shape) { 0 -> 0.3f; 2 -> -0.28f; else -> 0f }) + k) * dy
        return (dx / widen) * (dx / widen) + dy * dy <= 1f
    }

    private class Rect(val x: Int, val y: Int, val w: Int, val h: Int)
    private class Side(val left: List<Rect>, val right: List<Rect>, val hl: Pair<Int, Int>, val hr: Pair<Int, Int>)

    private fun armRects(lvl: Int, kind: Arms, lx: Int, rx: Int, sy: Int, btop: Int? = null): Side {
        val t = intArrayOf(2, 3, 3)[lvl]
        val ln = intArrayOf(2, 5, 6)[lvl]
        val up = ln - 1
        val topUp = sy - ln - 3
        val halfTop = sy - ln / 2 - 2
        fun r(x: Int, y: Int, w: Int, h: Int) = Rect(x, y, w, h)
        val s2 = lvl == 2
        return when (kind) {
            Arms.DOWN -> Side(listOf(r(lx - t, sy, t, ln)) + (if (s2) listOf(r(lx - t - 1, sy + 1, 1, 3)) else emptyList()),
                listOf(r(rx + 1, sy, t, ln)) + (if (s2) listOf(r(rx + 1 + t, sy + 1, 1, 3)) else emptyList()),
                (lx - t / 2 - 1) to (sy + ln - 1), (rx + 1 + t / 2) to (sy + ln - 1))
            Arms.HANG -> Side(listOf(r(lx - t, sy + 1, t, ln)), listOf(r(rx + 1, sy + 1, t, ln)),
                (lx - t / 2 - 1) to (sy + ln), (rx + 1 + t / 2) to (sy + ln))
            Arms.OUT -> Side(listOf(r(lx - ln - 1, sy - 1, ln + 1, t)) + (if (s2) listOf(r(lx - 4, sy - 2, 2, 2)) else emptyList()),
                listOf(r(rx + 1, sy - 1, ln + 1, t)) + (if (s2) listOf(r(rx + 3, sy - 2, 2, 2)) else emptyList()),
                (lx - ln - 1) to (sy - 1 + t / 2), (rx + ln + 1) to (sy - 1 + t / 2))
            Arms.LOW -> Side(listOf(r(lx - t - 1, sy, t, 2), r(lx - t - 2, sy + 2, t, 2)),
                listOf(r(rx + 2, sy, t, 2), r(rx + 3, sy + 2, t, 2)),
                (lx - t - 2 + t / 2) to (sy + 3), (rx + 3 + t / 2) to (sy + 3))
            Arms.UP -> Side(listOf(r(lx - t, topUp, t, ln + 3)) + (if (s2) listOf(r(lx - t - 1, topUp + 3, 2, 2)) else emptyList()),
                listOf(r(rx + 1, topUp, t, ln + 3)) + (if (s2) listOf(r(rx + t, topUp + 3, 2, 2)) else emptyList()),
                (lx - t / 2 - 1) to topUp, (rx + 1 + t / 2) to topUp)
            Arms.TILT -> Side(listOf(r(lx - t - 1, topUp + 1, t, ln + 2)), listOf(r(rx + 2, topUp + 1, t, ln + 2)),
                (lx - t / 2 - 2) to (topUp + 1), (rx + 2 + t / 2) to (topUp + 1))
            Arms.HALF -> Side(listOf(r(lx - t, halfTop, t, sy - halfTop + 2)), listOf(r(rx + 1, halfTop, t, sy - halfTop + 2)),
                (lx - t / 2 - 1) to halfTop, (rx + 1 + t / 2) to halfTop)
            Arms.CHEST -> Side(listOf(r(lx - t, sy, t, 4)), listOf(r(rx + 1, sy, t, 4)),
                (lx - t / 2 - 1) to (sy + 2), (rx + 1 + t / 2) to (sy + 2))
            Arms.BENT -> Side(listOf(r(lx - t, sy, t, 3), r(lx - t + 1, sy - 2, t, 3)) + (if (s2) listOf(r(lx - t - 1, sy, 2, 2)) else emptyList()),
                listOf(r(rx + 1, sy, t, 3), r(rx, sy - 2, t, 3)) + (if (s2) listOf(r(rx + t, sy, 2, 2)) else emptyList()),
                (lx - t / 2) to (sy - 2), (rx + t / 2) to (sy - 2))
            Arms.FLEX -> Side(listOf(r(lx - up - 1, sy - 1, up + 1, t), r(lx - up - 1, sy - 1 - up, t, up + 1)) + (if (lvl >= 1) listOf(r(lx - up + 1, sy - 3, 2, 2)) else emptyList()),
                listOf(r(rx + 1, sy - 1, up + 1, t), r(rx + up + 1 - t + 1, sy - 1 - up, t, up + 1)) + (if (lvl >= 1) listOf(r(rx + up - 2, sy - 3, 2, 2)) else emptyList()),
                (lx - up) to (sy - 1 - up), (rx + up) to (sy - 1 - up))
            // Narrow grip: hands about 4 px from the center line (chin-up, close grip pulldown and bench).
            Arms.NUP -> {
                val m = (lx + rx) / 2; val bt = btop ?: (topUp + 3)
                Side(listOf(r(m - 4 - t + 1, bt - 5, t, 6), r(lx - t, sy, t, 2)), listOf(r(m + 4, bt - 5, t, 6), r(rx + 1, sy, t, 2)),
                    (m - 4 - t / 2) to (bt - 5), (m + 4 + t / 2) to (bt - 5))
            }
            Arms.NCHEST -> {
                val m = (lx + rx) / 2
                Side(listOf(r(lx - t, sy, t, 3), r(lx - t, sy + 2, m - 4 - (lx - t) + 1, t)), listOf(r(rx + 1, sy, t, 3), r(m + 4, sy + 2, rx + 1 + t - (m + 4), t)),
                    (m - 4) to (sy + 2 + t / 2), (m + 4) to (sy + 2 + t / 2))
            }
            Arms.NBENT -> {
                val m = (lx + rx) / 2
                Side(listOf(r(lx - t, sy, t, 4), r(lx - t, sy + 3, m - 4 - (lx - t) + 1, t), r(m - 4 - t + 1, sy + 1, t, 3)),
                    listOf(r(rx + 1, sy, t, 4), r(m + 4, sy + 3, rx + 1 + t - (m + 4), t), r(m + 4, sy + 1, t, 3)),
                    (m - 4 - t / 2 + 1) to (sy + 1), (m + 4 + t / 2) to (sy + 1))
            }
        }
    }

    // ---- barbell plates ----
    /** Plates per side, inner to outer, from the total barbell weight (20 kg bar). Values in tenths of a kg. */
    fun platesFor(kg: Int): List<Int> {
        var side = maxOf(0, (kg - 20) * 10 / 2)
        val out = ArrayList<Int>()
        for (w in intArrayOf(200, 100, 50)) while (side >= w && out.size < 4) { out += w; side -= w }
        if (side > 0 && out.size < 4) out += 25
        return out
    }

    private fun plate(w: Int) = when (w) { 200 -> 7 to Pal.BROWN; 100 -> 5 to Pal.DARK_GREEN; 50 -> 3 to Pal.GOLD; else -> 3 to Pal.SHADE }
    fun bendFor(kg: Int) = if (kg < 100) 0 else if (kg < 160) 1 else 2

    private fun drawBar(s: Sprite, l: Int, r: Int, y: Int, kg: Int, lag: Int) {
        val shape = HashMap<Pair<Int, Int>, Int>()
        val bend = bendFor(kg) + lag
        val plates = platesFor(kg)
        val sleeve = 2 + 2 * plates.size
        for (x in l - 1..r + 1) shape[x to y] = Pal.SHADE
        for (side in intArrayOf(-1, 1)) {
            val base = if (side < 0) l - 1 else r + 1
            for (i in 1..sleeve) {
                var d = 0
                if (bend >= 1 && i >= 2) d = 1
                if (bend >= 2 && i >= sleeve - 2) d = 2
                if (bend >= 3 && i >= sleeve - 1) d = 3
                shape[(base + side * i) to (y + d)] = Pal.SHADE
            }
            val cx = base + side
            for (yy in intArrayOf(y - 1, y + 1)) shape[cx to yy] = Pal.SHADE
            plates.forEachIndexed { k, w ->
                val (h, col) = plate(w)
                for (j in 0..1) {
                    val i = 2 + 2 * k + j
                    val x = base + side * i
                    val d = (if (bend >= 1) 1 else 0) + (if (bend >= 2 && i >= sleeve - 2) 1 else 0) + (if (bend >= 3 && i >= sleeve - 1) 1 else 0)
                    for (yy in y - h / 2..y + h / 2) shape[x to (yy + d)] = col
                }
            }
        }
        stamp(s, shape)
    }

    /** Draws pixels with a 1px black outline around them. */
    private fun stamp(s: Sprite, shape: Map<Pair<Int, Int>, Int>) {
        for ((p, _) in shape) for ((dx, dy) in listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)) {
            val q = (p.first + dx) to (p.second + dy)
            if (q !in shape) s[q.first, q.second] = Pal.BLACK
        }
        for ((p, c) in shape) s[p.first, p.second] = c
    }

    private fun drawFace(s: Sprite, cx: Int, ey: Int, dx: Int, face: Face, lookDx: Int) {
        val l = cx - dx
        val r = cx + dx - 1
        val k = Pal.BLACK
        when (face) {
            Face.NORMAL, Face.LOOK -> { s.fill(l - 1 + lookDx, ey, 2, 2, k); s.fill(r + lookDx, ey, 2, 2, k) }
            Face.BLINK, Face.SLEEPY -> { s.fill(l - 1, ey + 1, 2, 1, k); s.fill(r, ey + 1, 2, 1, k) }
            Face.SLEEP, Face.YAWN -> { s.fill(l - 2, ey + 1, 3, 1, k); s.fill(r, ey + 1, 3, 1, k) }
            Face.HAPPY, Face.CONTENT -> for ((x, y) in listOf(l - 1 to ey + 1, l to ey, l + 1 to ey + 1, r - 1 to ey + 1, r to ey, r + 1 to ey + 1)) s[x, y] = k
            Face.EFFORT -> for ((x, y) in listOf(l - 1 to ey, l to ey + 1, l - 1 to ey + 2, r + 1 to ey, r to ey + 1, r + 1 to ey + 2)) s[x, y] = k
            Face.WOW -> { s.fill(l - 1, ey - 1, 2, 3, k); s.fill(r, ey - 1, 2, 3, k) }
        }
        s.fill(l - 3, ey + 2, 2, 1, Pal.PINK)
        s.fill(r + 2, ey + 2, 2, 1, Pal.PINK)
        val my = ey + 2
        when (face) {
            Face.EFFORT -> s.fill(cx - 1, my, 2, 2, k)
            Face.HAPPY, Face.CONTENT -> { s[cx - 1, my] = k; s[cx, my + 1] = k; s[cx + 1, my] = k }
            Face.SLEEP, Face.SLEEPY -> s.fill(cx - 1, my + 1, 2, 1, k)
            Face.WOW -> s.fill(cx - 1, my + 1, 2, 2, k)
            Face.YAWN -> { s.fill(cx - 1, my, 3, 3, k); s[cx, my + 1] = Pal.PINK }
            else -> { s[cx - 1, my] = k; s[cx, my] = k }
        }
    }

    private fun comp(dst: Sprite, src: Sprite) {
        for (i in src.px.indices) if (src.px[i] != Pal.CLEAR) dst.px[i] = src.px[i]
    }

    private fun build(look0: Look, pose: Pose): Sprite {
        var la = look0.arms; val ls = look0.shape; var ll = look0.legs
        val armsL = pose.arms
        val armsR = pose.armsR ?: pose.arms
        val squash = pose.squash
        val form = pose.form
        var face = pose.face
        val out = Sprite(CW, CH)
        var legH = intArrayOf(2, 4, 5)[ll]
        val ground = 31
        var baseRx = floatArrayOf(10.5f, 9.5f, 10.5f)[ls]
        var baseRy = floatArrayOf(8.5f, 9.5f, 10f)[ls]
        var fk = form.k
        var flw = form.lw
        var eyeDx = 4
        when (pose.stage) {
            LifeStage.BABY -> { baseRx = 7f; baseRy = 6.5f; legH = 1; la = 0; ll = 0; fk = 0f; flw = 0; eyeDx = 3 }
            LifeStage.KID -> { baseRx = 8.5f; baseRy = 7.8f; legH = 2; la = 0; ll = 0; fk *= 0.3f; flw = 0 }
            LifeStage.TEEN -> { baseRx += form.drx / 2; baseRy += form.dry / 2; fk /= 2 }
            LifeStage.ADULT -> { baseRx += form.drx + 0.5f; baseRy += form.dry + 0.5f }
        }
        var rx = baseRx + squash * 0.7f
        var ry = baseRy - squash * 0.8f
        val base = pose.base
        if (base == Base.LIE) { rx += 2.5f; ry -= 3.5f }
        var bottom = ground - legH + 2 + (if (squash > 0) 1 else 0) + pose.slouch
        if (base == Base.SEAT || base == Base.KNEEL) bottom = ground - 1 + (if (squash > 0) 1 else 0)
        else if (base == Base.LIE) bottom = ground - 4
        val cy = bottom - ry
        val cx = 16f + pose.dx
        val bcy = cy + (if (ls == 0) 1 else 0)

        val legs = Sprite(CW, CH)
        val legW = intArrayOf(3, 3, 5)[ll] + flw - (if (pose.stage == LifeStage.BABY) 1 else 0)
        val gap = intArrayOf(3, 3, 2)[ll]
        val lx = (cx - gap / 2f - legW).toInt()
        val rxl = (cx + gap / 2f + (if (gap % 2 == 1) 1 else 0)).toInt()
        val lh1 = legH + 1 - (if (pose.walk > 0) 1 else 0)
        val lh2 = legH + 1 - (if (pose.walk < 0) 1 else 0)
        if (base == Base.STAND) {
            legs.fill(lx + OX, ground - lh1 + 1 + OY, legW, lh1, Pal.WHITE)
            legs.fill(rxl + OX, ground - lh2 + 1 + OY, legW, lh2, Pal.WHITE)
            if (ll == 2) {
                legs.fill(lx - 1 + OX, ground + OY, legW + 1, 1, Pal.SHADE)
                legs.fill(rxl + OX, ground + OY, legW + 1, 1, Pal.SHADE)
            }
        }
        comp(out, legs.outline())

        val body = Sprite(CW, CH)
        for (y in -OY until SIZE + OY) for (x in -OX until SIZE + OX) {
            val fx = x + 0.5f; val fy = y + 0.5f
            if (inside(cx, bcy, rx, ry, ls, fx, fy, fk))
                body[x + OX, y + OY] = if (!inside(cx, bcy, rx, ry, ls, fx + 1.6f, fy + 1.6f, fk)) Pal.SHADE else Pal.WHITE
        }
        comp(out, body.outline())

        var feet: Sprite? = null
        if (base == Base.SEAT || base == Base.LIE) {
            val f = Sprite(CW, CH)
            val fw = legW + 1
            val kick = pose.kick
            val fy = (if (base == Base.SEAT) bottom - 2 else bottom - 1) - kick
            val k1 = if (kick != 0) 1 else 0
            f.fill(lx - 1 + OX, fy + OY, fw, 3 + k1, Pal.WHITE)
            f.fill(rxl + OX, fy + OY, fw, 3 + k1, Pal.WHITE)
            f.fill(lx - 1 + OX, fy + 2 + k1 + OY, fw, 1, Pal.SHADE)
            f.fill(rxl + OX, fy + 2 + k1 + OY, fw, 1, Pal.SHADE)
            feet = f.outline()
        }
        val ex = cx.toInt()
        var ey = (cy - ry * 0.15f).toInt() + (if (ls == 0) 2 else 0) + pose.eyeDy
        if (base == Base.LIE) ey = (cy - ry * 0.6f).toInt()
        val faceS = Sprite(CW, CH)
        if (form == BodyForm.OWL && (face == Face.NORMAL || face == Face.LOOK)) face = Face.WOW
        drawFace(faceS, ex + OX, ey + OY, eyeDx, face, pose.look)
        comp(out, faceS)
        feet?.let { comp(out, it) }

        val sy = if (base != Base.LIE) (cy + ry * 0.2f).toInt() else (cy - 1).toInt()
        val lxa = (cx - rx).toInt() + 1
        val rxa = (cx + rx).toInt() - 1
        val left = armRects(la, armsL, lxa, rxa, sy, (cy - ry).toInt())
        val right = armRects(la, armsR, lxa, rxa, sy, (cy - ry).toInt())
        val armS = Sprite(CW, CH)
        for (r in left.left + right.right) armS.fill(r.x + OX, r.y + OY, r.w, r.h, Pal.WHITE)
        comp(out, armS.outline())

        val hl = left.hl; val hr = right.hr
        when (pose.item) {
            Item.NONE -> {}
            Item.BAR -> drawBar(out, hl.first + OX, hr.first + OX, minOf(hl.second, hr.second) + OY, pose.kg, pose.lag)
            Item.DB -> { dumbbell(out, hl, pose.kg); dumbbell(out, hr, pose.kg) }
            Item.DB1 -> dumbbell(out, hr, pose.kg)
            Item.KB -> {
                val l = hl.first + OX; val r = hr.first + OX; val y = hl.second + OY
                val mx = (l + r) / 2
                val (w, h) = kbTier(pose.kg)
                val sh = HashMap<Pair<Int, Int>, Int>()
                for (yy in y + 2 until y + 2 + h) for (x in mx - w / 2 until mx - w / 2 + w) sh[x to yy] = Pal.BROWN
                sh[(mx - 1) to (y + 1)] = Pal.BROWN; sh[(mx + 1) to (y + 1)] = Pal.BROWN; sh[mx to y] = Pal.BROWN
                stamp(out, sh)
            }
        }

        if (pose.sweat > 0) {
            val sx = (cx + rx * 0.6f).toInt() + 2 + OX
            val sy0 = (cy - ry).toInt() + 1 + OY + (pose.sweat - 1) * 2
            out[sx, sy0] = Pal.WHITE
            for ((a, b) in listOf(0 to 1, -1 to 2, 0 to 2, 1 to 2, 0 to 3)) out[sx + a, sy0 + b] = SKY
        }
        val top = (cy - ry).toInt() + OY
        val X = ex + OX; val Y = ey + OY
        pose.glow?.let { part ->
            val mask = when (part) { GlowPart.ARMS -> armS; GlowPart.LEGS -> legs; GlowPart.POSTURE -> body }
            val near = HashSet<Pair<Int, Int>>()
            for (yy in 0 until CH) for (xx in 0 until CW) if (mask[xx, yy] != Pal.CLEAR) {
                for (a2 in -2..2) for (b2 in -2..2) if (Math.abs(a2) + Math.abs(b2) == 2) near += (xx + a2) to (yy + b2)
            }
            for ((xx, yy) in near) if (xx in 0 until CW && yy in 0 until CH && out[xx, yy] == Pal.CLEAR && (xx + yy + pose.glowPhase) % 2 == 0) out[xx, yy] = Pal.GOLD
        }
        if (form == BodyForm.GOLDEN) {
            for (i in out.px.indices) { if (out.px[i] == Pal.WHITE) out.px[i] = Pal.GOLD else if (out.px[i] == Pal.SHADE) out.px[i] = Pal.BROWN }
            for ((a, b) in listOf(-9 to -2, 10 to 1, -7 to 9)) out[X + a, top + 4 + b] = Pal.WHITE
        }
        if (pose.stage == LifeStage.ADULT) {
            val acc = HashMap<Pair<Int, Int>, Int>()
            when (form) {
                BodyForm.MOCHI -> for ((a, b) in listOf(0 to 0, -1 to 0, 1 to 0, 0 to -1, 0 to 1)) acc[(X - 5 + a) to (top + 2 + b)] = Pal.GOLD
                BodyForm.ARROW -> { for (b in 1..3) acc[X to (top - b)] = Pal.WHITE; acc[(X - 1) to (top - 2)] = Pal.WHITE; acc[(X + 1) to (top - 2)] = Pal.WHITE }
                BodyForm.SPROUT -> {
                    acc[X to (top - 1)] = Pal.SOFT_GREEN; acc[X to (top - 2)] = Pal.SOFT_GREEN
                    for ((a, b) in listOf(-1 to -3, -2 to -3, -2 to -4, 1 to -3, 2 to -3, 2 to -2)) acc[(X + a) to (top + b)] = Pal.SOFT_GREEN
                }
                BodyForm.BIRD -> for ((a, b) in listOf(0 to -1, 1 to -2, 1 to -3, -1 to -2)) acc[(X + a) to (top + b)] = Pal.PINK
                BodyForm.OWL -> for (side in intArrayOf(-1, 1)) for ((a, b) in listOf(5 to 1, 6 to 0, 6 to -1, 7 to -2)) acc[(X + side * a) to (top + b + 2)] = Pal.BROWN
                else -> {}
            }
            if (acc.isNotEmpty()) stamp(out, acc)
            when (form) {
                BodyForm.BULWARK -> {
                    val by = (cy + ry * 0.55f).toInt() + OY
                    for (xx in 0 until CW) for (yy in intArrayOf(by, by + 1)) if (body[xx, yy] != Pal.CLEAR) out[xx, yy] = Pal.BROWN
                    out.fill(X - 1, by, 3, 2, Pal.GOLD)
                }
                BodyForm.BREEZE -> {
                    val by = top + 3
                    for (xx in 0 until CW) for (yy in intArrayOf(by, by + 1)) if (body[xx, yy] != Pal.CLEAR) out[xx, yy] = Pal.SOFT_GREEN
                }
                BodyForm.ELDER -> {
                    out.fill(X - 6, Y - 2, 4, 1, Pal.SHADE); out.fill(X + 2, Y - 2, 4, 1, Pal.SHADE)
                    for (yy in Y + 4 until Y + 8) {
                        val w = 4 - (yy - Y - 4)
                        for (xx in X - w until X + w) if (body[xx, yy] != Pal.CLEAR) out[xx, yy] = if ((xx + yy) % 2 != 0) Pal.SHADE else Pal.WHITE
                    }
                    val hx = hr.first + OX + 1; val hy = hr.second + OY
                    val cane = HashMap<Pair<Int, Int>, Int>()
                    for (i in 0..(31 + OY - hy)) cane[hx to (hy + i)] = Pal.BROWN
                    cane[(hx - 1) to hy] = Pal.BROWN
                    stamp(out, cane)
                }
                else -> {}
            }
        }
        if (form == BodyForm.BIRD) stamp(out, mapOf((X - 1) to (Y + 2) to Pal.GOLD, X to (Y + 2) to Pal.GOLD, (X - 1) to (Y + 3) to Pal.GOLD, X to (Y + 3) to Pal.GOLD))
        if (form == BodyForm.UNKNOWN) {
            for (yy in 0 until CH) for (xx in 0 until CW) {
                val c = out[xx, yy]
                if (c != Pal.CLEAR && c != Pal.BLACK) out[xx, yy] = Pal.NAVY_LIGHT
                else if (c == Pal.BLACK && body[xx, yy] != Pal.CLEAR) out[xx, yy] = Pal.NAVY_LIGHT
            }
            val q = Font.glyph('?')
            for (r in q.indices) for (c in q[r].indices) if (q[r][c] == '#') out[X - 1 + c, Y - 1 + r] = Pal.WHITE
        }
        anchors[look0 to pose] = top
        return out
    }

    private val DB_TIERS = listOf(0 to (1 to 0), 4 to (2 to 1), 10 to (2 to 2), 16 to (3 to 2), 26 to (3 to 3), 40 to (4 to 4))
    private val KB_TIERS = listOf(0 to (3 to 2), 6 to (4 to 3), 12 to (5 to 3), 20 to (6 to 4), 28 to (7 to 4), 40 to (8 to 5))
    private fun tier(tiers: List<Pair<Int, Pair<Int, Int>>>, kg: Int) = tiers.lastOrNull { kg >= it.first }?.second ?: tiers[0].second

    /** (head width, head half height) per dumbbell, tiers 0, 4, 10, 16, 26, 40 kg. */
    fun dbTier(kg: Int) = tier(DB_TIERS, kg)
    /** (body width, body height) of the kettlebell, tiers 0, 6, 12, 20, 28, 40 kg. */
    fun kbTier(kg: Int) = tier(KB_TIERS, kg)

    /** One dumbbell in [hand], heads sized by the weight tier. */
    private fun dumbbell(out: Sprite, hand: Pair<Int, Int>, kg: Int) {
        val (hx, hy) = hand
        val (hw, hh) = dbTier(kg)
        val sh = HashMap<Pair<Int, Int>, Int>()
        for (x in hx - 1..hx + 1) sh[(x + OX) to (hy + OY)] = Pal.SHADE
        for (yy in hy - hh..hy + hh) for (k in 0 until hw) {
            sh[(hx - 2 - k + OX) to (yy + OY)] = Pal.BROWN; sh[(hx + 2 + k + OX) to (yy + OY)] = Pal.BROWN
        }
        stamp(out, sh)
    }

    // ---- egg ----
    /** The egg in the same 48x40 cell. [part]: 0 whole, 1 top shell only, 2 bottom shell only. */
    fun egg(crack: Int, part: Int = 0): Sprite = cache.getOrPut("egg$crack/$part") {
        val s = Sprite(CW, CH)
        for (y in 0 until 32) for (x in 0 until 32) {
            val dx = (x + 0.5f - 16f) / 9f
            val yy = y + 0.5f - 20f
            val dy = yy / (if (yy < 0) 12f else 10f)
            if (dx * dx + dy * dy <= 1f) {
                val dx2 = (x + 2.1f - 16f) / 9f; val yy2 = y + 2.1f - 20f
                val dy2 = yy2 / (if (yy2 < 0) 12f else 10f)
                s[x + OX, y + OY] = if (dx2 * dx2 + dy2 * dy2 > 1f) Pal.SHADE else Pal.WHITE
            }
        }
        for ((x, y) in listOf(12 to 14, 13 to 14, 12 to 15, 19 to 18, 20 to 18, 20 to 19, 14 to 24, 15 to 24)) s[x + OX, y + OY] = Pal.SOFT_GREEN
        fun zig(x: Int) = if (x in 6..26) (if (x % 2 == 0) 18 else 19) else 19
        if (part != 0) for (y in 0 until CH) for (x in 0 until CW) {
            val below = y - OY >= zig(x - OX)
            if ((part == 1 && below) || (part == 2 && !below)) s[x, y] = Pal.CLEAR
        }
        val o = s.outline()
        if (crack >= 1) for (x in 9 until 15) o[x + OX, zig(x) + OY] = Pal.BLACK
        if (crack >= 2) for (x in 15 until 23) o[x + OX, zig(x) + OY] = Pal.BLACK
        o
    }

    /** Animation frames for an exercise movement pattern (used where no animation player runs). */
    fun frames(pattern: Pattern, equip: Equip, weight: Int = -1): List<Pose> {
        val kg = if (weight < 0) 60 else weight / 100
        val a = Anims.demoFor(pattern, equip, null)
        val ctx = AnimCtx(item = Anims.itemFor(equip, pattern), kg = kg)
        return a.frames.mapNotNull { Anims.poseOf(a, it, ctx) }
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
