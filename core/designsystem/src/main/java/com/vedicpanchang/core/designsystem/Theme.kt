package com.vedicpanchang.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalVedicFontScale = staticCompositionLocalOf { 1.0f }
val LocalIsAmoledMode = staticCompositionLocalOf { false }

private val RoyalIvoryColorScheme = lightColorScheme(
    primary = VedicColors.TempleMaroon,
    onPrimary = Color.White,
    primaryContainer = VedicColors.Parchment,
    onPrimaryContainer = VedicColors.TempleMaroon,
    secondary = VedicColors.AntiqueGold,
    onSecondary = VedicColors.DeepCharcoal,
    secondaryContainer = VedicColors.MadhyamBg,
    onSecondaryContainer = VedicColors.DeepCharcoal,
    tertiary = VedicColors.DeepKumkum,
    background = VedicColors.SacredIvory,
    onBackground = VedicColors.DeepCharcoal,
    surface = VedicColors.WarmWhite,
    onSurface = VedicColors.DeepCharcoal,
    surfaceVariant = VedicColors.Parchment,
    onSurfaceVariant = VedicColors.WarmSlate,
    outline = VedicColors.HairlineGold,
    outlineVariant = VedicColors.SubtleDivider,
    error = VedicColors.SavdhaniText,
    onError = Color.White
)

private val BrahmamuhurtaAmoledColorScheme = darkColorScheme(
    primary = VedicColors.AmoledSoftGold,
    onPrimary = VedicColors.AmoledBlack,
    primaryContainer = VedicColors.AmoledObsidian,
    onPrimaryContainer = VedicColors.AmoledSoftGold,
    secondary = VedicColors.AntiqueGold,
    onSecondary = VedicColors.AmoledBlack,
    background = VedicColors.AmoledBlack,
    onBackground = VedicColors.AmoledSoftGold,
    surface = VedicColors.AmoledObsidian,
    onSurface = VedicColors.AmoledSoftGold,
    surfaceVariant = VedicColors.AmoledObsidian,
    onSurfaceVariant = VedicColors.AmoledMutedSand,
    outline = VedicColors.AmoledDarkGoldBorder,
    outlineVariant = VedicColors.AmoledDarkGoldBorder,
    error = VedicColors.SavdhaniText,
    onError = Color.White
)

@Composable
fun VedicPanchangTheme(
    amoledNightMode: Boolean = false,
    fontScaleMultiplier: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val scheme = if (amoledNightMode) BrahmamuhurtaAmoledColorScheme else RoyalIvoryColorScheme
    val typography = buildVedicTypography(fontScaleMultiplier)

    CompositionLocalProvider(
        LocalVedicFontScale provides fontScaleMultiplier,
        LocalIsAmoledMode provides amoledNightMode
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            content = content
        )
    }
}
