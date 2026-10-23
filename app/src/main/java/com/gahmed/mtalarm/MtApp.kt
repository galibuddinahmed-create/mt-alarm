package com.gahmed.mtalarm

import android.content.Context
import android.content.pm.PackageManager

/** The MetaTrader phone apps whose notifications ring the alarm. */
enum class MtApp(val packageName: String, val label: String, val short: String) {
    MT5("net.metaquotes.metatrader5", "MetaTrader 5", "MT5"),
    MT4("net.metaquotes.metatrader4", "MetaTrader 4", "MT4");

    fun isInstalled(context: Context): Boolean = try {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    companion object {
        fun of(packageName: String?): MtApp? = entries.firstOrNull { it.packageName == packageName }
    }
}

/** One MetaTrader notification, as read from the notification shade. */
class Alert(
    val app: MtApp,
    val title: String,
    val text: String,
    /** When MetaTrader posted it (epoch ms). */
    val time: Long,
    val test: Boolean = false,
) {
    /** What tells one message apart from another. */
    val content: String
        get() = "$title\n$text"

    companion object {
        fun test(time: Long = System.currentTimeMillis()) = Alert(
            MtApp.MT5, "Test alarm", "This is how a MetaTrader notification will ring.", time, test = true,
        )
    }
}
