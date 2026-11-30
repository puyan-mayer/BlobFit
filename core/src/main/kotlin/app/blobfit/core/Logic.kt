package app.blobfit.core

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Weight and reps suggested for the next set. */
data class Suggestion(val weight: Int, val reps: Int, val progressed: Boolean = false)

/** Prefill and auto progression. */
object Progression {
    /**
     * Suggestion for the first set of [ex] in a new session, based on every working set of
     * the last session that had it.
     */
    fun suggest(db: Db, ex: Exercise, excludeWorkout: Long? = null): Suggestion {
        val cfg = db.config(ex.id)
        val lastWorkoutId = db.sets.lastOrNull { it.exId == ex.id && it.workoutId != excludeWorkout }?.workoutId
            ?: return Suggestion(ex.start, if (cfg.hasRange) cfg.repMin else cfg.reps)
        val last = db.sets.filter { it.workoutId == lastWorkoutId && it.exId == ex.id }
        // Working weight: the heaviest load, or for assisted machines the most help used.
        val w = last.maxOf { it.weight }
        val minReps = last.minOf { it.reps }
        val step = db.stepFor(ex)
        val dir = if (ex.assisted) -1 else 1
        fun up(weight: Int) = (weight + dir * step).coerceAtLeast(0)

        if (ex.prog == Prog.TIME_UP && !cfg.hasRange) {
            val add = ex.timeStep.coerceAtLeast(1)
            return if (minReps >= cfg.reps) Suggestion(w, minReps + add, true) else Suggestion(w, cfg.reps)
        }
        if (cfg.hasRange) {
            if (minReps >= cfg.repMax) {
                // Without load (or, when assisted, without help) reps keep the top of the range
                // until weight is added by hand.
                if (w == 0) return Suggestion(0, cfg.repMax, false)
                return Suggestion(up(w), cfg.repMin, true)
            }
            val next = (minReps + 1).coerceIn(cfg.repMin, cfg.repMax)
            return Suggestion(w, next, minReps >= cfg.repMin)
        }
        val allHit = minReps >= cfg.reps
        return when {
            w == 0 && allHit -> Suggestion(0, minReps + 1, true)
            w == 0 -> Suggestion(0, cfg.reps)
            allHit -> Suggestion(up(w), cfg.reps, true)
            else -> Suggestion(w, cfg.reps)
        }
    }

    /** Is this set a personal record compared to all earlier sets of the exercise? */
    fun isPr(db: Db, ex: Exercise, weight: Int, reps: Int): Boolean {
        val prior = db.sets.filter { it.exId == ex.id }
        if (prior.isEmpty() || reps <= 0) return false
        // Assisted machines: less help is better.
        val best = if (ex.assisted) prior.minOf { it.weight } else prior.maxOf { it.weight }
        val better = if (ex.assisted) weight < best else weight > best
        if (better) return true
        if (weight == best) return reps > prior.filter { it.weight == best }.maxOf { it.reps }
        return false
    }
}

/** Week based stats: weekly goal, streak, XP, levels and the blob's body. */
class Stats(val db: Db, val now: Long) {
    val zone = db.zone

    fun weekOf(t: Long): LocalDate =
        Instant.ofEpochMilli(t).atZone(zone).toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    val thisWeek: LocalDate = weekOf(now)
    val finished = db.finishedWorkouts()
    val perWeek: Map<LocalDate, Int> = finished.groupingBy { weekOf(it.start) }.eachCount()
    val goal = db.weeklyGoal

    val doneThisWeek get() = perWeek[thisWeek] ?: 0

    private val firstWeek: LocalDate? = finished.minOfOrNull { it.start }?.let { weekOf(it) }

    /** All weeks from the first workout up to this week. */
    val weeks: List<LocalDate> = buildList {
        var w = firstWeek ?: return@buildList
        while (!w.isAfter(thisWeek)) { add(w); w = w.plusWeeks(1) }
    }

    fun hit(week: LocalDate) = (perWeek[week] ?: 0) >= goal

    val streak: Int get() {
        var n = if (hit(thisWeek)) 1 else 0
        var w = thisWeek.minusWeeks(1)
        while (firstWeek != null && !w.isBefore(firstWeek) && hit(w)) { n++; w = w.minusWeeks(1) }
        return n
    }

    val bestStreak: Int get() {
        var best = 0; var run = 0
        for (w in weeks) { if (hit(w)) { run++; best = maxOf(best, run) } else if (w != thisWeek) run = 0 }
        return maxOf(best, streak)
    }

    /** Last 12 weeks, oldest first: workouts done per week. */
    fun grid(): List<Pair<LocalDate, Int>> = (11 downTo 0).map { thisWeek.minusWeeks(it.toLong()) }.map { it to (perWeek[it] ?: 0) }

    // ---- XP and level ----
    val totalSets get() = db.sets.size
    val totalPrs get() = db.sets.count { it.pr }
    val xp: Int get() = totalSets * XP_SET + finished.size * XP_WORKOUT + totalPrs * XP_PR
    val level get() = levelFor(xp)

