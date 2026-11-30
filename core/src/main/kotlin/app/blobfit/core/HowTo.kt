package app.blobfit.core

enum class Muscle { CHEST, SHOULDERS, TRICEPS, BICEPS, FOREARMS, BACK, LOWER_BACK, ABS, GLUTES, QUADS, HAMSTRINGS, CALVES, HEART }

/** Beginner help for one exercise: muscles worked and two short cues. */
class HowTo(val primary: Set<Muscle>, val secondary: Set<Muscle>, val cues: List<String>)

object HowTos {
    private val codes = mapOf(
        "CH" to Muscle.CHEST, "SH" to Muscle.SHOULDERS, "TR" to Muscle.TRICEPS, "BI" to Muscle.BICEPS,
        "FA" to Muscle.FOREARMS, "BA" to Muscle.BACK, "LB" to Muscle.LOWER_BACK, "AB" to Muscle.ABS,
        "GL" to Muscle.GLUTES, "QU" to Muscle.QUADS, "HA" to Muscle.HAMSTRINGS, "CA" to Muscle.CALVES, "HE" to Muscle.HEART,
    )

    private fun m(s: String) = s.split(' ').filter { it.isNotEmpty() }.map { codes.getValue(it) }.toSet()

    private val map = HashMap<String, HowTo>()
    private fun h(id: String, primary: String, secondary: String, vararg cues: String) {
        map[id] = HowTo(m(primary), m(secondary), cues.toList())
    }

