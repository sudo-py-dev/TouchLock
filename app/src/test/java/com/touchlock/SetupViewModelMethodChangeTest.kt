package com.touchlock

import android.content.Context
import com.touchlock.data.repository.PinRepository
import com.touchlock.data.security.DeviceCredentialChecker
import com.touchlock.domain.model.AuthMethod
import com.touchlock.domain.model.UnlockChange
import com.touchlock.domain.model.UnlockSecrets
import com.touchlock.presentation.recovery.RecoveryBroker
import com.touchlock.presentation.setup.SetupViewModel
import io.mockk.coEvery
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
import org.junit.Before
import org.junit.Test

class SetupViewModelMethodChangeTest {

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
    fun selectingPatternWithoutASecretOpensSetupWithoutWriting() =
        runTest(dispatcher) {
            val repository = repository(noSecret())
            val viewModel = viewModel(repository)
            advanceUntilIdle()

            viewModel.requestSelect(AuthMethod.PATTERN)
            advanceUntilIdle()

            assertEquals(
                UnlockChange.Setup(AuthMethod.PATTERN, activate = true),
                viewModel.changeSession.value,
            )
            coVerify(exactly = 0) { repository.activate(any()) }
            coVerify(exactly = 0) { repository.saveSecret(any(), any(), any()) }
        }

    @Test
    fun cancellingSetupLeavesThePreviousMethod() =
        runTest(dispatcher) {
            val repository = repository(noSecret())
            val viewModel = viewModel(repository)
            advanceUntilIdle()

            viewModel.requestSelect(AuthMethod.PATTERN)
            viewModel.cancelChange()
            advanceUntilIdle()

            assertEquals(UnlockChange.Idle, viewModel.changeSession.value)
            coVerify(exactly = 0) { repository.activate(any()) }
            coVerify(exactly = 0) { repository.saveSecret(any(), any(), any()) }
        }

    @Test
    fun selectingTheActivePinDoesNotWrite() =
        runTest(dispatcher) {
            val repository = repository(noSecret().copy(pinSaved = true))
            val viewModel = viewModel(repository)
            advanceUntilIdle()

            viewModel.requestSelect(AuthMethod.PIN)
            advanceUntilIdle()

            assertEquals(UnlockChange.Idle, viewModel.changeSession.value)
            coVerify(exactly = 0) { repository.activate(any()) }
            coVerify(exactly = 0) { repository.saveSecret(any(), any(), any()) }
        }

    @Test
    fun verifiedSwitchToMissingPatternOpensSetupThenSavesAndActivates() =
        runTest(dispatcher) {
            val repository =
                repository(UnlockSecrets(AuthMethod.PIN, pinSaved = true, patternSaved = false))
            val viewModel = viewModel(repository)
            advanceUntilIdle()

            viewModel.requestSelect(AuthMethod.PATTERN)
            viewModel.onChangeVerified()
            assertEquals(
                UnlockChange.Setup(AuthMethod.PATTERN, activate = true),
                viewModel.changeSession.value,
            )

            viewModel.onSecretChosen("0125")
            advanceUntilIdle()

            assertEquals(UnlockChange.Idle, viewModel.changeSession.value)
            coVerify(exactly = 1) { repository.saveSecret(AuthMethod.PATTERN, "0125", true) }
            coVerify(exactly = 0) { repository.activate(any()) }
        }

    @Test
    fun selectionBeforeSecretsLoadDoesNotWrite() =
        runTest(dispatcher) {
            val repository = mockk<PinRepository>(relaxed = true)
            every { repository.unlockSecretsFlow } returns flowOf(noSecret())
            every { repository.lockoutUntilFlow } returns flowOf(0L)
            every { repository.volumeShortcutFlow } returns flowOf(false)
            val viewModel = viewModel(repository)

            viewModel.requestSelect(AuthMethod.PATTERN)
            advanceUntilIdle()

            assertEquals(UnlockChange.Idle, viewModel.changeSession.value)
            coVerify(exactly = 0) { repository.activate(any()) }
            coVerify(exactly = 0) { repository.saveSecret(any(), any(), any()) }
        }

    private fun noSecret() = UnlockSecrets(AuthMethod.PIN, pinSaved = false, patternSaved = false)

    private fun viewModel(repository: PinRepository) =
        SetupViewModel(
            repository,
            mockk<DeviceCredentialChecker>(relaxed = true),
            mockk<RecoveryBroker>(relaxed = true),
            mockk<Context>(relaxed = true),
        )

    private fun repository(secrets: UnlockSecrets): PinRepository {
        val repository = mockk<PinRepository>(relaxed = true)
        every { repository.unlockSecretsFlow } returns flowOf(secrets)
        every { repository.lockoutUntilFlow } returns flowOf(0L)
        every { repository.volumeShortcutFlow } returns flowOf(false)
        coEvery { repository.activate(any()) } returns Unit
        coEvery { repository.saveSecret(any(), any(), any()) } returns Unit
        return repository
    }
}
