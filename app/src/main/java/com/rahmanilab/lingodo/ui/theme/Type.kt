package com.rahmanilab.lingodo.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * The type scale. The system font is used on purpose (it covers Latin, Persian/Arabic and CJK, so
 * nothing is bundled). Line heights are generous (≈1.45–1.6×) and the line-height style keeps
 * the extra leading *unclipped*, so tall scripts — Arabic/Persian diacritics, Japanese, Chinese,
 * Korean — are never cut off. Hierarchy comes from weight and size, with no negative tracking
 * (it breaks joined Arabic-script letters).
 */
private val Default = Typography()

private val NoTrim = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

private fun TextStyle.scale(lineHeight: TextUnit, weight: FontWeight? = null) = copy(
    fontWeight = weight ?: fontWeight,
    lineHeight = lineHeight,
    letterSpacing = 0.sp,
    lineHeightStyle = NoTrim
)

val LingoDoTypography = Typography(
    displayLarge = Default.displayLarge.scale(68.sp, FontWeight.Bold),
    displayMedium = Default.displayMedium.scale(56.sp, FontWeight.Bold),
    displaySmall = Default.displaySmall.scale(46.sp, FontWeight.Bold),
    headlineLarge = Default.headlineLarge.scale(44.sp, FontWeight.Bold),
    headlineMedium = Default.headlineMedium.scale(40.sp, FontWeight.Bold),
    headlineSmall = Default.headlineSmall.scale(36.sp, FontWeight.SemiBold),
    titleLarge = Default.titleLarge.scale(32.sp, FontWeight.SemiBold),
    titleMedium = Default.titleMedium.scale(26.sp, FontWeight.SemiBold),
    titleSmall = Default.titleSmall.scale(22.sp, FontWeight.SemiBold),
    bodyLarge = Default.bodyLarge.scale(26.sp),
    bodyMedium = Default.bodyMedium.scale(22.sp),
    bodySmall = Default.bodySmall.scale(18.sp),
    labelLarge = Default.labelLarge.scale(22.sp, FontWeight.SemiBold),
    labelMedium = Default.labelMedium.scale(18.sp, FontWeight.Medium),
    labelSmall = Default.labelSmall.scale(16.sp, FontWeight.Medium)
)
