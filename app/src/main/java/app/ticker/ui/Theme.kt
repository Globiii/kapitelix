package app.ticker.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// Violet matches the launcher icon. `tertiary` (green) is the "completed" colour throughout the app.
private val Light = lightColorScheme(
    primary = Color(0xFF5B3FA6), onPrimary = Color.White,
    primaryContainer = Color(0xFFE9DDFF), onPrimaryContainer = Color(0xFF23005C),
    tertiary = Color(0xFF1E6B45), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFB8F2CF), onTertiaryContainer = Color(0xFF00210F),
    background = Color(0xFFFEF7FF), surface = Color(0xFFFEF7FF),
    surfaceContainerLow = Color(0xFFF7F2FA), surfaceContainer = Color(0xFFF3EDF7), surfaceContainerHigh = Color(0xFFECE6F0),
    onSurfaceVariant = Color(0xFF49454F), outlineVariant = Color(0xFFCAC4D0),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFD0BCFF), onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F378B), onPrimaryContainer = Color(0xFFEADDFF),
    tertiary = Color(0xFF7FD9A5), onTertiary = Color(0xFF00391E),
    tertiaryContainer = Color(0xFF00522D), onTertiaryContainer = Color(0xFFB8F2CF),
    background = Color(0xFF141218), surface = Color(0xFF141218),
    surfaceContainerLow = Color(0xFF1D1B20), surfaceContainer = Color(0xFF211F26), surfaceContainerHigh = Color(0xFF2B2930),
    onSurfaceVariant = Color(0xFFCAC4D0), outlineVariant = Color(0xFF49454F),
)

private val base = Typography()
private val TickerTypography = base.copy(
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
)

private val TickerShapes = Shapes(
    small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(24.dp),
)

@Composable
fun TickerTheme(dark: Boolean, content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = TickerTypography, shapes = TickerShapes, content = content)
