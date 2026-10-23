package com.gahmed.mtalarm

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * First-launch checklist: everything Android (and Xiaomi in particular) needs so that MetaTrader
 * receives its push notifications and MT Alarm sees them, even with the screen off.
 */
class SetupActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var column: LinearLayout
    private val refreshers = mutableListOf<() -> Unit>()

    private val isXiaomi: Boolean
        get() = listOf(Build.MANUFACTURER, Build.BRAND).any {
            it.lowercase() in setOf("xiaomi", "redmi", "poco")
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(32))
        }
        val scroll = ScrollView(this).apply {
            clipToPadding = false
            addView(column)
        }
        setContentView(scroll)
        scroll.padForSystemBars()

        val installed = MtApp.entries.filter { it.isInstalled(this) }
        val mtNames = if (installed.isEmpty()) "MetaTrader" else installed.joinToString(" and ") { it.label }

        heading("Phone setup")
        paragraph(
            "Android phones hold back background apps to save battery – Xiaomi, Redmi and POCO phones " +
                "especially. For the alarm to ring reliably, two apps must keep running: $mtNames, which " +
                "receives the alerts from your PC, and MT Alarm, which rings. Do each step below once. " +
                "You can come back here any time from “Phone setup guide”."
        )

        var n = 1
        if (installed.isEmpty()) {
            step(n++, "Install MetaTrader",
                "MT Alarm rings when the MetaTrader 4 or MetaTrader 5 phone app shows a notification. Install " +
                    "the one you use, open it and log in.",
                { MtApp.entries.any { it.isInstalled(this) } },
                "Get MetaTrader 5" to { openStore(MtApp.MT5) },
                "Get MetaTrader 4" to { openStore(MtApp.MT4) })
        }
        step(n++, "Allow notifications", "Lets MT Alarm show the “Stop alarm” pop-up while it rings.",
            { Notifier.notificationsAllowed(this) },
            "Allow notifications" to { requestNotifications() })
        step(n++, "Allow notification access",
            "This is how MT Alarm sees MetaTrader's notifications. Tap the button, find “MT Alarm”, " +
                "switch it on and confirm.\n\nIf your phone says “Restricted setting”: tap “Open App info”, " +
                "tap ⋮ in the top-right corner, choose “Allow restricted settings”, then come back and try again.",
            { MtListener.accessGranted(this) },
            "Open notification access" to { openNotificationAccess() },
            "Open App info" to { openAppDetails(packageName) })
        step(n++, "Turn off battery optimisation", "Tap the button, then choose “Allow”.",
            { ignoringBatteryOptimizations() },
            "Turn off optimisation" to { requestBatteryExemption() })

        if (isXiaomi) {
            step(n++, "Turn on Autostart",
                "Switch on MT Alarm, and also $mtNames. Without Autostart, Xiaomi can stop MetaTrader from " +
                    "receiving push notifications while it's closed, and keep MT Alarm off after a reboot.",
                null,
                "Open Autostart" to { openXiaomiAutostart() })
            step(n++, "Battery saver: No restrictions",
                "Do this for each app: on its App info screen tap “Battery saver” (or “Battery”) and choose " +
                    "“No restrictions”.",
                null,
                *appInfoButtons(installed))
            step(n++, "Pop-up and lock screen",
                "Tap “MetaTrader alarms” and switch on Floating notifications and Lock screen notifications, so " +
                    "you can tap “Stop alarm” straight away. Xiaomi turns these off for new apps.",
                null,
                "Open notification settings" to { openNotificationSettings(packageName) })
            step(n++, "Lock both apps in Recents",
                "Open your recent apps, press and hold the MT Alarm card (or swipe it down) and tap the lock 🔒. " +
                    "Do the same for $mtNames. Xiaomi then won't close them when it cleans up memory.",
                null)
        } else {
            step(n++, "Allow background activity",
                "Do this for each app: on its App info screen open “Battery” and choose “Unrestricted” (or " +
                    "“No restrictions”). If your phone has an “Autostart” or “Allow background activity” " +
                    "switch, turn it on too.",
                null,
                *appInfoButtons(installed))
        }

        if (installed.isNotEmpty()) {
            step(n++, "Keep MetaTrader's notifications on",
                "MT Alarm can only ring for notifications MetaTrader actually shows, so keep them allowed for " +
                    "$mtNames. Tip: if you don't want MetaTrader's own sound as well, set its notifications to " +
                    "silent – MT Alarm still sees them.",
                null,
                *installed.map { app -> "${app.label} notifications" to { openNotificationSettings(app.packageName) } }
                    .toTypedArray())
        }

        step(n++, "Turn up the alarm volume",
            "The alarm rings like an alarm clock, at your phone's alarm volume – even on silent. Make sure the " +
                "alarm volume slider isn't at zero.",
            { !Ringer.alarmVolumeIsOff(this) },
            "Open sound settings" to { openSoundSettings() })

        step(n, "Send a test from your PC", getString(R.string.from_pc_steps), null,
            "Test the alarm on this phone" to { ringTestAlarm() })

        column.addView(Button(this).apply {
            text = "Done"
            setOnClickListener {
                prefs.setupDone = true
                WatchService.update(this@SetupActivity)
                finish()
            }
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(28)
        })

        // Android 13+: ask for notification permission straight away the first time.
        if (Build.VERSION.SDK_INT >= 33 && !prefs.notificationPermissionAsked &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            prefs.notificationPermissionAsked = true
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshers.forEach { it() }
        // Coming back after allowing notification access.
        MtListener.rebind(this)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refreshers.forEach { it() }
        WatchService.update(this)
    }

    private fun appInfoButtons(installed: List<MtApp>): Array<Pair<String, () -> Unit>> =
        (listOf<Pair<String, () -> Unit>>("MT Alarm" to { openAppDetails(packageName) }) +
            installed.map { app -> app.label to { openAppDetails(app.packageName) } }).toTypedArray()

    private fun heading(text: String) {
        column.addView(TextView(this).apply {
            this.text = text
            textSize = 24f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 0, 0, dp(8))
        })
    }

    private fun paragraph(text: String) {
        column.addView(TextView(this).apply {
            this.text = text
            textSize = 15f
        })
    }

    private fun step(
        number: Int,
        title: String,
        body: String,
        isDone: (() -> Boolean)?,
        vararg buttons: Pair<String, () -> Unit>,
    ) {
        val titleView = TextView(this).apply {
            textSize = 17f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(22), 0, dp(4))
        }
        column.addView(titleView)
        column.addView(TextView(this).apply {
            text = body
            textSize = 15f
        })
        for ((label, action) in buttons) {
            column.addView(Button(this).apply {
                text = label
                setOnClickListener { action() }
            })
        }
        val refresh = {
            val mark = when (isDone?.invoke()) {
                true -> "✅ "
                false -> "⬜ "
                null -> ""
            }
            titleView.text = "$mark$number. $title"
        }
        refresh()
        refreshers += refresh
    }

    private fun requestNotifications() {
        if (Notifier.notificationsAllowed(this)) {
            toast("Already allowed ✓")
            return
        }
        if (Build.VERSION.SDK_INT >= 33 && !prefs.notificationPermissionAsked &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            prefs.notificationPermissionAsked = true
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
        } else {
            openNotificationSettings(packageName)
        }
    }

    private fun openNotificationAccess() {
        if (MtListener.accessGranted(this)) {
            toast("Already allowed ✓")
            return
        }
        if (!tryStart(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))) {
            toast("Couldn't open it directly. In Settings, search for “Notification access”.")
        }
    }

    private fun ignoringBatteryOptimizations(): Boolean =
        systemService<PowerManager>().isIgnoringBatteryOptimizations(packageName)

    private fun requestBatteryExemption() {
        if (ignoringBatteryOptimizations()) {
            toast("Already done ✓")
            return
        }
        val ask = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))
        if (!tryStart(ask)) tryStart(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }

    private fun openXiaomiAutostart() {
        val candidates = listOf(
            Intent().setComponent(
                ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")
            ),
            Intent("miui.intent.action.OP_AUTO_START").addCategory(Intent.CATEGORY_DEFAULT),
        )
        if (candidates.none { tryStart(it) }) {
            toast("Couldn't open Autostart directly. On each app's App info screen, look for “Autostart”.")
            openAppDetails(packageName)
        }
    }

    private fun openAppDetails(pkg: String) {
        tryStart(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
    }

    /** An app's notification settings, listing each kind of notification it sends. */
    private fun openNotificationSettings(pkg: String) {
        if (!tryStart(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, pkg))) {
            openAppDetails(pkg)
        }
    }

    private fun openSoundSettings() {
        tryStart(Intent(Settings.ACTION_SOUND_SETTINGS))
    }

    private fun openStore(app: MtApp) {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${app.packageName}"))
        if (!tryStart(market)) {
            tryStart(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${app.packageName}")))
        }
    }

    private fun tryStart(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (e: Exception) {
        false
    }

    private companion object {
        const val REQUEST_NOTIFICATIONS = 1
    }
}
