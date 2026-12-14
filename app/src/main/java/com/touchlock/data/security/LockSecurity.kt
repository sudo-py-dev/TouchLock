package com.touchlock.data.security

import android.app.KeyguardManager
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import org.mindrot.jbcrypt.BCrypt

/** True only when the phone itself has a PIN, pattern, or password. */
fun interface DeviceCredentialChecker {
    fun isDeviceSecure(): Boolean
}

interface SecretHasher {
    fun hash(raw: String): String

    fun matches(raw: String, hash: String): Boolean
}

fun interface TimeSource {
    fun nowMs(): Long
}

class KeyguardDeviceCredentialChecker @Inject constructor(@ApplicationContext context: Context) :
    DeviceCredentialChecker {
    private val keyguard = context.getSystemService(KeyguardManager::class.java)

    override fun isDeviceSecure(): Boolean = keyguard?.isDeviceSecure == true
}

class BcryptSecretHasher @Inject constructor() : SecretHasher {
    override fun hash(raw: String): String = BCrypt.hashpw(raw, BCrypt.gensalt(BCRYPT_ROUNDS))

    override fun matches(raw: String, hash: String): Boolean =
        hash.isNotBlank() && runCatching { BCrypt.checkpw(raw, hash) }.getOrDefault(false)

    private companion object {
        const val BCRYPT_ROUNDS = 12
    }
}

class SystemTimeSource @Inject constructor() : TimeSource {
    override fun nowMs(): Long = System.currentTimeMillis()
}
