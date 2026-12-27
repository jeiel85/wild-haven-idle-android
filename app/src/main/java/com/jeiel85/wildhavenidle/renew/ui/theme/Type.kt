package com.jeiel85.wildhavenidle.renew.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private fun style(size: Int, line: Int, weight: FontWeight) =
    TextStyle(fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, fontFeatureSettings = "tnum")

val HavenTypography = Typography(
    displaySmall = style(32, 38, FontWeight.ExtraBold),
    headlineSmall = style(22, 28, FontWeight.ExtraBold),
    titleLarge = style(19, 25, FontWeight.Bold),
    titleMedium = style(16, 21, FontWeight.Bold),
    bodyLarge = style(15, 22, FontWeight.Normal),
    bodyMedium = style(14, 20, FontWeight.Normal),
    labelLarge = style(14, 18, FontWeight.Bold),
    labelMedium = style(12, 16, FontWeight.SemiBold),
    labelSmall = style(11, 14, FontWeight.SemiBold),
)
