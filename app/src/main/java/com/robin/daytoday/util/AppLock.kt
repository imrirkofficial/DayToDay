package com.robin.daytoday.util

import android.content.Context
import android.hardware.fingerprint.FingerprintManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * App lock state and PIN storage. The PIN itself is never stored: only a random
 * salt and the SHA-256 hash of salt + PIN live in private SharedPreferences.
 */
object PinStore {

    private const val PREFS = "daytoday.lock"
    private const val KEY_HASH = "pin_hash"
    private const val KEY_SALT = "pin_salt"
    const val MIN_PIN = 4
    const val MAX_PIN = 6

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun hasPin(context: Context): Boolean =
        prefs(context).getString(KEY_HASH, null) != null

    fun isValidPin(pin: String): Boolean =
        pin.length in MIN_PIN..MAX_PIN && pin.all { it in '0'..'9' }

    fun setPin(context: Context, pin: String) {
        require(isValidPin(pin)) { "PIN must be 4 to 6 digits" }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltHex = salt.toHex()
        val hash = sha256(saltHex + pin)
        prefs(context).edit().putString(KEY_SALT, saltHex).putString(KEY_HASH, hash).apply()
    }

    fun verify(context: Context, pin: String): Boolean {
        val p = prefs(context)
        val salt = p.getString(KEY_SALT, null) ?: return false
        val hash = p.getString(KEY_HASH, null) ?: return false
        return sha256(salt + pin) == hash
    }

    fun clear(context: Context) {
        prefs(context).edit().remove(KEY_HASH).remove(KEY_SALT).apply()
    }

    /**
     * Fingerprint hardware is usable when a sensor exists and at least one
     * fingerprint is enrolled. Uses the platform FingerprintManager so the app
     * needs no extra AndroidX biometric/fragment dependency.
     */
    @Suppress("DEPRECATION")
    fun canUseBiometricHardware(context: Context): Boolean {
        val manager = context.getSystemService(Context.FINGERPRINT_SERVICE) as? FingerprintManager
            ?: return false
        return runCatching { manager.isHardwareDetected && manager.hasEnrolledFingerprints() }
            .getOrDefault(false)
    }

    private fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
            .toHex()

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
}

/** In-memory lock flag. A cold start with a PIN set always begins locked. */
object LockManager {

    private val _locked = MutableStateFlow(false)
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    @Volatile
    private var processStartHandled = false

    /**
     * A fresh process always begins locked when a PIN exists, even when Android
     * restores the activity from saved state (savedInstanceState is not null).
     */
    fun lockOnProcessStart(context: Context) {
        if (processStartHandled) return
        processStartHandled = true
        if (PinStore.hasPin(context)) _locked.value = true
    }

    fun lockIfEnabled(context: Context) {
        if (PinStore.hasPin(context)) _locked.value = true
    }

    fun lock() {
        _locked.value = true
    }

    fun unlock() {
        _locked.value = false
    }
}
