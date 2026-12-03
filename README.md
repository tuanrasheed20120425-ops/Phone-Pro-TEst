# TRD Phone Pro (Phone Pro)

An offline-first Android dialer starter project built with Kotlin + Jetpack Compose. The interface uses a Samsung One UI-inspired layout, rounded surfaces, blue/purple glass-like gradients and native Android telephony APIs. It does not use Samsung proprietary assets or code.

## Features in this source

- Native keypad and `ACTION_CALL` calling intent
- Android Contacts Provider integration (real contacts)
- Android Call Log Provider integration (real incoming/outgoing/missed history and stored duration)
- Favorite contacts stored locally with SharedPreferences
- SIM/account selection using `TelecomManager.callCapablePhoneAccounts`
- Default dialer role request (Android 10+ RoleManager)
- `InCallService` declaration and call notification/full-screen call activity
- Incoming call answer and hang-up controls when Android binds the app as the active dialer
- No network permission; core UI/data access works offline

## Important Android limitations

1. The user must explicitly grant runtime permissions and choose Phone Pro as the default phone app in Android settings. Merely installing it does not replace the system dialer.
2. Android controls SIM routing and account availability. The app passes the selected `PhoneAccountHandle` to the call intent; the system/OEM may still show its own SIM confirmation UI.
3. Full-screen incoming-call presentation is subject to Android version, notification permission, full-screen-intent policy, lock-screen settings and OEM restrictions. Android 14+ may limit full-screen intents for apps that are not recognized as calling apps until the user grants access.
4. This is a functional starter, not a certified replacement for every Samsung Phone feature. Emergency calling, Bluetooth/audio routing, conference calls, call waiting, RTT, video calls, voicemail, spam identification and OEM-specific integrations need device testing and further implementation.
5. `READ_CALL_LOG`, `WRITE_CALL_LOG`, `CALL_PHONE`, and default-dialer capabilities are sensitive/restricted. Google Play has eligibility and policy requirements. For private sideload testing, grant only the permissions the app needs. Do not publish to Play without reviewing current policy.
6. The system owns call log writes. This app reads call history; it does not attempt to write fake call records.

## Build with free tools

Requirements: Android Studio (free), Android SDK Platform 35, JDK 17, internet for the first Gradle dependency download. After the first successful sync, Gradle can work offline if dependencies are cached.

1. Install Android Studio from https://developer.android.com/studio
2. Open this project folder (`TRD-Phone-Pro`) in Android Studio.
3. Allow Gradle sync and install Android SDK 35 if prompted.
4. Connect an Android phone with USB debugging enabled, or create an emulator with telephony support.
5. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
6. The debug APK is created at `app/build/outputs/apk/debug/app-debug.apk`.
7. For a release APK use **Build > Generate Signed Bundle / APK > APK**, create and securely back up your own keystore, then build `release`.

Command line after installing Android SDK and Gradle:

```bash
gradle assembleDebug
```

The resulting debug APK is `app/build/outputs/apk/debug/app-debug.apk`.

## Grant permissions and set as default

1. Install the debug APK on your own Android phone.
2. Open Phone Pro and tap the shield icon to request Contacts, Call Log, Phone and (Android 13+) notification permissions.
3. Tap the phone icon in the top bar, then approve the Android **Default phone app** role prompt.
4. If incoming-call full-screen UI does not appear, check Android Settings > Apps > Special app access > Full-screen notifications / full-screen intents (wording varies), and notification settings.
5. Test on a spare device or with a trusted contact. Do not use an emulator as proof of real SIM behavior.

## GitHub setup

Create an empty GitHub repository, then from this folder run:

```bash
git init
git add .
git commit -m "Initial TRD Phone Pro source"
git branch -M main
git remote add origin https://github.com/YOUR_USERNAME/TRD-Phone-Pro.git
git push -u origin main
```

A GitHub Actions workflow is included to build a debug APK and attach it to each workflow run.

## Permissions used

- `READ_CONTACTS`: show real contacts
- `READ_CALL_LOG`: show recent calls and durations
- `CALL_PHONE`: place calls directly
- `READ_PHONE_STATE`: read telephony state needed by the dialer
- `POST_NOTIFICATIONS`: call notifications on Android 13+
- `USE_FULL_SCREEN_INTENT`: request full-screen call UI where Android allows it
- `BIND_INCALL_SERVICE`: declared as a service permission; Android binds the selected default dialer
- `ANSWER_PHONE_CALLS`: reserved for Android call-control capability; the active InCallService uses Telecom's `Call.answer()` API

No `INTERNET` permission is declared. Contacts and call logs remain on the device and are not uploaded.
