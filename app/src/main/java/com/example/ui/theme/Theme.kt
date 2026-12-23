package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.AccentPalette
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.ThemePreference

data class ArthoSemanticColors(
    val incomeText: Color,
    val incomeBackground: Color,
    val expenseText: Color,
    val expenseBackground: Color,
    val warningText: Color,
    val warningBackground: Color,
    val goldAccent: Color,
    val heroStart: Color,
    val heroEnd: Color
)

data class AccentPaletteSpec(
    val palette: AccentPalette,
    val swatchColor: Color,
    val lightPrimary: Color,
    val lightPrimaryDarker: Color,
    val lightContainer: Color,
    val lightSecondary: Color,
    val lightGoldAccent: Color,
    val darkPrimary: Color,
    val darkContainer: Color,
    val darkHeroStart: Color,
    val darkHeroEnd: Color,
    val darkBackground: Color,
    val darkSurface: Color,
    val darkSurfaceVariant: Color,
    val darkOutline: Color
)

val AccentPaletteSpecs: List<AccentPaletteSpec> = listOf(
    AccentPaletteSpec(
        palette = AccentPalette.EMERALD,
        swatchColor = DeepEmerald,
        lightPrimary = DeepEmerald,
        lightPrimaryDarker = DeepEmeraldDarker,
        lightContainer = SoftMint,
        lightSecondary = Color(0xFF2E5C4E),
        lightGoldAccent = ChampagneGold,
        darkPrimary = MintAccent,
        darkContainer = Color(0xFF184839),
        darkHeroStart = Color(0xFF174A3B),
        darkHeroEnd = Color(0xFF0E2F25),
        darkBackground = DarkBackground,
        darkSurface = DarkSurface,
        darkSurfaceVariant = DarkSurfaceVariant,
        darkOutline = DarkOutline
    ),
    AccentPaletteSpec(
        palette = AccentPalette.OCEAN,
        swatchColor = Color(0xFF0F3E58),
        lightPrimary = Color(0xFF0F3E58),
        lightPrimaryDarker = Color(0xFF092A3D),
        lightContainer = Color(0xFFD0E3EE),
        lightSecondary = Color(0xFF2B617F),
        lightGoldAccent = Color(0xFFD6B67C),
        darkPrimary = Color(0xFF72C3EB),
        darkContainer = Color(0xFF143C54),
        darkHeroStart = Color(0xFF154E6E),
        darkHeroEnd = Color(0xFF0B2F44),
        darkBackground = Color(0xFF0C141A),
        darkSurface = Color(0xFF121E26),
        darkSurfaceVariant = Color(0xFF1C2E3A),
        darkOutline = Color(0xFF2B4150)
    ),
    AccentPaletteSpec(
        palette = AccentPalette.INDIGO,
        swatchColor = Color(0xFF2A316B),
        lightPrimary = Color(0xFF2A316B),
        lightPrimaryDarker = Color(0xFF1B204B),
        lightContainer = Color(0xFFD8DBF0),
        lightSecondary = Color(0xFF4B538F),
        lightGoldAccent = Color(0xFFE0B86A),
        darkPrimary = Color(0xFFA5B4FC),
        darkContainer = Color(0xFF242B5E),
        darkHeroStart = Color(0xFF333B7E),
        darkHeroEnd = Color(0xFF1C214C),
        darkBackground = Color(0xFF0F101A),
        darkSurface = Color(0xFF161826),
        darkSurfaceVariant = Color(0xFF22253A),
        darkOutline = Color(0xFF343854)
    ),
    AccentPaletteSpec(
        palette = AccentPalette.TERRACOTTA,
        swatchColor = Color(0xFF6B2D26),
        lightPrimary = Color(0xFF6B2D26),
        lightPrimaryDarker = Color(0xFF491D18),
        lightContainer = Color(0xFFEED9D4),
        lightSecondary = Color(0xFF8C4B42),
        lightGoldAccent = Color(0xFFDBB675),
        darkPrimary = Color(0xFFF3A69B),
        darkContainer = Color(0xFF4E231E),
        darkHeroStart = Color(0xFF703129),
        darkHeroEnd = Color(0xFF471C17),
        darkBackground = Color(0xFF17100F),
        darkSurface = Color(0xFF211715),
        darkSurfaceVariant = Color(0xFF30221F),
        darkOutline = Color(0xFF47332E)
    ),
    AccentPaletteSpec(
        palette = AccentPalette.SLATE,
        swatchColor = Color(0xFF24343B),
        lightPrimary = Color(0xFF24343B),
        lightPrimaryDarker = Color(0xFF162126),
        lightContainer = Color(0xFFD6E0E4),
        lightSecondary = Color(0xFF495D66),
        lightGoldAccent = Color(0xFF77CFA9),
        darkPrimary = Color(0xFF9AC5D4),
        darkContainer = Color(0xFF22333B),
        darkHeroStart = Color(0xFF2D414A),
        darkHeroEnd = Color(0xFF19262C),
        darkBackground = Color(0xFF0E1315),
        darkSurface = Color(0xFF151C20),
        darkSurfaceVariant = Color(0xFF1F2A30),
        darkOutline = Color(0xFF303F47)
    )
)

