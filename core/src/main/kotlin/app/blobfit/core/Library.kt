package app.blobfit.core

enum class Group(val label: String) { PUSH("PUSH"), PULL("PULL"), LEGS("LEGS"), CORE("CORE") }

enum class Pattern { PRESS, PULL, SQUAT, HINGE, CURL, ROW, RAISE, CORE, CARRY, CARDIO }

enum class Equip(val short: String) {
    BARBELL("BB"), DUMBBELL("DB"), KETTLEBELL("KB"), MACHINE("MC"), CABLE("CB"), BODYWEIGHT("BW")
}

data class Exercise(
    val id: String,
    val name: String,
    val group: Group,
    val pattern: Pattern,
    val equip: Equip,
    /** Small lifts progress in 1.25 kg steps instead of 2.5 kg. */
    val small: Boolean = false,
    /** Default rest between sets, in seconds. */
    val rest: Int = 90,
) {
    val bodyweight get() = equip == Equip.BODYWEIGHT
    val custom get() = id.startsWith("c_")
}

object Library {
    private fun e(id: String, name: String, g: Group, p: Pattern, eq: Equip, small: Boolean = false, rest: Int = 90) =
        Exercise(id, name, g, p, eq, small, rest)

    private val P = Group.PUSH
    private val L = Group.PULL
    private val G = Group.LEGS
    private val C = Group.CORE

