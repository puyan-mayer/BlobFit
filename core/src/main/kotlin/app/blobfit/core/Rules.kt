package app.blobfit.core

/**
 * The thresholds that more than one feature reads. Trophies, forms, animations, screens and
 * the texts about them all take their numbers from here, so they can never drift apart.
 */
object Rules {
    /** Night owl (trophy and secret form): from this hour on. */
    const val NIGHT_FROM = 21
    /** Early bird (trophy and secret form): before this hour. */
    const val MORNING_UNTIL = 8
    /** Workouts at those hours that unlock the night owl or early bird form. */
    const val SECRET_TIMES = 25
    /** Away this many days: the blob says welcome back, and the next workout earns the trophy. */
    const val WELCOME_BACK_DAYS = 14
    /** A workout left alone this long is closed quietly. */
    const val STALE_WORKOUT_HOURS = 6
    /** Body parts trained this recently glow on Home. */
    const val RECOVERY_HOURS = 48

    fun isNight(hour: Int) = hour >= NIGHT_FROM
    fun isMorning(hour: Int) = hour < MORNING_UNTIL
}
