package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage

private val KurdVisionDarkColorScheme = darkColorScheme(
    primary = Turquoise,
    onPrimary = MidnightNavy,
    primaryContainer = TurquoiseDim,
    onPrimaryContainer = PureWhite,
    secondary = Violet,
    onSecondary = PureWhite,
    secondaryContainer = ElevatedNavy,
    onSecondaryContainer = SoftWhite,
    tertiary = VioletSoft,
    background = MidnightNavy,
    onBackground = PureWhite,
    surface = SecondaryNavy,
    onSurface = PureWhite,
    surfaceVariant = ElevatedNavy,
    onSurfaceVariant = MutedSlate,
    outline = CardBorderSubtle,
    error = LiveCoral,
    onError = PureWhite
)

private val KurdVisionShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KurdVisionTheme(
    language: AppLanguage = AppLanguage.SORANI,
    content: @Composable () -> Unit
) {
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = KurdVisionDarkColorScheme,
            typography = kurdVisionTypography(language.isRtl),
            shapes = KurdVisionShapes,
            content = content
        )
    }
}
