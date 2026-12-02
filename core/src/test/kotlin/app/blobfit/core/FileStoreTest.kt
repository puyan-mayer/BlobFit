package app.blobfit.core

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FileStoreTest {
    private fun dir(): File = Files.createTempDirectory("blobfit").toFile()

    @Test
    fun keepsEverythingAcrossRestarts() {
        val f = File(dir(), "blobfit.json")
        val a = FileStore(f)
        a.saveWorkout(Workout(1, 1000, 2000, "push"))
        a.saveSet(SetLog(5, 1, "bench", 6250, 8, 1500, pr = true))
        a.saveSet(SetLog(6, 1, "bench", 6000, 8, 1600))
        a.deleteSet(6)
        a.putKv("name", "Blobby \"B\"")
        a.putKv("gone", "x"); a.putKv("gone", null)

        val b = FileStore(f).load()
        assertEquals(listOf(Workout(1, 1000, 2000, "push")), b.workouts)
        assertEquals(listOf(SetLog(5, 1, "bench", 6250, 8, 1500, pr = true)), b.sets)
        assertEquals(mapOf("name" to "Blobby \"B\""), b.kv)
        assertTrue(!File(f.path + ".tmp").exists())
    }

    @Test
    fun damagedFileStartsEmptyAndAppWorks() {
        val f = File(dir(), "blobfit.json").apply { writeText("{not json") }
        val app = App(Db(FileStore(f)), NoPlatform(), { 0L })
        assertTrue(app.db.workouts.isEmpty())
    }
}
