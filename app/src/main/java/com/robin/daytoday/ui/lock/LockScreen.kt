package com.robin.daytoday.ui.lock

import android.content.Context
import android.hardware.fingerprint.FingerprintManager
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.robin.daytoday.util.LocalStrings
import com.robin.daytoday.util.LockManager
import com.robin.daytoday.util.Money
import com.robin.daytoday.util.PinStore

@Suppress("DEPRECATION")
@Composable
fun LockScreen() {
    BackHandler(enabled = true) { /* The back gesture must not bypass the lock. */ }
    val context = LocalContext.current
    val s = LocalStrings.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var fingerprintSignal by remember { mutableStateOf<CancellationSignal?>(null) }
    val canBiometric = remember {
        PinStore.canUseBiometricHardware(context) &&
            context.getSharedPreferences("daytoday.settings", Context.MODE_PRIVATE)
                .getBoolean("biometric_enabled", true)
    }

    fun tryBiometric() {
        if (!canBiometric) return
        fingerprintSignal?.cancel()
        fingerprintSignal = startFingerprint(
            context = context,
            onSuccess = { LockManager.unlock() },
            onError = { /* Keep the PIN field available as the fallback. */ }
        )
    }

    DisposableEffect(Unit) {
        onDispose { fingerprintSignal?.cancel() }
    }

    LaunchedEffect(Unit) {
        if (canBiometric) tryBiometric()
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            )
            Spacer(Modifier.height(14.dp))
            Text(
                "Day to Day",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                s.tr("Enter PIN to unlock"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(22.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = { value ->
                    pin = Money.toAsciiDigits(value).filter { it.isDigit() }.take(PinStore.MAX_PIN)
                    error = null
                },
                label = { Text(s.tr("PIN")) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                isError = error != null,
                supportingText = error?.let { message -> { Text(message) } }
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (PinStore.verify(context, pin)) {
                        LockManager.unlock()
                    } else {
                        error = s.tr("Wrong PIN")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(s.tr("Unlock"))
            }
            if (canBiometric) {
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = { tryBiometric() }) {
                    Icon(Icons.Default.Fingerprint, contentDescription = null)
                    Text("  " + s.tr("Unlock with fingerprint"))
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
private fun startFingerprint(
    context: Context,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
): CancellationSignal? {
    val manager = context.getSystemService(Context.FINGERPRINT_SERVICE) as? FingerprintManager
        ?: return null
    if (!manager.isHardwareDetected || !manager.hasEnrolledFingerprints()) return null
    val cancel = CancellationSignal()
    manager.authenticate(
        null,
        cancel,
        0,
        object : FingerprintManager.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: FingerprintManager.AuthenticationResult?) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                onError(errString?.toString().orEmpty())
            }
        },
        Handler(Looper.getMainLooper())
    )
    return cancel
}
