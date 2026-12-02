package app.blobfit.core

enum class Group(val label: String) { PUSH("PUSH"), PULL("PULL"), LEGS("LEGS"), CORE("CORE") }

enum class Pattern { PRESS, PULL, SQUAT, HINGE, CURL, ROW, RAISE, CORE, CARRY, CARDIO }

enum class Equip(val short: String, val step: Int) {
    BARBELL("BB", 250), DUMBBELL("DB", 200), KETTLEBELL("KB", 400), MACHINE("MC", 500), CABLE("CB", 250), BODYWEIGHT("BW", 250)
}

/** What a set records. */
enum class LogType {
    /** Weight and reps. */
    WEIGHT_REPS,
    /** Reps, with optional extra weight. */
    BW_REPS,
    /** Seconds (holds) or minutes (cardio) in the reps field. */
    TIME,
    /** Assistance kg on an assisted machine: less is harder. */
    ASSIST,
    /** Weight carried for a number of seconds. */
    WEIGHT_TIME,
}

/** How the next session's suggestion moves. */
enum class Prog { LINEAR, DOUBLE, REPS_THEN_LOAD, ASSIST_DOWN, TIME_UP, TIME_THEN_LOAD }

enum class Measure { REPS, SEC, MIN }

data class Exercise(
    val id: String,
    val name: String,
    val group: Group,
    val pattern: Pattern,
    val equip: Equip,
    /** Default rest between sets, in seconds. */
    val rest: Int = 90,
    val log: LogType = LogType.WEIGHT_REPS,
    val prog: Prog = Prog.DOUBLE,
    /** First time weight in hundredths of a kg. */
    val start: Int = 0,
    /** Weight step in hundredths of a kg, 0 means the equipment default. */
    val step: Int = 0,
    /** Target reps (or seconds/minutes) when there is no range. */
    val reps: Int = 10,
    val repMin: Int = 0,
    val repMax: Int = 0,
    /** Seconds or minutes added when a timed target was reached. */
    val timeStep: Int = 0,
    val aliases: List<String> = emptyList(),
) {
    val bodyweight get() = equip == Equip.BODYWEIGHT
    val custom get() = id.startsWith("c_")
    val assisted get() = log == LogType.ASSIST
    val timed get() = log == LogType.TIME
    val unit get() = when {
        log == LogType.TIME && pattern == Pattern.CARDIO -> Measure.MIN
        log == LogType.TIME || log == LogType.WEIGHT_TIME -> Measure.SEC
        else -> Measure.REPS
    }
    val defaultStep get() = if (step > 0) step else equip.step
}

object Library {
    val builtIn: List<Exercise> get() = Catalog.exercises

    /** Old ids from earlier builds. */
    private val renamed = mapOf("pullover" to "straight_arm_pulldown")

    private val byId by lazy { builtIn.associateBy { it.id } }

    fun get(id: String): Exercise? = byId[id] ?: renamed[id]?.let { byId[it] }
}

/** One exercise slot in a routine. */
data class RoutineItem(val exId: String, val sets: Int = 3)

data class Routine(val id: String, val name: String, val items: List<RoutineItem>)

enum class Template(val label: String) { FULL_BODY("FULL BODY 3X"), PPL("PUSH/PULL/LEGS"), CUSTOM("BUILD MY OWN"), FREE("I'LL GO FREE") }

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
        Template.CUSTOM, Template.FREE -> emptyList()
    }
}
