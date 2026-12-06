package com.travelpilot.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BrightLightColorScheme = lightColorScheme(
    primary = IosBlue,
    onPrimary = Color.White,
    primaryContainer = IosBlueContainer,
    onPrimaryContainer = Color(0xFF0055B3),
    secondary = CoralWarm,
    onSecondary = Color.White,
    secondaryContainer = CoralContainer,
    onSecondaryContainer = CoralDark,
    tertiary = TealSeafoam,
    onTertiary = Color.White,
    tertiaryContainer = TealContainer,
    onTertiaryContainer = Color(0xFF0E6B37),
    background = SandBackground,
    onBackground = InkSlate,
    surface = WhiteCard,
    onSurface = InkSlate,
    surfaceVariant = CreamSurface,
    onSurfaceVariant = MutedSlate,
    outline = OutlineSand,
    error = RoseAlert,
    onError = Color.White
)

val TravelPilotShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TravelPilotTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BrightLightColorScheme,
        typography = TravelPilotTypography,
        shapes = TravelPilotShapes,
        content = content
    )
}
