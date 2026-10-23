package com.gahmed.mtalarm

import java.time.LocalTime

/** The rules for when a notification rings, kept free of Android so they can be unit-tested. */
object AlertRules {

    /**
     * Whether [time] falls within quiet hours from [startMinute] up to [endMinute] (minutes after
     * midnight). The window may run past midnight, e.g. 22:00 to 07:00.
     */
    fun inQuietHours(startMinute: Int, endMinute: Int, time: LocalTime): Boolean {
        if (startMinute == endMinute) return false
        val minute = time.hour * 60 + time.minute
        return if (startMinute < endMinute) {
            minute in startMinute until endMinute
        } else {
            minute >= startMinute || minute < endMinute
        }
    }

    /**
     * Apps post the same notification again to update it, and sometimes post the same message
     * twice under different keys. Only a new message should ring.
     *
     * A notification is not new when:
     * - the same notification (same key) comes back with the same text and the same timestamp, or
     *   with the same text less than [repeatAfterMs] after the last time, or
     * - any notification with the same text came in less than [sameTextMs] ago.
     *
     * The same text arriving again later (e.g. the same indicator alert on the next candle) is new.
     */
    class Deduper(
        private val repeatAfterMs: Long = 60_000L,
        private val sameTextMs: Long = 5_000L,
    ) {
        private class Seen(val content: String, val stamp: Long, val time: Long)

        private val byKey = HashMap<String, Seen>()
        private val recent = ArrayDeque<Seen>()

        /** Notes a notification that was already showing, so an update to it later doesn't ring. */
        fun remember(key: String, content: String, stamp: Long, time: Long) {
            byKey[key] = Seen(content, stamp, time)
        }

        /** The notification was removed: if the same key comes back, it's a new message. */
        fun forget(key: String) {
            byKey.remove(key)
        }

        /**
         * [stamp] is the notification's own timestamp (`Notification.when`), [time] when it was posted.
         * Also records it, so call this once per posted notification.
         */
        fun isNew(key: String, content: String, stamp: Long, time: Long): Boolean {
            val seen = Seen(content, stamp, time)
            val previous = byKey.put(key, seen)
            if (previous != null && previous.content == content &&
                (previous.stamp == stamp || time - previous.time < repeatAfterMs)
            ) {
                return false
            }
            while (recent.isNotEmpty() && time - recent.first().time >= sameTextMs) recent.removeFirst()
            if (recent.any { it.content == content }) return false
            recent.addLast(seen)
            return true
        }
    }
}
