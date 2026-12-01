package app.blobfit.core

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

class Trophy(
    val id: String,
    val name: String,
    val tier: Tier,
    val how: String,
    val secret: Boolean = false,
    /** Shown instead of [how] while a secret trophy is locked. */
    val teaser: String = "",
    val progress: (TrophyFacts) -> Pair<Long, Long>,
)

/** Counters the app keeps for trophies that history alone cannot tell. */
object Counters {
    const val POKES = "c_pokes"
    const val KEYS = "c_keys"
    const val UNDOS = "c_undos"
    const val RESTS = "c_rests"
    const val ABOUT = "c_about"
    const val CODE = "c_code"
    const val WAKEUPS = "c_wakeups"
    const val ROUTINES = "c_routines"
    const val TROPHIES_IN_WORKOUT = "c_trophies_workout"
}

fun Db.count(key: String) = int(key, 0).toLong()
fun Db.bump(key: String, n: Int = 1) = putInt(key, int(key, 0) + n)
/** For counters that change on every key press: memory now, storage on [Db.flush]. */
fun Db.bumpLater(key: String) = putLater(key, (int(key, 0) + 1).toString())
fun Db.best(key: String, v: Int) { if (v > int(key, 0)) putInt(key, v) }

/** Everything the trophies look at, worked out once per check. */
class TrophyFacts(val s: Stats) {
    val db = s.db
    private val zone = s.zone
    private fun ex(id: String) = db.exercise(id)
    private fun time(t: Long) = Instant.ofEpochMilli(t).atZone(zone)

    /** Sets of finished workouts, by workout, oldest first. Timed exercises are left out of rep and kg counts. */
    val workouts = s.finished.sortedBy { it.start }
    val setsBy = workouts.associate { w -> w.id to db.setsOf(w.id).sortedBy { it.time } }
    private val liftSets = db.sets.filter { ex(it.exId)?.timed == false }
    private fun lifts(wid: Long) = setsBy[wid].orEmpty().filter { ex(it.exId)?.timed == false }

    val weeksHit = s.weeks.count { s.hit(it) }.toLong()
    val weekendPair = workouts.map { time(it.start).toLocalDate() }.toSet().let { days ->
        days.any { it.dayOfWeek == DayOfWeek.SATURDAY && it.plusDays(1) in days }
    }
    val prsInWorkoutBest = setsBy.values.maxOfOrNull { l -> l.count { it.pr } }?.toLong() ?: 0
    val volumeBest = workouts.maxOfOrNull { s.volume(it.id) } ?: 0
    val volumeTotal = liftSets.sumOf { it.weight.toLong() * it.reps } / 100
    val setWeightBest = liftSets.filter { ex(it.exId)?.assisted == false }.maxOfOrNull { it.weight / 100 }?.toLong() ?: 0
    /** Best ratio of heaviest to first weight on any exercise, in percent. */
    val doubled = liftSets.filter { ex(it.exId)?.assisted == false }.groupBy { it.exId }.values.maxOfOrNull { l ->
        val first = l.minByOrNull { it.time }!!.weight
        if (first <= 0) 0L else l.maxOf { it.weight } * 100L / first
    } ?: 0
    val distinct = db.sets.map { it.exId }.toSet().size.toLong()
    private fun groupOf(wid: Long) = setsBy[wid].orEmpty().mapNotNull { ex(it.exId)?.group }
    val legsWorkouts = workouts.count { w -> groupOf(w.id).let { g -> g.isNotEmpty() && g.count { it == Group.LEGS } * 2 >= g.size } }.toLong()
    val pplWeek = workouts.groupBy { s.weekOf(it.start) }.values.maxOfOrNull { ws ->
        ws.flatMap { groupOf(it.id) }.filter { it != Group.CORE }.toSet().size
    }?.toLong() ?: 0
    val body = s.body
    val early = db.sets.any { Rules.isMorning(time(it.time).hour) }
    val late = db.sets.any { Rules.isNight(time(it.time).hour) }
    val midnight = db.sets.any { time(it.time).let { t -> t.hour == 0 && t.minute == 0 } }
    val xmas = workouts.any { time(it.start).let { t -> t.monthValue == 12 && t.dayOfMonth in 24..26 } }
    val reps42 = workouts.any { lifts(it.id).sumOf { s -> s.reps } == 42 }
    val vol1337 = workouts.any { lifts(it.id).sumOf { s -> s.weight.toLong() * s.reps } == 133_700L }
    val oneRep = liftSets.any { it.reps == 1 }
    val zeroKg = liftSets.any { it.weight == 0 && ex(it.exId)?.equip != Equip.BODYWEIGHT }
    val sameExBest = setsBy.values.maxOfOrNull { l -> l.groupingBy { it.exId }.eachCount().values.maxOrNull() ?: 0 }?.toLong() ?: 0
    val exInWorkoutBest = setsBy.values.maxOfOrNull { l -> l.map { it.exId }.toSet().size }?.toLong() ?: 0
    val oneSetWorkout = setsBy.values.any { it.size == 1 }
    /** Longest run of sets of one exercise in a workout where each is heavier than the one before. */
    val risingBest = setsBy.values.maxOfOrNull { l ->
        l.groupBy { it.exId }.values.maxOfOrNull { sets ->
            var best = 1; var run = 1
            for (i in 1 until sets.size) { run = if (sets[i].weight > sets[i - 1].weight) run + 1 else 1; best = maxOf(best, run) }
            best
        } ?: 0
    }?.toLong() ?: 0
    val longRest = setsBy.values.any { l -> l.zipWithNext().any { (a, b) -> b.time - a.time >= 10 * 60_000L } }
    /** A workout after 3 or more weeks without one. */
    val comeback = workouts.zipWithNext().any { (a, b) -> b.start - (a.end ?: a.start) >= Rules.WELCOME_BACK_DAYS * 86_400_000L }
    val unlocked = db.trophies.size.toLong()
}

