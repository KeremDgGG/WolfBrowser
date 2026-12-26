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
    OLED_NIGHT(
        "oled_night", "OLED Gece", "Siyah ve buz mavisi",
        Color(0xFF000000), Color(0xFF10141A), Color(0xFF5CC8FF)
    ),
    ONE_UI_DYNAMIC(
        "one_ui_dynamic", "One UI Dinamik", "Duvar kagidina uyumlu",
        Color(0xFF121417), Color(0xFF21262D), Color(0xFF8AB4F8)
    ),
    WOLF_SLATE(
        "wolf_slate", "Kurt Grisi", "Fume ve celik mavisi",
        Color(0xFF14171B), Color(0xFF1F242B), Color(0xFF9FB0C3)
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
        fun fromId(id: String?): WolfThemeId =
            entries.firstOrNull { it.id == id } ?: OLED_NIGHT
    }
}

data class WolfVisuals(
    val dockAlpha: Float,
    val borderAlpha: Float,
    val isDark: Boolean,
    val isGlass: Boolean
)

val LocalWolfVisuals = staticCompositionLocalOf {
    WolfVisuals(dockAlpha = 0.96f, borderAlpha = 0.22f, isDark = true, isGlass = false)
}

private fun buildColorScheme(themeId: WolfThemeId, isSystemDark: Boolean): ColorScheme = when (themeId) {
    WolfThemeId.OLED_NIGHT -> darkColorScheme(
        primary = Color(0xFF5CC8FF),
        onPrimary = Color(0xFF04141F),
        background = Color(0xFF000000),
        onBackground = Color(0xFFEAF2F8),
        surface = Color(0xFF0D1117),
        onSurface = Color(0xFFEAF2F8),
        surfaceVariant = Color(0xFF161C24),
        onSurfaceVariant = Color(0xFF93A3B5),
        outline = Color(0xFF2A3441)
    )
    WolfThemeId.WOLF_SLATE -> darkColorScheme(
        primary = Color(0xFF9FB0C3),
        onPrimary = Color(0xFF10161D),
        background = Color(0xFF14171B),
        onBackground = Color(0xFFE4E9EE),
        surface = Color(0xFF1F242B),
        onSurface = Color(0xFFE4E9EE),
        surfaceVariant = Color(0xFF2A313B),
        onSurfaceVariant = Color(0xFF9AA6B4),
        outline = Color(0xFF3E4754)
    )
    WolfThemeId.FROSTED_GLASS -> darkColorScheme(
        primary = Color(0xFF7AD7F0),
        onPrimary = Color(0xFF061B23),
        background = Color(0xFF0B1118),
        onBackground = Color(0xFFF0F7FC),
        surface = Color(0xFF1A2532),
        onSurface = Color(0xFFF0F7FC),
        surfaceVariant = Color(0xFF243447),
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
        surface = Color(0xFF1B1427),
        onSurface = Color(0xFFF2ECFF),
        surfaceVariant = Color(0xFF281E39),
        onSurfaceVariant = Color(0xFFB0A0C9),
        outline = Color(0xFF42325C)
    )
    WolfThemeId.CYBER_NEON -> darkColorScheme(
        primary = Color(0xFF00E5D4),
        onPrimary = Color(0xFF011A18),
        background = Color(0xFF050A0E),
        onBackground = Color(0xFFE0FBF8),
        surface = Color(0xFF0D1A22),
        onSurface = Color(0xFFE0FBF8),
        surfaceVariant = Color(0xFF132834),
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
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()

    val colors = if (themeId == WolfThemeId.ONE_UI_DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        buildColorScheme(themeId, systemDark)
    }

    val visuals = when (themeId) {
        WolfThemeId.FROSTED_GLASS -> WolfVisuals(dockAlpha = 0.72f, borderAlpha = 0.42f, isDark = true, isGlass = true)
        WolfThemeId.DAYLIGHT -> WolfVisuals(dockAlpha = 0.96f, borderAlpha = 0.55f, isDark = false, isGlass = false)
        WolfThemeId.ONE_UI_DYNAMIC -> WolfVisuals(dockAlpha = 0.94f, borderAlpha = 0.28f, isDark = systemDark, isGlass = false)
        else -> WolfVisuals(dockAlpha = 0.95f, borderAlpha = 0.28f, isDark = true, isGlass = false)
    }

    CompositionLocalProvider(LocalWolfVisuals provides visuals) {
        MaterialTheme(
            colorScheme = colors,
            content = content
        )
    }
}