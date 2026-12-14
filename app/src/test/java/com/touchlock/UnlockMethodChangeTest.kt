package com.touchlock

import com.touchlock.domain.model.AuthMethod
import com.touchlock.domain.model.UnlockChange
import com.touchlock.domain.model.UnlockRequest
import com.touchlock.domain.model.UnlockSecrets
import com.touchlock.domain.model.advanceUnlockChange
import com.touchlock.domain.model.planUnlockChange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnlockMethodChangeTest {

    private val noSecret =
        UnlockSecrets(AuthMethod.VOLUME_DOWN, pinSaved = false, patternSaved = false)

    @Test
    fun volumeAndMissingSecretsAreNotUsable() {
        assertFalse(noSecret.isUsable())
        assertEquals(AuthMethod.PIN, noSecret.repaired().active)
        val broken = UnlockSecrets(AuthMethod.PATTERN, pinSaved = false, patternSaved = false)
        assertFalse(broken.isUsable())
        assertEquals(AuthMethod.PIN, broken.repaired().active)
        val savedPin = noSecret.copy(pinSaved = true)
        assertEquals(AuthMethod.PIN, savedPin.repaired().active)
        assertTrue(savedPin.repaired().isUsable())
        assertTrue(UnlockSecrets(AuthMethod.PIN, pinSaved = true, patternSaved = false).isUsable())
    }

    @Test
    fun selectingVolumeNeverBecomesTheLock() {
        val pin = UnlockSecrets(AuthMethod.PIN, pinSaved = true, patternSaved = false)
        assertEquals(
            UnlockChange.Idle,
            planUnlockChange(pin, UnlockRequest.Select(AuthMethod.VOLUME_DOWN)),
        )
        assertEquals(
            UnlockChange.Idle,
            planUnlockChange(noSecret, UnlockRequest.Select(AuthMethod.VOLUME_DOWN)),
        )
    }

    @Test
    fun noSecretOpensPatternSetupAndKeepsRepairedPinIdle() {
        assertEquals(
            UnlockChange.Setup(AuthMethod.PATTERN, activate = true),
            planUnlockChange(noSecret, UnlockRequest.Select(AuthMethod.PATTERN)),
        )
        // Repair already presents PIN, so selecting it again does not start a second flow.
        assertEquals(
            UnlockChange.Idle,
            planUnlockChange(noSecret, UnlockRequest.Select(AuthMethod.PIN)),
        )
    }

    @Test
    fun savedPinIsAlreadyActiveSoSelectingItDoesNotCommit() {
        val saved = noSecret.copy(pinSaved = true, patternSaved = true)
        assertEquals(
            UnlockChange.Idle,
            planUnlockChange(saved, UnlockRequest.Select(AuthMethod.PIN)),
        )
        assertEquals(
            UnlockChange.Verify(AuthMethod.PIN, UnlockChange.Commit(AuthMethod.PATTERN)),
            planUnlockChange(saved, UnlockRequest.Select(AuthMethod.PATTERN)),
        )
    }

    @Test
    fun leavingPinRequiresVerificationBeforeSetup() {
        val pin = UnlockSecrets(AuthMethod.PIN, pinSaved = true, patternSaved = false)
        assertEquals(
            UnlockChange.Verify(
                AuthMethod.PIN,
                UnlockChange.Setup(AuthMethod.PATTERN, activate = true),
            ),
            planUnlockChange(pin, UnlockRequest.Select(AuthMethod.PATTERN)),
        )
    }

    @Test
    fun leavingPinForSavedPatternStillVerifiesThenCommits() {
        val pin = UnlockSecrets(AuthMethod.PIN, pinSaved = true, patternSaved = true)
        assertEquals(
            UnlockChange.Verify(AuthMethod.PIN, UnlockChange.Commit(AuthMethod.PATTERN)),
            planUnlockChange(pin, UnlockRequest.Select(AuthMethod.PATTERN)),
        )
    }

    @Test
    fun leavingPatternRequiresVerification() {
        val pattern = UnlockSecrets(AuthMethod.PATTERN, pinSaved = false, patternSaved = true)
        assertEquals(
            UnlockChange.Verify(
                AuthMethod.PATTERN,
                UnlockChange.Setup(AuthMethod.PIN, activate = true),
            ),
            planUnlockChange(pattern, UnlockRequest.Select(AuthMethod.PIN)),
        )
        assertEquals(
            UnlockChange.Idle,
            planUnlockChange(pattern, UnlockRequest.Select(AuthMethod.VOLUME_DOWN)),
        )
    }

    @Test
    fun brokenPatternRepairsToTheSavedPin() {
        val broken = UnlockSecrets(AuthMethod.PATTERN, pinSaved = true, patternSaved = false)
        assertEquals(AuthMethod.PIN, broken.repaired().active)
        assertEquals(
            UnlockChange.Idle,
            planUnlockChange(broken, UnlockRequest.Select(AuthMethod.PIN)),
        )
        assertEquals(
            UnlockChange.Idle,
            planUnlockChange(broken, UnlockRequest.Select(AuthMethod.VOLUME_DOWN)),
        )
    }

    @Test
    fun replaceSecretWithoutOneOpensSetup() {
        assertEquals(
            UnlockChange.Setup(AuthMethod.PIN, activate = true),
            planUnlockChange(noSecret, UnlockRequest.ReplaceSecret),
        )
    }

    @Test
    fun replaceSecretVerifiesThenSetsUpWithoutSwitchingMethod() {
        val pin = UnlockSecrets(AuthMethod.PIN, pinSaved = true, patternSaved = true)
        assertEquals(
            UnlockChange.Verify(
                AuthMethod.PIN,
                UnlockChange.Setup(AuthMethod.PIN, activate = false),
            ),
            planUnlockChange(pin, UnlockRequest.ReplaceSecret),
        )
        val pattern = UnlockSecrets(AuthMethod.PATTERN, pinSaved = false, patternSaved = true)
        assertEquals(
            UnlockChange.Verify(
                AuthMethod.PATTERN,
                UnlockChange.Setup(AuthMethod.PATTERN, activate = false),
            ),
            planUnlockChange(pattern, UnlockRequest.ReplaceSecret),
        )
    }

    @Test
    fun verificationAdvancesAndOtherStepsStayPut() {
        val pending =
            UnlockChange.Verify(
                AuthMethod.PIN,
                UnlockChange.Setup(AuthMethod.PATTERN, activate = true),
            )
        assertEquals(
            UnlockChange.Setup(AuthMethod.PATTERN, activate = true),
            advanceUnlockChange(pending),
        )
        assertEquals(UnlockChange.Idle, advanceUnlockChange(UnlockChange.Idle))
        val setup = UnlockChange.Setup(AuthMethod.PIN, activate = true)
        assertEquals(setup, advanceUnlockChange(setup))
    }
}
