package com.touchlock

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Application entry point. Enables Hilt dependency injection. */
@HiltAndroidApp class TouchLockApp : Application()
