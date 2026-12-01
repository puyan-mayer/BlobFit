package app.blobfit.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class BackupTest {
    private val now = at(2026, 11, 30, 18)

    private fun seeded(): Db = Db(MemoryStore(), ZONE).also {
        it.onboarded = true
        it.blobName = "Mochi"
        seed(it, now - 86_400_000L, 3)
        it.addCustom("Sled push", Group.LEGS, Equip.CABLE)
    }

    @Test fun roundTripKeepsEverything() {
        val a = seeded()
        val b = Db(MemoryStore(), ZONE)
        b.importJson(a.exportJson())
        assertEquals(a.workouts, b.workouts)
        assertEquals(a.sets, b.sets)
        assertEquals("Mochi", b.blobName)
        assertEquals(a.custom, b.custom)
        assertEquals(a.trophies, b.trophies)
    }

    @Test fun exportWritesTheCurrentVersion() {
        assertTrue(seeded().exportJson().contains("\"version\":${Backup.VERSION}"))
    }

    @Test fun newerBackupIsRefusedAndNothingChanges() {
        val a = seeded()
        val text = a.exportJson().replace("\"version\":${Backup.VERSION}", "\"version\":${Backup.VERSION + 1}")
        val b = seeded()
        val before = b.sets.toList()
        assertFailsWith<BackupError.TooNew> { b.importJson(text) }
        assertEquals(before, b.sets)
    }

    @Test fun otherFilesAreRefused() {
        val b = seeded()
        assertFailsWith<BackupError.NotBackup> { b.importJson("hello") }
        assertFailsWith<BackupError.NotBackup> { b.importJson("{\"app\":\"Other\",\"version\":1}") }
        assertFailsWith<BackupError.NotBackup> { b.importJson("{\"app\":\"BlobFit\"}") }
    }

    @Test fun appShowsWhyARestoreFailed() {
        val db = seeded()
        val count = db.workouts.size
        val app = App(db, NoPlatform(), FakeClock(now), Lang.EN)
        app.importBackup("{\"app\":\"BlobFit\",\"version\":99}")
        assertTrue(app.toastShowing)
        assertEquals(count, db.workouts.size)
    }
}
