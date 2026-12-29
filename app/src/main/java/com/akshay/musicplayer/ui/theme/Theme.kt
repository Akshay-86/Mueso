package com.akshay.musicplayer.ui.theme

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.materialkolor.ktx.animateColorScheme
import com.materialkolor.rememberDynamicColorScheme

@Composable
fun MusicPlayerTheme(
    themeMode: String = "dark",
    usePureBlack: Boolean = false,
    accentColorId: String = "sunset_orange",
    fontScaleOption: String = "standard",
    cornerRadiusOption: String = "rounded",
    lyricsFontSizeOption: String = "standard",
    paletteStyle: String = "expressive",
    colorSourceMode: String = "album_art",
    dynamicSeedColor: Color? = null,
    appFontOption: String = "roboto_flex",
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemInDark = isSystemInDarkTheme()
    val mode = ThemeMode.fromId(themeMode)
    val isDark = when (mode) {
        ThemeMode.SYSTEM -> systemInDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val styleEnum = ExpressivePaletteStyle.fromId(paletteStyle)
    val sourceMode = ColorSourceMode.fromId(colorSourceMode)
    val fontEnum = AppFontOption.fromId(appFontOption)
    val typography = remember(fontEnum) { appTypographyFor(fontEnum) }
    val palette = ThemePresets.getPalette(accentColorId)
    val isPureBlackActive = isDark && usePureBlack

    val seedColor = when (sourceMode) {
        ColorSourceMode.ALBUM_ART -> dynamicSeedColor ?: palette.primary
        ColorSourceMode.DYNAMIC_WALLPAPER -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (isDark) dynamicDarkColorScheme(context).primary else dynamicLightColorScheme(context).primary
            } else {
                palette.primary
            }
        }
        ColorSourceMode.PRESET -> palette.primary
    }

    val rawColorScheme = rememberDynamicColorScheme(
        seedColor = seedColor,
        isDark = isDark,
        isAmoled = isPureBlackActive,
        style = styleEnum.toKolorStyle()
    )

    val colorScheme = if (reduceMotion) {
        rawColorScheme
    } else {
        animateColorScheme(
            colorScheme = rawColorScheme,
            animationSpec = { spring(stiffness = Spring.StiffnessMediumLow) }
        )
    }

    val accentGradient = remember(colorScheme.primary, colorScheme.tertiary) {
        Brush.horizontalGradient(listOf(colorScheme.primary, colorScheme.tertiary))
    }

    val currentDensity = LocalDensity.current
    val fontScaleFactor = FontScaleOption.fromId(fontScaleOption).scale
    val clampedSystemScale = currentDensity.fontScale.coerceIn(0.85f, 1.35f)
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = clampedSystemScale * fontScaleFactor
    )

    val cornerRadius = CornerRadiusOption.fromId(cornerRadiusOption)
    val lyricsFontSize = LyricsFontSizeOption.fromId(lyricsFontSizeOption)

    val appShapes = remember(cornerRadius) {
        when (cornerRadius) {
            CornerRadiusOption.ROUNDED -> Shapes(
                extraSmall = RoundedCornerShape(8.dp),
                small = RoundedCornerShape(12.dp),
                medium = RoundedCornerShape(16.dp),
                large = RoundedCornerShape(22.dp),
                extraLarge = RoundedCornerShape(28.dp)
            )
            CornerRadiusOption.SQUIRCLE -> Shapes(
                extraSmall = RoundedCornerShape(6.dp),
                small = RoundedCornerShape(8.dp),
                medium = RoundedCornerShape(10.dp),
                large = RoundedCornerShape(14.dp),
                extraLarge = RoundedCornerShape(18.dp)
            )
            CornerRadiusOption.SHARP -> Shapes(
                extraSmall = RoundedCornerShape(2.dp),
                small = RoundedCornerShape(4.dp),
                medium = RoundedCornerShape(4.dp),
                large = RoundedCornerShape(6.dp),
                extraLarge = RoundedCornerShape(8.dp)
            )
        }
    }

    CompositionLocalProvider(
        LocalAccentColor provides colorScheme.primary,
        LocalAccentGradient provides accentGradient,
        LocalIsPureBlack provides isPureBlackActive,
        LocalCornerRadius provides cornerRadius,
        LocalLyricsFontSize provides lyricsFontSize,
        LocalExpressivePaletteStyle provides styleEnum,
        LocalColorSourceMode provides sourceMode,
        LocalDynamicSeedColor provides dynamicSeedColor,
        LocalReduceMotion provides reduceMotion,
        LocalAppFontOption provides fontEnum,
        LocalAppFontFamily provides appFontFamilyFor(fontEnum),
        LocalAppItalicFontFamily provides appItalicFontFamilyFor(fontEnum),
        LocalDensity provides scaledDensity
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = if (reduceMotion) MotionScheme.standard() else MotionScheme.expressive(),
            shapes = appShapes,
            typography = typography,
            content = content
        )
    }
}

@Composable
fun MusicPlayerTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MusicPlayerTheme(
        themeMode = if (darkTheme) "dark" else "light",
        content = content
    )
}
