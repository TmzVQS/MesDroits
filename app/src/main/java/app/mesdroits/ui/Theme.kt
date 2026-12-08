package app.mesdroits.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Bleu encre (le courrier officiel) et un jaune vif pour ce qui demande une action
private val Light = lightColorScheme(
    primary = Color(0xFF27407A), onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE4FA), onPrimaryContainer = Color(0xFF0E1F48),
    secondary = Color(0xFF7A5D00), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE89A), onSecondaryContainer = Color(0xFF2E2300),
    tertiary = Color(0xFF2E6B4F), tertiaryContainer = Color(0xFFD5EEDF), onTertiaryContainer = Color(0xFF0B2A1C),
    background = Color(0xFFF7F8FB), surface = Color(0xFFF7F8FB), surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFEEF1F7),
    surfaceContainerHighest = Color(0xFFE1E5EE),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFB4C6FF), onPrimary = Color(0xFF0E1F48),
    primaryContainer = Color(0xFF233A70), onPrimaryContainer = Color(0xFFDCE4FA),
    secondary = Color(0xFFFFD84D), onSecondary = Color(0xFF2E2300),
    secondaryContainer = Color(0xFF4A3B00), onSecondaryContainer = Color(0xFFFFE89A),
    tertiary = Color(0xFF8FD6B2), tertiaryContainer = Color(0xFF1C4A35), onTertiaryContainer = Color(0xFFD5EEDF),
    background = Color(0xFF10151C), surface = Color(0xFF10151C), surfaceContainerLowest = Color(0xFF0B0F15), surfaceContainerLow = Color(0xFF19202A),
    surfaceContainerHighest = Color(0xFF2A3341),
)

@Composable
fun MesDroitsTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