    // ---- blob body ----
    /** 0 weak, 1 normal, 2 strong for Push, Pull and Legs. */
    val body: Map<Group, Int> by lazy { computeBody() }
    val sleepy: Boolean get() {
        if (finished.isEmpty() || doneThisWeek > 0) return false
        val last = thisWeek.minusWeeks(1)
        return !weeks.contains(last) || !hit(last)
    }

    /** Weekly goals missed in a row, counting back from last week. Zero once this week has a workout. */
    val missedWeeks: Int get() {
        if (finished.isEmpty() || doneThisWeek > 0) return 0
        var n = 0
        var w = thisWeek.minusWeeks(1)
        while (n < 52 && !hit(w)) { n++; if (firstWeek == null || !w.isAfter(firstWeek)) break; w = w.minusWeeks(1) }
        return n
    }

    /** Two or more missed weeks in a row: tired, not chubby. */
    val tired get() = missedWeeks >= 2

    /** Days since the last finished workout, or -1 when there is none. */
    val daysAway: Int get() {
        val last = finished.maxOfOrNull { it.end ?: it.start } ?: return -1
        return ((now - last) / 86_400_000L).toInt()
    }

    private fun computeBody(): Map<Group, Int> {
        val pts = mutableMapOf(Group.PUSH to 3, Group.PULL to 3, Group.LEGS to 3)
        val byWeek = finished.groupBy { weekOf(it.start) }
        for (w in weeks) {
            val ws = byWeek[w] ?: emptyList()
            val gains = HashMap<Group, Int>()
            for (wo in ws) {
                val groups = db.setsOf(wo.id).groupingBy { db.exercise(it.exId)?.group }.eachCount()
                for (g in pts.keys) if ((groups[g] ?: 0) >= 2) gains[g] = (gains[g] ?: 0) + 1
            }
            // Growth only goes up. A missed week makes the blob tired (see sleepy), never chubby or weaker.
            for (g in pts.keys) pts[g] = (pts[g]!! + minOf(3, gains[g] ?: 0)).coerceAtMost(MAX_POINTS)
        }
        return pts.mapValues { lvl(it.value) }
    }

    private fun lvl(p: Int) = when { p < 3 -> 0; p < 6 -> 1; else -> 2 }

    /** Exercise history: top weight per session (time to weight), oldest first. */
    fun topWeights(exId: String, sinceDays: Int = 92): List<Pair<Long, Int>> {
        val since = now - sinceDays * 86_400_000L
        return db.sets.filter { it.exId == exId && it.time >= since }.groupBy { it.workoutId }
            .map { (_, l) -> l.first().time to l.maxOf { it.weight } }.sortedBy { it.first }
    }

    fun volume(workoutId: Long): Long = db.setsOf(workoutId).sumOf { it.weight.toLong() * it.reps } / 100

    companion object {
        const val XP_SET = 10
        const val XP_WORKOUT = 50
        const val XP_PR = 25
        const val MAX_POINTS = 9

        /** Total XP needed to reach [level]: 0, 100, 300, 600, 1000... */
        fun xpFor(level: Int) = 50 * (level - 1) * level
        fun levelFor(xp: Int): Int { var l = 1; while (xpFor(l + 1) <= xp) l++; return l }
    }
}

enum class Tier(val label: String, val color: Int) {
    BRONZE("BRONZE", 0xFFC07A45.toInt()),
    SILVER("SILVER", 0xFFC9CED8.toInt()),
    GOLD("GOLD", Pal.GOLD),
    PLATINUM("PLATINUM", 0xFF9FE3E0.toInt()),
}

class Trophy(
    val id: String,
    val name: String,
    val tier: Tier,
    val how: String,
    val secret: Boolean = false,
    val progress: (Stats) -> Pair<Long, Long>,
)

/** First draft of the v1 trophy list (16 trophies). */
object Trophies {
    private fun maxWorkoutVolume(s: Stats) = s.finished.maxOfOrNull { s.volume(it.id) } ?: 0L
    private fun totalVolume(s: Stats) = s.db.sets.sumOf { it.weight.toLong() * it.reps } / 100
    private fun anySetHour(s: Stats, hours: IntRange) = s.db.sets.any {
        Instant.ofEpochMilli(it.time).atZone(s.zone).hour in hours
    }
    private fun balancedWeek(s: Stats): Boolean = s.finished.groupBy { s.weekOf(it.start) }.values.any { ws ->
        val groups = ws.flatMap { s.db.setsOf(it.id) }.mapNotNull { s.db.exercise(it.exId)?.group }.toSet()
        groups.containsAll(listOf(Group.PUSH, Group.PULL, Group.LEGS))
    }
    private fun b(v: Boolean) = (if (v) 1L else 0L) to 1L

