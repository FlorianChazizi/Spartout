package com.example.spartout

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.spartout.data.SpartoutViewModel
import com.example.spartout.ui.SpartoutApp
import com.example.spartout.ui.theme.SpartoutTheme
import com.example.spartout.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {

    private val viewModel: SpartoutViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Keep the red bolt on screen until the workouts are loaded from the phone
        splash.setKeepOnScreenCondition { !viewModel.loaded.value }

        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            val data by viewModel.data.collectAsState()
            val dark = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            DisposableEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            SpartoutTheme(themeMode) {
                SpartoutApp(viewModel, data, themeMode)
            }
        }
    }
}
