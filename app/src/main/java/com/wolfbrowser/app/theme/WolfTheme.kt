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
import androidx.compose.ui.platform.LocalContext

enum class WolfThemeId(
    val id: String,
    val title: String,
    val subtitle: String,
    val previewBg: Color,
    val previewSurface: Color,
    val previewAccent: Color
) {
    BOZKURT(
        "bozkurt", "Bozkurt", "Bozkir grisi ve gok turkuaz",
        Color(0xFF0A1016), Color(0xFF13202B), Color(0xFF2FC3E3)
    ),
    OLED_NIGHT(
        "oled_night", "OLED Gece", "Tam siyah ve buz mavisi",
        Color(0xFF000000), Color(0xFF0E1319), Color(0xFF5CC8FF)
    ),
    ONE_UI_DYNAMIC(
        "one_ui_dynamic", "One UI Dinamik", "Duvar kagidina uyumlu",
        Color(0xFF121417), Color(0xFF21262D), Color(0xFF8AB4F8)
    ),
    FROSTED_GLASS(
        "frosted_glass", "Buzlu Cam", "Yari saydam modern yuzey",
        Color(0xFF0C1219), Color(0xFF1A2633), Color(0xFF7AD7F0)
    ),
    DAYLIGHT(
        "daylight", "Gunduz Sadelik", "Sicak kirik beyaz tema",
        Color(0xFFF6F4EF), Color(0xFFFFFFFF), Color(0xFF245A8E)
    ),
    MIDNIGHT_PURPLE(
        "midnight_purple", "Gece Moru", "Koyu zemin ve mor vurgu",
        Color(0xFF0D0A14), Color(0xFF1B1427), Color(0xFFB388FF)
    ),
    CYBER_NEON(
        "cyber_neon", "Siber Neon", "Petrol ve camgobegi",
        Color(0xFF050A0E), Color(0xFF0D1A22), Color(0xFF00E5D4)
    );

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
    val isPrivate: Boolean
)

val LocalWolfVisuals = staticCompositionLocalOf {
    WolfVisuals(
        dockAlpha = 1f,
        borderAlpha = 0.3f,
        isDark = true,
        isGlass = false,
        isBozkurt = true,
        isPrivate = false
    )
}

private fun privateColorScheme(): ColorScheme = darkColorScheme(
    primary = Color(0xFFC084FC),
    onPrimary = Color(0xFF1E0B33),
    background = Color(0xFF0C0714),
    onBackground = Color(0xFFF3EBFF),
    surface = Color(0xFF160E24),
    onSurface = Color(0xFFF3EBFF),
    surfaceVariant = Color(0xFF241738),
    onSurfaceVariant = Color(0xFFB8A3D6),
    outline = Color(0xFF47306B)
)

private fun buildColorScheme(themeId: WolfThemeId, isSystemDark: Boolean): ColorScheme = when (themeId) {
    WolfThemeId.BOZKURT -> darkColorScheme(
        primary = Color(0xFF2FC3E3),
        onPrimary = Color(0xFF04171F),
        secondary = Color(0xFFA8BAC9),
        background = Color(0xFF0A1016),
        onBackground = Color(0xFFEAF3F8),
        surface = Color(0xFF111B24),
        onSurface = Color(0xFFEAF3F8),
        surfaceVariant = Color(0xFF1A2835),
        onSurfaceVariant = Color(0xFF9BB0C2),
        outline = Color(0xFF2D4356)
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
    WolfThemeId.ONE_UI_DYNAMIC -> if (isSystemDark) {
        buildColorScheme(WolfThemeId.OLED_NIGHT, true)
    } else {
        buildColorScheme(WolfThemeId.DAYLIGHT, false)
    }
}

@Composable
fun WolfTheme(
    themeId: WolfThemeId,
    isPrivateMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()

    val colors = when {
        isPrivateMode -> privateColorScheme()
        themeId == WolfThemeId.ONE_UI_DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> buildColorScheme(themeId, systemDark)
    }

    val visuals = when {
        isPrivateMode -> WolfVisuals(
            dockAlpha = 1f,
            borderAlpha = 0.55f,
            isDark = true,
            isGlass = false,
            isBozkurt = false,
            isPrivate = true
        )
        themeId == WolfThemeId.FROSTED_GLASS -> WolfVisuals(
            dockAlpha = 0.86f,
            borderAlpha = 0.45f,
            isDark = true,
            isGlass = true,
            isBozkurt = false,
            isPrivate = false
        )
        themeId == WolfThemeId.DAYLIGHT -> WolfVisuals(
            dockAlpha = 1f,
            borderAlpha = 0.55f,
            isDark = false,
            isGlass = false,
            isBozkurt = false,
            isPrivate = false
        )
        themeId == WolfThemeId.ONE_UI_DYNAMIC -> WolfVisuals(
            dockAlpha = 1f,
            borderAlpha = 0.30f,
            isDark = systemDark,
            isGlass = false,
            isBozkurt = false,
            isPrivate = false
        )
        else -> WolfVisuals(
            dockAlpha = 1f,
            borderAlpha = 0.38f,
            isDark = true,
            isGlass = false,
            isBozkurt = themeId == WolfThemeId.BOZKURT,
            isPrivate = false
        )
    }

    CompositionLocalProvider(LocalWolfVisuals provides visuals) {
        MaterialTheme(
            colorScheme = colors,
            content = content
        )
    }
}