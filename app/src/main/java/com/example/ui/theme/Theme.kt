package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AccentPreset
import com.example.model.ThemeMode

val CuteShapes = Shapes(
  extraSmall = RoundedCornerShape(10.dp),
  small = RoundedCornerShape(14.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(28.dp),
  extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun CuteAiTheme(
  themeMode: ThemeMode = ThemeMode.LIGHT,
  accentPreset: AccentPreset = AccentPreset.CRIMSON_ROSE,
  content: @Composable () -> Unit
) {
  val isDark = when (themeMode) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.AUTO -> isSystemInDarkTheme()
  }

  val primaryColor = Color(accentPreset.primaryHex)
  val secondaryColor = Color(accentPreset.secondaryHex)

  val colorScheme = if (isDark) {
    darkColorScheme(
      primary = primaryColor,
      onPrimary = Color.White,
      primaryContainer = Color(0xFF421022),
      onPrimaryContainer = Color(0xFFFFD9E2),
      secondary = secondaryColor,
      onSecondary = Color.White,
      secondaryContainer = Color(0xFF2D1924),
      onSecondaryContainer = Color(0xFFFFD8E6),
      tertiary = CuteMintGlow,
      onTertiary = Color(0xFF032114),
      background = CuteDarkBg,
      onBackground = CuteDarkText,
      surface = CuteDarkSurface,
      onSurface = CuteDarkText,
      surfaceVariant = CuteDarkCard,
      onSurfaceVariant = CuteDarkMuted,
      outline = CuteDarkBorder,
      outlineVariant = CuteDarkBorder
    )
  } else {
    lightColorScheme(
      primary = primaryColor,
      onPrimary = Color.White,
      primaryContainer = Color(0xFFFFE4EC),
      onPrimaryContainer = Color(0xFF5D071E),
      secondary = secondaryColor,
      onSecondary = Color.White,
      secondaryContainer = Color(0xFFFFF0F5),
      onSecondaryContainer = Color(0xFF4E1025),
      tertiary = CuteEmerald,
      onTertiary = Color.White,
      background = CutePureWhite,
      onBackground = CuteTextDark,
      surface = CutePureWhite,
      onSurface = CuteTextDark,
      surfaceVariant = CuteBlushBg,
      onSurfaceVariant = CuteTextMuted,
      outline = CuteBorderLight,
      outlineVariant = CuteBorderLight
    )
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = CuteTypography,
    shapes = CuteShapes,
    content = content
  )
}
