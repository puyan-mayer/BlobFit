package app.blobfit

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.MediaStore
import app.blobfit.core.Buzz
import app.blobfit.core.Fx
import app.blobfit.core.Platform
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow

/** What the core needs from Android: sound, vibration, files, mail and the rest alarm. */
class AndroidPlatform(private val activity: MainActivity) : Platform {
    private val pool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .build()
    private val soundIds = IntArray(Fx.entries.size)
    private var playing = 0

    init {
        // The WAVs ship inside the core jar; SoundPool wants a file, so copy each one to the cache once.
        for (fx in Fx.entries) {
            val f = File(activity.cacheDir, "fx_${fx.file}.wav")
            if (!f.exists()) {
                Fx::class.java.getResourceAsStream("sounds/${fx.file}.wav")?.use { input -> f.outputStream().use { input.copyTo(it) } }
            }
            if (f.exists()) soundIds[fx.ordinal] = pool.load(f.path, 1)
        }
    }

    fun release() = pool.release()

    override fun fx(fx: Fx, semitones: Int) {
        val id = soundIds[fx.ordinal]
        if (id == 0) return
        if (playing != 0) pool.stop(playing)
        val rate = 2.0.pow(semitones / 12.0).toFloat().coerceIn(0.5f, 2f)
        playing = pool.play(id, 1f, 1f, 1, 0, rate)
    }

    override fun vibrate(buzz: Buzz) = vibrate(activity, buzz)

    override fun exit() = activity.finish()

    override fun export(json: String, csv: String): Boolean = runCatching {
        val stamp = SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.US).format(Date())
        save("blobfit-$stamp.json", "application/json", json)
        save("blobfit-$stamp.csv", "text/csv", csv)
    }.isSuccess

    private fun save(name: String, mime: String, text: String) {
        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/BlobFit")
            }
            val r = activity.contentResolver
            val uri = r.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: error("no uri")
            r.openOutputStream(uri)?.use { it.write(text.toByteArray()) } ?: error("no stream")
        } else {
            val dir = activity.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: error("no storage")
            File(dir, name).writeText(text)
        }
    }

    override fun requestImport() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/json", "text/plain", "application/octet-stream"))
        }
        @Suppress("DEPRECATION")
        runCatching { activity.startActivityForResult(i, REQ_IMPORT) }
    }

    override fun mail(to: String, subject: String) {
        val uri = Uri.parse("mailto:$to?subject=" + Uri.encode(subject))
        runCatching { activity.startActivity(Intent(Intent.ACTION_SENDTO, uri)) }
    }

    override fun restAlarm(untilMs: Long?) {
        val am = activity.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(activity, 0, Intent(activity, RestAlarmReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        if (untilMs == null) { am.cancel(pi); return }
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, untilMs, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, untilMs, pi)
        }
    }

    companion object {
        const val REQ_IMPORT = 41

        /** Vibrates unless the phone is set to silent. */
        fun vibrate(ctx: Context, buzz: Buzz) {
            val audio = ctx.getSystemService(AudioManager::class.java)
            if (audio?.ringerMode == AudioManager.RINGER_MODE_SILENT) return
            val v: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
                ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Vibrator::class.java)
            }
            if (v == null || !v.hasVibrator()) return
            v.vibrate(VibrationEffect.createWaveform(buzz.pattern, -1))
        }
    }
}
