package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Dark Theme Color Scheme: #061A24 (Canvas), #0B3A53 (Surfaces), #0FA3B1 (Primary Accent), #B5E2FA (Tonal Accents), #F3FAFF (Text)
private val DarkColorScheme = darkColorScheme(
  primary = VibrantTeal500,               // #0FA3B1
  onPrimary = MidnightNavy300,            // #061A24
  primaryContainer = DeepOcean300,        // #0B3A53
  onPrimaryContainer = IceSky500,         // #B5E2FA
  secondary = IceSky500,                  // #B5E2FA
  onSecondary = MidnightNavy300,          // #061A24
  secondaryContainer = DeepOcean400,
  onSecondaryContainer = IceWhite800,      // #F3FAFF
  tertiary = VibrantTeal600,
  onTertiary = MidnightNavy300,
  tertiaryContainer = DeepOcean200,
  onTertiaryContainer = IceSky600,
  background = MidnightNavy300,           // #061A24
  onBackground = IceWhiteDefault,         // #F3FAFF
  surface = Color(0xFF092230),
  onSurface = IceWhiteDefault,            // #F3FAFF
  surfaceVariant = DeepOcean300,          // #0B3A53
  onSurfaceVariant = IceSky500,           // #B5E2FA
  outline = Color(0xFF144763),
  error = ExpenseRed
)

// Light Theme Color Scheme: #F3FAFF (Canvas), #0FA3B1 (Primary), #0B3A53 (Secondary), #061A24 (Deep Contrast Text), #B5E2FA (Containers)
private val LightColorScheme = lightColorScheme(
  primary = VibrantTeal500,               // #0FA3B1
  onPrimary = Color.White,
  primaryContainer = IceSky500,           // #B5E2FA
  onPrimaryContainer = MidnightNavy300,   // #061A24
  secondary = DeepOcean300,               // #0B3A53
  onSecondary = Color.White,
  secondaryContainer = IceSky800,
  onSecondaryContainer = DeepOcean300,    // #0B3A53
  tertiary = VibrantTeal600,
  onTertiary = Color.White,
  tertiaryContainer = IceSky900,
  onTertiaryContainer = MidnightNavy300,
  background = IceWhiteDefault,           // #F3FAFF
  onBackground = MidnightNavy300,         // #061A24
  surface = IceWhite900,                  // #FFFFFF
  onSurface = MidnightNavy300,            // #061A24
  surfaceVariant = IceWhite700,           // #EEF8FF
  onSurfaceVariant = DeepOcean300,        // #0B3A53
  outline = IceSky400,
  error = ExpenseRed
)

@Composable
fun HisabKitabTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  MyApplicationTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, content = content)
}

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false, // Keep branded #061A24 #0B3A53 #0FA3B1 #B5E2FA #F3FAFF palette consistent
  content: @Composable () -> Unit,
) {
  val colorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      val context = LocalContext.current
      if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    darkTheme -> DarkColorScheme
    else -> LightColorScheme
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content
  )
}
