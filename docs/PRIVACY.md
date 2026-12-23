# TouchLock privacy policy

TouchLock is a local Kid Mode touch lock. It does not have an account, a server, or a network connection. It does not collect, sell, or transmit personal data.

## What stays on the phone

- Unlocking uses the phone's own screen lock. Android checks the fingerprint, face, PIN, pattern, or password. TouchLock only learns whether it was accepted.
- On a phone without a screen lock, TouchLock uses its own PIN. It is stored only as a bcrypt hash in the app's private database (`touchlock.db`). The raw PIN is not saved.
- Lockout count, the time of the last wrong PIN, theme, language, whether the lock is on, and the optional volume-button shortcut are stored in that same database.
- Android backup and phone-to-phone transfer exclude the database and the app's shared preferences. `android:allowBackup` is false.

## Device screen lock

When the phone has a screen lock, that is the only way to open TouchLock, and every biometric the phone accepts works. TouchLock does not read the secret or the biometric, copy it, or store it. Android limits wrong attempts. If the lock database cannot be read, the shield stays on, and the phone's screen lock can still dismiss it.

If the screen lock is removed from the phone, TouchLock uses its own PIN if one was saved. If there is no PIN either, the next unlock request opens the lock, because removing the screen lock already needed the phone's code.

## Accessibility

The accessibility service is optional. The lock can be turned on without it. If you enable it, TouchLock uses it only while the lock is on, and only to close the notification shade when that shade opens. On Android 12 and newer it only dismisses the shade. On older versions it presses Back to leave the shade. It does not do that while the unlock prompt is open. A SystemUI window whose class name contains "volume" is left alone. SystemUI does not promise that name: a volume panel that reports a different class, or none, is not recognized, and on older Android versions Back can dismiss it. On Android 12 and newer the unrecognized case still only dismisses the shade. The service does not read the screen and does not receive window content. You can turn it off in Android settings.

## Notifications and overlay

From "Start" until "Stop", TouchLock runs a foreground service with a notification. It says "TouchLock is ready", or "Kid Mode Active" while the lock is on. On Android 13 and newer that notification is visible only if you allow notifications. While the lock is on, the overlay blocks touches in other apps. TouchLock does not see what those apps are showing.

## Permissions TouchLock does not use

The app does not request access to every installed package, phone calls, wake locks, or the keyguard. It does not include a device-admin receiver.

## Children

The lock is meant to stop accidental touches during a video. It is not a device-management or parental-control profile. Anyone who can unlock the phone, with its code or an enrolled fingerprint or face, can also open TouchLock.
