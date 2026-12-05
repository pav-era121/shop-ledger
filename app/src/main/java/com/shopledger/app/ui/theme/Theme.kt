package com.shopledger.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object ShopColors {
    val DeepGreen = Color(0xFF0E3B26)
    val DeepGreenContainer = Color(0xFF1A4D35)
    val PrimaryGreen = Color(0xFF146C3E)
    val SoftGreenBg = Color(0xFFEAF2EC)
    val Background = Color(0xFFF6F7F2)
    val Surface = Color(0xFFFFFFFF)
    val Border = Color(0xFFE6E8DF)
    val TextPrimary = Color(0xFF181C18)
    val TextSecondary = Color(0xFF6B726B)
    val Amber = Color(0xFFD69A1A)
    val SoftAmberBg = Color(0xFFFBF3DC)
    val DangerRed = Color(0xFFC62828)
    val SoftRedBg = Color(0xFFFDECEC)
    val MutedGray = Color(0xFF9BA09B)
}

private val LightColors = lightColorScheme(
    primary = ShopColors.PrimaryGreen,
    onPrimary = Color.White,
    primaryContainer = ShopColors.SoftGreenBg,
    onPrimaryContainer = ShopColors.DeepGreen,
    secondary = ShopColors.DeepGreen,
    onSecondary = Color.White,
    background = ShopColors.Background,
    onBackground = ShopColors.TextPrimary,
    surface = ShopColors.Surface,
    onSurface = ShopColors.TextPrimary,
    surfaceVariant = Color(0xFFEDF0E8),
    onSurfaceVariant = ShopColors.TextSecondary,
    outline = ShopColors.Border,
    error = ShopColors.DangerRed
)

@Composable
fun ShopLedgerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}
