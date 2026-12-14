package com.example.progr3ssapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Light theme: the pink palette, with Dusty Grape / Space Indigo for text and buttons
// (pink text on a light background would be too hard to read)
private val LightColors = lightColorScheme(
    primary = DustyGrape,               // buttons, titles, progress bars
    onPrimary = Color.White,
    primaryContainer = BlushPop,        // profile initial circle
    onPrimaryContainer = SpaceIndigo,
    secondary = Plum,                   // "+" button, completed circles
    onSecondary = SpaceIndigo,
    secondaryContainer = PlumLight,     // selected tiles, bottom bar highlight
    onSecondaryContainer = SpaceIndigo,
    tertiary = DeepPeriwinkle,          // Morning / Afternoon / Night titles
    onTertiary = Color.White,
    tertiaryContainer = Mauve,
    onTertiaryContainer = SpaceIndigo,
    background = PetalWhite,
    onBackground = SpaceIndigo,
    surface = PetalWhite,
    onSurface = SpaceIndigo,
    surfaceVariant = SoftBlush,
    onSurfaceVariant = MutedIndigo,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = PetalSoft,
    surfaceContainer = PetalMid,        // bottom bar
    surfaceContainerHigh = PetalFrost,  // cards and tiles
    surfaceContainerHighest = SoftBlush,// icon boxes, progress bar track
    outline = LightOutline,
    outlineVariant = SoftBlush
)

// Dark theme: the purple / blue palette
private val DarkColors = darkColorScheme(
    primary = Mauve,                    // buttons, titles, progress bars
    onPrimary = SpaceIndigo,
    primaryContainer = SoftPeriwinkle,  // profile initial circle
    onPrimaryContainer = SpaceIndigo,
    secondary = FrozenLake,             // "+" button, completed circles
    onSecondary = SpaceIndigo,
    secondaryContainer = Mauve,         // selected tiles, bottom bar highlight
    onSecondaryContainer = SpaceIndigo,
    tertiary = SoftPeriwinkle,          // Morning / Afternoon / Night titles
    onTertiary = SpaceIndigo,
    tertiaryContainer = DustyGrape,
    onTertiaryContainer = MoonText,
    background = SpaceIndigo,
    onBackground = MoonText,
    surface = SpaceIndigo,
    onSurface = MoonText,
    surfaceVariant = IndigoHigh,
    onSurfaceVariant = MutedLavender,
    surfaceContainerLow = IndigoLow,
    surfaceContainer = IndigoMid,       // bottom bar
    surfaceContainerHigh = IndigoHigh,  // cards and tiles
    surfaceContainerHighest = DustyGrape, // icon boxes, progress bar track
    outline = DarkOutline,
    outlineVariant = DustyGrape
)

@Composable
fun Progr3ssAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(), // follows the phone's dark mode setting
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content
    )
}
