# CMF LangCompat

CMF LangCompat is an unofficial, local-only Android compatibility layer that improves unsupported language characters and emoji when using CMF watches with Nothing X. Initial support targets Greek text and CMF Watch 3 Pro.

CMF LangCompat is not affiliated with Nothing or CMF. All processing happens locally and the application has no network access. Nothing X remains the sole watch-management application: CMF LangCompat does not use Bluetooth, connect directly to the watch, automate Nothing X, or modify firmware.

## Initial scope

- Tested device target: CMF Watch 3 Pro only.
- Language compatibility: Greek transliteration only.
- Unsupported emoji: complete grapheme sequences are replaced, stripped, or passed through according to local settings.
- Notifications: selected source notifications are copied under CMF LangCompat's identity; originals are never canceled, altered, opened, or replaced.
- Contacts: the approved contact-mirror work begins in P1 after the P0 gate. No contact writes occur in P0.

No support is claimed for another CMF device or language until it is tested.

## Privacy and permissions

The manifest contains no `INTERNET`, Bluetooth, accessibility, or `QUERY_ALL_PACKAGES` permission. Notification text is processed in memory and is not persisted or logged. Room stores source/clone identifiers only; DataStore stores settings, selected package identifiers, and exact emoji support decisions.

Notification-listener access is required to observe selected notifications. `POST_NOTIFICATIONS` is required on Android 13 and later to post compatibility copies and test notifications. Contact permissions are declared for the later P1 contact feature but are not requested or used by P0.

## Build

Requirements: JDK 17-compatible build runtime, Android SDK Platform 36, and Build Tools 35.0.0.

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat test
.\gradlew.bat lint
.\gradlew.bat assembleDebug
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Nothing X setup

1. Open CMF LangCompat and grant notification-listener access from the system settings button.
2. Allow notification posting on Android 13 or later.
3. Select source applications in CMF LangCompat and enable notification compatibility.
4. In Nothing X, enable forwarding for CMF LangCompat notifications.
5. Use the Greek and numbered emoji test notification before treating a sequence as watch-supported.

Phone rendering does not prove watch glyph support. Notification actions and inline replies are intentionally not copied in P0.

See [the physical watch checklist](docs/testing/physical-watch-checklist.md) for tests that require a real CMF Watch 3 Pro.
