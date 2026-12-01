package app.blobfit.core

enum class Muscle { CHEST, SHOULDERS, TRICEPS, BICEPS, FOREARMS, BACK, LOWER_BACK, ABS, GLUTES, QUADS, HAMSTRINGS, ADDUCTORS, CALVES, HEART }

/** Beginner help for one exercise: muscles worked and two short cues. */
class HowTo(val primary: Set<Muscle>, val secondary: Set<Muscle>, val cues: List<String>)

object HowTos {
    private val codes = mapOf(
        "CH" to Muscle.CHEST, "SH" to Muscle.SHOULDERS, "TR" to Muscle.TRICEPS, "BI" to Muscle.BICEPS,
        "FA" to Muscle.FOREARMS, "BA" to Muscle.BACK, "LB" to Muscle.LOWER_BACK, "AB" to Muscle.ABS,
        "GL" to Muscle.GLUTES, "QU" to Muscle.QUADS, "HA" to Muscle.HAMSTRINGS, "AD" to Muscle.ADDUCTORS, "CA" to Muscle.CALVES, "HE" to Muscle.HEART,
    )

    fun muscle(code: String): Muscle = codes.getValue(code)

    private val map get() = Catalog.howTos

    fun get(ex: Exercise): HowTo = map[ex.id] ?: HowTo(
        when (ex.group) {
            Group.PUSH -> setOf(Muscle.CHEST); Group.PULL -> setOf(Muscle.BACK)
            Group.LEGS -> setOf(Muscle.QUADS); Group.CORE -> setOf(Muscle.ABS)
        }, emptySet(), listOf(if (L.de) "Deine eigene Übung." else "Your own exercise."),
    )

    fun has(id: String) = id in map

    fun cueText(ex: Exercise): String = (if (L.de) GermanExercises.cue(ex.id) else null) ?: get(ex).cues.joinToString(" ")

    fun label(m: Muscle) = when (m) {
        Muscle.LOWER_BACK -> "LOWER BACK"; Muscle.HEART -> "HEART AND LUNGS"; else -> m.name
    }
}

/** Tiny front and back body map (13x30 each) with worked muscles highlighted. */
object BodyMap {
    const val W = 13
    const val H = 30

    // Each region: muscle, front or back, rectangles x, y, w, h.
    private class R(val m: Muscle?, val front: Boolean?, val x: Int, val y: Int, val w: Int, val h: Int)

    private val parts = listOf(
        // Silhouette (no muscle).
        R(null, null, 4, 0, 5, 5), R(null, null, 5, 5, 3, 1),
        R(null, null, 2, 6, 9, 12), R(null, null, 0, 7, 2, 10), R(null, null, 11, 7, 2, 10),
        R(null, null, 3, 18, 7, 2), R(null, null, 3, 20, 3, 10), R(null, null, 7, 20, 3, 10),
        // Front muscles.
        R(Muscle.SHOULDERS, null, 1, 6, 2, 2), R(Muscle.SHOULDERS, null, 10, 6, 2, 2),
        R(Muscle.CHEST, true, 3, 7, 7, 3),
        R(Muscle.BICEPS, true, 0, 8, 2, 4), R(Muscle.BICEPS, true, 11, 8, 2, 4),
        R(Muscle.FOREARMS, null, 0, 13, 2, 4), R(Muscle.FOREARMS, null, 11, 13, 2, 4),
        R(Muscle.ABS, true, 5, 11, 3, 6),
        R(Muscle.QUADS, true, 3, 20, 3, 6), R(Muscle.QUADS, true, 7, 20, 3, 6),
        R(Muscle.ADDUCTORS, true, 5, 20, 1, 5), R(Muscle.ADDUCTORS, true, 7, 20, 1, 5),
        // Back muscles.
        R(Muscle.BACK, false, 3, 7, 7, 6),
        R(Muscle.TRICEPS, false, 0, 8, 2, 4), R(Muscle.TRICEPS, false, 11, 8, 2, 4),
        R(Muscle.LOWER_BACK, false, 5, 13, 3, 4),
        R(Muscle.GLUTES, false, 3, 17, 7, 3),
        R(Muscle.HAMSTRINGS, false, 3, 21, 3, 5), R(Muscle.HAMSTRINGS, false, 7, 21, 3, 5),
        R(Muscle.CALVES, false, 3, 26, 3, 4), R(Muscle.CALVES, false, 7, 26, 3, 4),
    )

