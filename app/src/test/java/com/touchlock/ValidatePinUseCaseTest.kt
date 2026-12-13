package com.touchlock

import com.touchlock.data.repository.PinRepository
import com.touchlock.domain.model.PinValidationResult
import com.touchlock.domain.usecase.ValidatePinUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class ValidatePinUseCaseTest {

    private lateinit var pinRepository: PinRepository
    private lateinit var useCase: ValidatePinUseCase

    @Before
    fun setUp() {
        pinRepository = mockk()
        useCase = ValidatePinUseCase(pinRepository)
    }

    @Test
    fun `invoke with correct PIN returns isValid true`() = runTest {
        coEvery { pinRepository.validatePin("123456") } returns
            PinValidationResult(
                isValid = true,
                attemptsRemaining = 3,
                cooldownUntilMs = null,
            )

        val result = useCase("123456")

        assertTrue(result.isValid)
        assertEquals(3, result.attemptsRemaining)
        assertNull(result.cooldownUntilMs)
        coVerify(exactly = 1) { pinRepository.validatePin("123456") }
    }

    @Test
    fun `invoke with wrong PIN returns isValid false with remaining attempts`() = runTest {
        coEvery { pinRepository.validatePin("000000") } returns
            PinValidationResult(
                isValid = false,
                attemptsRemaining = 2,
                cooldownUntilMs = null,
            )

        val result = useCase("000000")

        assertFalse(result.isValid)
        assertEquals(2, result.attemptsRemaining)
        assertNull(result.cooldownUntilMs)
    }

    @Test
    fun `invoke after 3 failures returns cooldown timestamp`() = runTest {
        val lockoutUntil = System.currentTimeMillis() + 30_000L
        coEvery { pinRepository.validatePin("111111") } returns
            PinValidationResult(
                isValid = false,
                attemptsRemaining = 0,
                cooldownUntilMs = lockoutUntil,
            )

        val result = useCase("111111")

        assertFalse(result.isValid)
        assertEquals(0, result.attemptsRemaining)
        assertNotNull(result.cooldownUntilMs)
        assertTrue(result.cooldownUntilMs!! > System.currentTimeMillis())
    }

    @Test
    fun `invoke with empty PIN is passed through to repository`() = runTest {
        coEvery { pinRepository.validatePin("") } returns
            PinValidationResult(
                isValid = false,
                attemptsRemaining = 3,
                cooldownUntilMs = null,
            )

        val result = useCase("")

        assertFalse(result.isValid)
    }

    @Test
    fun `invoke delegates directly to pinRepository`() = runTest {
        val pin = "987654"
        coEvery { pinRepository.validatePin(pin) } returns PinValidationResult(true, 3, null)

        useCase(pin)

        coVerify { pinRepository.validatePin(pin) }
    }
}
