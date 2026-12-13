package com.touchlock

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point — enables Hilt dependency injection. Registered in AndroidManifest as
 * android:name=".TouchLockApp".
 */
@HiltAndroidApp
class TouchLockApp : Application() {
    companion object {
        lateinit var instance: TouchLockApp
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }
}
