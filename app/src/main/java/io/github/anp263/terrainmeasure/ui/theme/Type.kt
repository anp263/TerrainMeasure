package io.github.anp263.terrainmeasure.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.anp263.terrainmeasure.R

val UbuntuFontFamily = FontFamily(
    Font(R.font.ubuntu_regular, FontWeight.Normal),
    Font(R.font.ubuntu_medium, FontWeight.Medium),
    Font(R.font.ubuntu_bold, FontWeight.Bold),
)

private val base = Typography()

val UbuntuTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = UbuntuFontFamily),
    displayMedium = base.displayMedium.copy(fontFamily = UbuntuFontFamily),
    displaySmall = base.displaySmall.copy(fontFamily = UbuntuFontFamily),
    headlineLarge = base.headlineLarge.copy(fontFamily = UbuntuFontFamily),
    headlineMedium = base.headlineMedium.copy(fontFamily = UbuntuFontFamily),
    headlineSmall = base.headlineSmall.copy(fontFamily = UbuntuFontFamily),
    titleLarge = base.titleLarge.copy(fontFamily = UbuntuFontFamily),
    titleMedium = base.titleMedium.copy(fontFamily = UbuntuFontFamily),
    titleSmall = base.titleSmall.copy(fontFamily = UbuntuFontFamily),
    bodyLarge = base.bodyLarge.copy(fontFamily = UbuntuFontFamily),
    bodyMedium = base.bodyMedium.copy(fontFamily = UbuntuFontFamily),
    bodySmall = base.bodySmall.copy(fontFamily = UbuntuFontFamily),
    labelLarge = base.labelLarge.copy(fontFamily = UbuntuFontFamily),
    labelMedium = base.labelMedium.copy(fontFamily = UbuntuFontFamily),
    labelSmall = base.labelSmall.copy(fontFamily = UbuntuFontFamily),
)