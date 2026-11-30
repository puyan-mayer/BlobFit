package app.blobfit.core

import java.time.Instant

/**
 * Tamagotchi style growth, fully offline and computed from the training history.
 * Counters only go up: no real time decay, no care mistakes, no bad branches.
 */
enum class Stage(val workouts: Int) { EGG(0), BABY(0), KID(4), TEEN(12), ADULT(30) }

enum class Form(val secret: Boolean = false) {
    BALANCED, PUSH, PULL, LEGS, CARDIO,
    GOLDEN(true), NIGHT_OWL(true), EARLY_BIRD(true), ELDER(true),
}

/** The silhouette each form draws with. */
val Form.body: BodyForm get() = when (this) {
    Form.BALANCED -> BodyForm.MOCHI; Form.PUSH -> BodyForm.BULWARK; Form.PULL -> BodyForm.ARROW; Form.LEGS -> BodyForm.SPROUT
    Form.CARDIO -> BodyForm.BREEZE; Form.GOLDEN -> BodyForm.GOLDEN; Form.NIGHT_OWL -> BodyForm.OWL
    Form.EARLY_BIRD -> BodyForm.BIRD; Form.ELDER -> BodyForm.ELDER
}

/** One entry in the Blobdex: a stage or form reached, and when. */
data class DexEntry(val stage: Stage, val form: Form?, val time: Long)

class Evolution(val db: Db, val now: Long) {
    private val stats = Stats(db, now)
    private val zone = db.zone
    private val workouts = stats.finished.sortedBy { it.start }

    // ---- stages ----
    val stage: Stage get() = stageAt(now)

    /** The body the renderer draws (the egg is drawn separately). */
    val lifeStage: LifeStage get() = when (stage) {
        Stage.EGG, Stage.BABY -> LifeStage.BABY; Stage.KID -> LifeStage.KID; Stage.TEEN -> LifeStage.TEEN; Stage.ADULT -> LifeStage.ADULT
    }
    val bodyForm: BodyForm get() = form?.body ?: BodyForm.MOCHI

    fun stageAt(t: Long): Stage {
        if (db.sets.none { it.time <= t }) return Stage.EGG
        val n = workouts.count { it.start <= t }
        return when {
            n >= Stage.ADULT.workouts -> Stage.ADULT
            n >= Stage.TEEN.workouts -> Stage.TEEN
            n >= Stage.KID.workouts -> Stage.KID
            else -> Stage.BABY
        }
    }

    /** When the n-th finished workout started (1 based), or null. */
    private fun nth(n: Int): Long? = workouts.getOrNull(n - 1)?.start

    // ---- forms from the last 8 weeks ----
    /** The pattern of sets in the 8 weeks up to [t]. */
    fun patternAt(t: Long): Form {
        val from = t - 8 * WEEK
        val groups = db.sets.filter { it.time in from..t }.mapNotNull { db.exercise(it.exId)?.group }
        if (groups.isEmpty()) return Form.BALANCED
        val core = groups.count { it == Group.CORE }
        if (core * 100 > groups.size * 40) return Form.CARDIO
        val ppl = listOf(Group.PUSH, Group.PULL, Group.LEGS).associateWith { g -> groups.count { it == g } }
        val sum = ppl.values.sum()
        if (sum == 0) return Form.BALANCED
        val shares = ppl.mapValues { it.value * 100.0 / sum }
        if (shares.values.all { it <= 45.0 } && shares.values.all { it >= 20.0 }) return Form.BALANCED
        return when (shares.maxBy { it.value }.key) {
            Group.PUSH -> Form.PUSH; Group.PULL -> Form.PULL; else -> Form.LEGS
        }
    }

    // ---- secrets, from lifetime totals (never streaks) ----
    /** When each secret form was unlocked, if it was. */
    val secrets: Map<Form, Long> by lazy {
        val out = HashMap<Form, Long>()
        // Golden: all three groups trained in 20 different weeks.
        val weeks = HashMap<java.time.LocalDate, MutableSet<Group>>()
        for (s in db.sets.sortedBy { it.time }) {
            val g = db.exercise(s.exId)?.group ?: continue
            val set = weeks.getOrPut(stats.weekOf(s.time)) { HashSet() }
            set += g
            if (Form.GOLDEN !in out && weeks.values.count { it.containsAll(listOf(Group.PUSH, Group.PULL, Group.LEGS)) } >= 20) out[Form.GOLDEN] = s.time
        }
        fun hour(t: Long) = Instant.ofEpochMilli(t).atZone(zone).hour
        workouts.filter { hour(it.start) >= 20 }.getOrNull(SECRET_TIMES - 1)?.let { out[Form.NIGHT_OWL] = it.start }
        workouts.filter { hour(it.start) < 8 }.getOrNull(SECRET_TIMES - 1)?.let { out[Form.EARLY_BIRD] = it.start }
        // Elder: 52 goal weeks in total.
        var goalWeeks = 0
        for (w in stats.weeks) {
            if (w == stats.thisWeek && !stats.hit(w)) continue
            if (stats.hit(w)) {
                goalWeeks++
                if (goalWeeks == ELDER_WEEKS) {
                    val end = workouts.filter { stats.weekOf(it.start) == w }.getOrNull(stats.goal - 1)?.start
                    out[Form.ELDER] = end ?: now
                }
            }
        }
        out
    }