fun specForPalette(palette: AccentPalette): AccentPaletteSpec =
    AccentPaletteSpecs.firstOrNull { it.palette == palette } ?: AccentPaletteSpecs.first()

private fun buildLightColorScheme(spec: AccentPaletteSpec): ColorScheme = lightColorScheme(
    primary = spec.lightPrimary,
    onPrimary = PureWhite,
    primaryContainer = spec.lightContainer,
    onPrimaryContainer = spec.lightPrimary,
    secondary = spec.lightSecondary,
    onSecondary = SoftLinen,
    secondaryContainer = spec.lightContainer.copy(alpha = 0.85f),
    onSecondaryContainer = spec.lightPrimaryDarker,
    tertiary = spec.lightGoldAccent,
    onTertiary = PrimaryText,
    tertiaryContainer = ChampagneGoldSoft,
    onTertiaryContainer = Color(0xFF3E2E0C),
    background = WarmIvory,
    onBackground = PrimaryText,
    surface = SoftLinen,
    onSurface = PrimaryText,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = SecondaryText,
    surfaceContainerLowest = SoftLinen,
    surfaceContainerLow = Color(0xFFE7E4D8),
    surfaceContainer = Color(0xFFE0DDD0),
    surfaceContainerHigh = Color(0xFFD6D2C3),
    outline = OutlineSubtle,
    error = ExpenseCoral,
    onError = SoftLinen,
    errorContainer = ExpenseBgLight,
    onErrorContainer = ExpenseCoral
)

private fun buildDarkColorScheme(spec: AccentPaletteSpec): ColorScheme = darkColorScheme(
    primary = spec.darkPrimary,
    onPrimary = spec.darkHeroEnd,
    primaryContainer = spec.darkContainer,
    onPrimaryContainer = SoftMint,
    secondary = spec.darkPrimary.copy(alpha = 0.85f),
    onSecondary = spec.darkHeroEnd,
    secondaryContainer = spec.darkSurfaceVariant,
    onSecondaryContainer = DarkOnSurface,
    tertiary = spec.lightGoldAccent,
    onTertiary = Color(0xFF2A1E04),
    tertiaryContainer = Color(0xFF473510),
    onTertiaryContainer = ChampagneGoldSoft,
    background = spec.darkBackground,
    onBackground = DarkOnSurface,
    surface = spec.darkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = spec.darkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = spec.darkBackground,
    surfaceContainerLow = spec.darkSurface,
    surfaceContainer = spec.darkSurfaceVariant,
    surfaceContainerHigh = spec.darkOutline,
    outline = spec.darkOutline,
    error = DarkExpenseColor,
    onError = Color(0xFF450A0A),
    errorContainer = DarkExpenseBg,
    onErrorContainer = DarkExpenseColor
)

private fun buildLightSemanticColors(spec: AccentPaletteSpec): ArthoSemanticColors = ArthoSemanticColors(
    incomeText = spec.lightPrimary,
    incomeBackground = spec.lightContainer,
    expenseText = ExpenseCoral,
    expenseBackground = ExpenseBgLight,
    warningText = WarningAmber,
    warningBackground = WarningBgLight,
    goldAccent = spec.lightGoldAccent,
    heroStart = spec.lightPrimary,
    heroEnd = spec.lightPrimaryDarker
)

private fun buildDarkSemanticColors(spec: AccentPaletteSpec): ArthoSemanticColors = ArthoSemanticColors(
    incomeText = spec.darkPrimary,
    incomeBackground = spec.darkContainer,
    expenseText = DarkExpenseColor,
    expenseBackground = DarkExpenseBg,
    warningText = spec.lightGoldAccent,
    warningBackground = Color(0xFF33270E),
    goldAccent = spec.lightGoldAccent,
    heroStart = spec.darkHeroStart,
    heroEnd = spec.darkHeroEnd
)

val LocalArthoColors = staticCompositionLocalOf {
    buildLightSemanticColors(AccentPaletteSpecs.first())
}

val ArthoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ArthoTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    accentPalette: AccentPalette = AccentPalette.EMERALD,
    language: ArthoLanguage = ArthoLanguage.EN,
    content: @Composable () -> Unit
) {
    val isDark = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    val spec = specForPalette(accentPalette)
    val colorScheme = if (isDark) buildDarkColorScheme(spec) else buildLightColorScheme(spec)
    val semanticColors = if (isDark) buildDarkSemanticColors(spec) else buildLightSemanticColors(spec)

    CompositionLocalProvider(LocalArthoColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = arthoTypography(language),
            shapes = ArthoShapes,
            content = content
        )
    }
}
