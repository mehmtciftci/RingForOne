# RingForOne

Keep your phone on silent without turning up the ringer for everyone. RingForOne (formerly **SelectiveAlert**) is a Kotlin app for Android 10 and later. Choose one phone number. When an incoming call matches, the app plays your chosen tone using Android's **alarm volume**, not the ringer. Other calls follow your normal phone settings; the app doesn't block or reject them.

For example, if you're waiting for someone to call when they arrive, select their number before silencing your ringer. The app makes an exception for that number, not for everyone in your contacts.

## How it works

![RingForOne call flow: a matching number plays your chosen tone using alarm volume; other calls follow normal settings. Do Not Disturb can silence alarms.](docs/ringforone-call-flow.svg)

## Try it on your phone

The Android launcher lists the app as **Sessiz Arama**. The app opens in Turkish by default. Tap **Dil / Language** near the top to choose **Türkçe** or **English**. Your choice is saved on this device; it does not change the phone's language.

1. In **Setup / Kurulum**, grant **Contacts permission / Rehber izni** and select the app for **Call screening role / Arama filtresi rolü**.
2. Tap **Pick from contacts / Rehberden kişi seç**, or enter a number and tap **Save / Kaydet**. The app remembers **one number at a time**.
3. Tap **Choose sound / Ses seç**, then **Test sound / Test et**. **The preview can be loud:** the app tries to raise alarm volume to maximum during playback and restore it afterward. Tap **Stop / Durdur** to stop the preview.
4. Silence your ringer and call from the selected number. **Last incoming call / Son gelen arama** shows whether the most recent screened call matched.

Android's own permission, contacts and sound picker screens may still use your phone's system language.

**Silent mode is not the same as Do Not Disturb.** The alert uses the alarm audio channel. Don't count on hearing it if your device's Do Not Disturb settings also suppress alarms. A caller with a hidden number cannot match the number you saved.

## Permissions and local data

- **Contacts and call screening:** Android uses these to let the app screen incoming calls, including calls from saved contacts. The app compares the incoming number with your selected number.
- **Phone state (optional):** On Android 12 and later, this lets the app stop playback when a call is answered or ends. A 45-second timeout stops playback if no stop event arrives.
- **Storage:** The selected language, selected number, contact name (if picked), sound choice and most recent screened call result are stored in the app's private preferences. That last result includes the time and caller number when available. The [app manifest](app/src/main/AndroidManifest.xml) requests no internet permission.

## Get a debug build

In this repository's **Actions** tab, open a successful **Build APK** run and download the `SessizArama-debug-apk` artifact if it is still available. Unzip it to find the debug APK.

To build from source, use JDK 17, Gradle 8.5 and Android SDK 34 with Build Tools 34.0.0. From the repository root:

```sh
gradle assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. These versions and the output path match the [build workflow](.github/workflows/build.yml).

## Share a device test

Different phones can handle alarm audio differently. A useful issue report includes your Android version, phone model, ringer and Do Not Disturb settings, and whether **Last incoming call / Son gelen arama** showed a match. Please leave out phone numbers and contact names, including in screenshots.
