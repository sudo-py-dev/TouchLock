package com.touchlock.lock.overlay

import android.content.Context
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import com.touchlock.lock.touch.ShieldTouchListener
import com.touchlock.lock.touch.readScreenObstacles
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class OverlayWindowTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val state = OverlayState()
    private val view = View(context)
    private val manager =
        mockk<WindowManager>(relaxed = true) {
            every { addView(any(), any()) } answers
                {
                    firstArg<View>().layoutParams = secondArg<ViewGroup.LayoutParams>()
                }
        }
    private val window = OverlayWindow(manager, state)
    private val params: LayoutParams
        get() = view.layoutParams as LayoutParams

    private val focusable: Boolean
        get() = params.flags and LayoutParams.FLAG_NOT_FOCUSABLE == 0

    @Test
    fun shieldFillsTheScreenWithoutTakingFocus() {
        assertTrue(window.add(view))
        state.shieldActive.value = true
        window.update()
        assertEquals(LayoutParams.MATCH_PARENT, params.width)
        assertEquals(LayoutParams.MATCH_PARENT, params.height)
        assertFalse(focusable)
    }

    @Test
    fun focusFollowsThePinScreenAndTheVolumeShortcut() {
        window.add(view)
        state.shieldActive.value = true
        state.volumeShortcut.value = true
        window.update()
        assertTrue(focusable)
        state.volumeShortcut.value = false
        state.dialogOpen.value = true
        window.update()
        assertTrue(focusable)
        state.dialogOpen.value = false
        window.update()
        assertFalse(focusable)
    }

    @Test
    fun disarmedWindowWrapsTheButton() {
        window.add(view)
        state.shieldActive.value = true
        window.update()
        state.shieldActive.value = false
        window.update()
        assertEquals(LayoutParams.WRAP_CONTENT, params.width)
        assertEquals(LayoutParams.WRAP_CONTENT, params.height)
        assertFalse(focusable)
    }

    @Test
    fun shieldReturnsAfterThePhoneUnlockPrompt() {
        window.add(view)
        state.shieldActive.value = true
        window.shrinkForPhoneUnlock()
        assertEquals(0f, params.alpha)
        assertEquals(1, params.width)
        window.update()
        assertEquals(1f, params.alpha)
        assertEquals(LayoutParams.MATCH_PARENT, params.width)
    }

    @Test
    fun lockButtonIsVisibleAgainAfterUnlockingWithThePhone() {
        window.add(view)
        state.shieldActive.value = true
        window.update()
        window.shrinkForPhoneUnlock()
        state.shieldActive.value = false
        window.update()
        assertEquals(1f, params.alpha)
        assertEquals(LayoutParams.WRAP_CONTENT, params.width)
    }

    @Test
    fun refusedWindowIsNotKept() {
        every { manager.addView(any(), any()) } throws SecurityException()
        assertFalse(window.add(view))
        assertFalse(window.isAdded)
        window.update()
        verify(exactly = 0) { manager.updateViewLayout(any(), any()) }
    }

    @Test
    fun shieldSwallowsTouchesAndThreeCornerTapsAskToUnlock() {
        var opened = 0
        val target = View(context)
        val listener = ShieldTouchListener(context.resources, state) { opened++ }
        val screen = readScreenObstacles(target)
        val x = screen.widthPx - 20f
        val y = screen.statusTopPx + 20f
        fun tap(px: Float, time: Long): Boolean {
            val down = MotionEvent.obtain(time, time, MotionEvent.ACTION_DOWN, px, y, 0)
            val up = MotionEvent.obtain(time, time + 10, MotionEvent.ACTION_UP, px, y, 0)
            return listener.onTouch(target, down) && listener.onTouch(target, up)
        }

        assertFalse(tap(x, 0))
        state.shieldActive.value = true
        repeat(3) { assertTrue(tap(20f, 1_000L + it * 100)) }
        assertEquals(0, opened)
        repeat(3) { assertTrue(tap(x, 5_000L + it * 100)) }
        assertEquals(1, opened)
        state.dialogOpen.value = true
        assertFalse(tap(x, 9_000))
    }
}
