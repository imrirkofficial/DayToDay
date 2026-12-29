package com.robin.daytoday

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.robin.daytoday.ui.AppRoot
import com.robin.daytoday.ui.theme.DayToDayTheme
import com.robin.daytoday.util.AppLanguage
import java.util.Locale

class MainActivity : ComponentActivity() {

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
        enableEdgeToEdge()
        setContent {
            DayToDayTheme {
                AppRoot()
            }
        }
    }
}
