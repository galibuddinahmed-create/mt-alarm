package com.gahmed.mtalarm

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var statusView: TextView
    private lateinit var statusColors: ColorStateList
    private lateinit var appsView: TextView
    private lateinit var quietView: TextView
    private lateinit var warningView: TextView
    private lateinit var stopAlarmButton: Button
    private lateinit var historyView: LinearLayout
    private lateinit var historyEmptyView: TextView
    private lateinit var clearHistoryButton: Button

    private val handler = Handler(Looper.getMainLooper())

    /** Connecting to notifications can take a moment after the app starts, and quiet hours come and go. */
    private val refresher = object : Runnable {
        override fun run() {
            render()
            handler.postDelayed(this, 5_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<View>(R.id.root).padForSystemBars()
        prefs = Prefs(this)

        statusView = findViewById(R.id.tvStatus)
        statusColors = statusView.textColors
        appsView = findViewById(R.id.tvApps)
        quietView = findViewById(R.id.tvQuiet)
        warningView = findViewById(R.id.tvWarning)
        stopAlarmButton = findViewById(R.id.btnStopAlarm)
        historyView = findViewById(R.id.history)
        historyEmptyView = findViewById(R.id.tvHistoryEmpty)
        clearHistoryButton = findViewById(R.id.btnClearHistory)

        stopAlarmButton.setOnClickListener { Ringer.stop(this) }
        findViewById<Switch>(R.id.swAlarms).apply {
            isChecked = prefs.alarmsEnabled
            setOnCheckedChangeListener { _, checked ->
                prefs.alarmsEnabled = checked
                if (!checked) Ringer.stop(this@MainActivity)
                WatchService.refresh(this@MainActivity)
                render()
            }
        }
        findViewById<Button>(R.id.btnTestAlarm).setOnClickListener { ringTestAlarm() }
        clearHistoryButton.setOnClickListener {
            History.clear(this)
            render()
        }
        findViewById<Button>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<Button>(R.id.btnSetup).setOnClickListener {
            startActivity(Intent(this, SetupActivity::class.java))
        }

        if (!prefs.setupDone && savedInstanceState == null) {
            startActivity(Intent(this, SetupActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        // Opening the app counts as "I've seen it".
        Ringer.stop(this)
        if (!MtListener.connected) MtListener.rebind(this)
        WatchService.update(this)
        Events.onChange = { render() }
        handler.post(refresher)
    }

    override fun onPause() {
        super.onPause()
        Events.onChange = null
        handler.removeCallbacks(refresher)
    }

    private fun render() {
        val watched = prefs.watchedApps().filter { it.isInstalled(this) }
        val (status, ok) = when {
            !MtListener.accessGranted(this) ->
                "❌ Notification access is off, so MT Alarm can't see MetaTrader notifications. " +
                    "Tap “Phone setup guide” below." to false
            !MtListener.connected -> "⏳ Connecting to notifications…" to false
            watched.isEmpty() -> "🔕 No MetaTrader app to watch – see below." to false
            !prefs.alarmsEnabled -> "🔕 Alarms are switched off. Notifications are listed below, but nothing rings." to false
            else -> "✅ Ready – a new MetaTrader notification rings the alarm." to true
        }
        statusView.text = status
        if (ok) statusView.setTextColor(statusColors) else statusView.setTextColor(getColor(R.color.problem))

        appsView.text = MtApp.entries.joinToString("\n") { app ->
            app.label + ": " + when {
                !app.isInstalled(this) -> "not installed on this phone"
                prefs.watches(app) -> "watched"
                else -> "switched off in Settings"
            }
        }

        if (prefs.isQuietNow()) {
            quietView.text = "🌙 Quiet hours until ${Times.ofDay(this, prefs.quietEnd)} – nothing rings"
            quietView.visibility = View.VISIBLE
        } else {
            quietView.visibility = View.GONE
        }

        val warning = when {
            MtApp.entries.none { it.isInstalled(this) } ->
                "Neither MetaTrader 4 nor MetaTrader 5 is installed. Install the MetaTrader phone app and log in, " +
                    "so your PC's alerts reach this phone."
            !Notifier.notificationsAllowed(this) ->
                "MT Alarm's own notifications are turned off, so you won't see “Stop alarm”. Tap “Phone setup guide” below."
            Ringer.alarmVolumeIsOff(this) ->
                "Your phone's alarm volume is at zero, so alarms will be silent. Turn it up in your phone's Sound settings."
            else -> null
        }
        warningView.text = warning.orEmpty()
        warningView.visibility = if (warning == null) View.GONE else View.VISIBLE

        stopAlarmButton.visibility = if (Ringer.isRinging) View.VISIBLE else View.GONE
        renderHistory()
    }

    private fun renderHistory() {
        val entries = History.entries(this)
        historyView.removeAllViews()
        historyEmptyView.visibility = if (entries.isEmpty()) View.VISIBLE else View.GONE
        clearHistoryButton.visibility = if (entries.isEmpty()) View.GONE else View.VISIBLE
        for (entry in entries.take(SHOWN_ENTRIES)) {
            val header = TextView(this).apply {
                text = listOf(Times.stamp(this@MainActivity, entry.time), entry.app, entry.title)
                    .filter { it.isNotEmpty() }
                    .joinToString(" · ")
                textSize = 15f
                setTypeface(typeface, Typeface.BOLD)
            }
            val body = TextView(this).apply {
                text = entry.text
                textSize = 15f
                visibility = if (entry.text.isEmpty()) View.GONE else View.VISIBLE
            }
            val outcome = TextView(this).apply {
                text = entry.outcome.label
                textSize = 13f
                alpha = 0.75f
            }
            historyView.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dp(8), 0, dp(8))
                addView(header)
                addView(body)
                addView(outcome)
            })
        }
    }

    private companion object {
        const val SHOWN_ENTRIES = 30
    }
}
