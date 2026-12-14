package com.touchlock

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.touchlock.data.security.LegacySecretPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = android.app.Application::class)
class LegacySecretPrefsTest {

    @Test
    fun upgradeDeletesTheStalePinFile() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context
            .getSharedPreferences(LegacySecretPrefs.NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("pin_hash", "stale-hash")
            .commit()
        assertEquals(
            "stale-hash",
            context
                .getSharedPreferences(LegacySecretPrefs.NAME, Context.MODE_PRIVATE)
                .getString("pin_hash", null),
        )
        LegacySecretPrefs.delete(context)
        assertFalse(
            context
                .getSharedPreferences(LegacySecretPrefs.NAME, Context.MODE_PRIVATE)
                .contains("pin_hash")
        )
    }
}
