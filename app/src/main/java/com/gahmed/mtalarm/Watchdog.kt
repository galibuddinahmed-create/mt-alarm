package com.gahmed.mtalarm

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context

/**
 * Every 15 minutes (and after a reboot) checks that the app can still see notifications. It
 * reconnects if Android has dropped the connection, and posts a "Problem" notification if that
 * doesn't help or if notification access has been switched off.
 */
object Watchdog {

    private const val JOB_ID = 1
    private const val PERIOD_MS = 15 * 60_000L

    /** Missed checks in a row before the user is told. */
    private const val CHECKS_BEFORE_WARNING = 2

    fun schedule(context: Context) {
        val scheduler = context.systemService<JobScheduler>()
        if (scheduler.getPendingJob(JOB_ID) != null) return
        val job = JobInfo.Builder(JOB_ID, ComponentName(context, WatchdogJob::class.java))
            .setPeriodic(PERIOD_MS)
            .setPersisted(true)
            .build()
        try {
            scheduler.schedule(job)
        } catch (e: Exception) {
            // The app still works; it just won't check on itself.
        }
    }

    fun check(context: Context) {
        val prefs = Prefs(context)
        when {
            !MtListener.accessGranted(context) -> if (prefs.setupDone) {
                Notifier.postProblem(
                    context,
                    "MT Alarm can't see MetaTrader notifications",
                    "Notification access is switched off for MT Alarm, so no alarms will ring. Tap to fix it.",
                )
            }
            !MtListener.connected -> {
                prefs.missedChecks += 1
                MtListener.rebind(context)
                if (prefs.missedChecks >= CHECKS_BEFORE_WARNING) {
                    Notifier.postProblem(
                        context,
                        "MT Alarm isn't connected",
                        "Android has stopped MT Alarm from seeing notifications. Tap to open it, then check the Phone setup guide.",
                    )
                }
            }
            else -> {
                prefs.missedChecks = 0
                Notifier.clearProblem(context)
            }
        }
        WatchService.update(context)
    }
}

class WatchdogJob : JobService() {
    override fun onStartJob(params: JobParameters?): Boolean {
        Watchdog.check(this)
        return false
    }

    override fun onStopJob(params: JobParameters?): Boolean = false
}
