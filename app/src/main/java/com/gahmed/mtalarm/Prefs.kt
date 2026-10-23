package com.gahmed.mtalarm

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalTime

/** Everything the app remembers between launches. */
class Prefs(context: Context) {

    val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("mt_alarm", Context.MODE_PRIVATE)

    // --- Which apps ---------------------------------------------------------------------

    fun watches(app: MtApp): Boolean = sp.getBoolean(K_WATCH + app.name, true)

    fun setWatches(app: MtApp, watched: Boolean) = sp.edit().putBoolean(K_WATCH + app.name, watched).apply()

    fun watchedApps(): List<MtApp> = MtApp.entries.filter { watches(it) }

    // --- Settings -----------------------------------------------------------------------

    /** Master switch: when off, notifications are still listed but nothing rings. */
    var alarmsEnabled: Boolean
        get() = sp.getBoolean(K_ALARMS, true)
        set(value) = sp.edit().putBoolean(K_ALARMS, value).apply()
    /** How long an alarm rings if nobody stops it. */
    var ringSeconds: Int
        get() = sp.getInt(K_RING_SECONDS, 300)
        set(value) = sp.edit().putInt(K_RING_SECONDS, value).apply()
    var vibrate: Boolean
        get() = sp.getBoolean(K_VIBRATE, true)
        set(value) = sp.edit().putBoolean(K_VIBRATE, value).apply()
    /** Off by default: trading alerts ring day and night unless the user sets quiet hours. */
    var quietEnabled: Boolean
        get() = sp.getBoolean(K_QUIET, false)
        set(value) = sp.edit().putBoolean(K_QUIET, value).apply()
    /** Minutes after midnight, on the phone's clock. */
    var quietStart: Int
        get() = sp.getInt(K_QUIET_START, 22 * 60)
        set(value) = sp.edit().putInt(K_QUIET_START, value).apply()
    var quietEnd: Int
        get() = sp.getInt(K_QUIET_END, 7 * 60)
        set(value) = sp.edit().putInt(K_QUIET_END, value).apply()
    /** The always-on notification that keeps the app from being frozen. */
    var keepWatching: Boolean
        get() = sp.getBoolean(K_KEEP_WATCHING, true)
        set(value) = sp.edit().putBoolean(K_KEEP_WATCHING, value).apply()
    var setupDone: Boolean
        get() = sp.getBoolean(K_SETUP_DONE, false)
        set(value) = sp.edit().putBoolean(K_SETUP_DONE, value).apply()
    var notificationPermissionAsked: Boolean
        get() = sp.getBoolean(K_NOTIF_ASKED, false)
        set(value) = sp.edit().putBoolean(K_NOTIF_ASKED, value).apply()

    fun isQuietNow(now: LocalTime = LocalTime.now()): Boolean =
        quietEnabled && AlertRules.inQuietHours(quietStart, quietEnd, now)

    // --- Bookkeeping --------------------------------------------------------------------

    /**
     * Post time (epoch ms) of the newest MetaTrader notification seen, so one that arrives while
     * Android has the app stopped can still ring when it comes back. 0 = never connected yet.
     */
    var lastPostTime: Long
        get() = sp.getLong(K_LAST_POST, 0L)
        set(value) {
            sp.edit().putLong(K_LAST_POST, value).commit()
        }
    /** Watchdog checks in a row that found the app disconnected from notifications. */
    var missedChecks: Int
        get() = sp.getInt(K_MISSED_CHECKS, 0)
        set(value) = sp.edit().putInt(K_MISSED_CHECKS, value).apply()
    /** JSON list kept by [History]. */
    var history: String
        get() = sp.getString(K_HISTORY, null) ?: "[]"
        set(value) {
            sp.edit().putString(K_HISTORY, value).commit()
        }

    companion object {
        val RING_SECONDS = listOf(30, 60, 120, 300, 600, 900)

        private const val K_WATCH = "watch_"
        private const val K_ALARMS = "alarms_enabled"
        private const val K_RING_SECONDS = "ring_seconds"
        private const val K_VIBRATE = "vibrate"
        private const val K_QUIET = "quiet_enabled"
        private const val K_QUIET_START = "quiet_start"
        private const val K_QUIET_END = "quiet_end"
        private const val K_KEEP_WATCHING = "keep_watching"
        private const val K_SETUP_DONE = "setup_done"
        private const val K_NOTIF_ASKED = "notification_permission_asked"
        private const val K_LAST_POST = "last_post_time"
        private const val K_MISSED_CHECKS = "missed_checks"
        private const val K_HISTORY = "history"
    }
}
