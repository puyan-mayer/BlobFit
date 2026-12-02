package app.blobfit

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import app.blobfit.core.App
import app.blobfit.core.Db
import app.blobfit.core.FileStore
import app.blobfit.core.Key
import app.blobfit.core.Lang
import java.io.File
import java.util.Locale

/**
 * The whole Android side: one screen that shows the core's 120x160 frame buffer and passes keys and taps on.
 * All app logic lives in the core module.
 */
class MainActivity : Activity() {
    private lateinit var app: App
    private lateinit var view: GameView
    private lateinit var platform: AndroidPlatform
    private val handler = Handler(Looper.getMainLooper())
    private var running = false

    private val loop = object : Runnable {
        override fun run() {
            if (!running) return
            val busy = app.tick()
            keepScreenOn(app.session != null)
            view.invalidate()
            handler.postDelayed(this, if (busy) FRAME_MS else IDLE_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        platform = AndroidPlatform(this)
        val lang = if (Locale.getDefault().language == "de") Lang.DE else Lang.EN
        app = App(Db(FileStore(File(filesDir, "blobfit.json"))), platform, System::currentTimeMillis, lang)
        view = GameView(this, app)
        setContentView(view)
        hideSystemBars()
    }

    override fun onResume() {
        super.onResume()
        visible = true
        hideSystemBars()
        running = true
        handler.removeCallbacks(loop)
        handler.post(loop)
    }

    override fun onPause() {
        visible = false
        running = false
        handler.removeCallbacks(loop)
        app.pause()
        super.onPause()
    }

    override fun onDestroy() {
        platform.release()
        super.onDestroy()
    }

    /** Wakes the loop right away after input, so the screen reacts without waiting for the idle tick. */
    fun poke() {
        if (!running) return
        handler.removeCallbacks(loop)
        handler.post(loop)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val k = keyFor(keyCode, event)
        if (k != null) { app.key(k); poke(); return true }
        val c = event.unicodeChar.toChar()
        if (event.unicodeChar != 0 && (c.isLetter() || c == ' ')) { app.char(c); poke(); return true }
        return super.onKeyDown(keyCode, event)
    }

    @Deprecated("Activity result API needs AndroidX; the plain Activity callback is enough here.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != AndroidPlatform.REQ_IMPORT || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val text = runCatching { contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull()
        app.importBackup(text ?: "")
        poke()
    }

    private fun keyFor(code: Int, e: KeyEvent): Key? {
        when (e.unicodeChar.toChar()) { '*' -> return Key.STAR; '#' -> return Key.POUND }
        return when (code) {
            KeyEvent.KEYCODE_DPAD_UP -> Key.UP
            KeyEvent.KEYCODE_DPAD_DOWN -> Key.DOWN
            KeyEvent.KEYCODE_DPAD_LEFT -> Key.LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT -> Key.RIGHT
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_CALL -> Key.OK
            KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_DEL, KeyEvent.KEYCODE_SOFT_RIGHT, KeyEvent.KEYCODE_ESCAPE -> Key.BACK
            KeyEvent.KEYCODE_STAR, KeyEvent.KEYCODE_SOFT_LEFT, KeyEvent.KEYCODE_F1, KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_NUMPAD_MULTIPLY -> Key.STAR
            KeyEvent.KEYCODE_POUND -> Key.POUND
            in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> Key.digit(code - KeyEvent.KEYCODE_0)
            in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9 -> Key.digit(code - KeyEvent.KEYCODE_NUMPAD_0)
            else -> null
        }
    }

    private fun keepScreenOn(on: Boolean) {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.let {
                it.hide(WindowInsets.Type.systemBars())
                it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        }
    }

    companion object {
        private const val FRAME_MS = 33L
        private const val IDLE_MS = 250L
        /** True while the app is on screen; the rest alarm only buzzes when it is not. */
        @Volatile var visible = false
    }
}
