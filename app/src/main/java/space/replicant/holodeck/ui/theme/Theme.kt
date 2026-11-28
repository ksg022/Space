package space.replicant.holodeck.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

val HoloCutShape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp)
val HoloButtonShape = CutCornerShape(topStart = 7.dp, bottomEnd = 7.dp)

val HoloShapes = Shapes(
    extraSmall = CutCornerShape(topStart = 4.dp, bottomEnd = 4.dp),
    small = HoloButtonShape,
    medium = HoloCutShape,
    large = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp)
)

private val HoloColorScheme = darkColorScheme(
    primary = HoloCyan,
    onPrimary = VoidBg,
    primaryContainer = GlassBg,
    onPrimaryContainer = HoloCyan,
    secondary = HoloMagenta,
    onSecondary = VoidBg,
    secondaryContainer = CardBg,
    onSecondaryContainer = HoloMagenta,
    tertiary = HoloAmber,
    onTertiary = VoidBg,
    tertiaryContainer = CardBg,
    onTertiaryContainer = HoloAmber,
    background = VoidBg,
    onBackground = InkText,
    surface = DeepBg,
    onSurface = InkText,
    surfaceVariant = CardBg,
    onSurfaceVariant = MuteText,
    surfaceContainerLowest = VoidBg,
    surfaceContainerLow = DeepBg,
    surfaceContainer = GlassBg,
    surfaceContainerHigh = PanelBg,
    surfaceContainerHighest = RadialTopBg,
    outline = LineBright,
    outlineVariant = LineColor,
    error = HoloBad,
    onError = VoidBg
)

@Composable
fun ReplicantHoloDeckTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HoloColorScheme,
        typography = HoloTypography,
        shapes = HoloShapes,
        content = content
    )
}
