package com.gahmed.mtalarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon

object Notifier {

    const val CHANNEL_ALARMS = "mt_alarms"
    const val CHANNEL_WATCHING = "watching"
    const val CHANNEL_PROBLEMS = "problems"

    const val ID_WATCHING = 1
    const val ID_RINGING = 2
    const val ID_PROBLEM = 3

    fun manager(context: Context): NotificationManager = context.systemService<NotificationManager>()

    fun ensureChannels(context: Context) {
        val nm = manager(context)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ALARMS, "MetaTrader alarms", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "The pop-up with “Stop alarm” while an alarm rings. The alarm sound and " +
                    "vibration come from the app itself, at your alarm volume."
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_WATCHING, "Always-on notification", NotificationManager.IMPORTANCE_LOW).apply {
                description = "The small permanent notification that keeps MT Alarm awake"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_PROBLEMS, "Problems", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Tells you if MT Alarm can no longer see MetaTrader notifications"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        )
    }

    fun notificationsAllowed(context: Context): Boolean {
        val nm = manager(context)
        if (!nm.areNotificationsEnabled()) return false
        val channel = nm.getNotificationChannel(CHANNEL_ALARMS)
        return channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    /** Shown while an alarm rings: “Stop alarm” (or swiping it away) silences it, tapping it opens MetaTrader. */
    fun ringing(context: Context, alert: Alert, count: Int): Notification {
        val stop = stopIntent(context)
        val stopAction = Notification.Action.Builder(
            Icon.createWithResource(context, R.drawable.ic_stat_alarm), "Stop alarm", stop,
        ).build()
        val title = "⏰ " + when {
            alert.test -> "Test alarm"
            alert.title.isNotEmpty() -> "${alert.app.short}: ${alert.title}"
            else -> alert.app.label
        }
        val text = alert.text.ifEmpty { "New ${alert.app.label} notification" }
        val builder = Notification.Builder(context, CHANNEL_ALARMS)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setColor(context.getColor(R.color.brand))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setWhen(alert.time)
            .setShowWhen(true)
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .addAction(stopAction)
            .setDeleteIntent(stop)
            .setContentIntent(if (alert.test) openAppIntent(context) else openMtIntent(context, alert.app))
        if (count > 1) builder.setSubText("$count notifications")
        return builder.build()
    }

    /** The always-on notification. */
    fun watching(context: Context): Notification {
        val prefs = Prefs(context)
        val apps = prefs.watchedApps().joinToString(" and ") { it.label }
        val text = when {
            !MtListener.accessGranted(context) -> "⚠ Notification access is off – tap to fix"
            !MtListener.connected -> "Connecting to notifications…"
            apps.isEmpty() -> "Both MetaTrader apps are switched off in Settings"
            !prefs.alarmsEnabled -> "Alarms are switched off"
            else -> "Rings an alarm for $apps notifications"
        }
        return Notification.Builder(context, CHANNEL_WATCHING)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setColor(context.getColor(R.color.brand))
            .setContentTitle("Watching MetaTrader")
            .setContentText(text)
            .setShowWhen(false)
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(openAppIntent(context))
            .build()
    }

    /** One notification at a time; repeating the same problem doesn't beep again. */
    fun postProblem(context: Context, title: String, text: String) {
        val notification = Notification.Builder(context, CHANNEL_PROBLEMS)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setColor(context.getColor(R.color.problem))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_ERROR)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(openAppIntent(context))
            .build()
        manager(context).notify(ID_PROBLEM, notification)
    }

    fun clearProblem(context: Context) = manager(context).cancel(ID_PROBLEM)

    /** Opening the app also stops a ringing alarm. */
    fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(
            context, 10, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun openMtIntent(context: Context, app: MtApp): PendingIntent {
        val intent = Intent(context, OpenMtActivity::class.java)
            .putExtra(OpenMtActivity.EXTRA_PACKAGE, app.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(
            context, 30 + app.ordinal, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun stopIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, 20,
            Intent(context, StopAlarmReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
}
