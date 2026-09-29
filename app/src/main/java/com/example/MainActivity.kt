package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.HisabKitabApp
import com.example.ui.splash.SplashScreen
import com.example.ui.theme.HisabKitabTheme
import com.example.ui.viewmodel.HisabKitabViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: HisabKitabViewModel = viewModel()
      val userPrefs = viewModel.userPreferences.collectAsStateWithLifecycle().value
      val darkTheme = userPrefs.isDarkMode ?: isSystemInDarkTheme()

      var showSplash by remember { mutableStateOf(true) }

      HisabKitabTheme(darkTheme = darkTheme) {
        Crossfade(
          targetState = showSplash,
          animationSpec = tween(durationMillis = 400),
          label = "splash_crossfade"
        ) { isSplash ->
          if (isSplash) {
            SplashScreen(onSplashFinished = { showSplash = false })
          } else {
            HisabKitabApp(viewModel = viewModel)
          }
        }
      }
    }
  }
}


