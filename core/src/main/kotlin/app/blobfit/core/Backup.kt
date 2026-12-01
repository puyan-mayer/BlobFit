package app.blobfit.core

/** Why a backup could not be restored. Nothing on the phone changes in any of these cases. */
sealed class BackupError(msg: String) : Exception(msg) {
    data object NotBackup : BackupError("Not a BlobFit backup")
    data object TooNew : BackupError("Backup from a newer BlobFit")
    data object Damaged : BackupError("Backup is damaged")
}

/**
 * The backup file format.
 *
 * Every export writes [VERSION]. When the format changes, raise [VERSION] and add one step
 * to [steps] that lifts a backup from the old version to the next. Import runs the steps in
 * order, so a backup from any older release still restores. Never edit an old step.
 */
object Backup {
    const val VERSION = 1

    /** steps[n] turns a version n backup into a version n + 1 backup. */
    private val steps: Map<Int, (MutableMap<String, Any?>) -> Unit> = mapOf()

    fun upgrade(raw: Map<String, Any?>): Map<String, Any?> {
        if (raw["app"] != "BlobFit") throw BackupError.NotBackup
        var v = (raw["version"] as? Number)?.toInt() ?: throw BackupError.NotBackup
        if (v > VERSION) throw BackupError.TooNew
        if (v < 1) throw BackupError.NotBackup
        val m = raw.toMutableMap()
        while (v < VERSION) { (steps[v] ?: throw BackupError.Damaged)(m); v++ }
        m["version"] = VERSION
        return m
    }
}
