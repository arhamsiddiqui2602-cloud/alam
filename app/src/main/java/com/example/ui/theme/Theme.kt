package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val JewelDarkColorScheme = darkColorScheme(
    primary = RoyalGold,
    onPrimary = TempleNight,
    primaryContainer = TempleMahogany,
    onPrimaryContainer = BrightGold,
    secondary = SapphireCore,
    onSecondary = TextIvory,
    secondaryContainer = NavyButton,
    onSecondaryContainer = TextIvory,
    tertiary = EmeraldCore,
    onTertiary = TempleNight,
    background = TempleNight,
    onBackground = TextIvory,
    surface = TempleSlate,
    onSurface = TextIvory,
    surfaceVariant = TempleCard,
    onSurfaceVariant = TextMuted,
    outline = AntiqueGold,
    error = ErrorCrimson,
    onError = TempleNight
)

val JewelShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun JewelQuestTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = JewelDarkColorScheme,
        typography = JewelTypography,
        shapes = JewelShapes,
        content = content
    )
}
