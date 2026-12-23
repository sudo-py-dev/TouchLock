# Development guide

## Setup

- JDK 17
- Android SDK with platform 37.2 and build tools 36.0.0
- Android Studio, or only the command line

The app is written in Kotlin with Jetpack Compose and Material 3. It uses Hilt for wiring, Room for storage, and jBCrypt to hash the TouchLock PIN. Exact versions are in [`gradle/libs.versions.toml`](../gradle/libs.versions.toml).

## Code layout

Each folder under `app/src/main/java/com/touchlock/` is one part of the app:

```
touchlock/
├── setup/            # Main screen, permissions, About, language
├── unlock/           # Opening the lock
│   ├── phone/        # The phone's own screen lock, used whenever it exists
│   └── pin/          # TouchLock PIN, only for phones without a screen lock
├── lock/             # The lock itself
│   ├── overlay/      # OverlayService, its window, state, notification, and UI
│   ├── touch/        # Touch blocking and the secret corner taps
│   ├── boot/         # Restores the lock after a restart
│   └── guard/        # Accessibility service that closes the notification shade
├── data/             # Room database, PinRepository, hashing, clock
├── model/            # Plain Kotlin types and rules, no Android code
├── ui/               # Shared look, used by every screen
│   ├── components/   # Buttons, rows, dialogs, glass surfaces
│   ├── icons/
│   └── theme/        # Colors, type, spacing, motion
└── di/               # Hilt wiring
```

Tests use the same folders under `app/src/test` and `app/src/androidTest`.

## Checks

Run these before you open a pull request. GitHub Actions runs them too, and also checks workflow syntax and builds the preview and test APKs.

```sh
bash scripts/format-kotlin.sh --check    # drop --check to format the code
python3 scripts/check_translations.py
./gradlew testDebugUnitTest lintDebug assembleDebug
```

`format-kotlin.sh` only sees files that git tracks, so run `git add` on new files first.

The emulator tests do not run on pull requests. Run the **Android instrumentation** workflow on your branch, or use your own test emulator:

```sh
./gradlew connectedDebugAndroidTest
```

These tests change the phone PIN, so do not run them on your own phone. For checks on a real device, see the [QA checklist](qa.md).

## Builds

| Build | Command | App ID | Signing |
| --- | --- | --- | --- |
| Debug | `./gradlew assembleDebug` | `com.touchlock.debug` | Debug key |
| Preview (shrunk like a release) | `./gradlew assemblePreview` | `com.touchlock.debug` | Debug key |
| Release | Push a `v*` tag | `com.touchlock` | Release key, in GitHub Actions |

## Security details

| Risk | What the app does |
| --- | --- |
| Reading a saved PIN | Stores only a bcrypt hash (cost 12) in the app's private database |
| Guessing the PIN | After 4 wrong attempts, waits 30s, 60s, 120s, and so on, up to about 8.5 hours |
| Copying the database through a backup | Excludes `touchlock.db` from backup and device transfer |
| Escaping by crash or restart | Saves the lock before the overlay appears, and restores it only if it was on |
