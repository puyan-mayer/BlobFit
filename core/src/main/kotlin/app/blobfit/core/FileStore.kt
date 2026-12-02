package app.blobfit.core

import java.io.File

/**
 * [Store] kept in one JSON file. All data lives in memory and the whole file is written again after
 * each change: first to a temporary file, then renamed, so a crash leaves either the old or the new file.
 * A gym log stays small (a few hundred KB after years), so this is fast enough and needs no database.
 */
class FileStore(private val file: File) : Store {
    private val mem = MemoryStore()

    init {
        val text = runCatching { file.readText() }.getOrNull()
            ?: runCatching { tmp().readText() }.getOrNull()
        if (text != null) runCatching { mem.replaceAll(decode(text)) }
    }

    override fun load() = mem.load()
    override fun saveWorkout(w: Workout) { mem.saveWorkout(w); write() }
    override fun deleteWorkout(id: Long) { mem.deleteWorkout(id); write() }
    override fun saveSet(s: SetLog) { mem.saveSet(s); write() }
    override fun deleteSet(id: Long) { mem.deleteSet(id); write() }
    override fun putKv(key: String, value: String?) {
        if (mem.kv[key] == value) return
        mem.putKv(key, value); write()
    }
    override fun replaceAll(snap: Snapshot) { mem.replaceAll(snap); write() }

    private fun tmp() = File(file.path + ".tmp")

    private fun write() {
        file.parentFile?.mkdirs()
        val t = tmp()
        t.writeText(encode(mem.load()))
        if (!t.renameTo(file)) { file.delete(); t.renameTo(file) }
    }

    companion object {
        fun encode(s: Snapshot): String = Json.write(mapOf(
            "workouts" to s.workouts.map { mapOf("id" to it.id, "start" to it.start, "end" to it.end, "routine" to it.routineId) },
            "sets" to s.sets.map {
                mapOf("id" to it.id, "workout" to it.workoutId, "ex" to it.exId, "w" to it.weight, "r" to it.reps, "t" to it.time, "pr" to it.pr)
            },
            "kv" to s.kv,
        ))

        fun decode(text: String): Snapshot {
            val m = Json.parse(text).obj()
            return Snapshot(
                m["workouts"].list().map { val o = it.obj(); Workout(o.long("id"), o.long("start"), (o["end"] as? Number)?.toLong(), o.str("routine")) },
                m["sets"].list().map {
                    val o = it.obj()
                    SetLog(o.long("id"), o.long("workout"), o.str("ex") ?: "", o.int("w"), o.int("r"), o.long("t"), o.bool("pr"))
                },
                m["kv"].obj().mapValues { it.value?.toString() ?: "" },
            )
        }
    }
}
