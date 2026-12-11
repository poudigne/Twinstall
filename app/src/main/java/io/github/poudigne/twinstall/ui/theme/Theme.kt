package io.github.poudigne.twinstall.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TwinstallColors = darkColorScheme(
    primary = Color(0xFFB8A6FF),
    onPrimary = Color(0xFF1E1B2E),
    secondary = Color(0xFF7FE0C8),
    onSecondary = Color(0xFF0F2A24),
    background = Color(0xFF121218),
    onBackground = Color(0xFFE6E1F0),
    surface = Color(0xFF1A1A22),
    onSurface = Color(0xFFE6E1F0),
)

/** Fixed dark theme: handhelds are mostly used in dim settings, and it keeps screenshots consistent. */
@Composable
fun TwinstallTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = TwinstallColors, content = content)
}
