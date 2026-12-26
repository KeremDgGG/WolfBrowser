package com.wolfbrowser.app.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import com.wolfbrowser.app.data.WolfStrings

data class CustomThemeColors(
    val bgHex: Long = 0xFF0A0F14,
    val surfaceHex: Long = 0xFF141E28,
    val accentHex: Long = 0xFFE63946,
    val textHex: Long = 0xFFF1F5F9,
    val toolbarHex: Long = 0xFF101922,
    val secondaryAccentHex: Long = 0xFFD9B45A,
    val borderHex: Long = 0xFF2D4356,
    val cornerRadiusDp: Int = 18,
    val dockAlphaPercent: Int = 96
)

enum class WolfThemeId(
    val id: String,
    val previewBg: Color,
    val previewSurface: Color,
    val previewAccent: Color
) {
    BOZKURT("bozkurt", Color(0xFF08111A), Color(0xFF122334), Color(0xFF1DC4E8)),
    AY_YILDIZ("ay_yildiz", Color(0xFF1A070A), Color(0xFF2D0D13), Color(0xFFE30A17)),
    OLED_NIGHT("oled_night", Color(0xFF000000), Color(0xFF0E1319), Color(0xFF5CC8FF)),
    ONE_UI_DYNAMIC("one_ui_dynamic", Color(0xFF121417), Color(0xFF21262D), Color(0xFF8AB4F8)),
    FROSTED_GLASS("frosted_glass", Color(0xFF0C1219), Color(0xFF1A2633), Color(0xFF7AD7F0)),
    DAYLIGHT("daylight", Color(0xFFF6F4EF), Color(0xFFFFFFFF), Color(0xFF245A8E)),
    MIDNIGHT_PURPLE("midnight_purple", Color(0xFF0D0A14), Color(0xFF1B1427), Color(0xFFB388FF)),
    CYBER_NEON("cyber_neon", Color(0xFF050A0E), Color(0xFF0D1A22), Color(0xFF00E5D4)),
    CUSTOM("custom", Color(0xFF0A0F14), Color(0xFF141E28), Color(0xFFE63946));

    fun title(s: WolfStrings): String = when (this) {
        BOZKURT -> s.themeBozkurtTitle
        AY_YILDIZ -> s.themeAyYildizTitle
        OLED_NIGHT -> s.themeOledTitle
        ONE_UI_DYNAMIC -> s.themeDynamicTitle
        FROSTED_GLASS -> s.themeGlassTitle
        DAYLIGHT -> s.themeDaylightTitle
        MIDNIGHT_PURPLE -> s.themePurpleTitle
        CYBER_NEON -> s.themeCyberTitle
        CUSTOM -> s.themeCustomTitle
    }

    fun subtitle(s: WolfStrings): String = when (this) {
        BOZKURT -> s.themeBozkurtDesc
        AY_YILDIZ -> s.themeAyYildizDesc
        OLED_NIGHT -> s.themeOledDesc
        ONE_UI_DYNAMIC -> s.themeDynamicDesc
        FROSTED_GLASS -> s.themeGlassDesc
        DAYLIGHT -> s.themeDaylightDesc
        MIDNIGHT_PURPLE -> s.themePurpleDesc
        CYBER_NEON -> s.themeCyberDesc
        CUSTOM -> s.themeCustomDesc
    }

    companion object {
        fun fromId(id: String?): WolfThemeId = when (id) {
            "wolf_slate", "bozkurt" -> BOZKURT
            else -> entries.firstOrNull { it.id == id } ?: BOZKURT
        }
    }
}

data class WolfVisuals(
    val dockAlpha: Float,
    val borderAlpha: Float,
    val isDark: Boolean,
    val isGlass: Boolean,
    val isBozkurt: Boolean,
    val isAyYildiz: Boolean,
    val isPrivate: Boolean,
    val goldAccent: Color = Color(0xFFD9B45A),
    val crimsonAccent: Color = Color(0xFFE30A17),
    val cornerRadiusDp: Int = 18,
    val toolbarColor: Color? = null,
    val borderColor: Color? = null,
    val secondaryAccent: Color? = null
)

val LocalWolfVisuals = staticCompositionLocalOf {
    WolfVisuals(
        dockAlpha = 1f,
        borderAlpha = 0.35f,
        isDark = true,
        isGlass = false,
        isBozkurt = true,
        isAyYildiz = false,
        isPrivate = false
    )
}

