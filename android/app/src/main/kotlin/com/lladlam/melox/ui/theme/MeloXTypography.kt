package com.lladlam.melox.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em

private val MaterialTypography = Typography()

internal val MeloXTypography = Typography(
    displayLarge = MaterialTypography.displayLarge.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.02).em,
    ),
    displayMedium = MaterialTypography.displayMedium.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.02).em,
    ),
    displaySmall = MaterialTypography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
    headlineLarge = MaterialTypography.headlineLarge.copy(fontWeight = FontWeight.SemiBold),
    headlineMedium = MaterialTypography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
    headlineSmall = MaterialTypography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = MaterialTypography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = MaterialTypography.titleMedium.copy(fontWeight = FontWeight.Medium),
    labelLarge = MaterialTypography.labelLarge.copy(fontWeight = FontWeight.Medium),
)
