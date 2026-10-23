package com.gahmed.mtalarm

import android.app.Activity
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.text.format.DateFormat
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.Switch

class SettingsActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var quietStartButton: Button
    private lateinit var quietEndButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        findViewById<View>(R.id.root).padForSystemBars()
        prefs = Prefs(this)

        bindAppSwitch(findViewById(R.id.swMt5), MtApp.MT5)
        bindAppSwitch(findViewById(R.id.swMt4), MtApp.MT4)

        setUpSpinner(
            findViewById(R.id.spRingTime),
            Prefs.RING_SECONDS.map { "Ring for up to ${ringTime(it)}" },
            Prefs.RING_SECONDS.indexOf(prefs.ringSeconds).coerceAtLeast(0),
        ) { position ->
            prefs.ringSeconds = Prefs.RING_SECONDS[position]
        }
        findViewById<Switch>(R.id.swVibrate).apply {
            isChecked = prefs.vibrate
            setOnCheckedChangeListener { _, checked -> prefs.vibrate = checked }
        }
        findViewById<Button>(R.id.btnTestAlarm).setOnClickListener { ringTestAlarm() }

        val quietSwitch = findViewById<Switch>(R.id.swQuiet)
        quietStartButton = findViewById(R.id.btnQuietStart)
        quietEndButton = findViewById(R.id.btnQuietEnd)
        quietSwitch.isChecked = prefs.quietEnabled
        quietSwitch.setOnCheckedChangeListener { _, checked ->
            prefs.quietEnabled = checked
            renderQuietHours()
        }
        quietStartButton.setOnClickListener {
            pickTime(prefs.quietStart) {
                prefs.quietStart = it
                renderQuietHours()
            }
        }
        quietEndButton.setOnClickListener {
            pickTime(prefs.quietEnd) {
                prefs.quietEnd = it
                renderQuietHours()
            }
        }
        renderQuietHours()

        findViewById<Switch>(R.id.swKeepWatching).apply {
            isChecked = prefs.keepWatching
            setOnCheckedChangeListener { _, checked ->
                prefs.keepWatching = checked
                WatchService.update(this@SettingsActivity)
            }
        }

        findViewById<Button>(R.id.btnSetup).setOnClickListener {
            startActivity(Intent(this, SetupActivity::class.java))
        }
    }

    private fun bindAppSwitch(switch: Switch, app: MtApp) {
        switch.text = "Ring for ${app.label}" + if (app.isInstalled(this)) "" else " (not installed)"
        switch.isChecked = prefs.watches(app)
        switch.setOnCheckedChangeListener { _, checked ->
            prefs.setWatches(app, checked)
            WatchService.refresh(this)
        }
    }

    private fun ringTime(seconds: Int): String = when {
        seconds < 60 -> "$seconds seconds"
        seconds == 60 -> "1 minute"
        else -> "${seconds / 60} minutes"
    }

    /** Calls [onChange] only when the user picks something different. */
    private fun setUpSpinner(spinner: Spinner, labels: List<String>, selected: Int, onChange: (Int) -> Unit) {
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, labels).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinner.setSelection(selected)
        var current = selected
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position == current) return
                current = position
                onChange(position)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    private fun pickTime(current: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(
            this,
            { _, hour, minute -> onPicked(hour * 60 + minute) },
            current / 60,
            current % 60,
            DateFormat.is24HourFormat(this),
        ).show()
    }

    private fun renderQuietHours() {
        val enabled = prefs.quietEnabled
        quietStartButton.text = "From ${Times.ofDay(this, prefs.quietStart)}"
        quietEndButton.text = "Until ${Times.ofDay(this, prefs.quietEnd)}"
        quietStartButton.isEnabled = enabled
        quietEndButton.isEnabled = enabled
    }
}
