# Custom Volume Center

## Build the APK
Android Studio: open this folder, let Gradle sync (JDK 17, SDK 35), then Build > Build APK(s).
Output: app/build/outputs/apk/debug/app-debug.apk
Without a PC: push the folder (including .github) to a GitHub repository, open Actions > APK, download the "apk" file.

## First run
1. Allow display over other apps. 2. Allow Do Not Disturb access. 3. Enable the accessibility service.
If Android 13+ greys it out: App info > menu > Allow restricted settings. 4. Tap Start.

## Android limitations
- No app can disable the system volume panel without root. It is only avoided when the accessibility service
  consumes the volume keys. Other apps or the system can still show it.
- Screen off, calls and ringing use the normal system behaviour.
- Some phones link ringtone and notification volume.
- Silent mode and some volume changes need Do Not Disturb access.
- Battery savers may stop the service; set the app to Unrestricted. It does not auto-start after reboot.
- Overlays are hidden on some secure screens.
- Google Play restricts accessibility use and needs a declaration.

## Using the panel (left edge)
Drag the slider for volume. Tap its icon to change Media, Ringtone, Notification, Alarm.
Swipe sideways, or tap the curved top or bottom, for the Silent and Focus wheels.
Work = vibrate, Meeting = silent, Sleep = alarms only. These are this app's presets, not Android Focus modes.
On Android 15+, the app cannot turn off a Do Not Disturb mode that you or another app turned on.

Size: use the Panel size (50-130%) and Floating icon size sliders in the app.
