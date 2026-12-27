package com.example.arsip.ui.theme

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

private val ArsipColorScheme = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = Color.White,
    primaryContainer = BrandPrimarySoft,
    onPrimaryContainer = BrandPrimaryDark,
    secondary = BrandAccent,
    onSecondary = Color.White,
    secondaryContainer = BrandAccentSoft,
    onSecondaryContainer = BrandAccent,
    background = BgCanvas,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = TextSecondary,
    outline = BorderLight,
    error = StatusUnavailableText,
    onError = Color.White,
    errorContainer = StatusUnavailableBg,
    onErrorContainer = StatusUnavailableText
)

@Composable
fun ArsipTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ArsipColorScheme,
        typography = ArsipTypography
    ) {
        ProvideTextStyle(
            value = LocalTextStyle.current.merge(TextStyle(fontFamily = PoppinsFontFamily))
        ) {
            content()
        }
    }
}
