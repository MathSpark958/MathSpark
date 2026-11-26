package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
  primary = IndigoPrimary,
  onPrimary = Color.White,
  primaryContainer = IndigoContainer,
  onPrimaryContainer = IndigoDeep,
  secondary = SparkGold,
  onSecondary = SlateInk,
  secondaryContainer = SparkGoldLight,
  onSecondaryContainer = SlateInk,
  tertiary = EmeraldSuccess,
  onTertiary = Color.White,
  tertiaryContainer = EmeraldContainer,
  onTertiaryContainer = SlateInk,
  error = CoralAlert,
  onError = Color.White,
  errorContainer = CoralContainer,
  onErrorContainer = SlateInk,
  background = SurfaceCream,
  onBackground = SlateInk,
  surface = SurfaceCard,
  onSurface = SlateInk,
  surfaceVariant = Color(0xFFF1F5F9),
  onSurfaceVariant = SlateMuted,
  outline = Color(0xFFCBD5E1),
)

private val DarkColorScheme = darkColorScheme(
  primary = Color(0xFF818CF8),
  onPrimary = IndigoDeep,
  primaryContainer = Color(0xFF312E81),
  onPrimaryContainer = IndigoContainer,
  secondary = Color(0xFFFBBF24),
  onSecondary = SlateInk,
  secondaryContainer = Color(0xFF78350F),
  onSecondaryContainer = SparkGoldLight,
  tertiary = Color(0xFF34D399),
  onTertiary = SlateInk,
  tertiaryContainer = Color(0xFF065F46),
  onTertiaryContainer = EmeraldContainer,
  error = Color(0xFFFB7185),
  onError = SlateInk,
  errorContainer = Color(0xFF881337),
  onErrorContainer = CoralContainer,
  background = SurfaceDark,
  onBackground = Color(0xFFF8FAFC),
  surface = SurfaceDarkCard,
  onSurface = Color(0xFFF8FAFC),
  surfaceVariant = Color(0xFF334155),
  onSurfaceVariant = Color(0xFFCBD5E1),
  outline = Color(0xFF475569),
)

val MathSparkShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(28.dp),
  extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun MathSparkTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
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
    typography = MathSparkTypography,
    shapes = MathSparkShapes,
    content = content,
  )
}