    val all: List<Trophy> = listOf(
        Trophy("hatched", "Hello world", Tier.BRONZE, "Hatch your egg.", secret = true) { b(it.db.sets.isNotEmpty()) },
        Trophy("first_workout", "First sweat", Tier.BRONZE, "Finish your first workout.") { it.finished.size.toLong().coerceAtMost(1) to 1 },
        Trophy("ten_workouts", "Regular", Tier.SILVER, "Finish 10 workouts.") { it.finished.size.toLong().coerceAtMost(10) to 10 },
        Trophy("fifty_workouts", "Gym furniture", Tier.GOLD, "Finish 50 workouts.") { it.finished.size.toLong().coerceAtMost(50) to 50 },
        Trophy("goal_week", "Week won", Tier.BRONZE, "Hit your weekly goal once.") { it.bestStreak.toLong().coerceAtMost(1) to 1 },
        Trophy("streak4", "Four in a row", Tier.SILVER, "Hit your weekly goal 4 weeks in a row.") { it.bestStreak.toLong().coerceAtMost(4) to 4 },
        Trophy("streak12", "Unstoppable", Tier.PLATINUM, "Hit your weekly goal 12 weeks in a row.") { it.bestStreak.toLong().coerceAtMost(12) to 12 },
        Trophy("first_pr", "New best", Tier.BRONZE, "Set your first personal record.") { it.totalPrs.toLong().coerceAtMost(1) to 1 },
        Trophy("pr25", "PR hunter", Tier.GOLD, "Set 25 personal records.") { it.totalPrs.toLong().coerceAtMost(25) to 25 },
        Trophy("tonne", "One tonne", Tier.SILVER, "Lift 1000 kg in one workout.") { maxWorkoutVolume(it).coerceAtMost(1000) to 1000 },
        Trophy("hundred_t", "Mountain mover", Tier.PLATINUM, "Lift 100 t in total.") { totalVolume(it).coerceAtMost(100_000) to 100_000 },
        Trophy("balanced", "Balanced week", Tier.SILVER, "Train Push, Pull and Legs in one week.") { b(balancedWeek(it)) },
        Trophy("chicken_legs", "Chicken legs no more", Tier.GOLD, "Grow your blob's legs to stompers.") { (it.body[Group.LEGS] ?: 0).toLong() to 2 },
        Trophy("early_bird", "Early bird", Tier.BRONZE, "Log a set before 7 AM.", secret = true) { b(anySetHour(it, 0..6)) },
        Trophy("night_owl", "Night owl", Tier.BRONZE, "Log a set after 10 PM.", secret = true) { b(anySetHour(it, 22..23)) },
        Trophy("combo", "Combo master", Tier.SILVER, "Do 3 supersets in one workout.", secret = true) {
            (it.db.int("maxSupersets", 0).toLong().coerceAtMost(3)) to 3
        },
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }

    /** Trophies that are earned now but not stored yet. */
    fun newlyEarned(db: Db, stats: Stats): List<Trophy> = all.filter { t ->
        t.id !in db.trophies && t.progress(stats).let { (c, g) -> c >= g }
    }
}

/** T9 search over exercise names. */
object T9 {
    private val map: Map<Char, Char> = buildMap {
        val keys = listOf("2" to "abc", "3" to "def", "4" to "ghi", "5" to "jkl", "6" to "mno", "7" to "pqrs", "8" to "tuv", "9" to "wxyz")
        for ((d, letters) in keys) for (c in letters) put(c, d[0])
        put('ä', '2'); put('ö', '6'); put('ü', '8'); put('ß', '7')
    }

    fun digits(s: String): String = s.lowercase().mapNotNull { if (it.isDigit()) it else map[it] }.joinToString("")

    /**
     * Score how well [name] matches the typed [keys]: 3 for a word starting with the keys,
     * 2 for a match anywhere in a word, 1 for a loose in-order match, 0 for no match.
     */
    fun score(name: String, keys: String): Int {
        if (keys.isEmpty()) return 1
        val lower = name.lowercase()
        val words = lower.split(' ', '-', '(').filter { it.isNotEmpty() }.map { digits(it) }
        if (words.any { it.startsWith(keys) }) return 3
        // In-order match that starts at the beginning of a word: "26" finds Bench and Cable row.
        val full = digits(lower.filter { it.isLetterOrDigit() || it == ' ' }.replace(" ", ""))
        val starts = ArrayList<Int>()
        var idx = 0
        for (w in words) { starts += idx; idx += w.length }
        for (st in starts) {
            if (st >= full.length || full[st] != keys[0]) continue
            var i = 0
            for (c in full.substring(st)) if (i < keys.length && c == keys[i]) i++
            if (i == keys.length) return 2
        }
        return if (full.contains(keys)) 1 else 0
    }

    /** Letters for multi-tap text entry. */
    val letters = mapOf(
        '1' to ".,!?1", '2' to "abc2", '3' to "def3", '4' to "ghi4", '5' to "jkl5",
        '6' to "mno6", '7' to "pqrs7", '8' to "tuv8", '9' to "wxyz9", '0' to " 0",
    )
}
