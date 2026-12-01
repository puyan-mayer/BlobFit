package app.blobfit.core

/** A weight stack or a plate-loaded horn, drawn live from the selected kg. Coordinates in art px of the 60x40 canvas. */
class LoadAnchor(val stack: Boolean, val front: Boolean, val x: Int, val y: Int, val n: Int, val lift: Int, val mirror: Boolean)

class EquipFrame(val back: IntArray, val front: IntArray, val loads: List<LoadAnchor>)

/** The approved equipment art for one exercise: scene layers around the blob, 2 frames. */
class EquipScene(val id: String, val machine: Boolean, val badge: String, val startKg: Int, val frames: List<EquipFrame>, val poses: List<Map<String, Any?>>)

/**
 * Equipment art from /mnt/project-files/equipment (approved 2026-12-01), baked by tools/gen_equipment.py.
 * Per frame: draw the back layer, the live load behind, the blob, then the front layer and the live load in front.
 */
object Equipment {
    const val CW = 60
    const val CH = 40
    /** The blob's 48x40 working cell sits at x 6 of the canvas. */
    const val CELL_X = 6

    private val color = mapOf(
        'K' to Pal.BLACK, 'W' to Pal.WHITE, 's' to Pal.SHADE, 'b' to Pal.BROWN, 'g' to Pal.GOLD, 'G' to Pal.SOFT_GREEN,
        'd' to Pal.DARK_GREEN, 'p' to Pal.PINK, 'n' to Pal.NAVY, 'm' to Pal.NAVY_LIGHT, 'h' to Pal.HINT, 'c' to Blob.SKY,
    )

    private fun decode(s: String, size: Int): IntArray {
        val out = IntArray(size)
        var i = 0; var n = 0; var at = 0
        while (i < s.length) {
            val ch = s[i++]
            if (ch.isDigit()) { n = n * 10 + (ch - '0'); continue }
            val c = color[ch] ?: Pal.CLEAR
            repeat(n) { if (at < size) out[at++] = c }
            n = 0
        }
        return out
    }

    private class Data(val scenes: Map<String, EquipScene>, val badges: Map<String, IntArray>)

    private val data: Data by lazy {
        val text = Equipment::class.java.getResourceAsStream("equipment.json")!!.bufferedReader(Charsets.UTF_8).readText()
        val root = Json.parse(text).obj()
        val scenes = root["exercises"].obj().mapValues { (id, v0) ->
            val v = v0.obj()
            val frames = v["frames"].list().map { f0 ->
                val f = f0.obj()
                EquipFrame(decode(f.str("back")!!, CW * CH), decode(f.str("front")!!, CW * CH), f["loads"].list().map { l0 ->
                    val l = l0.obj()
                    LoadAnchor(l.str("kind") == "stack", l.str("layer") == "front", l.int("x"), l.int("y"), l.int("n", 7), l.int("lift"), l["mirror"] == true)
                })
            }
            EquipScene(id, v.str("family") == "machine", v.str("badge") ?: "body", ((v["start"] as? Number)?.toDouble() ?: 0.0).toInt(),
                frames, v["frames"].list().map { it.obj()["pose"].obj() })
        }
        Data(scenes, root["badges"].obj().mapValues { decode(it.value as String, 121) })
    }

    fun of(exId: String?): EquipScene? = exId?.let { data.scenes[it] }

    /** Every scene, in library order. */
    fun all(): List<EquipScene> = data.scenes.values.toList()

    /** The badge for the library equipment of an exercise. */
    fun badgeOf(ex: Exercise): String = of(ex.id)?.badge ?: when (ex.equip) {
        Equip.BARBELL -> "barbell"; Equip.DUMBBELL -> "dumbbell"; Equip.KETTLEBELL -> "kettlebell"
        Equip.MACHINE -> if (ex.pattern == Pattern.CARDIO) "cardio" else "machine"; Equip.CABLE -> "cable"; Equip.BODYWEIGHT -> "body"
    }

    fun drawBadge(fb: Fb, name: String, x: Int, y: Int) {
        val px = data.badges[name] ?: return
        for (yy in 0 until 11) for (xx in 0 until 11) { val c = px[yy * 11 + xx]; if (c != Pal.CLEAR) fb.set(x + xx, y + yy, c) }
    }

    private val anims = HashMap<String, Anim>()

    /** The scene's two blob poses as an animation, with the timing of the matching demo. */
    fun anim(scene: EquipScene, demo: Anim): Anim = anims.getOrPut(scene.id) {
        val ms = demo.frames.map { it.ms }
        val half = ms.size / 2
        val t = listOf(ms.take(half).sum(), ms.drop(half).sum())
        Anims.parse(mapOf("id" to "demo_eq_${scene.id}", "loop" to true,
            "frames" to scene.poses.mapIndexed { i, p -> mapOf("ms" to t[i], "pose" to p) }))
    }

