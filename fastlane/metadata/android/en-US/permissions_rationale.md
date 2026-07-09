# Permissions Rationale

- `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION`: calculate local prayer times, Qibla direction, Suhoor, and Iftar from the user's current place.
- `POST_NOTIFICATIONS`: show prayer, Iqamah, Jumu'ah, Ramadan, Taraweeh, and important-date reminder notifications.
- `SCHEDULE_EXACT_ALARM`: schedule prayer and reminder alarms at exact times when the user enables reminders.
- `RECEIVE_BOOT_COMPLETED`: restore scheduled reminders after device restart or app update.
- `VIBRATE`: support vibrate and beep-plus-vibrate alert modes.

The app does not request `INTERNET`.
