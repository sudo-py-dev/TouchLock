# Play Console: special-use foreground service

Use this text in the Play Console declaration for `FOREGROUND_SERVICE_SPECIAL_USE`. The subtype property in the manifest is `touch_block_overlay`.

## What the user does

A parent presses Start, opens a video, and taps the floating lock button. TouchLock then keeps a full-screen transparent overlay above other apps so a video can keep playing while touches are ignored. The parent unlocks with the phone's own screen lock, or with a TouchLock PIN if the phone has none. After unlocking, the floating button stays until the parent presses Stop.

## Why a foreground service is required

The overlay has to stay up while the parent uses another app, such as a video player. A background service would be stopped, and the touch block would disappear. The service is started only when the parent presses Start, and it is not started at boot unless the lock was still on when the phone last shut down. It does not hold a wake lock and does not run for sync, data transfer, media playback, or location.

## User-visible notice

The ongoing notification is titled "TouchLock is ready" while touch works, and "Kid Mode Active" while touch is disabled. Tapping it opens TouchLock. On Android 13 and newer the parent must allow notifications for that notice to be visible. The lock still runs if they do not.

## What it does not do

The service does not read the screen, record audio, or upload anything. The app has no network permission. Accessibility is a separate, optional service used only to close the notification shade. On Android 12 and newer it only dismisses the shade. On older versions it presses Back to leave the shade. It is explained in the app before Android's accessibility settings are opened.

## Remaining limit

The overlay sits below the status bar, notification shade, Quick Settings, and the power menu. Without the optional accessibility service, those system surfaces stay usable. Even with it, a fast tap can land before the shade is closed, and some system screens hide non-system overlays. This is not a kiosk or lock-task mode.
