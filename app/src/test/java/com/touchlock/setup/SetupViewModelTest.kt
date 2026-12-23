package com.touchlock.setup

import android.content.Context
import com.touchlock.data.DeviceCredentialChecker
import com.touchlock.data.PinRepository
import com.touchlock.model.UnlockMethod
import com.touchlock.unlock.phone.PhoneUnlockBroker
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class SetupViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun aPhoneLockNeedsNoPinSetup() =
        runTest(dispatcher) {
            val viewModel = viewModel(repository(pinSaved = false), phoneSecure = true)
            advanceUntilIdle()
            assertEquals(UnlockMethod.PHONE_LOCK, viewModel.unlockMethod.value)
            viewModel.editPin()
            assertEquals(PinStep.CLOSED, viewModel.pinStep.value)
        }

    @Test
    fun theFirstPinIsSetDirectly() =
        runTest(dispatcher) {
            val repository = repository(pinSaved = false)
            val viewModel = viewModel(repository, phoneSecure = false)
            advanceUntilIdle()
            viewModel.editPin()
            assertEquals(PinStep.SET, viewModel.pinStep.value)
            viewModel.savePin("1234")
            advanceUntilIdle()
            assertEquals(PinStep.CLOSED, viewModel.pinStep.value)
            coVerify(exactly = 1) { repository.savePin("1234") }
        }

    @Test
    fun changingAPinAsksForTheOldOneFirst() =
        runTest(dispatcher) {
            val repository = repository(pinSaved = true)
            val viewModel = viewModel(repository, phoneSecure = false)
            advanceUntilIdle()
            viewModel.editPin()
            assertEquals(PinStep.VERIFY, viewModel.pinStep.value)
            viewModel.savePin("9999")
            advanceUntilIdle()
            coVerify(exactly = 0) { repository.savePin(any()) }
            viewModel.onPinVerified()
            assertEquals(PinStep.SET, viewModel.pinStep.value)
        }

    @Test
    fun cancellingWritesNothing() =
        runTest(dispatcher) {
            val repository = repository(pinSaved = false)
            val viewModel = viewModel(repository, phoneSecure = false)
            advanceUntilIdle()
            viewModel.editPin()
            viewModel.closePin()
            viewModel.onPinVerified()
            advanceUntilIdle()
            assertEquals(PinStep.CLOSED, viewModel.pinStep.value)
            coVerify(exactly = 0) { repository.savePin(any()) }
        }

    @Test
    fun nothingOpensBeforeTheDatabaseAnswers() =
        runTest(dispatcher) {
            val viewModel = viewModel(repository(pinSaved = true), phoneSecure = false)
            assertNull(viewModel.unlockMethod.value)
            viewModel.editPin()
            assertEquals(PinStep.CLOSED, viewModel.pinStep.value)
        }

    private fun viewModel(repository: PinRepository, phoneSecure: Boolean) =
        SetupViewModel(
            repository,
            DeviceCredentialChecker { phoneSecure },
            PhoneUnlockBroker(),
            mockk<Context>(relaxed = true),
        )

    private fun repository(pinSaved: Boolean): PinRepository =
        mockk<PinRepository>(relaxed = true) {
            every { pinSavedFlow } returns flowOf(pinSaved)
            every { volumeShortcutFlow } returns flowOf(false)
        }
}
