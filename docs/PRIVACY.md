# TouchLock privacy policy

TouchLock is a local Kid Mode touch lock. It does not have an account, a server, or a network connection. It does not collect, sell, or transmit personal data.

## What stays on the phone

- The parent PIN or pattern is stored only as a bcrypt hash in the app's private database (`touchlock_overlay.db`). The raw code is not saved.
- Lockout count, the time of the last wrong attempt, the chosen unlock method, theme, language, whether the lock is on, and the optional volume-button shortcut are stored in that same database.
- Android backup and phone-to-phone transfer exclude the database and the app's shared preferences. `android:allowBackup` is false.

## Device screen lock

"Forgot code?" is shown only when this phone already has a PIN, pattern, or password. Android checks that PIN, pattern, or password. A fingerprint is not accepted. TouchLock does not read the secret, copy it, or store it. The same wrong-attempt lockout that applies to the TouchLock code also blocks this recovery until the wait is over. Setting the clock earlier than the last wrong attempt does not shorten that wait. If the lock database cannot be read, the shield stays on, and the same phone PIN, pattern, or password can dismiss it.

## Accessibility

The accessibility service is optional. The lock can be turned on without it. If you enable it, TouchLock uses it only while the lock is on, and only to close the notification shade when that shade opens. On Android 12 and newer it only dismisses the shade. On older versions it presses Back to leave the shade. It does not do that while "Forgot code?" is waiting for the phone PIN, pattern, or password. A SystemUI window whose class name contains "volume" is left alone. SystemUI does not promise that name: a volume panel that reports a different class, or none, is not recognized, and on older Android versions Back can dismiss it. On Android 12 and newer the unrecognized case still only dismisses the shade. The service does not read the screen and does not receive window content. You can turn it off in Android settings.

## Notifications and overlay

While the lock is on, TouchLock runs a foreground service and shows a "Kid Mode Active" notification. On Android 13 and newer that notification is visible only if you allow notifications. The overlay blocks touches in other apps. TouchLock does not see what those apps are showing.

## Permissions TouchLock does not use

The app does not request access to every installed package, phone calls, wake locks, or the keyguard. It does not include a device-admin receiver.

## Children

The lock is meant to stop accidental touches during a video. It is not a device-management or parental-control profile. A person who knows the phone's PIN, pattern, or password can recover a forgotten TouchLock code. A fingerprint enrolled on the phone cannot.
