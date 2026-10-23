package com.gahmed.mtalarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** "Stop alarm" on the notification, and swiping the notification away. */
class StopAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Ringer.stop(context)
}

/** After a reboot or an app update: reconnect to notifications and bring back the always-on notification. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Watchdog.schedule(context)
        MtListener.rebind(context)
        WatchService.update(context)
    }
}
