package app.blobfit.core

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class Workout(val id: Long, val start: Long, val end: Long? = null, val routineId: String? = null)

/** One confirmed set. Weight is stored in hundredths of a kilogram. */
data class SetLog(
    val id: Long,
    val workoutId: Long,
    val exId: String,
    val weight: Int,
    val reps: Int,
    val time: Long,
    val pr: Boolean = false,
)

/** Per exercise settings: target reps, optional rep range and rest time. */
data class ExConfig(val reps: Int = 10, val repMin: Int = 0, val repMax: Int = 0, val rest: Int = 0, val step: Int = 0) {
    val hasRange get() = repMin in 1 until repMax
}

data class Snapshot(val workouts: List<Workout>, val sets: List<SetLog>, val kv: Map<String, String>)

/** Persistence. The app uses [FileStore], tests use [MemoryStore]. */
interface Store {
    fun load(): Snapshot
    fun saveWorkout(w: Workout)
    fun deleteWorkout(id: Long)
    fun saveSet(s: SetLog)
    fun deleteSet(id: Long)
    fun putKv(key: String, value: String?)
    fun replaceAll(snap: Snapshot)
}

class MemoryStore : Store {
    val workouts = LinkedHashMap<Long, Workout>()
    val sets = LinkedHashMap<Long, SetLog>()
    val kv = LinkedHashMap<String, String>()
    override fun load() = Snapshot(workouts.values.toList(), sets.values.toList(), kv.toMap())
    override fun saveWorkout(w: Workout) { workouts[w.id] = w }
    override fun deleteWorkout(id: Long) { workouts.remove(id); sets.values.removeAll { it.workoutId == id } }
    override fun saveSet(s: SetLog) { sets[s.id] = s }
    override fun deleteSet(id: Long) { sets.remove(id) }
    override fun putKv(key: String, value: String?) { if (value == null) kv.remove(key) else kv[key] = value }
    override fun replaceAll(snap: Snapshot) {
        workouts.clear(); sets.clear(); kv.clear()
        snap.workouts.forEach { workouts[it.id] = it }
        snap.sets.forEach { sets[it.id] = it }
        kv.putAll(snap.kv)
    }
}

object Kg {
    /** Formats hundredths of kg: 2250 -> "22.5", 10000 -> "100", 125 -> "1.25". */
    fun fmt(cg: Int): String {
        val whole = cg / 100
        val frac = cg % 100
        return when {
            frac == 0 -> "$whole"
            frac % 10 == 0 -> "$whole.${frac / 10}"
            else -> "$whole.${"%02d".format(frac)}"
        }
    }

    /** For the screen: like [fmt], with a decimal comma in German (22,5). Files keep the point. */
    fun show(cg: Int): String = fmt(cg).let { if (L.de) it.replace('.', ',') else it }
    /** Typed digits as shown on screen. */
    fun showTyped(s: String): String = if (L.de) s.replace('.', ',') else s
}

/** In-memory view of all data, writing through to a [Store]. */
class Db(val store: Store, val zone: ZoneId = ZoneId.systemDefault()) {
    val workouts = ArrayList<Workout>()
    val sets = ArrayList<SetLog>()
    private val kv = HashMap<String, String>()
    private var nextId = 1L

    var routines: MutableList<Routine> = ArrayList()
        private set
    val custom = ArrayList<Exercise>()
    val exConfig = HashMap<String, ExConfig>()
    val trophies = LinkedHashMap<String, Long>()

    /** Goes up on every change, so derived views (Stats, Evolution) can be cached by it. */
    var version = 0L
        private set
    private fun changed() { version++; setsByWorkout = null }

    /** Sets grouped by workout, built once per change. */
    private var setsByWorkout: Map<Long, List<SetLog>>? = null

    /** Counters written often (keys pressed) stay in memory until [flush]. */
    private val dirty = HashSet<String>()

    init { reload() }

