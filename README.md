# Malayali Prayer

Malayali Prayer is a lightweight Android prayer companion for Malayali Muslims, built with Kotlin and Jetpack Compose. It keeps the core prayer-time, Kerala Hijri, Iqamah, Qibla, and reminder experience offline-first and Kerala-focused.

## Features

- English and Malayalam interface.
- GPS-only place setup for prayer times, Qibla, Suhoor, and Iftar.
- Offline prayer-time calculation with Kerala-oriented defaults.
- Shafi, Hanafi, and Salafi timing styles.
- Kerala Hijri display with bundled or imported Kerala Hilal month-start overrides.
- Important Islamic dates for the active Hijri year.
- Prayer completion log and weekly progress summary.
- Pre-Azan, Azan, Iqamah, Ramadan, Taraweeh, Jumu'ah, and important-date reminders.
- Beep, vibrate, both, and silent alert modes.
- Editable Home, Mosque, Office, Ramadan, and Friday Iqamah profiles.
- Mosque profile support for fixed Jama'ah/Iqamah times.
- Qibla screen using the current GPS place and live compass sensors.
- Home-screen widget for the next prayer.
- Settings backup/restore plus Hijri override import/export.
- Setup, permissions, sources, and about screens.

## Screenshots

Screenshots are not committed yet. Before publishing, add current phone screenshots to `fastlane/metadata/android/en-US/images/phoneScreenshots/` or upload them in Play Console.

## Privacy At A Glance

- No account is required.
- No server backend is used by this app.
- No internet permission is requested.
- GPS is requested only when the user asks the app to use/update GPS.
- Saved settings, prayer log, mosque/Iqamah profiles, imported Hijri overrides, and backups stay on the device unless the user exports or shares a backup file.

Read [PRIVACY.md](PRIVACY.md) for the full privacy summary.

## Battery Behavior

- GPS is not polled continuously. The app asks Android for a single location update when the user taps the GPS action.
- Compass sensors are registered only while the Qibla screen is visible.
- Exact alarms are scheduled only for enabled reminders.
- Boot handling is used to restore scheduled reminders after restart or app update.
- The app does not run a persistent foreground service.

## Known Limitations

- Prayer times are deterministic offline calculations and should be checked against a trusted local masjid timetable for exact Jama'ah practice.
- Kerala Hijri dates depend on bundled or imported overrides. If no verified override exists for a month, the app labels the date as estimated.
- Qibla accuracy depends on the phone's GPS and compass sensors.
- Google Play publishing requires signed release artifacts and Play Console setup that are not included in this repository.

## Build

Requirements:

- Android Studio or Android SDK with API 35 installed.
- JDK 17. On this Windows machine, Android Studio's bundled JBR is known to work.

PowerShell:

```powershell
cd work\MalayaliPrayerApp
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME='C:\Users\HP\AppData\Local\Android\Sdk'
$env:ANDROID_SDK_ROOT=$env:ANDROID_HOME
.\gradlew.bat testDebugUnitTest assembleDebug bundleRelease
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

The unsigned release bundle is generated at:

```text
app/build/outputs/bundle/release/app-release.aab
```

## Install A Debug Build

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## Release

Release notes for v1.0.0 are in [CHANGELOG.md](CHANGELOG.md) and `outputs/release-notes-v1.0.0.md` when prepared by the release script/task.

For Play Store steps, see [PLAYSTORE.md](PLAYSTORE.md). Do not commit private keystores or `keystore.properties`.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md).

## Security

See [SECURITY.md](SECURITY.md).

## License

Apache License 2.0. See [LICENSE](LICENSE).
