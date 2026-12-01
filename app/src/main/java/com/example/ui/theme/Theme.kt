package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class ZendexExtendedColors(
  val mutedText: Color,
  val cardBorder: Color,
  val cardBorderStrong: Color,
  val capsuleBg: Color,
  val success: Color,
  val warning: Color,
  val warningContainer: Color,
  val skeleton: Color,
  val skeletonHighlight: Color,
  val isDark: Boolean,
)

val LocalZendexColors =
  staticCompositionLocalOf {
    ZendexExtendedColors(
      mutedText = LightMuted,
      cardBorder = LightOutline,
      cardBorderStrong = LightOutlineVariant,
      capsuleBg = LightCapsuleSurface,
      success = LightSuccess,
      warning = LightWarning,
      warningContainer = LightWarningContainer,
      skeleton = LightSkeleton,
      skeletonHighlight = LightSkeletonHighlight,
      isDark = false,
    )
  }

private val ZendexLightColorScheme =
  lightColorScheme(
    primary = ZendexBlue,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = ZendexBlue,
    secondary = LightOnSurfaceVariant,
    onSecondary = LightOnPrimary,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = LightOnBackground,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceElevated,
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = LightSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightError,
    onError = Color.White,
  )

private val ZendexDarkColorScheme =
  darkColorScheme(
    primary = ZendexBlueDark,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = ZendexBlueDark,
    secondary = DarkOnSurfaceVariant,
    onSecondary = DarkOnPrimary,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkOnBackground,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceElevated,
    surfaceContainerHigh = DarkSurfaceElevated,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    onError = Color.Black,
  )

private val ZendexShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
  )

@Composable
fun ZendexTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val isDark = darkTheme

  val colorScheme = if (isDark) ZendexDarkColorScheme else ZendexLightColorScheme
  val extendedColors =
    if (isDark) {
      ZendexExtendedColors(
        mutedText = DarkMuted,
        cardBorder = DarkOutline,
        cardBorderStrong = DarkOutlineVariant,
        capsuleBg = DarkCapsuleSurface,
        success = DarkSuccess,
        warning = DarkWarning,
        warningContainer = DarkWarningContainer,
        skeleton = DarkSkeleton,
        skeletonHighlight = DarkSkeletonHighlight,
        isDark = true,
      )
    } else {
      ZendexExtendedColors(
        mutedText = LightMuted,
        cardBorder = LightOutline,
        cardBorderStrong = LightOutlineVariant,
        capsuleBg = LightCapsuleSurface,
        success = LightSuccess,
        warning = LightWarning,
        warningContainer = LightWarningContainer,
        skeleton = LightSkeleton,
        skeletonHighlight = LightSkeletonHighlight,
        isDark = false,
      )
    }

  val view = LocalView.current
  val useLightBars = !isDark
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).apply {
          isAppearanceLightStatusBars = useLightBars
          isAppearanceLightNavigationBars = useLightBars
        }
      }
    }
  }

  CompositionLocalProvider(
    LocalZendexColors provides extendedColors,
    LocalLayoutDirection provides LayoutDirection.Ltr,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = ZendexTypography,
      shapes = ZendexShapes,
      content = content,
    )
  }
}
