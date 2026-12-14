package com.touchlock

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point — enables Hilt dependency injection. Registered in AndroidManifest as
 * android:name=".TouchLockApp".
 */
@HiltAndroidApp class TouchLockApp : Application()
