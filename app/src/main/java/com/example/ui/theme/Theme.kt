package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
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

private val LightSemanticColors = ArthoSemanticColors(
    incomeText = IncomeEmerald,
    incomeBackground = IncomeBgLight,
    expenseText = ExpenseCoral,
    expenseBackground = ExpenseBgLight,
    warningText = WarningAmber,
    warningBackground = WarningBgLight,
    goldAccent = ChampagneGold,
    heroStart = DeepEmerald,
    heroEnd = DeepEmeraldDarker
)

private val DarkSemanticColors = ArthoSemanticColors(
    incomeText = DarkIncomeColor,
    incomeBackground = DarkIncomeBg,
    expenseText = DarkExpenseColor,
    expenseBackground = DarkExpenseBg,
    warningText = ChampagneGold,
    warningBackground = Color(0xFF33270E),
    goldAccent = ChampagneGold,
    heroStart = Color(0xFF174A3B),
    heroEnd = Color(0xFF0E2F25)
)

val LocalArthoColors = staticCompositionLocalOf { LightSemanticColors }

private val ArthoLightColorScheme = lightColorScheme(
    primary = DeepEmerald,
    onPrimary = PureWhite,
    primaryContainer = SoftMint,
    onPrimaryContainer = DeepEmerald,
    secondary = Color(0xFF2E5C4E),
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFD6EAE0),
    onSecondaryContainer = DeepEmeraldDarker,
    tertiary = ChampagneGold,
    onTertiary = PrimaryText,
    tertiaryContainer = ChampagneGoldSoft,
    onTertiaryContainer = Color(0xFF3E2E0C),
    background = WarmIvory,
    onBackground = PrimaryText,
    surface = PureWhite,
    onSurface = PrimaryText,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = SecondaryText,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Color(0xFFF3F1EA),
    surfaceContainer = Color(0xFFECEAE0),
    surfaceContainerHigh = Color(0xFFE5E2D7),
    outline = OutlineSubtle,
    error = ExpenseCoral,
    onError = PureWhite,
    errorContainer = ExpenseBgLight,
    onErrorContainer = ExpenseCoral
)

private val ArthoDarkColorScheme = darkColorScheme(
    primary = MintAccent,
    onPrimary = DeepEmeraldDarker,
    primaryContainer = Color(0xFF184839),
    onPrimaryContainer = SoftMint,
    secondary = Color(0xFF9ACBB5),
    onSecondary = DeepEmeraldDarker,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = SoftMint,
    tertiary = ChampagneGold,
    onTertiary = Color(0xFF2A1E04),
    tertiaryContainer = Color(0xFF473510),
    onTertiaryContainer = ChampagneGoldSoft,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF0A120F),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = Color(0xFF243A32),
    outline = DarkOutline,
    error = DarkExpenseColor,
    onError = Color(0xFF450A0A),
    errorContainer = DarkExpenseBg,
    onErrorContainer = DarkExpenseColor
)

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
    language: ArthoLanguage = ArthoLanguage.EN,
    content: @Composable () -> Unit
) {
    val isDark = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    val colorScheme = if (isDark) ArthoDarkColorScheme else ArthoLightColorScheme
    val semanticColors = if (isDark) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalArthoColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = arthoTypography(language),
            shapes = ArthoShapes,
            content = content
        )
    }
}
