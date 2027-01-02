package com.robin.daytoday

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import com.robin.daytoday.ui.AppRoot
import com.robin.daytoday.ui.theme.DayToDayTheme
import com.robin.daytoday.util.AppLanguage
import com.robin.daytoday.util.LockManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/** Quick-add requests from the launcher shortcuts and the home-screen widget. */
object QuickAddBus {
    private val _requests = MutableStateFlow<String?>(null)
    val requests: StateFlow<String?> = _requests.asStateFlow()

    fun request(type: String) {
        _requests.value = type
    }

    fun consume() {
        _requests.value = null
    }
}

class MainActivity : ComponentActivity() {

    private var lastBackgroundAt = 0L
    private val lockHandler = Handler(Looper.getMainLooper())
    private val lockRunnable = Runnable { LockManager.lockIfEnabled(applicationContext) }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Reminders simply stay silent when denied. */ }

    /**
     * Applies the in-app language to the Android resources as well, so Material
     * components (date picker, accessibility labels) follow the chosen language.
     */
    override fun attachBaseContext(newBase: Context) {
        val code = newBase
            .getSharedPreferences("daytoday.settings", Context.MODE_PRIVATE)
            .getString("language", null)
        val language = AppLanguage.fromCode(code)
        val locale = if (language == AppLanguage.ENGLISH) {
            Locale.ENGLISH
        } else {
            Locale.forLanguageTag("bn-BD")
        }
        Locale.setDefault(locale)
        val configuration = Configuration(newBase.resources.configuration)
        configuration.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(configuration))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A fresh process starts locked when a PIN is configured; rotations keep
        // whatever unlock state the running process already has.
        LockManager.lockOnProcessStart(this)
        handleIntent(intent)
        enableEdgeToEdge()
        val settings = (application as DayToDayApp).container.settings
        setContent {
            val mode by settings.themeMode.collectAsState()
            val darkTheme = when (mode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            // System bar icons must follow the in-app theme, not only the device
            // dark-mode setting, because the app lets the user override it.
            LaunchedEffect(darkTheme) {
                val transparent = Color.TRANSPARENT
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(transparent, transparent) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(transparent, transparent) { darkTheme }
                )
            }
            DayToDayTheme(darkTheme = darkTheme) {
                AppRoot()
            }
        }
        requestNotificationPermissionIfNeeded()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val quick = intent?.getStringExtra(EXTRA_QUICK_ADD) ?: return
        if (quick == "expense" || quick == "income") {
            QuickAddBus.request(quick)
        }
        intent.removeExtra(EXTRA_QUICK_ADD)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            val prefs = getSharedPreferences("daytoday.settings", Context.MODE_PRIVATE)
            val asked = prefs.getBoolean("notification_permission_asked", false)
            if (!granted && !asked) {
                prefs.edit().putBoolean("notification_permission_asked", true).apply()
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            val timeout = lockTimeoutMs()
            if (timeout <= 0L) {
                LockManager.lockIfEnabled(this)
                lastBackgroundAt = 0L
            } else {
                lastBackgroundAt = SystemClock.elapsedRealtime()
                if (!LockManager.locked.value) {
                    // Re-lock after the chosen time in the background, even if the
                    // activity is destroyed before the user returns.
                    lockHandler.removeCallbacks(lockRunnable)
                    lockHandler.postDelayed(lockRunnable, timeout)
                }
            }
            (application as DayToDayApp).container.autoBackupIfDue()
        }
    }

    override fun onStart() {
        super.onStart()
        lockHandler.removeCallbacks(lockRunnable)
        val timeout = lockTimeoutMs()
        // Re-lock if the app stayed in the background for at least the timeout.
        if (!isChangingConfigurations && lastBackgroundAt > 0L &&
            (timeout <= 0L || SystemClock.elapsedRealtime() - lastBackgroundAt >= timeout)
        ) {
            LockManager.lockIfEnabled(this)
        }
    }

    private fun lockTimeoutMs(): Long =
        (application as DayToDayApp).container.settings.lockTimeoutMs.value

    override fun onDestroy() {
        lockHandler.removeCallbacks(lockRunnable)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_QUICK_ADD = "quick_add"
    }
}
