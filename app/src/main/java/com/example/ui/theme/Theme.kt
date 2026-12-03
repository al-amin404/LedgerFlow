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
data class FinanceSemanticColors(
    val income: Color,
    val expense: Color,
    val transfer: Color,
    val transferBg: Color,
    val warning: Color,
    val savings: Color,
    val loan: Color,
    val heroCard: Color,
    val navPill: Color,
    val cardElevated: Color,
    val cardBorder: Color
)

val LocalFinanceColors = staticCompositionLocalOf {
    FinanceSemanticColors(
        income = IncomeGreenLight,
        expense = ExpenseRoseLight,
        transfer = TransferBlueLight,
        transferBg = TransferBlueBgLight,
        warning = WarningAmberLight,
        savings = SavingsCyanLight,
        loan = LoanIndigoLight,
        heroCard = HeroDarkLightMode,
        navPill = NavPillLightMode,
        cardElevated = SurfaceElevatedLight,
        cardBorder = OutlineVariantLight
    )
}

private val LightColorScheme = lightColorScheme(
    primary = CoralPrimaryLight,
    onPrimary = OnCoralLight,
    primaryContainer = CoralContainerLight,
    onPrimaryContainer = OnCoralContainerLight,
    secondary = PineSecondaryLight,
    onSecondary = OnPineSecondaryLight,
    secondaryContainer = PineContainerLight,
    onSecondaryContainer = OnPineContainerLight,
    tertiary = TransferBlueLight,
    onTertiary = Color.White,
    tertiaryContainer = TransferBlueBgLight,
    onTertiaryContainer = Color(0xFF1E3A8A),
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = CoralPrimaryDark,
    onPrimary = OnCoralDark,
    primaryContainer = CoralContainerDark,
    onPrimaryContainer = OnCoralContainerDark,
    secondary = PineSecondaryDark,
    onSecondary = OnPineSecondaryDark,
    secondaryContainer = PineContainerDark,
    onSecondaryContainer = OnPineContainerDark,
    tertiary = TransferBlueDark,
    onTertiary = Color(0xFF0A192F),
    tertiaryContainer = TransferBlueBgDark,
    onTertiaryContainer = Color(0xFFBFDBFE),
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

val LedgerFlowShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LedgerFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) {
        FinanceSemanticColors(
            income = IncomeGreenDark,
            expense = ExpenseRoseDark,
            transfer = TransferBlueDark,
            transferBg = TransferBlueBgDark,
            warning = WarningAmberDark,
            savings = SavingsCyanDark,
            loan = LoanIndigoDark,
            heroCard = HeroDarkDarkMode,
            navPill = NavPillDarkMode,
            cardElevated = SurfaceElevatedDark,
            cardBorder = OutlineVariantDark
        )
    } else {
        FinanceSemanticColors(
            income = IncomeGreenLight,
            expense = ExpenseRoseLight,
            transfer = TransferBlueLight,
            transferBg = TransferBlueBgLight,
            warning = WarningAmberLight,
            savings = SavingsCyanLight,
            loan = LoanIndigoLight,
            heroCard = HeroDarkLightMode,
            navPill = NavPillLightMode,
            cardElevated = SurfaceElevatedLight,
            cardBorder = OutlineVariantLight
        )
    }

    CompositionLocalProvider(LocalFinanceColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LedgerFlowTypography,
            shapes = LedgerFlowShapes,
            content = content
        )
    }
}
