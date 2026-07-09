# Privacy Policy

Malayali Prayer is designed as an offline-first Android app. It does not require an account, does not include a server backend, and does not request the Android internet permission.

## Data The App Uses

- Location: used to calculate prayer times, Qibla direction, Suhoor, and Iftar for the user's current place.
- Compass sensors: used only on the Qibla screen to show live direction guidance.
- Notification and alarm settings: used to schedule prayer, Iqamah, Jumu'ah, Ramadan, Taraweeh, and important-date reminders.
- App settings: language, calculation style, alert mode, Iqamah profiles, mosque fixed times, Hijri display options, imported Hijri overrides, and selected place.
- Prayer log: daily prayer completion markers and weekly progress summaries.
- Backup/export files: optional files created or imported only when the user chooses backup/restore or Hijri import/export.

## Location Handling

The app asks Android for location permission before using GPS. GPS is requested only when the user taps the GPS action. The app does not continuously track location in the background. The latest selected place may be saved locally so the app can continue calculating times without asking for GPS every time.

## Local Storage

Settings, selected place, prayer log data, Iqamah profiles, mosque times, and imported Hijri overrides are stored in Android app-private storage. They remain on the device unless the user exports a backup or shares a backup file through another app.

## Notifications And Alarms

If enabled, Android alarms and notifications are used to remind the user about prayer and related events. The boot receiver restores scheduled reminders after restart or app update. Reminder content is generated locally on the device.

## Data Sharing

Malayali Prayer does not send app data to the developer. Because the app has no internet permission, it cannot upload data directly. If the user exports or shares a backup file, that sharing is controlled by the user's chosen Android share target or file location.

## Data Deletion

Users can delete app data through Android system settings by clearing storage for Malayali Prayer or uninstalling the app. Exported backup files must be deleted separately from wherever the user saved them.

## Contact

For privacy questions, open an issue in the public source repository or use the maintainer contact listed in the app store listing.