/** The 49 trophies for v1, from trophies.json. */
object Trophies {
    private fun b(v: Boolean) = (if (v) 1L else 0L) to 1L
    private fun n(v: Long, goal: Long) = v.coerceAtMost(goal) to goal
    private fun t(id: String, name: String, tier: Tier, how: String, p: (TrophyFacts) -> Pair<Long, Long>) = Trophy(id, name, tier, how, progress = p)
    private fun x(id: String, name: String, tier: Tier, how: String, teaser: String, p: (TrophyFacts) -> Pair<Long, Long>) =
        Trophy(id, name, tier, how, secret = true, teaser = teaser, progress = p)
    private val B = Tier.BRONZE; private val S = Tier.SILVER; private val G = Tier.GOLD; private val P = Tier.PLATINUM

    val all: List<Trophy> = listOf(
        // Consistency
        t("first_sweat", "First Sweat", B, "Finish your first workout.") { n(it.workouts.size.toLong(), 1) },
        t("week_won", "Week Won", B, "Hit your weekly goal once.") { n(it.weeksHit, 1) },
        t("regular", "Regular", S, "Finish 10 workouts.") { n(it.workouts.size.toLong(), 10) },
        t("four_in_a_row", "Four in a Row", S, "Hit your weekly goal 4 weeks in a row.") { n(it.s.bestStreak.toLong(), 4) },
        t("weekend_warrior", "Weekend Warrior", B, "Train on a Saturday and the Sunday after.") { b(it.weekendPair) },
        t("gym_furniture", "Gym Furniture", G, "Finish 50 workouts.") { n(it.workouts.size.toLong(), 50) },
        t("unstoppable", "Unstoppable", P, "Hit your weekly goal 12 weeks in a row.") { n(it.s.bestStreak.toLong(), 12) },
        // Strength
        t("new_best", "New Best", B, "Set your first personal record.") { n(it.s.totalPrs.toLong(), 1) },
        t("pr_parade", "PR Parade", S, "Set 3 PRs in one workout.") { n(it.prsInWorkoutBest, 3) },
        t("one_tonne", "One Tonne", B, "Lift 1,000 kg in one workout.") { n(it.volumeBest, 1000) },
        t("triple_digits", "Triple Digits", S, "Lift 100 kg in a single set.") { n(it.setWeightBest, 100) },
        t("double_up", "Double Up", G, "Double your first weight on any exercise.") { n(it.doubled, 200) },
        t("pr_hunter", "PR Hunter", G, "Set 25 personal records.") { n(it.s.totalPrs.toLong(), 25) },
        t("mountain_mover", "Mountain Mover", P, "Lift 250 t in total.") { n(it.volumeTotal, 250_000) },
        // Variety
        t("explorer", "Explorer", B, "Try 10 different exercises.") { n(it.distinct, 10) },
        t("leg_day_survivor", "Leg Day Survivor", B, "Finish your first Legs workout.") { n(it.legsWorkouts, 1) },
        t("own_recipe", "Own Recipe", B, "Build your own routine.") { n(it.db.count(Counters.ROUTINES), 1) },
        t("balanced_week", "Balanced Week", S, "Train Push, Pull and Legs in one week.") { n(it.pplWeek, 3) },
        t("big_guns", "Big Guns", S, "Grow your blob's arms to strong.") { b((it.body[Group.PUSH] ?: 0) >= 2) },
        t("wingspan", "Wingspan", S, "Grow your blob's back to a V.") { b((it.body[Group.PULL] ?: 0) >= 2) },
        t("no_more_chicken", "No More Chicken", G, "Grow your blob's legs to stompers.") { b((it.body[Group.LEGS] ?: 0) >= 2) },
        t("peak_blob", "Peak Blob", P, "Max out arms, back and legs.") { n(it.body.values.count { v -> v >= 2 }.toLong(), 3) },
        // Fun
        x("early_bird", "Early Bird", B, "Do a set before ${"%02d".format(Rules.MORNING_UNTIL)}:00.", "The early blob gets the gains.") { b(it.early) },
        x("night_owl", "Night Owl", B, "Do a set after ${Rules.NIGHT_FROM}:00.", "Who lifts at this hour?") { b(it.late) },
        x("midnight_snack", "Midnight Snack", S, "Do a set at exactly 00:00.", "Timing is everything.") { b(it.midnight) },
        x("jingle_lifts", "Jingle Lifts", B, "Train between Dec 24 and 26.", "Ho ho ho.") { b(it.xmas) },
        x("the_answer", "The Answer", B, "Do exactly 42 reps in one workout.", "Life, the universe and reps.") { b(it.reps42) },
        x("elite", "Elite", S, "Lift exactly 1,337 kg in one workout.", "Gamers will know.") { b(it.vol1337) },
        x("just_one_rep", "Just One Rep", B, "Log a set of exactly 1 rep.", "Sometimes once is enough.") { b(it.oneRep) },
        x("air_lifter", "Air Lifter", B, "Log a set at 0 kg.", "Lighter than it looks.") { b(it.zeroKg) },
        x("groundhog_day", "Groundhog Day", S, "Do 10 sets of one exercise in a workout.", "Haven't we done this before?") { n(it.sameExBest, 10) },
        x("all_you_can_lift", "All You Can Lift", S, "Do 8 different exercises in one workout.", "One of everything, please.") { n(it.exInWorkoutBest, 8) },
        x("minimalist", "Minimalist", B, "Finish a workout with just 1 set.", "Still counts!") { b(it.oneSetWorkout) },
        x("pyramid_scheme", "Pyramid Scheme", S, "Add weight on 5 sets in a row of a move.", "Up, up, up, up, up.") { n(it.risingBest, 5) },
        x("coffee_break", "Coffee Break", B, "Rest 10+ minutes between two sets.", "Take your time.") { b(it.longRest) },
        x("hello_world", "Hello World", B, "Hatch your egg.", "Something is wiggling...") { b(it.db.sets.isNotEmpty()) },
        t("name_tag", "Name Tag", B, "Give your blob a name.") { b(it.db.onboarded && it.db.blobName.isNotBlank()) },
        x("boop", "Boop", B, "Poke your blob 10 times.", "It looks squishy.") { n(it.db.count(Counters.POKES), 10) },
        x("rise_and_shine", "Rise and Shine", B, "Wake your sleepy blob with a workout.", "Shh, someone is napping.") { n(it.db.count(Counters.WAKEUPS), 1) },
        x("welcome_back", "Welcome Back", S, "Train again after ${Rules.WELCOME_BACK_DAYS / 7} weeks away.", "Your blob missed you.") { b(it.comeback) },
        x("cheat_code", "Cheat Code", B, "Type 2562 (B-L-O-B) on the Home screen.", "Try spelling something.") { n(it.db.count(Counters.CODE), 1) },
        x("fine_print", "Fine Print", B, "Read the About screen to the end.", "Nobody reads the credits.") { n(it.db.count(Counters.ABOUT), 1) },
        x("oops", "Oops", B, "Undo or delete 10 sets.", "Happens to everyone.") { n(it.db.count(Counters.UNDOS), 10) },
        x("thumb_day", "Thumb Day", B, "Press 1,000 keys in the app.", "Your thumbs train too.") { n(it.db.count(Counters.KEYS), 1000) },
        t("rest_respecter", "Rest Respecter", B, "Let the rest timer run out 50 times.") { n(it.db.count(Counters.RESTS), 50) },
        t("trophy_shelf", "Trophy Shelf", B, "Unlock 10 trophies.") { n(it.unlocked, 10) },
        x("triple_toast", "Triple Toast", S, "Unlock 3 trophies in one workout.", "Toast, toast, toast.") { n(it.db.count(Counters.TROPHIES_IN_WORKOUT), 3) },
        t("half_shelf", "Half the Shelf", G, "Unlock half of all trophies.") { n(it.unlocked * 2, (count - 1).toLong()) },
        t("blob_legend", "Blob Legend", P, "Unlock every other trophy.") { f -> n(f.db.trophies.keys.count { it != "blob_legend" }.toLong(), (count - 1).toLong()) },
    )

    private val count get() = 49

    fun byId(id: String) = all.firstOrNull { it.id == id }

    /** Trophies that are earned now but not stored yet. */
    fun newlyEarned(db: Db, stats: Stats): List<Trophy> {
        val f = TrophyFacts(stats)
        return all.filter { t -> t.id !in db.trophies && t.progress(f).let { (c, g) -> c >= g } }
    }

    fun progress(t: Trophy, stats: Stats) = t.progress(TrophyFacts(stats))
}
