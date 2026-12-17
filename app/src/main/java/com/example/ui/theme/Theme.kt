package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.AppColorTheme

private val MidnightAmberColorScheme = darkColorScheme(
    primary = AmberPrimary,
    onPrimary = OnAmberPrimary,
    primaryContainer = AmberContainer,
    onPrimaryContainer = OnAmberContainer,
    secondary = SkySecondary,
    onSecondary = OnSkySecondary,
    secondaryContainer = SkyContainer,
    onSecondaryContainer = OnSkyContainer,
    tertiary = CoralTertiary,
    onTertiary = OnCoralTertiary,
    tertiaryContainer = CoralContainer,
    onTertiaryContainer = OnCoralContainer,
    background = ObsidianBackground,
    onBackground = OnObsidian,
    surface = ObsidianSurface,
    onSurface = OnObsidian,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = OnObsidianVariant,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant
)

private val ArcticPulseColorScheme = darkColorScheme(
    primary = ArcticPrimary,
    onPrimary = OnArcticPrimary,
    primaryContainer = ArcticContainer,
    onPrimaryContainer = OnArcticContainer,
    secondary = ArcticSecondary,
    onSecondary = OnArcticSecondary,
    secondaryContainer = ArcticSecondaryContainer,
    onSecondaryContainer = OnArcticSecondaryContainer,
    tertiary = CoralTertiary,
    onTertiary = OnCoralTertiary,
    tertiaryContainer = CoralContainer,
    onTertiaryContainer = OnCoralContainer,
    background = ArcticBackground,
    onBackground = OnObsidian,
    surface = ArcticSurface,
    onSurface = OnObsidian,
    surfaceVariant = ArcticSurfaceVariant,
    onSurfaceVariant = OnObsidianVariant,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant
)

private val DuskHorizonColorScheme = darkColorScheme(
    primary = DuskPrimary,
    onPrimary = OnDuskPrimary,
    primaryContainer = DuskContainer,
    onPrimaryContainer = OnDuskContainer,
    secondary = DuskSecondary,
    onSecondary = OnDuskSecondary,
    secondaryContainer = DuskSecondaryContainer,
    onSecondaryContainer = OnDuskSecondaryContainer,
    tertiary = AmberPrimary,
    onTertiary = OnAmberPrimary,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    background = DuskBackground,
    onBackground = OnObsidian,
    surface = DuskSurface,
    onSurface = OnObsidian,
    surfaceVariant = DuskSurfaceVariant,
    onSurfaceVariant = OnObsidianVariant,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant
)

private val ForestNightColorScheme = darkColorScheme(
    primary = PinePrimaryDark,
    onPrimary = OnPinePrimaryDark,
    primaryContainer = MintContainerDark,
    onPrimaryContainer = OnMintContainerDark,
    secondary = EucalyptusSecondaryDark,
    onSecondary = OnEucalyptusSecondaryDark,
    secondaryContainer = SageContainerDark,
    onSecondaryContainer = OnSageContainerDark,
    tertiary = EmberTertiaryDark,
    onTertiary = OnEmberTertiaryDark,
    tertiaryContainer = TerracottaContainerDark,
    onTertiaryContainer = OnTerracottaContainerDark,
    background = PineNightBackgroundDark,
    onBackground = OnPineNightDark,
    surface = PineNightSurfaceDark,
    onSurface = OnPineNightDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark
)

val ClearAirShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

fun colorSchemeForTheme(theme: AppColorTheme): ColorScheme = when (theme) {
    AppColorTheme.MIDNIGHT_AMBER -> MidnightAmberColorScheme
    AppColorTheme.ARCTIC_CYAN -> ArcticPulseColorScheme
    AppColorTheme.VELVET_CORAL -> DuskHorizonColorScheme
    AppColorTheme.DEEP_PINE -> ForestNightColorScheme
}

@Composable
fun ClearAirTheme(
    appTheme: AppColorTheme = AppColorTheme.MIDNIGHT_AMBER,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = colorSchemeForTheme(appTheme),
        typography = ClearAirTypography,
        shapes = ClearAirShapes,
        content = content
    )
}
