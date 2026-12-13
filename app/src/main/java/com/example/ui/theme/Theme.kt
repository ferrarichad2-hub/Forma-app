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
    primary = InkNavy,
    onPrimary = Color.White,
    primaryContainer = InkNavyContainer,
    onPrimaryContainer = InkNavy,
    secondary = CoralAccent,
    onSecondary = Color.White,
    secondaryContainer = CoralContainer,
    onSecondaryContainer = CoralOnContainer,
    tertiary = SageTeal,
    onTertiary = Color.White,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = SageOnContainer,
    background = PaperWarm,
    onBackground = InkText,
    surface = PaperSurface,
    onSurface = InkText,
    surfaceVariant = PaperSurfaceLow,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = PaperSurface,
    surfaceContainerLow = PaperSurfaceLow,
    surfaceContainer = PaperSurfaceLow,
    surfaceContainerHigh = PaperSurfaceHigh,
    outline = PaperOutline,
    outlineVariant = PaperOutlineVariant,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = ErrorRed
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkIndigo,
    onPrimary = DarkSlateBg,
    primaryContainer = DarkIndigoContainer,
    onPrimaryContainer = DarkText,
    secondary = DarkCoral,
    onSecondary = DarkSlateBg,
    secondaryContainer = DarkCoralContainer,
    onSecondaryContainer = DarkCoral,
    tertiary = DarkSage,
    onTertiary = DarkSlateBg,
    tertiaryContainer = DarkSageContainer,
    onTertiaryContainer = DarkSage,
    background = DarkSlateBg,
    onBackground = DarkText,
    surface = DarkSlateSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSlateSurfaceHigh,
    onSurfaceVariant = DarkMuted,
    surfaceContainerLowest = DarkSlateBg,
    surfaceContainerLow = DarkSlateSurface,
    surfaceContainer = DarkSlateSurface,
    surfaceContainerHigh = DarkSlateSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = DarkSlateSurfaceHigh,
    error = ErrorDark,
    onError = DarkSlateBg,
    errorContainer = ErrorContainerDark,
    onErrorContainer = ErrorDark
)

val FormaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FormaTheme(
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
        typography = FormaTypography,
        shapes = FormaShapes,
        content = content
    )
}
