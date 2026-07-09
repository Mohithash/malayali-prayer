# Play Store Publishing

This repository can build a release Android App Bundle, but actual Play Store publishing requires Google Play Console access and a signed AAB.

## Required Before Upload

- Google Play Console developer account.
- App created in Play Console with package name `com.malayaliprayer.app`.
- Play App Signing enabled.
- Private upload key generated and stored outside the repository.
- Signed release AAB.
- App icon, feature graphic, and phone screenshots.
- Content rating questionnaire.
- Data safety form.
- Privacy policy URL.
- Store listing title, short description, full description, and release notes.

## Build An Unsigned Release Bundle

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME='C:\Users\HP\AppData\Local\Android\Sdk'
$env:ANDROID_SDK_ROOT=$env:ANDROID_HOME
.\gradlew.bat bundleRelease
```

Unsigned bundle output:

```text
app/build/outputs/bundle/release/app-release.aab
```

## Signing Guidance

Do not commit keystores or signing passwords. Keep the upload keystore and signing property file outside the repository or in a secure CI secret store.

Use [keystore.properties.example](keystore.properties.example) only as a template. A real `keystore.properties` file is ignored by Git.

## Metadata In This Repo

Draft Play metadata is under:

```text
fastlane/metadata/android/en-US/
```

Review and update every file before submission, especially contact details, screenshots, feature graphic, content rating, and the final privacy policy URL.

## Data Safety Summary

- No data is collected by the developer's server.
- No account data is collected.
- Approximate/precise location is used locally for app functionality.
- User-generated settings and prayer log data are stored locally.
- Optional backup/export files are created only when the user chooses to export.
- No internet permission is requested by the app.