private fun privateColorScheme(): ColorScheme = darkColorScheme(
    primary = Color(0xFFC084FC),
    onPrimary = Color(0xFF1E0B33),
    secondary = Color(0xFFA78BFA),
    background = Color(0xFF0C0714),
    onBackground = Color(0xFFF3EBFF),
    surface = Color(0xFF160E24),
    onSurface = Color(0xFFF3EBFF),
    surfaceVariant = Color(0xFF241738),
    onSurfaceVariant = Color(0xFFB8A3D6),
    outline = Color(0xFF47306B)
)

private fun buildCustomColorScheme(custom: CustomThemeColors): ColorScheme {
    val bg = Color(custom.bgHex)
    val surface = Color(custom.surfaceHex)
    val accent = Color(custom.accentHex)
    val secondary = Color(custom.secondaryAccentHex)
    val border = Color(custom.borderHex)
    val text = Color(custom.textHex)
    val isDark = bg.luminance() < 0.45f
    val onAccent = if (accent.luminance() > 0.5f) Color(0xFF0B0E12) else Color.White
    val onSecondary = if (secondary.luminance() > 0.5f) Color(0xFF0B0E12) else Color.White
    val surfaceVar = if (isDark) surface.copy(alpha = 0.92f) else Color(0xFFEBE8E2)
    return if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = secondary,
            onSecondary = onSecondary,
            tertiary = secondary,
            background = bg,
            onBackground = text,
            surface = surface,
            onSurface = text,
            surfaceVariant = surfaceVar,
            onSurfaceVariant = text.copy(alpha = 0.72f),
            outline = border
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = secondary,
            onSecondary = onSecondary,
            tertiary = secondary,
            background = bg,
            onBackground = text,
            surface = surface,
            onSurface = text,
            surfaceVariant = surfaceVar,
            onSurfaceVariant = text.copy(alpha = 0.70f),
            outline = border
        )
    }
}

private fun buildColorScheme(
    themeId: WolfThemeId,
    isSystemDark: Boolean,
    custom: CustomThemeColors
): ColorScheme = when (themeId) {
    WolfThemeId.BOZKURT -> darkColorScheme(
        primary = Color(0xFF1DC4E8),
        onPrimary = Color(0xFF031721),
        secondary = Color(0xFFE63946),
        tertiary = Color(0xFFD9B45A),
        background = Color(0xFF071019),
        onBackground = Color(0xFFEDF6FC),
        surface = Color(0xFF0E1B28),
        onSurface = Color(0xFFEDF6FC),
        surfaceVariant = Color(0xFF182636),
        onSurfaceVariant = Color(0xFF9FB8CE),
        outline = Color(0xFF6B2D38)
    )
    WolfThemeId.AY_YILDIZ -> darkColorScheme(
        primary = Color(0xFFE30A17),
        onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFFF8F9FA),
        tertiary = Color(0xFFD9B45A),
        background = Color(0xFF160609),
        onBackground = Color(0xFFFFF5F6),
        surface = Color(0xFF240B10),
        onSurface = Color(0xFFFFF5F6),
        surfaceVariant = Color(0xFF341118),
        onSurfaceVariant = Color(0xFFE2B8BF),
        outline = Color(0xFF8C1D28)
    )
    WolfThemeId.OLED_NIGHT -> darkColorScheme(
        primary = Color(0xFF5CC8FF),
        onPrimary = Color(0xFF04141F),
        background = Color(0xFF000000),
        onBackground = Color(0xFFEAF2F8),
        surface = Color(0xFF0B0F14),
        onSurface = Color(0xFFEAF2F8),
        surfaceVariant = Color(0xFF151C24),
        onSurfaceVariant = Color(0xFF93A3B5),
        outline = Color(0xFF2A3441)
    )
    WolfThemeId.FROSTED_GLASS -> darkColorScheme(
        primary = Color(0xFF7AD7F0),
        onPrimary = Color(0xFF061B23),
        background = Color(0xFF0B1118),
        onBackground = Color(0xFFF0F7FC),
        surface = Color(0xFF17222E),
        onSurface = Color(0xFFF0F7FC),
        surfaceVariant = Color(0xFF223244),
        onSurfaceVariant = Color(0xFFA7BACB),
        outline = Color(0xFF53728F)
    )
    WolfThemeId.DAYLIGHT -> lightColorScheme(
        primary = Color(0xFF245A8E),
        onPrimary = Color(0xFFFFFFFF),
        background = Color(0xFFF6F4EF),
        onBackground = Color(0xFF1B1D20),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF1B1D20),
        surfaceVariant = Color(0xFFEAE6DD),
        onSurfaceVariant = Color(0xFF5D6168),
        outline = Color(0xFFD0CAC0)
    )
    WolfThemeId.MIDNIGHT_PURPLE -> darkColorScheme(
        primary = Color(0xFFB388FF),
        onPrimary = Color(0xFF1A0D30),
        background = Color(0xFF0D0A14),
        onBackground = Color(0xFFF2ECFF),
        surface = Color(0xFF171122),
        onSurface = Color(0xFFF2ECFF),
        surfaceVariant = Color(0xFF261C36),
        onSurfaceVariant = Color(0xFFB0A0C9),
        outline = Color(0xFF42325C)
    )
    WolfThemeId.CYBER_NEON -> darkColorScheme(
        primary = Color(0xFF00E5D4),
        onPrimary = Color(0xFF011A18),
        background = Color(0xFF050A0E),
        onBackground = Color(0xFFE0FBF8),
        surface = Color(0xFF0C171E),
        onSurface = Color(0xFFE0FBF8),
        surfaceVariant = Color(0xFF132631),
        onSurfaceVariant = Color(0xFF7CB8B5),
        outline = Color(0xFF1D4F54)
    )
    WolfThemeId.CUSTOM -> buildCustomColorScheme(custom)
    WolfThemeId.ONE_UI_DYNAMIC -> if (isSystemDark) {
        buildColorScheme(WolfThemeId.OLED_NIGHT, true, custom)
    } else {
        buildColorScheme(WolfThemeId.DAYLIGHT, false, custom)
    }
}

