# Kids Movie Touch Lock 🔒

> **Production-grade, child-friendly Android touch lock screen overlay** — API 26+, Jetpack Compose + Material 3.

---

## Contents

- [Overview](#overview)
- [Architecture](#architecture)
- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [Setup & Build](#setup--build)
- [Quality Checks](#quality-checks)
- [First Run](#first-run)
- [Security Model](#security-model)

---

## Overview

TouchLock provides an **invisible touch-blocking shield** that sits on top of any running application (such as Netflix or YouTube):

- 🎬 **Watch un-interrupted**: The overlay is completely transparent, allowing video and audio to play through normally while swallowing all touch events.
- 👨‍👩‍👧 **Secure Parent Unlock**: A secret "Corner tap ×3" gesture triggers a custom Numpad dialog to unlock the screen.
- 🔑 **PIN Security**: 4-6 digit parent PIN, BCrypt-hashed with exponential lockout backoff.
- 🔁 **Resilient**: Survives reboots and stays alive via a `START_STICKY` Foreground Service.

---

## Architecture

Each folder under `app/src/main/java/com/touchlock/` is one part of the app:

```
touchlock/
├── setup/            # Main screen, permissions, About, language
├── unlock/           # Unlock dialog, PIN and pattern setup, numpad, pattern grid
├── recovery/         # "Forgot code?" with the phone's own screen lock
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

---

## Tech Stack

| Layer        | Library                                  | Version     |
| ------------ | ---------------------------------------- | ----------- |
| UI           | Jetpack Compose + Material 3             | BOM 2026.12 |
| State        | ViewModel + StateFlow                    | 2.11.0      |
| Overlay      | WindowManager TYPE_APPLICATION_OVERLAY   | —           |
| DI           | Hilt                                     | 2.61        |
| Database     | Room                                     | 2.8.5       |
| PIN Security | jBCrypt (cost 12) in Room                | 0.4         |
| Tests        | JUnit 4                                  | —           |
| Build        | AGP 9.5.3, Kotlin 2.2.10, KSP 2.3.16, Gradle 9.9.4 | —      |

---

## Setup & Build

### Prerequisites

- Android Studio Panda 3 (2025.3.3) or newer
- JDK 17
- Android SDK 37.2 (compileSdk; targetSdk 36)
- Minimum device: Android 8.0 (API 26)

### Build Debug APK

```bash
./gradlew assembleDebug
```

### Install on Device

```bash
./gradlew installDebug
```

---

## Quality Checks

GitHub Actions checks Kotlin formatting, workflow syntax and translations, runs JVM tests and Android lint, and builds the debug app and test APK. To format Kotlin, run `bash scripts/format-kotlin.sh` with JDK 17. For emulator and physical device checks, see the [QA checklist](docs/qa.md).

Dependabot is configured to propose Gradle and GitHub Actions version updates weekly once the config is on the default branch. Version updates are separate from security alerts and security-update PRs. For Gradle security alerts, GitHub also needs resolution data submitted to the dependency graph.

---

## First Run

1. **Launch the App**: Open "TouchLock" from your launcher.
2. **Grant Permission**: Tap "Grant Permission" to allow the app to Draw Over Other Apps (`SYSTEM_ALERT_WINDOW`).
3. **Set a PIN**: Enter a 4-6 digit numerical PIN to secure the lock shield.
4. **Activate Shield**: Open the streaming app of your choice (e.g., YouTube), then return to TouchLock and press "Activate Shield".
5. **Unlock**: To unlock, rapidly tap the **top-right corner of the screen 3 times**. A custom PIN dialog will appear. Enter your PIN to dismiss the overlay.

---

## Security Model

| Threat              | Mitigation                                                   |
| ------------------- | ------------------------------------------------------------ |
| Raw PIN storage     | BCrypt hash (cost 12) in the Room database only              |
| Brute-force PIN     | 4 wrong attempts, then 30s, 60s, 120s… capped at about 8.5 hours |
| Cloud backup of PIN | `touchlock_overlay.db` excluded from backup and device transfer |
| Crash bypass        | The lock is saved before the overlay appears and restored only if it was on |
| Forgotten code      | The phone's own screen lock, subject to the same wait. No math puzzle |

---

## Permissions Explained

| Permission                                              | Reason                                    |
| ------------------------------------------------------- | ----------------------------------------- |
| `SYSTEM_ALERT_WINDOW`                                   | Overlay capability for touch interception |
| `RECEIVE_BOOT_COMPLETED`                                | Start service on reboot                   |
| `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_SPECIAL_USE` | Persistent overlay monitor                |
