package com.scantocanvas.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scantocanvas.app.domain.ThemeMode
import com.scantocanvas.app.ui.findActivity
import com.scantocanvas.app.ui.navigation.ScanNavHost
import com.scantocanvas.app.ui.theme.ScanToCanvasTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val app = application as ScanToCanvasApp
            val theme = app.container.preferences.themeMode.collectAsStateWithLifecycle()
            val dark = when (theme.value) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val view = LocalView.current
            SideEffect {
                val window = view.context.findActivity().window
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
            ScanToCanvasTheme(dark = dark) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ScanNavHost()
                }
            }
        }
    }
}
