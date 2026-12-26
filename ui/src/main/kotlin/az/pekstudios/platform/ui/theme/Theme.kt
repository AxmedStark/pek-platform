package az.pekstudios.platform.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/**
 * The dark look of every Pek app. An app that wants its own main color passes it as [primary],
 * and as [inversePrimary] a darker one that can be read on white.
 *
 * Sets every color a Material component can take by itself, so that none of them
 * falls back to Material's purple. Only the error reds are Material's own.
 */
fun pekColorScheme(primary: Color = PekBlue, inversePrimary: Color = Color(0xFF006780)): ColorScheme = darkColorScheme(
    primary = primary,
    onPrimary = DarkBg,
    primaryContainer = primary.asContainer(),
    onPrimaryContainer = primary,
    inversePrimary = inversePrimary,
    secondary = PekYellow,
    onSecondary = DarkBg,
    // The main color, not yellow: Material uses this pair for whatever is selected.
    secondaryContainer = primary.asContainer(),
    onSecondaryContainer = primary,
    tertiary = PekTeal,
    onTertiary = DarkBg,
    tertiaryContainer = PekTeal.asContainer(),
    onTertiaryContainer = PekTeal,
    background = DarkBg,
    onBackground = TextPrimary,
    surface = DarkBg,
    onSurface = TextPrimary,
    surfaceVariant = Color.DarkGray,
    onSurfaceVariant = TextSecondary,
    inverseSurface = Color.White,
    inverseOnSurface = DarkBg,
    outline = Color.Gray,
    outlineVariant = Color.DarkGray,
    surfaceBright = Color.DarkGray,
    surfaceDim = DarkBg,
    surfaceContainerLowest = DarkBg,
    surfaceContainerLow = DarkBg,
    surfaceContainer = CardBg,
    surfaceContainerHigh = CardBg,
    surfaceContainerHighest = Color.DarkGray,
)

private val DefaultColorScheme = pekColorScheme()

private fun Color.asContainer() = copy(alpha = 0.2f).compositeOver(DarkBg)

/** Always dark, also on a phone in light mode. */
@Composable
fun PekTheme(colorScheme: ColorScheme = DefaultColorScheme, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
