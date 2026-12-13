# Kids Movie Touch Lock 🔒

> **Production-grade, child-friendly Android touch lock screen overlay** — API 26+, Jetpack Compose + Material 3, Clean Architecture.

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

```
Clean Architecture

app/
├── data/
│   ├── local/          # Room DB (AppDatabase, PinConfig entity)
│   └── repository/     # PinRepository (BCrypt + EncryptedSharedPrefs)
├── domain/
│   ├── model/          # Pure Kotlin domain models
│   └── usecase/        # ValidatePinUseCase
├── presentation/
│   ├── overlay/        # OverlayService, InvisibleOverlay, UnlockDialog, UnlockTriggerDetector
│   ├── setup/          # SetupActivity, SetupViewModel, SetupScreen
│   └── theme/          # Color.kt, Type.kt, Theme.kt (Material 3)
├── receiver/
│   └── BootReceiver.kt # Restarts OverlayService on boot if permissions exist
└── di/
    └── AppModule.kt    # Hilt modules for Room, repositories, and use-cases
```

---

## Tech Stack

| Layer        | Library                                  | Version     |
| ------------ | ---------------------------------------- | ----------- |
| UI           | Jetpack Compose + Material 3             | BOM 2024.06 |
| State        | ViewModel + StateFlow                    | 2.8.2       |
| Overlay      | WindowManager TYPE_APPLICATION_OVERLAY   | —           |
| DI           | Hilt                                     | 2.51.1      |
| Database     | Room                                     | 2.6.1       |
| PIN Security | jBCrypt (cost 12) + EncryptedSharedPrefs | 0.4 / 1.0.0 |
| Tests        | JUnit 4                                  | —           |
| Build        | AGP 8.6.1, Kotlin 2.0, Gradle 8.7        | —           |

---

## Setup & Build

### Prerequisites

- Android Studio Ladybug (2024.2.1) or newer
- JDK 17
- Android SDK 35 (compile target)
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

GitHub-hosted CodeQL code scanning is not available for this private, personally owned repository. It is available on public repos or eligible organization-owned repos with GitHub Code Security.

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
| Raw PIN storage     | BCrypt hash (cost 12) + EncryptedSharedPreferences           |
| Brute-force PIN     | 3-attempt lockout → exponential backoff (30s, 60s, 120s…)    |
| Cloud backup of PIN | Excluded in `backup_rules.xml` + `data_extraction_rules.xml` |
| Crash bypass        | `START_STICKY` service + `BootReceiver` auto-restart         |

---

## Permissions Explained

| Permission                                              | Reason                                    |
| ------------------------------------------------------- | ----------------------------------------- |
| `SYSTEM_ALERT_WINDOW`                                   | Overlay capability for touch interception |
| `RECEIVE_BOOT_COMPLETED`                                | Start service on reboot                   |
| `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_SPECIAL_USE` | Persistent overlay monitor                |
