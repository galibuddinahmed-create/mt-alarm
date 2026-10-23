package com.gahmed.mtalarm

import android.app.Application

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifier.ensureChannels(this)
        Watchdog.schedule(this)
    }
}

/** Lets the open screen redraw when something changes in the background (an alert, the alarm stopping, the connection). */
object Events {
    var onChange: (() -> Unit)? = null

    fun changed() {
        onChange?.invoke()
    }
}
