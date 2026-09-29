package com.example.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
  onSplashFinished: () -> Unit,
  modifier: Modifier = Modifier
) {
  val scale = remember { Animatable(0.6f) }
  val contentAlpha = remember { Animatable(0f) }

  // Ambient pulsing glow transition
  val infiniteTransition = rememberInfiniteTransition(label = "ambient_glow")
  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 0.95f,
    targetValue = 1.12f,
    animationSpec = infiniteRepeatable(
      animation = tween(1400, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "pulse_scale"
  )

  LaunchedEffect(Unit) {
    launch {
      scale.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
      )
    }
    launch {
      contentAlpha.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 500, easing = LinearEasing)
      )
    }
    // Hold splash screen for a smooth, pleasant introduction
    delay(1300L)
    onSplashFinished()
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(
            MidnightNavy,
            DeepOcean,
            Color(0xFF0F354A)
          )
        )
      )
      .testTag("splash_screen"),
    contentAlignment = Alignment.Center
  ) {
    // Decorative ambient background glow circles matching the color scheme
    Box(
      modifier = Modifier
        .size(240.dp)
        .offset(y = (-40).dp)
        .scale(pulseScale)
        .clip(CircleShape)
        .background(
          Brush.radialGradient(
            colors = listOf(
              VibrantTeal.copy(alpha = 0.35f),
              IceSky.copy(alpha = 0.2f),
              Color.Transparent
            )
          )
        )
    )

    Column(
      modifier = Modifier
        .padding(24.dp)
        .alpha(contentAlpha.value),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      // Main App Icon Container with gradient border
      Box(
        modifier = Modifier
          .scale(scale.value)
          .size(116.dp)
          .clip(RoundedCornerShape(30.dp))
          .background(
            Brush.linearGradient(
              colors = listOf(VibrantTeal, IceSky, DeepOcean)
            )
          )
          .padding(2.5.dp)
          .clip(RoundedCornerShape(28.dp))
          .background(MidnightNavy),
        contentAlignment = Alignment.Center
      ) {
        Image(
          painter = painterResource(id = R.drawable.app_logo_palette_1790207232110),
          contentDescription = "Hisab Kitab Logo",
          modifier = Modifier
            .size(92.dp)
            .clip(RoundedCornerShape(22.dp))
        )
      }

      Spacer(modifier = Modifier.height(24.dp))

      // App Brand Title
      Text(
        text = "Hisab Kitab",
        style = MaterialTheme.typography.headlineMedium.copy(
          fontSize = 32.sp,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = 1.sp
        ),
        color = IceWhite
      )

      Spacer(modifier = Modifier.height(8.dp))

      // Gradient Accent Pill Tagline
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(20.dp))
          .background(
            Brush.horizontalGradient(
              colors = listOf(
                DeepOcean.copy(alpha = 0.7f),
                MidnightNavy.copy(alpha = 0.9f)
              )
            )
          )
          .border(
            width = 1.dp,
            brush = Brush.horizontalGradient(colors = listOf(VibrantTeal, IceSky)),
            shape = RoundedCornerShape(20.dp)
          )
          .padding(horizontal = 16.dp, vertical = 7.dp)
      ) {
        Text(
          text = "Smart Ledger & Expense Tracker",
          style = MaterialTheme.typography.bodySmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp
          ),
          color = IceSky
        )
      }

      Spacer(modifier = Modifier.height(36.dp))

      // Loading Indicator Pill - Showing the palette accent tones
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(9.dp)
            .clip(CircleShape)
            .background(VibrantTeal)
        )
        Box(
          modifier = Modifier
            .size(9.dp)
            .clip(CircleShape)
            .background(IceSky)
        )
        Box(
          modifier = Modifier
            .size(9.dp)
            .clip(CircleShape)
            .background(IceWhite)
        )
      }
    }

    // Bottom Version Tag
    Box(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 32.dp)
        .alpha(contentAlpha.value)
    ) {
      Text(
        text = "v2.0 • Offline & Secure",
        style = MaterialTheme.typography.labelSmall,
        color = IceSky
      )
    }
  }
}
