# MT Alarm – notes for Claude

Android app (Kotlin, no AndroidX, no dependencies) that rings an alarm for every new notification posted by
the MetaTrader 4 (`net.metaquotes.metatrader4`) and MetaTrader 5 (`net.metaquotes.metatrader5`) phone apps.
The owner is a non-coder on a Xiaomi phone: explain manual steps plainly, Xiaomi-specific.

## Build

No local Java/Android SDK. Edit → commit → push to `main` → GitHub Actions builds, tests and publishes a
signed APK to Releases (`.../releases/latest/download/MT-Alarm.apk`). Same signing key and secrets as the
owner's other apps; never regenerate the key.

## How it fits together

- `MtListener` (NotificationListenerService) reads MetaTrader notifications, skips ongoing / foreground /
  group-summary ones, dedupes with `AlertRules.Deduper` and calls `Ringer`. On connect it rings for
  notifications posted while it was unbound (`Prefs.lastPostTime`, at most 15 min old).
- `Ringer` (main-thread singleton) plays the looping alarm (USAGE_ALARM) and vibration, posts the
  "Stop alarm" notification and starts `AlarmService` (specialUse FGS) to hold foreground priority. If the
  FGS can't start, the sound still plays.
- `WatchService` is the optional always-on FGS (default on) that stops Xiaomi freezing the process.
- `Watchdog` (JobScheduler, 15 min) re-requests the listener binding and posts a Problem notification
  after 2 missed checks or when notification access is off.
- Both services call `startForeground` first in `onStartCommand` and stop themselves afterwards if no
  longer needed. Never `stopService` a service that was started with `startForegroundService` and may
  not have reached `startForeground` yet: Android crashes the app.

## Decisions (owner's choices)

- Rings 24/7: quiet hours exist but default off.
- Rings "until stopped", 5-minute default cut-off (Settings: 30 s – 15 min), like the owner's other apps.
- Every MetaTrader notification rings (no keyword filter yet).
