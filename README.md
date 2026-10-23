# MT Alarm

An Android app that rings a loud alarm whenever the **MetaTrader 4** or **MetaTrader 5** phone app shows a
notification. Your indicators and EAs already send push notifications from the PC to the MetaTrader phone
app. Those make one short ding that's easy to miss. MT Alarm turns each one into an alarm that keeps
ringing until you stop it.

## How it works

- You give MT Alarm **notification access** once. Android then shows it every notification on the phone.
  MT Alarm ignores everything except the MetaTrader 4 and MetaTrader 5 apps. It doesn't read the internet,
  log in anywhere or send anything off the phone.
- Each **new** MetaTrader notification rings an alarm with your alarm sound, at the phone's alarm volume,
  even when the phone is on silent. It also vibrates. It keeps ringing until you stop it:
  - tap **Stop alarm** on the notification, or
  - tap the notification (this also opens MetaTrader, so you can read the alert), or
  - swipe the notification away, or
  - open MT Alarm.

  It stops by itself after 5 minutes (you can change this in Settings). A notification that arrives while
  it's ringing keeps it ringing.
- It rings **day and night**. Quiet hours are there in Settings if you ever want them, but they're off.
- MetaTrader updating a notification that's already showing doesn't ring again. The same alert arriving
  again later does ring, for example the same indicator signal on the next candle.
- If Android stopped MT Alarm and a MetaTrader notification arrived meanwhile, it rings as soon as MT Alarm
  is back, as long as the notification is less than 15 minutes old.
- The main screen lists the last 30 MetaTrader notifications and whether each one rang. Use it to check
  that nothing was missed.
- A small permanent "Watching MetaTrader" notification keeps the app awake on Xiaomi phones. You can switch
  it off in Settings, but it's safer to leave it on.
- Every 15 minutes the app checks that it can still see notifications and reconnects if needed. If it
  can't, you get a **Problem** notification.

## Getting the APK (the app file)

You don't build anything yourself. Every time the code changes, GitHub builds a fresh signed APK and puts it
on this repository's **Releases** page.

On your phone, open Chrome, make sure you're logged in to github.com, then tap this link. It always
downloads the newest version:

**<https://github.com/galibuddinahmed-create/mt-alarm/releases/latest/download/MT-Alarm.apk>**

## Installing it on your Xiaomi / Redmi / POCO phone

1. Open the downloaded APK: tap the download notification, or find it in **File Manager → Downloads**.
2. If you see "For your security, your phone is not allowed to install unknown apps from this source", tap
   **Settings**, switch on **Allow from this source**, and go back.
3. Xiaomi may scan the app and warn that it's an unknown app. Tap **Continue** or **Install anyway**. You
   may have to wait a few seconds for the button to unlock.
4. Tap **Install**, then **Open**.

Updates: install a newer APK the same way, right over the old one. Your settings are kept.

### If Play Protect blocks it

Google blocks any downloaded app that asks for notification access, even your own. The message says
something like "App blocked to protect your device… can request access to sensitive data" and only has an
**OK** button. This happens before Google has looked at what the app does. To install it anyway:

1. Open the **Play Store**, tap your profile picture (top right), then **Play Protect**.
2. Tap the **⚙ gear** (top right) and switch off **Scan apps with Play Protect**. Confirm with **Turn off**.
3. Open the APK again from **File Manager → Downloads** and install it.
4. Go back to the same Play Protect screen and switch scanning **on** again.

You need to do this again for each update. If the message has a **More details** link instead, tap it,
then **Install anyway**. You don't need to switch anything off.

## First launch

The app opens a **Phone setup** checklist. Do every step. The important ones:

1. **Allow notifications.**
2. **Allow notification access.** Find "MT Alarm" in the list, switch it on and confirm.
   If the phone says **"Restricted setting"**, tap **Open App info**, tap **⋮** in the top-right corner,
   choose **Allow restricted settings**, then try again. Android does this for apps installed from a file.
3. **Turn off battery optimisation**, and choose **Allow** in the pop-up.
4. **Autostart**: switch it on for MT Alarm **and for MetaTrader**. Without it, Xiaomi can stop MetaTrader
   receiving push notifications while it's closed.
5. **Battery saver → No restrictions**, again for MT Alarm **and** MetaTrader.
6. **Notification settings → MetaTrader alarms**: switch on Floating notifications and Lock screen
   notifications.
7. **Lock both apps in Recents**: open recent apps, press and hold the card, then tap the lock 🔒.
8. Keep MetaTrader's own notifications allowed. You can make them silent. MT Alarm still sees them.

Then tap **Done**.

## Sending alerts from your PC

1. In the MetaTrader phone app, find your **MetaQuotes ID** (8 letters and numbers). It's under Settings
   (or Messages), labelled "MetaQuotes ID".
2. On the PC, in each MetaTrader terminal: **Tools → Options → Notifications**. Tick **Enable Push
   Notifications**, type the MetaQuotes ID and press **Test**.
3. In your indicators' and EAs' inputs, switch on their push (phone) notification option.

## Test checklist

- [ ] Press **Test alarm** in the app. It should ring and keep ringing until you press **Stop alarm**.
- [ ] On the PC, press **Test** in Tools → Options → Notifications. Within a few seconds the phone should
      ring, and the notification should show the test message.
- [ ] Lock the phone and leave it for 15 minutes. Press **Test** on the PC again. It should still ring.
- [ ] Restart the phone and don't open any app. After a minute or two, press **Test** on the PC. It should
      still ring.
- [ ] Open MT Alarm. The test messages should be listed under "Recent MetaTrader notifications" with
      "⏰ Rang the alarm".

## If it doesn't ring

- **The test from the PC doesn't show in MetaTrader on the phone either**: the problem is before MT Alarm.
  Check the MetaQuotes ID on the PC, and MetaTrader's Autostart and Battery saver settings.
- **MetaTrader shows it, but MT Alarm didn't ring and doesn't list it**: open MT Alarm. If the top line
  isn't ✅, follow what it says. Then go through the Phone setup guide again, especially notification access
  and Lock in Recents.
- **MT Alarm lists it but says "didn't ring"**: alarms are switched off, or it was during quiet hours.
- **It rang but you heard nothing**: the alarm volume is at zero.
