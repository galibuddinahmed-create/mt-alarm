package com.gahmed.mtalarm

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/** Tapping the alarm notification: stops the alarm and opens the MetaTrader app that sent it. */
class OpenMtActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ringer.stop(this)
        val target = intent.getStringExtra(EXTRA_PACKAGE)?.let { packageManager.getLaunchIntentForPackage(it) }
            ?: Intent(this, MainActivity::class.java)
        try {
            startActivity(target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            // MetaTrader was uninstalled; the alarm is stopped anyway.
        }
        finish()
    }

    companion object {
        const val EXTRA_PACKAGE = "package"
    }
}
