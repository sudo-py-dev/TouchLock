package com.touchlock.presentation.recovery

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.touchlock.R
import com.touchlock.data.repository.PinRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

/**
 * Shows the phone's own screen lock. Success is delivered only through [RecoveryBroker], which
 * stays inside this process. The activity is not exported and is not shown over the keyguard.
 */
@AndroidEntryPoint
class RecoveryActivity : AppCompatActivity() {

    @Inject lateinit var pinRepository: PinRepository

    @Inject lateinit var broker: RecoveryBroker

    private val legacyCredential =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                finishIfRepositoryAgrees()
            } else {
                broker.publish(false)
                finish()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(false)
            setTurnScreenOn(false)
        }
        val keyguard = getSystemService(android.app.KeyguardManager::class.java)
        if (keyguard?.isDeviceSecure != true) {
            broker.publish(false)
            finish()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            promptWithBiometric()
        } else {
            val intent =
                keyguard.createConfirmDeviceCredentialIntent(
                    getString(R.string.recovery_title),
                    getString(R.string.recovery_detail),
                )
            if (intent == null) {
                broker.publish(false)
                finish()
            } else {
                legacyCredential.launch(intent)
            }
        }
    }

    private fun promptWithBiometric() {
        val prompt =
            BiometricPrompt(
                this,
                ContextCompat.getMainExecutor(this),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(
                        result: BiometricPrompt.AuthenticationResult
                    ) {
                        finishIfRepositoryAgrees()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        broker.publish(false)
                        finish()
                    }
                },
            )
        val info =
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.recovery_title))
                .setSubtitle(getString(R.string.recovery_detail))
                .setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
                .build()
        prompt.authenticate(info)
    }

    private fun finishIfRepositoryAgrees() {
        lifecycleScope.launch {
            val allowed = pinRepository.confirmDeviceRecovery().isValid
            broker.publish(allowed)
            finish()
        }
    }

    companion object {
        fun start(context: Context) {
            val intent =
                Intent(context, RecoveryActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }
}
