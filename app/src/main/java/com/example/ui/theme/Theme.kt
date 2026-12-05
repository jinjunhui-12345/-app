package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
  primary = TealPrimaryDark,
  onPrimary = TealOnPrimaryDark,
  primaryContainer = TealPrimaryContainerDark,
  onPrimaryContainer = TealOnPrimaryContainerDark,
  secondary = SkySecondaryDark,
  onSecondary = SkyOnSecondaryDark,
  secondaryContainer = SkySecondaryContainerDark,
  onSecondaryContainer = SkyOnSecondaryContainerDark,
  tertiary = AmberTertiaryDark,
  onTertiary = AmberOnTertiaryDark,
  tertiaryContainer = AmberTertiaryContainerDark,
  onTertiaryContainer = AmberOnTertiaryContainerDark,
  background = SlateBackgroundDark,
  onBackground = SlateOnSurfaceDark,
  surface = SlateSurfaceDark,
  onSurface = SlateOnSurfaceDark,
  surfaceVariant = SlateSurfaceVariantDark,
  onSurfaceVariant = SlateOnSurfaceVariantDark,
  outline = OutlineDark,
  outlineVariant = OutlineVariantDark,
  error = ErrorDark,
  errorContainer = ErrorContainerDark,
  onErrorContainer = OnErrorContainerDark,
)

private val LightColorScheme = lightColorScheme(
  primary = TealPrimaryLight,
  onPrimary = TealOnPrimaryLight,
  primaryContainer = TealPrimaryContainerLight,
  onPrimaryContainer = TealOnPrimaryContainerLight,
  secondary = SkySecondaryLight,
  onSecondary = SkyOnSecondaryLight,
  secondaryContainer = SkySecondaryContainerLight,
  onSecondaryContainer = SkyOnSecondaryContainerLight,
  tertiary = AmberTertiaryLight,
  onTertiary = AmberOnTertiaryLight,
  tertiaryContainer = AmberTertiaryContainerLight,
  onTertiaryContainer = AmberOnTertiaryContainerLight,
  background = PaperBackgroundLight,
  onBackground = SlateOnSurfaceLight,
  surface = PaperSurfaceLight,
  onSurface = SlateOnSurfaceLight,
  surfaceVariant = PaperSurfaceVariantLight,
  onSurfaceVariant = SlateOnSurfaceVariantLight,
  outline = OutlineLight,
  outlineVariant = OutlineVariantLight,
  error = ErrorLight,
  errorContainer = ErrorContainerLight,
  onErrorContainer = OnErrorContainerLight,
)

@Immutable
data class SemanticQuizColors(
  val correct: Color,
  val correctContainer: Color,
  val wrong: Color,
  val wrongContainer: Color,
)

val LocalQuizColors = staticCompositionLocalOf {
  SemanticQuizColors(
    correct = CorrectGreenLight,
    correctContainer = CorrectGreenBgLight,
    wrong = WrongRedLight,
    wrongContainer = WrongRedBgLight,
  )
}

@Composable
fun CellBioQuizTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  val quizColors =
    if (darkTheme) {
      SemanticQuizColors(
        correct = CorrectGreenDark,
        correctContainer = CorrectGreenBgDark,
        wrong = WrongRedDark,
        wrongContainer = WrongRedBgDark,
      )
    } else {
      SemanticQuizColors(
        correct = CorrectGreenLight,
        correctContainer = CorrectGreenBgLight,
        wrong = WrongRedLight,
        wrongContainer = WrongRedBgLight,
      )
    }

  CompositionLocalProvider(LocalQuizColors provides quizColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      content = content,
    )
  }
}
