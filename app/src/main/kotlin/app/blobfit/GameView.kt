package app.blobfit

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.view.MotionEvent
import android.view.View
import app.blobfit.core.App
import app.blobfit.core.Fb

/** Draws the core's frame buffer as big, sharp pixels, centered on black, and turns taps into logical pixels. */
@SuppressLint("ViewConstructor")
class GameView(private val activity: MainActivity, private val app: App) : View(activity) {
    private val fb = Fb()
    private val bmp = Bitmap.createBitmap(fb.w, fb.h, Bitmap.Config.ARGB_8888)
    private val paint = Paint().apply { isFilterBitmap = false; isAntiAlias = false; isDither = false }
    private val dst = Rect()

    init {
        isFocusable = true
        isFocusableInTouchMode = true
        setBackgroundColor(Color.BLACK)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        // Whole-number scale keeps every pixel the same size (480x640 is exactly 4x). Very small screens fall back to fitting.
        val fit = minOf(w.toFloat() / fb.w, h.toFloat() / fb.h)
        val scale = if (fit >= 1f) kotlin.math.floor(fit) else fit
        val dw = (fb.w * scale).toInt(); val dh = (fb.h * scale).toInt()
        dst.set((w - dw) / 2, (h - dh) / 2, (w - dw) / 2 + dw, (h - dh) / 2 + dh)
    }

    override fun onDraw(canvas: Canvas) {
        app.render(fb)
        bmp.setPixels(fb.px, 0, fb.w, 0, 0, fb.w, fb.h)
        canvas.drawColor(Color.BLACK)
        canvas.drawBitmap(bmp, null, dst, paint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_UP && dst.width() > 0) {
            val x = ((e.x - dst.left) * fb.w / dst.width()).toInt()
            val y = ((e.y - dst.top) * fb.h / dst.height()).toInt()
            if (x in 0 until fb.w && y in 0 until fb.h) { app.tap(x, y); activity.poke() }
        }
        return true
    }
}
