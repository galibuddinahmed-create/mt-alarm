package com.gahmed.mtalarm

import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Android hands this service every notification on the phone (once the user allows
 * "Notification access"). It picks out the ones the MetaTrader 4 and 5 apps post and rings the
 * alarm for each new one.
 */
class MtListener : NotificationListenerService() {

    private val deduper = AlertRules.Deduper()

    override fun onListenerConnected() {
        super.onListenerConnected()
        connected = true
        val prefs = Prefs(this)
        prefs.missedChecks = 0
        Notifier.clearProblem(this)

        // MetaTrader notifications already showing don't ring again – unless they arrived while
        // Android had this service stopped, and are recent enough to still matter.
        val now = System.currentTimeMillis()
        val since = prefs.lastPostTime
        val showing = try {
            activeNotifications.orEmpty().sortedBy { it.postTime }
        } catch (e: Exception) {
            emptyList()
        }
        for (sbn in showing) {
            val alert = read(sbn) ?: continue
            deduper.remember(sbn.key, alert.content, sbn.notification.`when`, sbn.postTime)
            if (since > 0L && sbn.postTime > since && now - sbn.postTime <= CATCH_UP_MS) {
                handle(alert, late = true)
            }
        }
        if (since == 0L) prefs.lastPostTime = now

        WatchService.update(this)
        Events.changed()
    }

    override fun onListenerDisconnected() {
        connected = false
        WatchService.refresh(this)
        Events.changed()
        // Ask Android to connect again straight away (Xiaomi sometimes drops the connection).
        rebind(this)
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val alert = read(sbn) ?: return
        if (!deduper.isNew(sbn.key, alert.content, sbn.notification.`when`, sbn.postTime)) return
        handle(alert, late = false)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn?.let { deduper.forget(it.key) }
    }

    private fun handle(alert: Alert, late: Boolean) {
        val prefs = Prefs(this)
        if (alert.time > prefs.lastPostTime) prefs.lastPostTime = alert.time
        if (!prefs.watches(alert.app)) return
        val outcome = when {
            !prefs.alarmsEnabled -> History.Outcome.OFF
            prefs.isQuietNow() -> History.Outcome.QUIET
            late -> History.Outcome.LATE
            else -> History.Outcome.RANG
        }
        History.add(this, alert, outcome)
        if (outcome == History.Outcome.RANG || outcome == History.Outcome.LATE) Ringer.ring(this, alert)
        Events.changed()
    }

    /** A MetaTrader message, or null for anything else (other apps, MetaTrader's permanent notifications). */
    private fun read(sbn: StatusBarNotification): Alert? {
        val app = MtApp.of(sbn.packageName) ?: return null
        val notification = sbn.notification ?: return null
        // The group header only sums up the real notifications, which arrive separately.
        val skip = Notification.FLAG_ONGOING_EVENT or Notification.FLAG_FOREGROUND_SERVICE or
            Notification.FLAG_GROUP_SUMMARY
        if ((notification.flags and skip) != 0) return null
        val extras = notification.extras ?: return null
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = (
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT)
                ?: extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.joinToString("\n")
            )?.toString()?.trim().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return null
        return Alert(app, title, text, sbn.postTime)
    }

    companion object {
        /** A notification that came in while Android had the app stopped still rings if it's at most this old. */
        private const val CATCH_UP_MS = 15 * 60_000L

        /** Whether Android is handing notifications to this app right now. */
        @Volatile
        var connected = false
            private set

        fun component(context: Context) = ComponentName(context, MtListener::class.java)

        /** Whether the user has allowed "Notification access" for this app. */
        fun accessGranted(context: Context): Boolean {
            val component = component(context)
            return if (Build.VERSION.SDK_INT >= 27) {
                context.systemService<NotificationManager>().isNotificationListenerAccessGranted(component)
            } else {
                Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                    .orEmpty()
                    .split(':')
                    .any { ComponentName.unflattenFromString(it) == component }
            }
        }

        /** Asks Android to connect the app to notifications again. Harmless if it already is. */
        fun rebind(context: Context) {
            if (!accessGranted(context)) return
            try {
                NotificationListenerService.requestRebind(component(context))
            } catch (e: Exception) {
                // Android will connect it by itself once it can.
            }
        }
    }
}
