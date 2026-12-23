# TouchLock QA checklist

## Automated checks

- On the exact PR commit, confirm `Build` and `ci-ok` pass. The workflow checks Kotlin formatting, workflow syntax and translations, runs debug JVM tests and Android lint, and builds the debug app and instrumentation APK. Download the debug APK from that run if doing device QA.
- From GitHub Actions, run **Android instrumentation** against the target branch once that workflow exists on the default branch. The run executes `connectedDebugAndroidTest` on an API 35 emulator and uploads the report. On a local test emulator, run `bash ./gradlew connectedDebugAndroidTest` to exercise Room configuration, lockout state persistence, and selection rows, layout width, and unlocking the real overlay with a phone PIN. Compiling this test APK in CI does not run these tests.

## Device checks

Use a spare device or emulator with a known recovery method. Do not start by testing protection on a primary phone.

| Check | Pass condition |
| --- | --- |
| Setup layout | At 320dp and normal phone widths and a tablet-width window, all titles and help text remain readable at default and large font sizes; the primary action and scrollable content do not overlap system insets. Check the permission actions and code setup dialogs at large font sizes. |
| Dialogs and About | On compact portrait and short landscape screens, all PIN setup and unlock actions fit or scroll above the keyboard. Language choices show and announce the selected state. The three About documents open, scroll, close, and return to About. |
| Locales and themes | English and Hebrew (RTL) in light and dark; also check Russian and Hindi strings, including long labels. Check that selection and navigation mirror in Hebrew and that keypad digits and the overlay activation point behave as before. |
| Accessibility | TalkBack reads the label, help text, and state of each row. Focus order follows the visual order. Permission actions are reachable at 48dp or larger. |
| Onboarding and permissions | Fresh install; deny, then grant, then revoke required permissions in system settings. Setup shows the current state on return and fails safely when permission is missing. |
| Activate and unlock | On an expendable device, press Start and check that touch still works, open a media app, lock with the floating button, and unlock with a fingerprint, with face unlock if available, and with the phone code. The video app must be on top again afterwards. On a phone without a screen lock, set a TouchLock PIN and check wrong input and the wait. Check orientation, app switching, and both gesture and three-button system navigation. |
| Background and recovery | Check screen off/on, app restart, and reboot on the oldest supported API and a recent physical Android device. After reboot the floating button appears only when the lock was still on. Verify that exiting protection restores normal system navigation. The unlock prompt must accept every method the phone itself accepts. A second tap must not leave the shade guard off. Dismissing it with Home must bring the full shield back, and the prompt must close on its own after about a minute. With accessibility on, opening the shade on Android 12+ must not press Back. A volume panel whose window class contains "volume" must stay up. |

Record the exact commit/APK, device and API, locale, theme, font size, expected result, actual result, and screenshots with no credentials visible. The layout mockups do not count as device verification.
