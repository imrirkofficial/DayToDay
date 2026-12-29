package com.robin.daytoday

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.robin.daytoday.ui.AppRoot
import com.robin.daytoday.ui.theme.DayToDayTheme

class MainActivity : ComponentActivity() {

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
