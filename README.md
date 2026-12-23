<div align="center">
  <img src="store/ic_launcher_playstore_512.png" alt="TouchLock app icon" width="88">
  <h1>TouchLock</h1>
  <p><strong>Keep kids from tapping away from a video on Android.</strong></p>
  <p>Free, open source, and works without internet.<br>For Android 8.0 and newer, in English, Hebrew, Russian and Hindi.</p>

[**Download TouchLock**](https://github.com/sudo-py-dev/TouchLock/releases/latest) · [Website](https://sudopydev.vercel.app/tool/touchlock) · [How to use](#how-to-use) · [Problems and fixes](#problems-and-fixes) · [Privacy](#privacy)

[![Latest release](https://img.shields.io/github/v/release/sudo-py-dev/TouchLock?color=207f76)](https://github.com/sudo-py-dev/TouchLock/releases/latest)
[![Build](https://github.com/sudo-py-dev/TouchLock/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/sudo-py-dev/TouchLock/actions/workflows/build.yml)
[![License: Apache-2.0](https://img.shields.io/badge/license-Apache--2.0-9141ac)](LICENSE)

</div>

<p align="center">
  <img src="docs/images/started-dark.png" width="240" alt="TouchLock after pressing Start, in the dark theme, with a Stop button and the hint to open your video and tap the floating lock button">
  <img src="docs/images/setup-light.png" width="240" alt="TouchLock main screen in the light theme, with permission status, the unlock method and a Start button">
  <img src="docs/images/setup-hebrew.png" width="240" alt="TouchLock main screen in Hebrew, laid out right to left">
</p>

## How to use

1. **Open TouchLock** and tap **Fix** to let it show over other apps.
2. **Tap Start.** A floating lock button appears. Touch still works.
3. **Open your video and tap the floating button.** The video stays visible, but touches are blocked.
4. **To unlock,** tap the button again, or tap the top-right corner of the screen three times. Then use your fingerprint, face or phone code.

The floating button stays, so you can lock again. When you are done, open TouchLock and tap **Stop**.

## Features

- **Uses your phone's own lock:** fingerprint, face, PIN, pattern or password. There is no extra code to remember.
- **Works on phones without a screen lock:** TouchLock offers its own 4-6 digit PIN instead.
- **Comes back after a restart** if the lock was on when the phone turned off.
- **Optional volume shortcut:** volume down opens the unlock prompt.
- **Light and dark themes,** with a right-to-left layout for Hebrew.

## Download

1. On your phone, get the `.apk` file from the **[latest release](https://github.com/sudo-py-dev/TouchLock/releases/latest)**.
2. Open it. If Android asks, allow your browser to install apps.

TouchLock has no internet access, so it cannot update itself. Check the release page for new versions.

> [!NOTE]
> This page describes the code on `main`. Version 1.0.1 still has the older screens, with a separate TouchLock PIN or pattern. See the [changelog](CHANGELOG.md) for what is new.

## Permissions

| Permission | Needed? | Why |
| --- | --- | --- |
| Show over other apps | **Yes** | Shows the lock button and blocks touches |
| Notifications (Android 13 and newer) | Optional | Shows whether TouchLock is ready or the lock is on |
| Accessibility | Optional | Closes the notification shade if a child opens it while the lock is on |

Android also grants a few permissions without asking: running while another app is open, starting after a restart, and using the fingerprint or face prompt.

## Privacy

- **Nothing leaves your phone.** TouchLock has no internet permission, no account, no ads and no tracking.
- **Your fingerprint, face and phone code stay with Android.** TouchLock only learns whether they were accepted.
- **A TouchLock PIN is never saved as plain text,** only as a bcrypt hash.

Read the full [privacy policy](docs/PRIVACY.md). To report a vulnerability, follow the [security policy](SECURITY.md) instead of opening a public issue.

## Known limits

- **It stops accidental taps.** It is not a parental control app.
- **Anyone who can unlock the phone can unlock TouchLock,** including a child who knows the phone code.
- **Android keeps control of some things.** The power button and system gestures may still work, and Android can hide the lock on protected screens such as Settings.

## Problems and fixes

| Problem | What to do |
| --- | --- |
| **Start is grey** | Tap **Fix** next to System Status and allow TouchLock to show over other apps. If the phone has no screen lock, tap **Set PIN** too. |
| **Stop is grey** | The lock is on. Unlock it first. |
| **The child can open the notification shade** | Tap **Fix** next to Accessibility Protection and turn TouchLock on. |
| **The video paused while unlocking** | Some video apps pause when the unlock prompt opens. Press play again. |
| **I forgot the TouchLock PIN** | It cannot be recovered. Set a screen lock on the phone, and TouchLock will use that instead. |

Still stuck? [Open an issue](https://github.com/sudo-py-dev/TouchLock/issues) with your phone model, Android version and TouchLock version.

## For developers

TouchLock is written in Kotlin with Jetpack Compose. You need JDK 17 and the Android SDK with platform 37.2, then:

```sh
git clone https://github.com/sudo-py-dev/TouchLock.git
cd TouchLock
./gradlew assembleDebug
```

The APK is saved in `app/build/outputs/apk/debug/`. The [development guide](docs/DEVELOPMENT.md) covers the code layout, tests and releases.

## License

[Apache-2.0](LICENSE)