@Composable
fun WolfTheme(
    themeId: WolfThemeId,
    isPrivateMode: Boolean = false,
    customColors: CustomThemeColors = CustomThemeColors(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()

    val colors = when {
        isPrivateMode -> privateColorScheme()
        themeId == WolfThemeId.ONE_UI_DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> buildColorScheme(themeId, systemDark, customColors)
    }

    val isDarkResolved = when {
        isPrivateMode -> true
        themeId == WolfThemeId.DAYLIGHT -> false
        themeId == WolfThemeId.ONE_UI_DYNAMIC -> systemDark
        themeId == WolfThemeId.CUSTOM -> Color(customColors.bgHex).luminance() < 0.45f
        else -> true
    }

    val visuals = when {
        isPrivateMode -> WolfVisuals(
            dockAlpha = 1f,
            borderAlpha = 0.55f,
            isDark = true,
            isGlass = false,
            isBozkurt = false,
            isAyYildiz = false,
            isPrivate = true
        )
        themeId == WolfThemeId.FROSTED_GLASS -> WolfVisuals(
            dockAlpha = 0.84f,
            borderAlpha = 0.45f,
            isDark = true,
            isGlass = true,
            isBozkurt = false,
            isAyYildiz = false,
            isPrivate = false
        )
        themeId == WolfThemeId.CUSTOM -> WolfVisuals(
            dockAlpha = customColors.dockAlphaPercent.coerceIn(60, 100) / 100f,
            borderAlpha = 0.65f,
            isDark = isDarkResolved,
            isGlass = customColors.dockAlphaPercent < 95,
            isBozkurt = false,
            isAyYildiz = false,
            isPrivate = false,
            cornerRadiusDp = customColors.cornerRadiusDp.coerceIn(6, 28),
            toolbarColor = Color(customColors.toolbarHex),
            borderColor = Color(customColors.borderHex),
            secondaryAccent = Color(customColors.secondaryAccentHex)
        )
        themeId == WolfThemeId.DAYLIGHT -> WolfVisuals(
            dockAlpha = 1f,
            borderAlpha = 0.55f,
            isDark = false,
            isGlass = false,
            isBozkurt = false,
            isAyYildiz = false,
            isPrivate = false
        )
        themeId == WolfThemeId.AY_YILDIZ -> WolfVisuals(
            dockAlpha = 1f,
            borderAlpha = 0.55f,
            isDark = true,
            isGlass = false,
            isBozkurt = false,
            isAyYildiz = true,
            isPrivate = false
        )
        else -> WolfVisuals(
            dockAlpha = 1f,
            borderAlpha = 0.45f,
            isDark = isDarkResolved,
            isGlass = false,
            isBozkurt = themeId == WolfThemeId.BOZKURT,
            isAyYildiz = false,
            isPrivate = false
        )
    }

    CompositionLocalProvider(LocalWolfVisuals provides visuals) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}