    fun reload() {
        val s = store.load()
        changed()
        workouts.clear(); workouts += s.workouts.sortedBy { it.start }
        sets.clear(); sets += s.sets.sortedBy { it.time }
        kv.clear(); kv.putAll(s.kv)
        nextId = maxOf(workouts.maxOfOrNull { it.id } ?: 0, sets.maxOfOrNull { it.id } ?: 0) + 1
        routines = Json.parse(kv["routines"] ?: "[]").list().map { r ->
            val m = r.obj()
            Routine(m.str("id") ?: "r", m.str("name") ?: "Routine",
                m["items"].list().map { RoutineItem(it.obj().str("ex") ?: "", it.obj().int("sets", 3)) }
                    .filter { it.exId.isNotEmpty() })
        }.toMutableList()
        custom.clear()
        Json.parse(kv["custom"] ?: "[]").list().forEach {
            val m = it.obj()
            custom += Exercise(m.str("id") ?: return@forEach, m.str("name") ?: "Custom",
                runCatching { Group.valueOf(m.str("group")!!) }.getOrDefault(Group.CORE),
                runCatching { Pattern.valueOf(m.str("pattern")!!) }.getOrDefault(Pattern.PRESS),
                runCatching { Equip.valueOf(m.str("equip")!!) }.getOrDefault(Equip.MACHINE))
        }
        exConfig.clear()
        Json.parse(kv["excfg"] ?: "{}").obj().forEach { (k, v) ->
            val m = v.obj()
            exConfig[k] = ExConfig(m.int("reps", 10), m.int("min"), m.int("max"), m.int("rest"), m.int("step"))
        }
        trophies.clear()
        Json.parse(kv["trophies"] ?: "{}").obj().forEach { (k, v) -> trophies[k] = (v as? Number)?.toLong() ?: 0 }
    }

    fun newId(): Long = nextId++

    // ---- key/value settings ----
    fun get(key: String): String? = kv[key]
    fun put(key: String, value: String?) {
        if (value == null) kv.remove(key) else kv[key] = value
        dirty -= key
        store.putKv(key, value)
        changed()
    }

    /** Changes a value in memory only; [flush] writes it (the platform calls it on pause). */
    fun putLater(key: String, value: String) { kv[key] = value; dirty += key }

    fun flush() { for (k in dirty) store.putKv(k, kv[k]); dirty.clear() }
    fun int(key: String, def: Int) = kv[key]?.toIntOrNull() ?: def
    fun putInt(key: String, v: Int) = put(key, v.toString())
    fun flag(key: String) = kv[key] == "1"
    fun setFlag(key: String, on: Boolean) = put(key, if (on) "1" else "0")

    var blobName: String
        get() = kv["blobName"] ?: "Mochi"
        set(v) = put("blobName", v)
    var weeklyGoal: Int
        get() = int("weeklyGoal", 3).coerceIn(2, 6)
        set(v) = putInt("weeklyGoal", v.coerceIn(2, 6))
    var onboarded: Boolean
        get() = flag("onboarded")
        set(v) = setFlag("onboarded", v)
    var nextRoutine: Int
        get() = int("nextRoutine", 0)
        set(v) = putInt("nextRoutine", v)
    /** Minimal mode: no hearts, stars, wishes, pokes or trophy toasts; short reactions and summary. */
    var minimal: Boolean
        get() = flag("minimal")
        set(v) = setFlag("minimal", v)
    var soundOn: Boolean
        get() = kv["sound"] != "0"
        set(v) = setFlag("sound", v)
    /** Hour the blob goes to sleep (wakes at 7). */
    var bedtime: Int
        get() = int("bedtime", 22).coerceIn(18, 26) % 24
        set(v) = putInt("bedtime", v)
    /** Key hints: null follows the first launches, true or false once chosen in settings. */
    var hints: Boolean?
        get() = kv["hints"]?.let { it == "1" }
        set(v) = put("hints", v?.let { if (it) "1" else "0" })
    var launches: Int
        get() = int("launches", 0)
        set(v) = putInt("launches", v)

    fun exercise(id: String): Exercise? = Library.get(id) ?: custom.firstOrNull { it.id == id }
    fun allExercises(): List<Exercise> = Library.builtIn + custom

    /** Saved settings for an exercise, or the library defaults. */
    fun config(exId: String): ExConfig = exConfig[exId] ?: exercise(exId)?.let { ExConfig(it.reps, it.repMin, it.repMax) } ?: ExConfig()
    /** Weight step in hundredths of a kg: per exercise setting, else library, else equipment default. */
    fun stepFor(ex: Exercise): Int = config(ex.id).step.takeIf { it > 0 } ?: ex.defaultStep
    fun setConfig(exId: String, c: ExConfig) {
        exConfig[exId] = c
        put("excfg", Json.write(exConfig.mapValues { (_, v) ->
            mapOf("reps" to v.reps, "min" to v.repMin, "max" to v.repMax, "rest" to v.rest, "step" to v.step)
        }))
    }
    fun restFor(ex: Exercise): Int = config(ex.id).rest.takeIf { it > 0 } ?: ex.rest

    fun saveRoutines() {
        put("routines", Json.write(routines.map { r ->
            mapOf("id" to r.id, "name" to r.name, "items" to r.items.map { mapOf("ex" to it.exId, "sets" to it.sets) })
        }))
    }
    fun setRoutines(list: List<Routine>) { routines = list.toMutableList(); saveRoutines() }