    // ---- live load ----
    private const val STACK_STEP = 15

    fun stackSel(kg: Int, n: Int = 7) = if (kg > 0) ((kg + STACK_STEP - 1) / STACK_STEP).coerceIn(1, n) else 1

    /** Plates per side on a horn, inner to outer, from the total kg: (color, height). */
    fun hornPlates(kg: Int): List<Pair<Int, Int>> {
        var rest = kg * 10 / 2  // tenths of a kg per side
        val out = ArrayList<Pair<Int, Int>>()
        for ((w, c, h) in listOf(Triple(200, Pal.BROWN, 9), Triple(100, Pal.DARK_GREEN, 7), Triple(50, Pal.GOLD, 5), Triple(25, Pal.SHADE, 5)))
            while (rest >= w && out.size < 4) { out += c to h; rest -= w }
        return out
    }

    private fun loadPixels(a: LoadAnchor, kg: Int): Map<Pair<Int, Int>, Int> {
        val px = LinkedHashMap<Pair<Int, Int>, Int>()
        fun set(x: Int, y: Int, c: Int) { px[x to y] = c }
        fun hline(x0: Int, x1: Int, y: Int, c: Int) { for (x in x0..x1) set(x, y, c) }
        if (a.stack) {
            val n = a.n; val sel = stackSel(kg, n)
            for (i in 0 until n) {
                var y = a.y - 2 * i - 1
                if (i >= n - sel) y -= a.lift
                hline(a.x, a.x + 5, y, Pal.SHADE); hline(a.x, a.x + 5, y + 1, Pal.BLACK)
            }
            val pin = a.y - 2 * (n - sel) - 1 - a.lift
            set(a.x + 6, pin, Pal.GOLD); set(a.x + 7, pin, Pal.GOLD)
            hline(a.x + 2, a.x + 3, a.y - 2 * n - a.lift, Pal.SHADE)
        } else {
            set(a.x, a.y, Pal.SHADE)
            var xx = a.x
            for ((c, h) in hornPlates(kg)) {
                for (yy in a.y - h / 2 until a.y - h / 2 + h) { set(xx, yy, c); set(xx + 1, yy, c) }
                xx += 2
            }
        }
        // Black outline around the shape, like the generator's outlined().
        val out = LinkedHashMap(px)
        for ((x, y) in px.keys) for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1))
            if ((x + dx to y + dy) !in px) out[x + dx to y + dy] = Pal.BLACK
        return if (a.mirror) out.mapKeys { (k, _) -> (CW - 1 - k.first) to k.second } else out
    }

    private fun fillPx(fb: Fb, x0: Int, y0: Int, scale: Int, x: Int, y: Int, c: Int) {
        if (x !in 0 until CW || y !in 0 until CH || c == Pal.CLEAR) return
        fb.fill(x0 + x * scale, y0 + y * scale, scale, scale, c)
    }

    private fun layer(fb: Fb, px: IntArray, x0: Int, y0: Int, scale: Int) {
        for (y in 0 until CH) for (x in 0 until CW) fillPx(fb, x0, y0, scale, x, y, px[y * CW + x])
    }

    private fun loads(fb: Fb, f: EquipFrame, front: Boolean, kg: Int, x0: Int, y0: Int, scale: Int) {
        for (a in f.loads) if (a.front == front) for ((p, c) in loadPixels(a, kg)) fillPx(fb, x0, y0, scale, p.first, p.second, c)
    }

    /**
     * Draws frame [idx] of the scene with the blob standing on [groundY] at [cx] (the blob's own center).
     * [kg] is the selected weight for stacks and horns.
     */
    fun draw(fb: Fb, scene: EquipScene, a: Anim, idx: Int, cx: Int, groundY: Int, scale: Int, ctx: AnimCtx, kg: Int) {
        val f = scene.frames[idx.coerceIn(0, scene.frames.lastIndex)]
        val cellX = cx - Blob.CW / 2 * scale
        val x0 = cellX - CELL_X * scale
        val y0 = groundY - (31 + Blob.OY) * scale
        layer(fb, f.back, x0, y0, scale)
        loads(fb, f, false, kg, x0, y0, scale)
        Anims.draw(fb, a, idx, cx, groundY, scale, ctx, effects = false)
        layer(fb, f.front, x0, y0, scale)
        loads(fb, f, true, kg, x0, y0, scale)
    }
}
