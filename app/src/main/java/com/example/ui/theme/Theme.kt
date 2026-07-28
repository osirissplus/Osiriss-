package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
  primary = VibrantTeal,
  onPrimary = TextDark,
  primaryContainer = MidnightSurfaceVariant,
  onPrimaryContainer = VibrantTeal,
  secondary = CyanGlow,
  onSecondary = TextDark,
  tertiary = ElectricBlue,
  background = MidnightDark,
  onBackground = TextWhite,
  surface = MidnightSurface,
  onSurface = TextWhite,
  surfaceVariant = MidnightSurfaceVariant,
  onSurfaceVariant = TextMuted,
  outline = MidnightBorder
)

private val LightColorScheme = lightColorScheme(
  primary = Color(0xFF0D9488),
  onPrimary = Color.White,
  primaryContainer = Color(0xFFCCFBF1),
  onPrimaryContainer = Color(0xFF115E59),
  secondary = Color(0xFF0284C7),
  onSecondary = Color.White,
  tertiary = Color(0xFF2563EB),
  background = Color(0xFFF8FAFC),
  onBackground = Color(0xFF0F172A),
  surface = Color.White,
  onSurface = Color(0xFF0F172A),
  surfaceVariant = Color(0xFFF1F5F9),
  onSurfaceVariant = Color(0xFF64748B),
  outline = Color(0xFFE2E8F0)
)

@Composable
fun OsirissVpnTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content
  )
}
