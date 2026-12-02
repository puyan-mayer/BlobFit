package app.blobfit

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.blobfit.core.Buzz

/** Rest is over while the phone is in a pocket: buzz. When the app is open, the core handles it (sound and buzz). */
class RestAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!MainActivity.visible) AndroidPlatform.vibrate(context, Buzz.REST_OVER)
    }
}
