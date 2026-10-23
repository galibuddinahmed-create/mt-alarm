package com.gahmed.mtalarm

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** The most recent MetaTrader notifications and what the app did with each, newest first. */
object History {

    private const val MAX_ENTRIES = 50

    enum class Outcome(val label: String) {
        RANG("⏰ Rang the alarm"),
        LATE("⏰ Rang late – it arrived while Android had MT Alarm stopped"),
        QUIET("🌙 Quiet hours – didn't ring"),
        OFF("🔕 Alarms switched off – didn't ring"),
    }

    class Entry(val time: Long, val app: String, val title: String, val text: String, val outcome: Outcome)

    fun add(context: Context, alert: Alert, outcome: Outcome) {
        val prefs = Prefs(context)
        val old = read(prefs)
        val entries = JSONArray()
        entries.put(
            JSONObject()
                .put("time", alert.time)
                .put("app", alert.app.short)
                .put("title", alert.title)
                .put("text", alert.text)
                .put("outcome", outcome.name)
        )
        for (i in 0 until minOf(old.length(), MAX_ENTRIES - 1)) entries.put(old.get(i))
        prefs.history = entries.toString()
    }

    fun entries(context: Context): List<Entry> {
        val array = read(Prefs(context))
        return (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            Entry(
                time = o.optLong("time"),
                app = o.optString("app"),
                title = o.optString("title"),
                text = o.optString("text"),
                outcome = Outcome.entries.firstOrNull { it.name == o.optString("outcome") } ?: Outcome.RANG,
            )
        }
    }

    fun clear(context: Context) {
        Prefs(context).history = "[]"
    }

    private fun read(prefs: Prefs): JSONArray = try {
        JSONArray(prefs.history)
    } catch (e: Exception) {
        JSONArray()
    }
}
