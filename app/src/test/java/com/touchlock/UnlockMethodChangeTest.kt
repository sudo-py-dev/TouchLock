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

    private val volume =
        UnlockSecrets(AuthMethod.VOLUME_DOWN, pinSaved = false, patternSaved = false)

    @Test
    fun unusableSecretMethodRepairsToVolume() {
        val broken = UnlockSecrets(AuthMethod.PATTERN, pinSaved = false, patternSaved = false)
        assertFalse(broken.isUsable())
        assertEquals(AuthMethod.VOLUME_DOWN, broken.repaired().active)
        assertTrue(volume.isUsable())
        assertTrue(UnlockSecrets(AuthMethod.PIN, pinSaved = true, patternSaved = false).isUsable())
    }

    @Test
    fun selectingTheActiveMethodDoesNothing() {
        assertEquals(
            UnlockChange.Idle,
            planUnlockChange(volume, UnlockRequest.Select(AuthMethod.VOLUME_DOWN)),
        )
    }

    @Test
    fun volumeToPatternWithoutSecretOpensSetupAndDoesNotCommit() {
        assertEquals(
            UnlockChange.Setup(AuthMethod.PATTERN, activate = true),
            planUnlockChange(volume, UnlockRequest.Select(AuthMethod.PATTERN)),
        )
    }

    @Test
    fun volumeToPinWithoutSecretOpensSetup() {
        assertEquals(
            UnlockChange.Setup(AuthMethod.PIN, activate = true),
            planUnlockChange(volume, UnlockRequest.Select(AuthMethod.PIN)),
        )
    }

    @Test
    fun volumeToMethodWithSavedSecretCommitsImmediately() {
        val saved = volume.copy(pinSaved = true, patternSaved = true)
        assertEquals(
            UnlockChange.Commit(AuthMethod.PIN),
            planUnlockChange(saved, UnlockRequest.Select(AuthMethod.PIN)),
        )
        assertEquals(
            UnlockChange.Commit(AuthMethod.PATTERN),
            planUnlockChange(saved, UnlockRequest.Select(AuthMethod.PATTERN)),
        )
    }

    @Test
    fun leavingPinRequiresVerificationBeforeCommitOrSetup() {
        val pin = UnlockSecrets(AuthMethod.PIN, pinSaved = true, patternSaved = false)
        assertEquals(
            UnlockChange.Verify(AuthMethod.PIN, UnlockChange.Commit(AuthMethod.VOLUME_DOWN)),
            planUnlockChange(pin, UnlockRequest.Select(AuthMethod.VOLUME_DOWN)),
        )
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
            UnlockChange.Verify(AuthMethod.PATTERN, UnlockChange.Commit(AuthMethod.VOLUME_DOWN)),
            planUnlockChange(pattern, UnlockRequest.Select(AuthMethod.VOLUME_DOWN)),
        )
    }

    @Test
    fun savedPinFromPatternVerifiesThenCommits() {
        val pattern = UnlockSecrets(AuthMethod.PATTERN, pinSaved = true, patternSaved = true)
        assertEquals(
            UnlockChange.Verify(AuthMethod.PATTERN, UnlockChange.Commit(AuthMethod.PIN)),
            planUnlockChange(pattern, UnlockRequest.Select(AuthMethod.PIN)),
        )
    }

    @Test
    fun brokenPatternSelectionIsPlannedAsVolume() {
        val broken = UnlockSecrets(AuthMethod.PATTERN, pinSaved = true, patternSaved = false)
        assertEquals(
            UnlockChange.Commit(AuthMethod.PIN),
            planUnlockChange(broken, UnlockRequest.Select(AuthMethod.PIN)),
        )
        assertEquals(
            UnlockChange.Idle,
            planUnlockChange(broken, UnlockRequest.Select(AuthMethod.VOLUME_DOWN)),
        )
    }

    @Test
    fun replaceSecretVerifiesThenSetsUpWithoutSwitchingMethod() {
        assertEquals(UnlockChange.Idle, planUnlockChange(volume, UnlockRequest.ReplaceSecret))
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
    fun verificationAdvancesAndCancelDropsThePendingStep() {
        val pending =
            UnlockChange.Verify(
                AuthMethod.PIN,
                UnlockChange.Setup(AuthMethod.PATTERN, activate = true),
            )
        assertEquals(
            UnlockChange.Setup(AuthMethod.PATTERN, activate = true),
            advanceUnlockChange(pending),
        )
        assertEquals(
            UnlockChange.Commit(AuthMethod.VOLUME_DOWN),
            advanceUnlockChange(
                UnlockChange.Verify(AuthMethod.PIN, UnlockChange.Commit(AuthMethod.VOLUME_DOWN))
            ),
        )
        assertEquals(UnlockChange.Idle, advanceUnlockChange(UnlockChange.Idle))
        val setup = UnlockChange.Setup(AuthMethod.PIN, activate = true)
        assertEquals(setup, advanceUnlockChange(setup))
    }
}
