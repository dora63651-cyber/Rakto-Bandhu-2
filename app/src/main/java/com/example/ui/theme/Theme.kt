package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SemanticColors(
    val success: Color,
    val successBg: Color,
    val warning: Color,
    val warningBg: Color,
    val info: Color,
    val infoBg: Color,
    val danger: Color,
    val dangerBg: Color,
    val neutral: Color,
    val neutralBg: Color
)

private val LightSemanticColors = SemanticColors(
    success = AvailableGreen,
    successBg = AvailableGreenBg,
    warning = PendingAmber,
    warningBg = PendingAmberBg,
    info = InfoBlue,
    infoBg = InfoBlueBg,
    danger = EmergencyRed,
    dangerBg = EmergencyRedBg,
    neutral = NeutralGray,
    neutralBg = NeutralGrayBg
)

private val DarkSemanticColors = SemanticColors(
    success = AvailableGreenDark,
    successBg = AvailableGreenBgDark,
    warning = PendingAmberDark,
    warningBg = PendingAmberBgDark,
    info = InfoBlueDark,
    infoBg = InfoBlueBgDark,
    danger = EmergencyRedDark,
    dangerBg = EmergencyRedBgDark,
    neutral = NeutralGrayDark,
    neutralBg = NeutralGrayBgDark
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val RaktBondhuLightColorScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = PureWhite,
    primaryContainer = SoftRedContainer,
    onPrimaryContainer = DeepRedText,
    secondary = CrimsonDeep,
    onSecondary = PureWhite,
    secondaryContainer = SoftRedBorder,
    onSecondaryContainer = DeepRedText,
    tertiary = AvailableGreen,
    onTertiary = PureWhite,
    tertiaryContainer = AvailableGreenBg,
    onTertiaryContainer = AvailableGreen,
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = PureWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = OutlineLight,
    error = EmergencyRed,
    onError = PureWhite,
    errorContainer = EmergencyRedBg,
    onErrorContainer = CrimsonDeep
)

private val RaktBondhuDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DeepRedText,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = SoftRedBorder,
    secondary = CrimsonBright,
    onSecondary = PureWhite,
    secondaryContainer = DarkPrimaryContainer,
    onSecondaryContainer = SoftRedContainer,
    tertiary = AvailableGreenDark,
    onTertiary = AvailableGreenBgDark,
    tertiaryContainer = AvailableGreenBgDark,
    onTertiaryContainer = AvailableGreenDark,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    error = DarkPrimary,
    onError = DeepRedText
)

val RaktBondhuShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RaktBondhuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isBangla: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) RaktBondhuDarkColorScheme else RaktBondhuLightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors
    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildRaktBondhuTypography(isBangla),
            shapes = RaktBondhuShapes,
            content = content
        )
    }
}

