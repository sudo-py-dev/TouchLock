package com.touchlock.domain.usecase

import com.touchlock.data.repository.PinRepository
import com.touchlock.domain.model.PinValidationResult
import javax.inject.Inject

/**
 * Validates a raw 4-6 digit PIN against the stored BCrypt hash.
 * Handles lockout counting and cooldown periods internally via [PinRepository].
 *
 * @return [PinValidationResult] — always returns a result; never throws for wrong PIN.
 */
class ValidatePinUseCase @Inject constructor(
    private val pinRepository: PinRepository,
) {
    suspend operator fun invoke(rawPin: String): PinValidationResult {
        return pinRepository.validatePin(rawPin)
    }
}
