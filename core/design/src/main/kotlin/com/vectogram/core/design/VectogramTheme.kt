package com.vectogram.core.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.vectogram.core.model.AppThemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme

private val VectogramTypography = Typography(
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium),
    titleMedium = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal),
)

@Composable
fun VectogramTheme(
    themeMode: AppThemeMode = AppThemeMode.WHITE,
    content: @Composable () -> Unit,
) {
    val arkColors = colorsForTheme(themeMode)

    val m3Scheme = if (arkColors.isDark) {
        darkColorScheme(
            primary = arkColors.primaryAccent,
            onPrimary = arkColors.onAccent,
            background = arkColors.windowBackground,
            onBackground = arkColors.textPrimary,
            surface = arkColors.surface,
            onSurface = arkColors.textPrimary,
            surfaceVariant = arkColors.surfaceElevated,
            onSurfaceVariant = arkColors.textSecondary,
            outline = arkColors.divider,
            error = arkColors.danger,
        )
    } else {
        lightColorScheme(
            primary = arkColors.primaryAccent,
            onPrimary = arkColors.onAccent,
            background = arkColors.windowBackground,
            onBackground = arkColors.textPrimary,
            surface = arkColors.surface,
            onSurface = arkColors.textPrimary,
            surfaceVariant = arkColors.surfaceElevated,
            onSurfaceVariant = arkColors.textSecondary,
            outline = arkColors.divider,
            error = arkColors.danger,
        )
    }

    val miuixScheme = if (arkColors.isDark) {
        miuixDarkColorScheme(
            primary = arkColors.primaryAccent,
            onPrimary = arkColors.onAccent,
            background = arkColors.windowBackground,
            onBackground = arkColors.textPrimary,
            surface = arkColors.surfaceElevated,
            onSurface = arkColors.textPrimary,
        )
    } else {
        miuixLightColorScheme(
            primary = arkColors.primaryAccent,
            onPrimary = arkColors.onAccent,
            background = arkColors.windowBackground,
            onBackground = arkColors.textPrimary,
            surface = arkColors.surface,
            onSurface = arkColors.textPrimary,
        )
    }

    CompositionLocalProvider(LocalVectogramColors provides arkColors) {
        MiuixTheme(colors = miuixScheme) {
            MaterialTheme(
                colorScheme = m3Scheme,
                typography = VectogramTypography,
                content = content,
            )
        }
    }
}

object VectogramTheme {
    val colors: VectogramColors
        @Composable get() = LocalVectogramColors.current
}