    init {
        // Push
        h("bench", "CH", "TR SH", "Lie on the bench, feet flat.", "Lower the bar to your chest,", "then press it back up.")
        h("incline_bench", "CH SH", "TR", "Bench tilted up a little.", "Lower the bar to upper chest,", "press up.")
        h("db_bench", "CH", "TR SH", "Lie flat, a dumbbell in", "each hand. Lower to chest,", "press up together.")
        h("db_incline", "CH SH", "TR", "Bench tilted up. Lower the", "dumbbells to your chest,", "press up.")
        h("chest_press", "CH", "TR SH", "Sit back, handles at chest", "height. Push forward,", "come back slowly.")
        h("incline_chest_press", "CH SH", "TR", "Sit back, push the handles", "forward and up, come back", "slowly.")
        h("pec_deck", "CH", "SH", "Sit tall, arms on the pads.", "Bring them together in", "front of you, open slowly.")
        h("cable_fly", "CH", "SH", "Stand between the cables.", "Hug forward in an arc,", "arms slightly bent.")
        h("db_fly", "CH", "SH", "Lie flat, arms up, slight", "bend. Open wide in an arc,", "then hug back up.")
        h("ohp", "SH", "TR", "Stand, bar at your chin.", "Press it straight overhead,", "lower to chin.")
        h("db_shoulder_press", "SH", "TR", "Sit tall, dumbbells at your", "ears. Press up, lower back", "to ear height.")
        h("shoulder_press", "SH", "TR", "Sit tall, handles at your", "shoulders. Press up,", "lower slowly.")
        h("lateral_raise", "SH", "", "Stand, dumbbells at sides.", "Lift arms out to shoulder", "height, lower slowly.")
        h("cable_lateral", "SH", "", "Side to the cable, handle", "in far hand. Lift out to", "shoulder height.")
        h("lateral_raise_mc", "SH", "", "Sit, pads on your upper", "arms. Lift out to shoulder", "height, lower slowly.")
        h("front_raise", "SH", "", "Stand, dumbbells in front.", "Lift straight ahead to eye", "height, lower slowly.")
        h("pushdown", "TR", "", "Face the cable, elbows at", "your sides. Push down until", "arms are straight.")
        h("overhead_ext", "TR", "", "Face away from the cable,", "hands behind your head.", "Straighten arms up.")
        h("skullcrusher", "TR", "", "Lie flat, bar above you.", "Bend elbows to bring it to", "your forehead, extend.")
        h("dips", "TR CH", "SH", "Hold the bars, arms straight.", "Bend elbows to lower,", "push back up.")
        h("assisted_dips", "TR CH", "SH", "Kneel on the pad, hold bars.", "Lower by bending elbows,", "push up. More kg = easier.")
        h("pushup", "CH TR", "SH AB", "Hands under shoulders, body", "straight. Lower chest to", "the floor, push up.")
        h("kb_press", "SH", "TR", "Kettlebell at your shoulder.", "Press it overhead,", "lower with control.")
        // Pull
        h("lat_pulldown", "BA", "BI", "Sit, knees under the pad.", "Pull the bar to your upper", "chest, let it up slowly.")
        h("close_pulldown", "BA", "BI", "Narrow handle. Pull it to", "your chest, elbows down,", "let it up slowly.")
        h("pullup", "BA", "BI", "Hang from the bar, palms", "away. Pull your chin over", "the bar, lower slowly.")
        h("chinup", "BA BI", "", "Hang, palms facing you.", "Pull your chin over the", "bar, lower slowly.")
        h("assisted_pullup", "BA", "BI", "Kneel on the pad. Pull up", "to the bar, lower slowly.", "More kg = easier.")
        h("cable_row", "BA", "BI", "Sit, chest up, arms long.", "Pull the handle to your", "belly, squeeze, return.")
        h("row_machine", "BA", "BI", "Chest on the pad. Pull the", "handles back, squeeze your", "shoulder blades.")
        h("bb_row", "BA", "BI LB", "Hinge forward, back flat.", "Pull the bar to your belly,", "lower slowly.")
        h("db_row", "BA", "BI", "One knee and hand on bench.", "Pull the dumbbell to your", "hip, lower slowly.")
        h("tbar_row", "BA", "BI LB", "Straddle the bar, back flat.", "Pull the handle to your", "chest, lower slowly.")
        h("kb_row", "BA", "BI", "Hinge forward, back flat.", "Pull the kettlebell to your", "hip, lower slowly.")
        h("face_pull", "SH BA", "", "Rope at face height. Pull", "it to your face, elbows", "high and wide.")
        h("rear_delt", "SH", "BA", "Face the pad, arms forward.", "Open your arms back wide,", "return slowly.")
        h("pullover", "BA", "CH", "Face the cable, arms long.", "Sweep the bar down to your", "thighs, arms straight.")
        h("bb_curl", "BI", "FA", "Stand, bar at your thighs.", "Curl it to your shoulders,", "elbows still. Lower.")
        h("db_curl", "BI", "FA", "Dumbbells at your sides,", "palms forward. Curl up,", "lower slowly.")
        h("hammer_curl", "BI FA", "", "Dumbbells at your sides,", "thumbs up. Curl up,", "lower slowly.")
        h("cable_curl", "BI", "FA", "Face the cable, bar low.", "Curl it up, elbows at your", "sides, lower slowly.")
        h("preacher_curl", "BI", "", "Arms on the pad. Curl the", "handle up, lower until", "arms are almost straight.")
        h("shrug", "BA", "FA", "Hold dumbbells at sides.", "Lift shoulders to your ears,", "lower slowly.")
        // Legs
        h("squat", "QU GL", "HA LB", "Bar on your upper back.", "Sit down between your heels,", "stand back up.")
        h("front_squat", "QU", "GL AB", "Bar on front of shoulders,", "elbows high. Squat down,", "stand up.")
        h("goblet_squat", "QU GL", "AB", "Hold the weight at your", "chest. Squat down deep,", "stand up.")
        h("leg_press", "QU GL", "HA", "Back flat, feet on the", "plate. Bend knees toward", "chest, push away.")
        h("hack_squat", "QU", "GL", "Back on the pad, shoulders", "under the pads. Squat down,", "push up.")
        h("smith_squat", "QU GL", "", "Bar on your upper back in", "the rails. Squat down,", "stand up.")
        h("lunge", "QU GL", "HA", "Step forward, lower the", "back knee to the floor,", "push back up.")
        h("split_squat", "QU GL", "", "Back foot on a bench.", "Lower straight down,", "push up on front leg.")
        h("deadlift", "HA GL LB", "BA FA", "Bar over mid foot, back", "flat. Stand up with it,", "lower it the same way.")
        h("rdl", "HA GL", "LB", "Stand, bar at thighs. Push", "hips back, bar slides down", "the legs. Stand up.")
        h("db_rdl", "HA GL", "LB", "Dumbbells at thighs. Push", "hips back, slide them down", "your legs. Stand up.")
        h("kb_swing", "GL HA", "LB SH", "Hinge, swing the bell back", "between your legs, snap", "hips forward. Arms loose.")
        h("hip_thrust", "GL", "HA", "Upper back on a bench, bar", "on hips. Push hips up,", "squeeze, lower.")
        h("glute_mc", "GL", "HA", "Foot on the plate. Push", "your leg back and up,", "return slowly.")
        h("leg_curl", "HA", "CA", "Lie face down, pad behind", "ankles. Curl heels to your", "bottom, lower slowly.")
        h("seated_leg_curl", "HA", "", "Sit, pad behind ankles.", "Pull your heels down and", "under, return slowly.")
        h("leg_ext", "QU", "", "Sit, pad on your shins.", "Straighten your legs,", "lower slowly.")
        h("adductor", "QU", "", "Sit, pads inside knees.", "Squeeze legs together,", "open slowly.")
        h("abductor", "GL", "", "Sit, pads outside knees.", "Push legs apart,", "close slowly.")
        h("calf_raise", "CA", "", "Balls of feet on the edge.", "Rise up on your toes,", "lower heels below edge.")
        h("seated_calf", "CA", "", "Sit, pad on your knees.", "Rise up on your toes,", "lower slowly.")
        h("step_up", "QU GL", "", "Foot on a box. Step up", "until standing tall,", "step down slowly.")
        // Core and cardio
        h("plank", "AB", "SH", "Forearms and toes down,", "body straight like a board.", "Log the seconds you hold.")
        h("crunch_mc", "AB", "", "Sit, hold the handles.", "Curl your chest to your", "knees, return slowly.")
        h("cable_crunch", "AB", "", "Kneel facing the cable,", "rope at your head. Curl", "down, elbows to knees.")
        h("hanging_raise", "AB", "FA", "Hang from the bar.", "Lift your knees or legs up,", "lower without swinging.")
        h("situp", "AB", "", "Lie down, knees bent.", "Sit all the way up,", "roll down slowly.")
        h("russian_twist", "AB", "", "Sit, lean back, feet up.", "Turn the weight side to", "side.")
        h("back_ext", "LB GL", "HA", "Hips on the pad, feet", "locked. Lower your chest,", "lift up to a straight line.")
        h("pallof", "AB", "", "Side to the cable, handle", "at chest. Press it out,", "do not let it turn you.")
        h("farmer_walk", "FA BA", "AB GL", "Heavy weight in each hand.", "Walk tall with small steps.", "Log the seconds.")
        h("treadmill", "HE", "QU CA", "Walk or run at a pace you", "can talk at. Log the", "minutes.")
        h("bike", "HE", "QU", "Seat at hip height.", "Pedal at a steady pace.", "Log the minutes.")
        h("rower", "HE", "BA QU", "Push with legs, then pull", "the handle to your belly.", "Log the minutes.")
        h("stairs", "HE", "GL QU", "Climb at a steady pace,", "stand tall. Log the", "minutes.")
        h("jump_rope", "HE", "CA", "Small hops on your toes,", "turn the rope with wrists.", "Log the minutes.")
    }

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
        // Back muscles.
        R(Muscle.BACK, false, 3, 7, 7, 6),
        R(Muscle.TRICEPS, false, 0, 8, 2, 4), R(Muscle.TRICEPS, false, 11, 8, 2, 4),
        R(Muscle.LOWER_BACK, false, 5, 13, 3, 4),
        R(Muscle.GLUTES, false, 3, 17, 7, 3),
        R(Muscle.HAMSTRINGS, false, 3, 21, 3, 5), R(Muscle.HAMSTRINGS, false, 7, 21, 3, 5),
        R(Muscle.CALVES, false, 3, 26, 3, 4), R(Muscle.CALVES, false, 7, 26, 3, 4),
    )

    private val backOnly = setOf(Muscle.BACK, Muscle.TRICEPS, Muscle.LOWER_BACK, Muscle.GLUTES, Muscle.HAMSTRINGS, Muscle.CALVES)
    private val frontOnly = setOf(Muscle.CHEST, Muscle.BICEPS, Muscle.ABS, Muscle.QUADS, Muscle.HEART)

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
        val lines = Font.wrap(ex.label().uppercase(), fb.w - 16).take(2)
        lines.forEachIndexed { i, l -> Font.drawShadow(fb, l, 8, 8 + i * 7, Pal.GOLD) }
        val sub = "${L.group(ex.group)}  ${L.equip(ex.equip)}"
        Font.draw(fb, sub, 8, 10 + lines.size * 7, Pal.HINT)

        val groundY = 86
        Scene.ground(fb, groundY, now, lanternX = 200)
        val frames = Blob.frames(ex.pattern, ex.equip)
        drawBlob(fb, 40, groundY, 2, frames[((now / 800) % frames.size).toInt()])
        val front = BodyMap.bestSide(how)
        BodyMap.draw(fb, 88, 25, front, how, 2)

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