    fun addCustom(name: String, group: Group, equip: Equip = Equip.MACHINE): Exercise {
        val ex = Exercise("c_${newId()}", name, group, when (group) {
            Group.PUSH -> Pattern.PRESS; Group.PULL -> Pattern.PULL; Group.LEGS -> Pattern.SQUAT; Group.CORE -> Pattern.CORE
        }, equip)
        custom += ex
        put("custom", Json.write(custom.map {
            mapOf("id" to it.id, "name" to it.name, "group" to it.group.name, "pattern" to it.pattern.name, "equip" to it.equip.name)
        }))
        return ex
    }

    fun unlockTrophy(id: String, time: Long) {
        trophies[id] = time
        put("trophies", Json.write(trophies))
    }

    // ---- workouts and sets ----
    fun addWorkout(w: Workout) { workouts += w; store.saveWorkout(w); changed() }
    fun updateWorkout(w: Workout) {
        val i = workouts.indexOfFirst { it.id == w.id }
        if (i >= 0) workouts[i] = w else workouts += w
        store.saveWorkout(w)
        changed()
    }
    fun deleteWorkout(id: Long) {
        workouts.removeAll { it.id == id }; sets.removeAll { it.workoutId == id }; store.deleteWorkout(id); changed()
    }
    fun addSet(s: SetLog) { sets += s; store.saveSet(s); changed() }
    fun deleteSet(id: Long) { sets.removeAll { it.id == id }; store.deleteSet(id); changed() }

    fun setsOf(workoutId: Long): List<SetLog> =
        (setsByWorkout ?: sets.groupBy { it.workoutId }.also { setsByWorkout = it })[workoutId] ?: emptyList()
    fun finishedWorkouts() = workouts.filter { it.end != null && setsOf(it.id).isNotEmpty() }

    // ---- export / import ----
    fun exportJson(): String = Json.write(mapOf(
        "app" to "BlobFit",
        "version" to Backup.VERSION,
        "workouts" to workouts.map { mapOf("id" to it.id, "start" to it.start, "end" to it.end, "routine" to it.routineId) },
        "sets" to sets.map {
            mapOf("id" to it.id, "workout" to it.workoutId, "exercise" to it.exId, "weight_kg" to it.weight / 100.0,
                "reps" to it.reps, "time" to it.time, "pr" to it.pr)
        },
        "settings" to kv.filterKeys { it != "session" },
    ))

    /** Replaces everything with a backup. Throws [BackupError] and changes nothing when the file does not fit. */
    fun importJson(text: String) {
        val m = Backup.upgrade(runCatching { Json.parse(text).obj() }.getOrElse { throw BackupError.NotBackup })
        val ws = m["workouts"].list().map {
            val o = it.obj()
            Workout(o.long("id"), o.long("start"), (o["end"] as? Number)?.toLong(), o.str("routine"))
        }
        val ss = m["sets"].list().map {
            val o = it.obj()
            SetLog(o.long("id"), o.long("workout"), o.str("exercise") ?: "",
                Math.round(((o["weight_kg"] as? Number)?.toDouble() ?: 0.0) * 100).toInt(),
                o.int("reps"), o.long("time"), o.bool("pr"))
        }
        val settings = m["settings"].obj().mapValues { it.value?.toString() ?: "" }
        if (ws.map { it.id }.toSet().size != ws.size || ss.map { it.id }.toSet().size != ss.size) throw BackupError.Damaged
        dirty.clear()
        store.replaceAll(Snapshot(ws, ss, settings))
        reload()
    }

    fun exportCsv(): String {
        val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(zone)
        val sb = StringBuilder("date,workout,routine,exercise,group,set,weight_kg,reps,pr\n")
        val wById = workouts.associateBy { it.id }
        val setNo = HashMap<Pair<Long, String>, Int>()
        for (s in sets) {
            val w = wById[s.workoutId]
            val ex = exercise(s.exId)
            val n = (setNo[s.workoutId to s.exId] ?: 0) + 1
            setNo[s.workoutId to s.exId] = n
            val routine = routines.firstOrNull { it.id == w?.routineId }?.name ?: if (w?.routineId == null) "Free" else ""
            sb.append(fmt.format(Instant.ofEpochMilli(s.time))).append(',')
                .append(s.workoutId).append(',')
                .append(csv(routine)).append(',')
                .append(csv(ex?.name ?: s.exId)).append(',')
                .append(ex?.group?.label ?: "").append(',')
                .append(n).append(',')
                .append(Kg.fmt(s.weight)).append(',')
                .append(s.reps).append(',')
                .append(if (s.pr) "yes" else "").append('\n')
        }
        return sb.toString()
    }

    private fun csv(s: String) = if (s.any { it == ',' || it == '"' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
}
