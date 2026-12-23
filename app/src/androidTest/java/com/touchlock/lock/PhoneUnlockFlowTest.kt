package com.touchlock.lock

import android.content.Context
import android.os.ParcelFileDescriptor
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.touchlock.data.PinRepository
import com.touchlock.lock.boot.BootEntryPoint
import com.touchlock.lock.overlay.OverlayService
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Locks another app with the real floating button and opens it with a real phone PIN. */
@RunWith(AndroidJUnit4::class)
class PhoneUnlockFlowTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val repository: PinRepository =
        EntryPointAccessors.fromApplication(context, BootEntryPoint::class.java).pinRepository()

    private val otherApp = InstrumentationRegistry.getInstrumentation().context.packageName

    @Before
    fun setUp() {
        shell("appops set ${context.packageName} SYSTEM_ALERT_WINDOW allow")
        shell("locksettings set-pin $PHONE_PIN")
        waitFor("overlay permission") { Settings.canDrawOverlays(context) }
        shell("am start -W -n $otherApp/android.app.Activity")
        waitFor("other app") { onTop("$otherApp/") }
        OverlayService.start(context)
        waitFor("lock button") { OverlayService.isRunning }
        Thread.sleep(SETTLE_MS)
        assertFalse("Start must not lock", isLocked())
        tapLockButton()
        waitFor("lock on") { isLocked() }
        Thread.sleep(SETTLE_MS)
    }

    @After
    fun tearDown() {
        OverlayService.stop(context)
        runBlocking { repository.setShieldPersisted(false) }
        shell("locksettings clear --old $PHONE_PIN")
        shell("input keyevent KEYCODE_HOME")
    }

    @Test
    fun phonePinOpensTheLockAndReturnsToTheOtherApp() {
        tapLockButton()
        waitFor("phone unlock prompt") { onTop(PROMPT) }
        Thread.sleep(SETTLE_MS)
        shell("input text $PHONE_PIN")
        shell("input keyevent KEYCODE_ENTER")
        waitFor("lock off") { !isLocked() }
        waitFor("other app back on top") { onTop("$otherApp/") }
        // The floating button stays after unlocking, so the parent can lock again.
        Thread.sleep(SETTLE_MS)
        tapLockButton()
        waitFor("locked again") { isLocked() }
    }

    @Test
    fun leavingThePromptKeepsTheLockOn() {
        tapLockButton()
        waitFor("phone unlock prompt") { onTop(PROMPT) }
        Thread.sleep(SETTLE_MS)
        shell("input keyevent KEYCODE_HOME")
        waitFor("prompt closed") { !onTop(PROMPT) }
        assertTrue(isLocked())
        // The lock button only answers again once the full overlay is back.
        Thread.sleep(SETTLE_MS)
        tapLockButton()
        waitFor("prompt after leaving") { onTop(PROMPT) }
    }

    private fun isLocked(): Boolean = runBlocking { repository.isShieldPersisted() }

    private fun tapLockButton() {
        val metrics = context.resources.displayMetrics
        val statusBar = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        val top = context.resources.getDimensionPixelSize(statusBar)
        val x = metrics.widthPixels - (50 * metrics.density).toInt()
        val y = top + (44 * metrics.density).toInt()
        shell("input tap $x $y")
    }

    private fun onTop(name: String): Boolean =
        shell("dumpsys activity activities").lineSequence().any {
            "topResumedActivity" in it && name in it
        }

    private fun waitFor(what: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + TIMEOUT_MS
        while (!condition()) {
            if (System.currentTimeMillis() > deadline) {
                val top =
                    shell("dumpsys activity activities").lines().filter { "esumedActivity" in it }
                val windows =
                    shell("dumpsys window windows").lines().filter {
                        context.packageName in it || "isOnScreen" in it || "mForceHide" in it
                    }
                throw AssertionError("Timed out waiting for $what. On top: $top\nWindows: $windows")
            }
            Thread.sleep(POLL_MS)
        }
    }

    private fun shell(command: String): String {
        val output =
            InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(output).bufferedReader().readText()
    }

    private companion object {
        const val PHONE_PIN = "1234"
        const val PROMPT = "PhoneUnlockActivity"
        const val TIMEOUT_MS = 15_000L
        const val SETTLE_MS = 1_500L
        const val POLL_MS = 250L
    }
}
