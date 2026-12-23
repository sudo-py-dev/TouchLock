package com.touchlock.recovery

import android.app.KeyguardManager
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
import com.touchlock.data.PinRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Asks for the phone PIN, pattern, or password. A fingerprint is not accepted. The result stays
 * inside this process. The activity is not exported and is not shown over the keyguard.
 *
 * Stopping to reveal the system credential screen is not a dismissal. Leaving any other way, or
 * dying without a callback, restores the shield. Rotation does not. A repeated start replaces the
 * token instead of leaving the previous one active.
 */
@AndroidEntryPoint
class RecoveryActivity : AppCompatActivity() {

    @Inject lateinit var pinRepository: PinRepository

    @Inject lateinit var broker: RecoveryBroker

    private var token: Long = 0L
    private var published = false
    private var handedToSystem = false
    private var leftForSystemUi = false
    private var prompt: BiometricPrompt? = null
    private var timeoutJob: Job? = null

    private val keyguardCredential =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            handedToSystem = false
            if (result.resultCode == RESULT_OK) {
                finishIfRepositoryAgrees()
            } else {
                publish(false)
                finish()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(false)
            setTurnScreenOn(false)
        }
        watchResults()
        if (!adoptToken(intent)) return
        armTimeout()
        showPrompt()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val previous = token
        published = true
        prompt?.cancelAuthentication()
        prompt = null
        handedToSystem = false
        leftForSystemUi = false
        published = false
        if (broker.isActive(previous)) {
            broker.publish(previous, false)
        }
        if (!adoptToken(intent)) return
        armTimeout()
        showPrompt()
    }

    override fun onResume() {
        super.onResume()
        if (recoveryResumeAction(leftForSystemUi, published) == RecoveryStop.CANCEL) {
            publish(false)
            finish()
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!handedToSystem) {
            publish(false)
            finish()
        }
    }

    override fun onStop() {
        if (recoveryStopAction(handedToSystem, published) == RecoveryStop.CANCEL) {
            publish(false)
        } else if (handedToSystem) {
            leftForSystemUi = true
        }
        super.onStop()
    }

    override fun onDestroy() {
        if (recoveryDestroyAction(published, isChangingConfigurations) == RecoveryStop.CANCEL) {
            prompt?.cancelAuthentication()
            publish(false)
        } else if (isChangingConfigurations) {
            published = true
        }
        super.onDestroy()
    }

    private fun watchResults() {
        lifecycleScope.launch {
            broker.results.collect { outcome ->
                if (outcome.token != token || published) return@collect
                published = true
                handedToSystem = false
                prompt?.cancelAuthentication()
                finish()
            }
        }
    }

    private fun adoptToken(source: Intent): Boolean {
        token = source.getLongExtra(EXTRA_TOKEN, 0L)
        if (token == 0L || !broker.isActive(token)) {
            finish()
            return false
        }
        return true
    }

    private fun armTimeout() {
        timeoutJob?.cancel()
        val waiting = token
        timeoutJob = lifecycleScope.launch {
            delay(RecoveryBroker.LIFETIME_MS)
            if (token != waiting || published) return@launch
            prompt?.cancelAuthentication()
            publish(false)
            finish()
        }
    }

    private fun showPrompt() {
        val keyguard = getSystemService(KeyguardManager::class.java)
        if (keyguard?.isDeviceSecure != true) {
            publish(false)
            finish()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            promptWithDeviceCredential()
        } else {
            val credential =
                keyguard.createConfirmDeviceCredentialIntent(
                    getString(R.string.recovery_title),
                    getString(R.string.recovery_detail),
                )
            if (credential == null) {
                publish(false)
                finish()
            } else {
                handedToSystem = true
                keyguardCredential.launch(credential)
            }
        }
    }

    private fun promptWithDeviceCredential() {
        prompt =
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
                        publish(false)
                        finish()
                    }
                },
            )
        val info =
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.recovery_title))
                .setSubtitle(getString(R.string.recovery_detail))
                .setAllowedAuthenticators(BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                .build()
        handedToSystem = true
        prompt?.authenticate(info)
    }

    private fun finishIfRepositoryAgrees() {
        lifecycleScope.launch {
            val allowed = pinRepository.confirmDeviceRecovery().isValid
            publish(allowed)
            finish()
        }
    }

    private fun publish(success: Boolean) {
        if (published) return
        published = true
        handedToSystem = false
        timeoutJob?.cancel()
        broker.publish(token, success)
    }

    companion object {
        private const val EXTRA_TOKEN = "com.touchlock.recovery.TOKEN"

        fun start(context: Context, token: Long) {
            val intent =
                Intent(context, RecoveryActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .putExtra(EXTRA_TOKEN, token)
            context.startActivity(intent)
        }
    }
}