    val builtIn: List<Exercise> = listOf(
        // Push
        e("bench", "Bench press", P, Pattern.PRESS, Equip.BARBELL, rest = 120),
        e("incline_bench", "Incline bench press", P, Pattern.PRESS, Equip.BARBELL, rest = 120),
        e("db_bench", "Dumbbell bench press", P, Pattern.PRESS, Equip.DUMBBELL),
        e("db_incline", "Incline dumbbell press", P, Pattern.PRESS, Equip.DUMBBELL),
        e("chest_press", "Chest press", P, Pattern.PRESS, Equip.MACHINE),
        e("incline_chest_press", "Incline chest press", P, Pattern.PRESS, Equip.MACHINE),
        e("pec_deck", "Pec deck", P, Pattern.RAISE, Equip.MACHINE, small = true, rest = 60),
        e("cable_fly", "Cable fly", P, Pattern.RAISE, Equip.CABLE, small = true, rest = 60),
        e("db_fly", "Dumbbell fly", P, Pattern.RAISE, Equip.DUMBBELL, small = true, rest = 60),
        e("ohp", "Overhead press", P, Pattern.PRESS, Equip.BARBELL, rest = 120),
        e("db_shoulder_press", "Dumbbell shoulder press", P, Pattern.PRESS, Equip.DUMBBELL),
        e("shoulder_press", "Shoulder press", P, Pattern.PRESS, Equip.MACHINE),
        e("lateral_raise", "Lateral raise", P, Pattern.RAISE, Equip.DUMBBELL, small = true, rest = 60),
        e("cable_lateral", "Cable lateral raise", P, Pattern.RAISE, Equip.CABLE, small = true, rest = 60),
        e("lateral_raise_mc", "Lateral raise machine", P, Pattern.RAISE, Equip.MACHINE, small = true, rest = 60),
        e("front_raise", "Front raise", P, Pattern.RAISE, Equip.DUMBBELL, small = true, rest = 60),
        e("pushdown", "Triceps pushdown", P, Pattern.CURL, Equip.CABLE, small = true, rest = 60),
        e("overhead_ext", "Overhead triceps extension", P, Pattern.CURL, Equip.CABLE, small = true, rest = 60),
        e("skullcrusher", "Skull crusher", P, Pattern.CURL, Equip.BARBELL, small = true, rest = 60),
        e("dips", "Dips", P, Pattern.PRESS, Equip.BODYWEIGHT),
        e("assisted_dips", "Assisted dips", P, Pattern.PRESS, Equip.MACHINE),
        e("pushup", "Push-up", P, Pattern.PRESS, Equip.BODYWEIGHT, rest = 60),
        e("kb_press", "Kettlebell press", P, Pattern.PRESS, Equip.KETTLEBELL, small = true),
        // Pull
        e("lat_pulldown", "Lat pulldown", L, Pattern.PULL, Equip.CABLE),
        e("close_pulldown", "Close grip pulldown", L, Pattern.PULL, Equip.CABLE),
        e("pullup", "Pull-up", L, Pattern.PULL, Equip.BODYWEIGHT, rest = 120),
        e("chinup", "Chin-up", L, Pattern.PULL, Equip.BODYWEIGHT, rest = 120),
        e("assisted_pullup", "Assisted pull-up", L, Pattern.PULL, Equip.MACHINE),
        e("cable_row", "Cable row", L, Pattern.ROW, Equip.CABLE),
        e("row_machine", "Seated row machine", L, Pattern.ROW, Equip.MACHINE),
        e("bb_row", "Barbell row", L, Pattern.ROW, Equip.BARBELL, rest = 120),
        e("db_row", "Dumbbell row", L, Pattern.ROW, Equip.DUMBBELL),
        e("tbar_row", "T-bar row", L, Pattern.ROW, Equip.BARBELL, rest = 120),
        e("kb_row", "Kettlebell row", L, Pattern.ROW, Equip.KETTLEBELL),
        e("face_pull", "Face pull", L, Pattern.ROW, Equip.CABLE, small = true, rest = 60),
        e("rear_delt", "Rear delt fly", L, Pattern.RAISE, Equip.MACHINE, small = true, rest = 60),
        e("pullover", "Cable pullover", L, Pattern.PULL, Equip.CABLE, small = true, rest = 60),
        e("bb_curl", "Barbell curl", L, Pattern.CURL, Equip.BARBELL, small = true, rest = 60),
        e("db_curl", "Dumbbell curl", L, Pattern.CURL, Equip.DUMBBELL, small = true, rest = 60),
        e("hammer_curl", "Hammer curl", L, Pattern.CURL, Equip.DUMBBELL, small = true, rest = 60),
        e("cable_curl", "Cable curl", L, Pattern.CURL, Equip.CABLE, small = true, rest = 60),
        e("preacher_curl", "Preacher curl", L, Pattern.CURL, Equip.MACHINE, small = true, rest = 60),
        e("shrug", "Shrug", L, Pattern.CARRY, Equip.DUMBBELL, rest = 60),
        // Legs
        e("squat", "Squat", G, Pattern.SQUAT, Equip.BARBELL, rest = 150),
        e("front_squat", "Front squat", G, Pattern.SQUAT, Equip.BARBELL, rest = 150),
        e("goblet_squat", "Goblet squat", G, Pattern.SQUAT, Equip.KETTLEBELL),
        e("leg_press", "Leg press", G, Pattern.SQUAT, Equip.MACHINE, rest = 120),
        e("hack_squat", "Hack squat", G, Pattern.SQUAT, Equip.MACHINE, rest = 120),
        e("smith_squat", "Smith machine squat", G, Pattern.SQUAT, Equip.MACHINE, rest = 120),
        e("lunge", "Lunge", G, Pattern.SQUAT, Equip.DUMBBELL),
        e("split_squat", "Bulgarian split squat", G, Pattern.SQUAT, Equip.DUMBBELL),
        e("deadlift", "Deadlift", G, Pattern.HINGE, Equip.BARBELL, rest = 180),
        e("rdl", "Romanian deadlift", G, Pattern.HINGE, Equip.BARBELL, rest = 120),
        e("db_rdl", "Dumbbell Romanian deadlift", G, Pattern.HINGE, Equip.DUMBBELL),
        e("kb_swing", "Kettlebell swing", G, Pattern.HINGE, Equip.KETTLEBELL, rest = 60),
        e("hip_thrust", "Hip thrust", G, Pattern.HINGE, Equip.BARBELL),
        e("glute_mc", "Glute kickback machine", G, Pattern.HINGE, Equip.MACHINE, small = true, rest = 60),
        e("leg_curl", "Leg curl", G, Pattern.CURL, Equip.MACHINE, rest = 60),
        e("seated_leg_curl", "Seated leg curl", G, Pattern.CURL, Equip.MACHINE, rest = 60),
        e("leg_ext", "Leg extension", G, Pattern.CURL, Equip.MACHINE, rest = 60),
        e("adductor", "Hip adductor", G, Pattern.SQUAT, Equip.MACHINE, rest = 60),
        e("abductor", "Hip abductor", G, Pattern.SQUAT, Equip.MACHINE, rest = 60),
        e("calf_raise", "Standing calf raise", G, Pattern.RAISE, Equip.MACHINE, rest = 60),
        e("seated_calf", "Seated calf raise", G, Pattern.RAISE, Equip.MACHINE, rest = 60),
        e("step_up", "Step-up", G, Pattern.SQUAT, Equip.DUMBBELL),
        // Core and cardio
        e("plank", "Plank (seconds)", C, Pattern.CORE, Equip.BODYWEIGHT, rest = 60),
        e("crunch_mc", "Crunch machine", C, Pattern.CORE, Equip.MACHINE, rest = 60),
        e("cable_crunch", "Cable crunch", C, Pattern.CORE, Equip.CABLE, rest = 60),
        e("hanging_raise", "Hanging leg raise", C, Pattern.CORE, Equip.BODYWEIGHT, rest = 60),
        e("situp", "Sit-up", C, Pattern.CORE, Equip.BODYWEIGHT, rest = 60),
        e("russian_twist", "Russian twist", C, Pattern.CORE, Equip.KETTLEBELL, rest = 60),
        e("back_ext", "Back extension", C, Pattern.HINGE, Equip.BODYWEIGHT, rest = 60),
        e("pallof", "Pallof press", C, Pattern.CORE, Equip.CABLE, small = true, rest = 60),
        e("farmer_walk", "Farmer walk", C, Pattern.CARRY, Equip.DUMBBELL, rest = 90),
        e("treadmill", "Treadmill (minutes)", C, Pattern.CARDIO, Equip.MACHINE, rest = 30),
        e("bike", "Bike (minutes)", C, Pattern.CARDIO, Equip.MACHINE, rest = 30),
        e("rower", "Rowing machine (minutes)", C, Pattern.CARDIO, Equip.MACHINE, rest = 30),
        e("stairs", "Stair climber (minutes)", C, Pattern.CARDIO, Equip.MACHINE, rest = 30),
        e("jump_rope", "Jump rope (minutes)", C, Pattern.CARDIO, Equip.BODYWEIGHT, rest = 30),
    )

