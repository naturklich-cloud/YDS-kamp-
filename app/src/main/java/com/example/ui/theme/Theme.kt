package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalIsDarkTheme = staticCompositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
  primary = IndigoBrand,
  onPrimary = Color.White,
  primaryContainer = IndigoContainer,
  onPrimaryContainer = OnIndigoContainer,
  secondary = AmberAccent,
  onSecondary = Color.White,
  secondaryContainer = AmberContainer,
  onSecondaryContainer = OnAmberContainer,
  tertiary = TealSage,
  onTertiary = Color.White,
  tertiaryContainer = TealContainer,
  onTertiaryContainer = OnTealContainer,
  background = AiryCanvas,
  onBackground = InkPrimary,
  surface = PureCard,
  onSurface = InkPrimary,
  surfaceVariant = AirySurfaceVariant,
  onSurfaceVariant = InkSecondary,
  outline = AiryOutline,
  error = WrongCrimson,
  onError = Color.White,
  errorContainer = WrongContainer,
  onErrorContainer = WrongCrimson,
)

private val DarkColorScheme = darkColorScheme(
  primary = DarkNavyPrimary,
  onPrimary = DarkOnPrimary,
  primaryContainer = Color(0xFF28265C),
  onPrimaryContainer = Color(0xFFE0E7FF),
  secondary = DarkAmber,
  onSecondary = Color(0xFF271800),
  secondaryContainer = Color(0xFF451A03),
  onSecondaryContainer = Color(0xFFFEF3C7),
  tertiary = DarkTeal,
  onTertiary = Color(0xFF042F2E),
  tertiaryContainer = Color(0xFF134E4A),
  onTertiaryContainer = Color(0xFFCCFBF1),
  background = DarkBackground,
  onBackground = DarkTextPrimary,
  surface = DarkSurface,
  onSurface = DarkTextPrimary,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkTextSecondary,
  outline = DarkOutline,
  error = Color(0xFFFCA5A5),
  onError = Color(0xFF450A0A),
  errorContainer = Color(0xFF7F1D1D),
  onErrorContainer = Color(0xFFFEE2E2),
)

val AppShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun YdsKampiTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = AppShapes,
      content = content,
    )
  }
}
