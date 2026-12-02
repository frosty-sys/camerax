package com.example.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val PixelCameraTonalSpotScheme = darkColorScheme(
    primary = PixelAccentLavender,
    onPrimary = PixelOnAccentDark,
    primaryContainer = PixelPrimaryContainer,
    onPrimaryContainer = PixelOnPrimaryContainer,
    secondary = PixelAccentSecondary,
    onSecondary = Color(0xFF332D41),
    secondaryContainer = PixelSecondaryContainer,
    onSecondaryContainer = PixelOnSecondaryContainer,
    tertiary = Color(0xFFDFC7FF),
    onTertiary = Color(0xFF381E72),
    tertiaryContainer = Color(0xFF3F335C),
    onTertiaryContainer = Color(0xFFF3EAFF),
    background = PixelBlack,
    onBackground = PixelTextPrimary,
    surface = PixelSurfaceDark,
    onSurface = PixelTextPrimary,
    surfaceVariant = PixelSurfaceVariant,
    onSurfaceVariant = PixelTextSecondary,
    surfaceContainerLowest = Color(0xFF0F0D13),
    surfaceContainerLow = Color(0xFF1D1B20),
    surfaceContainer = PixelSurfaceContainer,
    surfaceContainerHigh = PixelSurfaceVariant,
    surfaceContainerHighest = PixelSurfaceHighest,
    outline = Color(0xFF938F99),
    outlineVariant = Color(0xFF49454F),
    error = PixelRecordRed,
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context).copy(background = PixelBlack)
    } else {
        PixelCameraTonalSpotScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