    private val backOnly = setOf(Muscle.BACK, Muscle.TRICEPS, Muscle.LOWER_BACK, Muscle.GLUTES, Muscle.HAMSTRINGS, Muscle.CALVES)
    private val frontOnly = setOf(Muscle.CHEST, Muscle.BICEPS, Muscle.ABS, Muscle.QUADS, Muscle.ADDUCTORS, Muscle.HEART)

    /** Which side shows the main muscles better. */
    fun bestSide(how: HowTo): Boolean {
        val f = how.primary.count { it in frontOnly } * 2 + how.secondary.count { it in frontOnly }
        val b = how.primary.count { it in backOnly } * 2 + how.secondary.count { it in backOnly }
        return f >= b
    }

    fun draw(fb: Fb, x: Int, y: Int, front: Boolean, how: HowTo, scale: Int = 1) {
        for (p in parts) {
            if (p.front != null && p.front != front) continue
            val c = when {
                p.m == null -> Pal.NAVY_LIGHT
                p.m in how.primary -> Pal.GOLD
                p.m in how.secondary -> Pal.BROWN
                else -> continue
            }
            fb.fill(x + p.x * scale, y + p.y * scale, p.w * scale, p.h * scale, c)
        }
        // Heart for cardio.
        if (front && Muscle.HEART in how.primary) {
            for ((dx, dy) in listOf(4 to 8, 5 to 8, 7 to 8, 8 to 8, 4 to 9, 5 to 9, 6 to 9, 7 to 9, 8 to 9, 5 to 10, 6 to 10, 7 to 10, 6 to 11))
                fb.fill(x + dx * scale, y + dy * scale, scale, scale, Pal.PINK)
        }
    }
}

/** "How to" preview: the blob shows the movement, the body map shows what it works. */
class HowToScreen(
    app: App,
    val list: List<Exercise>,
    var index: Int,
    val okLabel: String,
    val onOk: (Exercise) -> Unit,
    val back: () -> Unit,
) : Screen(app) {
    override fun key(k: Key) {
        when (k) {
            Key.UP -> if (list.size > 1) index = (index - 1).mod(list.size)
            Key.DOWN -> if (list.size > 1) index = (index + 1).mod(list.size)
            Key.OK -> onOk(list[index])
            Key.BACK, Key.POUND -> back()
            else -> {}
        }
    }

    override fun render(fb: Fb) {
        val ex = list[index]
        val how = HowTos.get(ex)
        Scene.sky(fb, now)
        val groundY = 86
        // The exercise in its gym scene, full width, the blob anchored to the machine or bench.
        if (Equipment.of(ex.id) != null) {
            fb.hline(0, groundY, fb.w, Pal.SOFT_GREEN)
            drawScene(fb, ex, -1, now - (now % 100_000), 60, groundY - 2)
        } else {
            Scene.ground(fb, groundY, now, lanternX = 200)
            drawDemo(fb, ex, -1, 0, 40, groundY, 2, loop = true)
        }
        // Title over the scene's empty top rows, the body map small in the corner.
        val lines = Font.wrap(ex.label().uppercase(), fb.w - 34).take(2)
        lines.forEachIndexed { i, l -> Font.drawShadow(fb, l, 5, 5 + i * 7, Pal.GOLD) }
        Equipment.drawBadge(fb, Equipment.badgeOf(ex), 5, 6 + lines.size * 7)
        Font.draw(fb, L.equip(ex.equip), 18, 8 + lines.size * 7, Pal.HINT)
        val front = BodyMap.bestSide(how)
        fb.fill(fb.w - 25, 2, 23, 49, Pal.NAVY)
        BodyMap.draw(fb, fb.w - 24, 3, front, how, 1)

        fb.fill(0, groundY + 2, fb.w, fb.h - groundY - 2, Pal.NAVY)
        val works = how.primary.joinToString(", ") { L.muscle(it) }
        val worksLines = Font.wrap("${L.works} $works", fb.w - 16).take(2)
        worksLines.forEachIndexed { i, l -> Font.draw(fb, l, 8, 93 + i * 7, Pal.GOLD) }
        val cueY = 93 + worksLines.size * 7 + 5
        Font.wrap(HowTos.cueText(ex).uppercase(), fb.w - 16).take(4)
            .forEachIndexed { i, l -> Font.draw(fb, l, 8, cueY + i * 8, Pal.WHITE) }
        Font.draw(fb, "OK", 8, 148, Pal.GOLD); Font.draw(fb, okLabel, 22, 148, Pal.WHITE)
        if (list.size > 1) Font.draw(fb, "${Font.UP}${Font.DOWN}", fb.w - 8 - Font.width("${Font.UP}${Font.DOWN}"), 148, Pal.HINT)
        hit(0, 142, fb.w, 18, Key.OK)
    }
}