    private val byId = builtIn.associateBy { it.id }

    fun get(id: String): Exercise? = byId[id]
}

/** One exercise slot in a routine. */
data class RoutineItem(val exId: String, val sets: Int = 3)

data class Routine(val id: String, val name: String, val items: List<RoutineItem>)

enum class Template(val label: String) { PPL("PUSH/PULL/LEGS"), FULL_BODY("FULL BODY 3X"), FREE("I'LL GO FREE") }

object Templates {
    fun routines(t: Template): List<Routine> = when (t) {
        Template.PPL -> listOf(
            Routine("push", "Push", listOf(
                RoutineItem("bench"), RoutineItem("db_shoulder_press"), RoutineItem("db_incline"),
                RoutineItem("lateral_raise"), RoutineItem("pushdown"),
            )),
            Routine("pull", "Pull", listOf(
                RoutineItem("lat_pulldown"), RoutineItem("cable_row"), RoutineItem("face_pull"),
                RoutineItem("db_curl"), RoutineItem("hammer_curl", 2),
            )),
            Routine("legs", "Legs", listOf(
                RoutineItem("leg_press"), RoutineItem("rdl"), RoutineItem("leg_curl"),
                RoutineItem("leg_ext"), RoutineItem("calf_raise"),
            )),
        )
        Template.FULL_BODY -> listOf(
            Routine("fb_a", "Full body A", listOf(
                RoutineItem("squat"), RoutineItem("bench"), RoutineItem("cable_row"),
                RoutineItem("lateral_raise", 2), RoutineItem("plank", 2),
            )),
            Routine("fb_b", "Full body B", listOf(
                RoutineItem("rdl"), RoutineItem("ohp"), RoutineItem("lat_pulldown"),
                RoutineItem("leg_curl", 2), RoutineItem("db_curl", 2),
            )),
            Routine("fb_c", "Full body C", listOf(
                RoutineItem("leg_press"), RoutineItem("db_incline"), RoutineItem("db_row"),
                RoutineItem("pushdown", 2), RoutineItem("cable_crunch", 2),
            )),
        )
        Template.FREE -> emptyList()
    }
}
