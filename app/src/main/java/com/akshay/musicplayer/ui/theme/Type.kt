package com.akshay.musicplayer.ui.theme

import android.os.Build
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.R

@OptIn(ExperimentalTextApi::class)
private fun buildRobotoFlexFamily(): FontFamily {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
        return FontFamily.SansSerif
    }
    return FontFamily(
        Font(
            resId = R.font.roboto_flex,
            weight = FontWeight.Normal,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(400),
                FontVariation.width(100f),
                FontVariation.Setting("opsz", 14f)
            )
        ),
        Font(
            resId = R.font.roboto_flex,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(500),
                FontVariation.width(100f),
                FontVariation.Setting("opsz", 14f)
            )
        ),
        Font(
            resId = R.font.roboto_flex,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(600),
                FontVariation.width(102f),
                FontVariation.Setting("opsz", 18f)
            )
        ),
        Font(
            resId = R.font.roboto_flex,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(700),
                FontVariation.width(104f),
                FontVariation.Setting("opsz", 24f)
            )
        ),
        Font(
            resId = R.font.roboto_flex,
            weight = FontWeight.ExtraBold,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(800),
                FontVariation.width(106f),
                FontVariation.Setting("opsz", 32f)
            )
        ),
        Font(
            resId = R.font.roboto_flex,
            weight = FontWeight.Black,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(900),
                FontVariation.width(108f),
                FontVariation.Setting("opsz", 48f)
            )
        )
    )
}

@OptIn(ExperimentalTextApi::class)
private fun buildRobotoFlexItalicFamily(): FontFamily {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
        return FontFamily.SansSerif
    }
    return FontFamily(
        Font(
            resId = R.font.roboto_flex,
            weight = FontWeight.SemiBold,
            style = FontStyle.Italic,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(600),
                FontVariation.width(104f),
                FontVariation.slant(-10f),
                FontVariation.Setting("opsz", 18f)
            )
        ),
        Font(
            resId = R.font.roboto_flex,
            weight = FontWeight.Bold,
            style = FontStyle.Italic,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(700),
                FontVariation.width(106f),
                FontVariation.slant(-10f),
                FontVariation.Setting("opsz", 24f)
            )
        ),
        Font(
            resId = R.font.roboto_flex,
            weight = FontWeight.ExtraBold,
            style = FontStyle.Italic,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(800),
                FontVariation.width(108f),
                FontVariation.slant(-10f),
                FontVariation.Setting("opsz", 32f)
            )
        ),
        Font(
            resId = R.font.roboto_flex,
            weight = FontWeight.Black,
            style = FontStyle.Italic,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(900),
                FontVariation.width(110f),
                FontVariation.slant(-10f),
                FontVariation.Setting("opsz", 48f)
            )
        )
    )
}

val RobotoFlexFamily: FontFamily = buildRobotoFlexFamily()

val RobotoFlexItalicFamily: FontFamily = buildRobotoFlexItalicFamily()

fun tabularTextStyle(style: TextStyle): TextStyle = style.copy(fontFeatureSettings = "tnum")

private fun buildAppTypography(fontFamily: FontFamily): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Black,
        fontSize = 44.sp,
        lineHeight = 50.sp,
        letterSpacing = (-1.0).sp
    ),
    displayMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.75).sp
    ),
    displaySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.35).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.15).sp
    ),
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.15).sp
    ),
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.05.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.15.sp
    ),
    bodySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp
    ),
    labelLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.35.sp
    ),
    labelSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
)

val AppTypography = buildAppTypography(RobotoFlexFamily)

private val SystemTypography = buildAppTypography(FontFamily.SansSerif)
private val SerifTypography = buildAppTypography(FontFamily.Serif)
private val MonoTypography = buildAppTypography(FontFamily.Monospace)

fun appTypographyFor(option: AppFontOption): Typography = when (option) {
    AppFontOption.ROBOTO_FLEX -> AppTypography
    AppFontOption.SYSTEM -> SystemTypography
    AppFontOption.SERIF -> SerifTypography
    AppFontOption.MONO -> MonoTypography
}

fun appFontFamilyFor(option: AppFontOption): FontFamily = when (option) {
    AppFontOption.ROBOTO_FLEX -> RobotoFlexFamily
    AppFontOption.SYSTEM -> FontFamily.SansSerif
    AppFontOption.SERIF -> FontFamily.Serif
    AppFontOption.MONO -> FontFamily.Monospace
}

fun appItalicFontFamilyFor(option: AppFontOption): FontFamily = when (option) {
    AppFontOption.ROBOTO_FLEX -> RobotoFlexItalicFamily
    AppFontOption.SYSTEM -> FontFamily.SansSerif
    AppFontOption.SERIF -> FontFamily.Serif
    AppFontOption.MONO -> FontFamily.Monospace
}

val ActiveAppFontFamily: FontFamily
    @Composable get() = LocalAppFontFamily.current

val ActiveAppItalicFontFamily: FontFamily
    @Composable get() = LocalAppItalicFontFamily.current
