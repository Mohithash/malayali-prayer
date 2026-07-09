# Contributing

Thanks for helping improve Malayali Prayer.

## Development Setup

1. Install Android Studio or Android SDK API 35.
2. Use JDK 17.
3. Build from the project root:

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME='C:\Users\HP\AppData\Local\Android\Sdk'
$env:ANDROID_SDK_ROOT=$env:ANDROID_HOME
.\gradlew.bat testDebugUnitTest assembleDebug
```

## Coding Style

- Keep the app offline-first unless a feature explicitly requires network access and has a privacy review.
- Prefer clear Kotlin and small domain helpers over large UI-only logic blocks.
- Keep Kerala-specific Hijri behavior explicit and source-labeled.
- Do not fake live moon-sighting data. Use verified bundled or imported overrides and label estimates clearly.
- Keep GPS and compass use user-triggered or screen-scoped.

## Pull Requests

- Explain the user-facing behavior change.
- Include focused unit tests for calculation, Hijri, backup, alert, or formatting changes.
- Verify `testDebugUnitTest` and `assembleDebug`.
- Do not commit build outputs, local SDK paths, heap dumps, logs, keystores, or signing passwords.
