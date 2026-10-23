package com.gahmed.mtalarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder

/**
 * Runs while [Ringer] rings, showing its "Stop alarm" notification. Being a foreground service
 * keeps Android from stopping the app (and the sound) halfway through.
 */
class AlarmService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Android requires this straight after the start, even if the alarm was stopped in the meantime.
        try {
            startForeground(Notifier.ID_RINGING, Ringer.notification(this))
        } catch (e: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (Ringer.isRinging) running = this else end()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        if (running === this) running = null
        super.onDestroy()
    }

    private fun end() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        private var running: AlarmService? = null

        fun start(context: Context) {
            try {
                context.startForegroundService(Intent(context, AlarmService::class.java))
            } catch (e: Exception) {
                // Android wouldn't allow it. The alarm rings anyway, with a plain notification.
            }
        }

        /** Called by [Ringer] once the alarm has stopped. A service still starting stops itself. */
        fun stop() {
            running?.end()
            running = null
        }
    }
}
