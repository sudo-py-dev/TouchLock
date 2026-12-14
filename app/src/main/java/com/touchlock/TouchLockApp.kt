package com.touchlock

import android.app.Application
import com.touchlock.data.security.LegacySecretPrefs
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point — enables Hilt dependency injection. Registered in AndroidManifest as
 * android:name=".TouchLockApp".
 */
@HiltAndroidApp
class TouchLockApp : Application() {
    override fun onCreate() {
        super.onCreate()
        LegacySecretPrefs.delete(this)
    }
}
