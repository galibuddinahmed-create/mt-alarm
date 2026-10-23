package com.gahmed.mtalarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder

/**
 * The optional always-on notification. Running as a foreground service keeps the app awake, so
 * Xiaomi's battery saver doesn't freeze it and miss MetaTrader notifications.
 */
class WatchService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Android requires this straight after the start, even if the setting was switched off meanwhile.
        try {
            startForeground(Notifier.ID_WATCHING, Notifier.watching(this))
        } catch (e: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (Prefs(this).keepWatching) {
            running = this
            return START_STICKY
        }
        end()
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
        private var running: WatchService? = null

        /** Starts or stops the service to match the setting. */
        fun update(context: Context) {
            if (!Prefs(context).keepWatching) {
                running?.end()
                running = null
                return
            }
            if (running != null) {
                refresh(context)
                return
            }
            try {
                context.startForegroundService(Intent(context, WatchService::class.java))
            } catch (e: Exception) {
                // Not allowed from the background right now; the watchdog tries again later.
            }
        }

        /** Redraws the notification, e.g. after the connection to notifications changes. */
        fun refresh(context: Context) {
            if (running == null) return
            Notifier.manager(context).notify(Notifier.ID_WATCHING, Notifier.watching(context))
        }
    }
}
