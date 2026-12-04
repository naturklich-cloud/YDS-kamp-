package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Core brand & airy editorial palette (Light)
val IndigoBrand = Color(0xFF5B4CE6)
val IndigoContainer = Color(0xFFEDE9FE)
val OnIndigoContainer = Color(0xFF3730A3)

val AiryCanvas = Color(0xFFF8F7FC)
val AirySurfaceVariant = Color(0xFFF1EFF9)
val AiryOutline = Color(0xFFE7E4F2)

// Preserved legacy tokens referenced across secondary screens
val NavyPrimary = Color(0xFF14213D)
val NavyContainer = Color(0xFFDCE3F5)
val OnNavyContainer = Color(0xFF0B162C)

val AmberAccent = Color(0xFFF97316)
val AmberContainer = Color(0xFFFFF3E8)
val OnAmberContainer = Color(0xFF9A3412)

val TealSage = Color(0xFF0D9488)
val TealContainer = Color(0xFFE6F7F2)
val OnTealContainer = Color(0xFF115E59)

val CreamPaper = AiryCanvas
val CreamSurfaceVariant = AirySurfaceVariant
val PureCard = Color(0xFFFFFFFF)
val InkPrimary = Color(0xFF16192C)
val InkSecondary = Color(0xFF646A82)
val OutlineEditorial = AiryOutline

val CorrectEmerald = Color(0xFF15803D)
val CorrectContainer = Color(0xFFDCFCE7)
val WrongCrimson = Color(0xFFB91C1C)
val WrongContainer = Color(0xFFFEE2E2)

val HeroNavyStart = Color(0xFF14213D)
val HeroNavyMid = Color(0xFF1B2D52)
val HeroNavyEnd = Color(0xFF1F355E)
val ButtonAmberSolid = Color(0xFFD97706)
val ButtonEmeraldSolid = Color(0xFF15803D)

// Dark mode tokens
val DarkBackground = Color(0xFF0F172A)
val DarkSurface = Color(0xFF1A2338)
val DarkSurfaceVariant = Color(0xFF24304A)
val DarkNavyPrimary = Color(0xFFA5B4FC)
val DarkOnPrimary = Color(0xFF1E1B4B)
val DarkAmber = Color(0xFFFBBF24)
val DarkTeal = Color(0xFF5EEAD4)
val DarkTextPrimary = Color(0xFFF1F5F9)
val DarkTextSecondary = Color(0xFFCBD5E1)
val DarkOutline = Color(0xFF334155)

// Pastel module icon tile pairs (Light & Dark adaptive)
@Composable
fun cardBorderColor(): Color {
  return if (LocalIsDarkTheme.current) Color(0xFF2B3954) else Color(0xFFECE9F5)
}

@Composable
fun pastelMintBg(): Color {
  return if (LocalIsDarkTheme.current) Color(0xFF113837) else Color(0xFFE5F7F3)
}

@Composable
fun pastelMintIcon(): Color {
  return if (LocalIsDarkTheme.current) Color(0xFF5EEAD4) else Color(0xFF14B8A6)
}

@Composable
fun pastelPeachBg(): Color {
  return if (LocalIsDarkTheme.current) Color(0xFF3D2514) else Color(0xFFFFF3E8)
}

@Composable
fun pastelPeachIcon(): Color {
  return if (LocalIsDarkTheme.current) Color(0xFFFB923C) else Color(0xFFF97316)
}

@Composable
fun pastelLavenderBg(): Color {
  return if (LocalIsDarkTheme.current) Color(0xFF2B214A) else Color(0xFFF2ECFF)
}

@Composable
fun pastelLavenderIcon(): Color {
  return if (LocalIsDarkTheme.current) Color(0xFFC4B5FD) else Color(0xFF7C3AED)
}

@Composable
fun pastelSkyBg(): Color {
  return if (LocalIsDarkTheme.current) Color(0xFF162E4D) else Color(0xFFEAF4FF)
}

@Composable
fun pastelSkyIcon(): Color {
  return if (LocalIsDarkTheme.current) Color(0xFF60A5FA) else Color(0xFF3B82F6)
}

@Composable
fun pastelIndigoBg(): Color {
  return if (LocalIsDarkTheme.current) Color(0xFF232550) else Color(0xFFEEF0FF)
}

@Composable
fun pastelIndigoIcon(): Color {
  return if (LocalIsDarkTheme.current) Color(0xFFA5B4FC) else Color(0xFF5B4CE6)
}

@Composable
fun pastelRoseBg(): Color {
  return if (LocalIsDarkTheme.current) Color(0xFF421C2B) else Color(0xFFFDF0F5)
}

@Composable
fun pastelRoseIcon(): Color {
  return if (LocalIsDarkTheme.current) Color(0xFFF9A8D4) else Color(0xFFEC4899)
}

@Composable
fun correctContainerColor(): Color {
  return if (LocalIsDarkTheme.current) Color(0xFF14532D) else CorrectContainer
}

@Composable
fun correctContentColor(): Color {
  return if (LocalIsDarkTheme.current) Color(0xFFBBF7D0) else CorrectEmerald
}

@Composable
fun wrongContainerColor(): Color {
  return if (LocalIsDarkTheme.current) Color(0xFF7F1D1D) else WrongContainer
}

@Composable
fun wrongContentColor(): Color {
  return if (LocalIsDarkTheme.current) Color(0xFFFECACA) else WrongCrimson
}