    // ---- the form history ----
    /** Every stage and form change, oldest first. */
    val dex: List<DexEntry> by lazy { computeDex() }

    /** The blob's current form, or null before Teen. */
    val form: Form? get() = dex.lastOrNull { it.form != null }?.form

    private fun computeDex(): List<DexEntry> {
        val out = ArrayList<DexEntry>()
        db.sets.minOfOrNull { it.time }?.let { out += DexEntry(Stage.BABY, null, it) }
        nth(Stage.KID.workouts)?.let { out += DexEntry(Stage.KID, null, it) }
        val teenAt = nth(Stage.TEEN.workouts) ?: return out
        var current = patternAt(teenAt)
        out += DexEntry(Stage.TEEN, current, teenAt)
        val adultAt = nth(Stage.ADULT.workouts)
        val events = ArrayList<Pair<Long, Form>>()
        if (adultAt != null) {
            events += adultAt to patternAt(adultAt)
            // Every 4 weeks: switch only if the new pattern held all 4 weekly checks.
            var check = adultAt + 4 * WEEK
            while (check <= now) {
                val candidate = patternAt(check)
                val held = (0..3).all { patternAt(check - it * WEEK) == candidate }
                if (held) events += check to candidate
                check += 4 * WEEK
            }
        }
        // Secret forms take over when they unlock (shown from Teen on).
        for ((f, t) in secrets) events += maxOf(t, teenAt) to f
        events.sortBy { it.first }
        for ((t, f) in events) {
            val stage = stageAt(t)
            val isAdultStep = adultAt != null && t == adultAt && out.none { it.stage == Stage.ADULT }
            if (f != current || isAdultStep) {
                out += DexEntry(stage, f, t)
                current = f
            }
        }
        return out
    }

    /** Every form ever reached. */
    val formsReached: Set<Form> get() = dex.mapNotNull { it.form }.toSet()

    // ---- weekly hearts and consistency stars ----
    val hearts get() = stats.doneThisWeek.coerceAtMost(stats.goal)
    val heartSlots get() = stats.goal

    /** 0 to 4: weeks with the goal hit among the last 4 full weeks. Cosmetic only. */
    val stars: Int get() = (1..4).count { val w = stats.thisWeek.minusWeeks(it.toLong()); stats.weeks.contains(w) && stats.hit(w) }

    // ---- sleep, naps, recovery ----
    fun asleepAt(t: Long, bedtime: Int = db.bedtime, wake: Int = WAKE_HOUR): Boolean {
        val h = Instant.ofEpochMilli(t).atZone(zone).hour
        return if (bedtime > wake) h >= bedtime || h < wake else h in bedtime until wake
    }

    /** Goal met this week and nothing trained today: a happy nap. */
    val restDay: Boolean get() {
        if (stats.doneThisWeek < stats.goal) return false
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return workouts.none { Instant.ofEpochMilli(it.start).atZone(zone).toLocalDate() == today }
    }

    /** Groups trained in the last 48 hours: their body part glows. */
    val recovering: Set<Group> get() = db.sets.filter { it.time > now - 48 * HOUR && it.time <= now }
        .mapNotNull { db.exercise(it.exId)?.group }.filter { it != Group.CORE }.toSet()

    // ---- wish ----
    /** The least trained group this week, or null when the goal is met (then the blob suggests rest). */
    val wish: Group? get() {
        if (stats.doneThisWeek >= stats.goal) return null
        val week = stats.thisWeek
        val counts = listOf(Group.LEGS, Group.PUSH, Group.PULL).associateWith { g ->
            db.sets.count { stats.weekOf(it.time) == week && db.exercise(it.exId)?.group == g }
        }
        return counts.minBy { it.value }.key
    }

    companion object {
        const val HOUR = 3_600_000L
        const val WEEK = 7 * 24 * HOUR
        const val WAKE_HOUR = 7
        const val SECRET_TIMES = 25
        const val ELDER_WEEKS = 52
    }
}
