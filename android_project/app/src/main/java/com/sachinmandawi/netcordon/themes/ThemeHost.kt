package com.sachinmandawi.netcordon.themes

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) {
    SYSTEM("Auto"),
    LIGHT("Light"),
    DARK("Dark"),
    MATERIAL("Material")
}

data class ThemePalette(
    val isDark: Boolean,
    val bg: Color,
    val wallpaperPattern: Color,
    val bar: Color,
    val surface: Color,
    val surface2: Color,
    val bubble: Color,
    val bubbleDeleted: Color,
    val pillActive: Color,
    val dockBg: Color,
    val line: Color,
    val lineSoft: Color,
    val text: Color,
    val muted: Color,
    val dim: Color,
    val accent: Color,
    val onAccent: Color,
    val mint: Color,
    val coral: Color,
    val amber: Color,
    val cyan: Color,
    val violet: Color
)

data class ResolvedTheme(
    val palette: ThemePalette,
    val scheme: ColorScheme,
    val themeId: String,
    val isDark: Boolean,
    val hasArt: Boolean,
    val displayName: String
)

data class ThemeSelection(
    val mode: ThemeMode = ThemeMode.LIGHT,
    val lightThemeId: String = ThemeCatalog.LIGHT_DEFAULT,
    val darkThemeId: String = ThemeCatalog.DARK_DEFAULT
)

/**
 * Lightweight SharedPreferences persistence for theme mode + selected light/dark theme IDs.
 */
class ThemePreferences(
    context: Context,
    prefsName: String = "netcordon_theme_prefs",
    legacyDarkDefault: Boolean = false
) {
    private val prefs = context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
    private val _selection = MutableStateFlow(read(legacyDarkDefault))
    val selection: StateFlow<ThemeSelection> = _selection.asStateFlow()

    private fun read(legacyDarkDefault: Boolean = false): ThemeSelection {
        val defaultMode = if (legacyDarkDefault) ThemeMode.DARK else ThemeMode.LIGHT
        val rawMode = prefs.getString(KEY_MODE, defaultMode.name) ?: defaultMode.name
        val mode = runCatching { ThemeMode.valueOf(rawMode) }.getOrDefault(defaultMode)
        val lightId = prefs.getString(KEY_LIGHT_ID, null)
            ?.takeIf { ThemeCatalog.find(it)?.dark == false }
            ?: ThemeCatalog.LIGHT_DEFAULT
        val darkId = prefs.getString(KEY_DARK_ID, null)
            ?.takeIf { ThemeCatalog.find(it)?.dark == true }
            ?: ThemeCatalog.DARK_DEFAULT
        return ThemeSelection(mode = mode, lightThemeId = lightId, darkThemeId = darkId)
    }

    fun setMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_MODE, mode.name).apply()
        _selection.value = read()
    }

    fun selectTheme(spec: ThemeSpec) {
        val editor = prefs.edit()
        if (spec.dark) editor.putString(KEY_DARK_ID, spec.id)
        else editor.putString(KEY_LIGHT_ID, spec.id)
        if (_selection.value.mode != ThemeMode.SYSTEM) {
            editor.putString(KEY_MODE, if (spec.dark) ThemeMode.DARK.name else ThemeMode.LIGHT.name)
        }
        editor.apply()
        _selection.value = read()
    }

    fun applyIds(modeName: String?, lightId: String?, darkId: String?) {
        val editor = prefs.edit()
        if (!modeName.isNullOrBlank() && runCatching { ThemeMode.valueOf(modeName) }.isSuccess) {
            editor.putString(KEY_MODE, modeName)
        }
        if (!lightId.isNullOrBlank() && ThemeCatalog.find(lightId)?.dark == false) {
            editor.putString(KEY_LIGHT_ID, lightId)
        }
        if (!darkId.isNullOrBlank() && ThemeCatalog.find(darkId)?.dark == true) {
            editor.putString(KEY_DARK_ID, darkId)
        }
        editor.apply()
        _selection.value = read()
    }

    fun refresh() {
        _selection.value = read()
    }

    companion object {
        const val KEY_MODE = "theme_mode"
        const val KEY_LIGHT_ID = "light_theme_id"
        const val KEY_DARK_ID = "dark_theme_id"
    }
}

private val DefaultDarkSpec = ThemeCatalog.defaultFor(dark = true)

val LocalThemePalette = staticCompositionLocalOf { DefaultDarkSpec.toThemePalette() }
val LocalThemeMeta = staticCompositionLocalOf {
    ResolvedTheme(
        palette = DefaultDarkSpec.toThemePalette(),
        scheme = DefaultDarkSpec.toColorScheme(),
        themeId = DefaultDarkSpec.id,
        isDark = true,
        hasArt = false,
        displayName = DefaultDarkSpec.name
    )
}

val AppThemePalette: ThemePalette
    @Composable
    @ReadOnlyComposable
    get() = LocalThemePalette.current

val AppThemeMeta: ResolvedTheme
    @Composable
    @ReadOnlyComposable
    get() = LocalThemeMeta.current

@Composable
fun resolveAppTheme(
    themeMode: ThemeMode,
    lightThemeId: String,
    darkThemeId: String,
    isAmoled: Boolean = false
): ResolvedTheme {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current

    if (themeMode == ThemeMode.MATERIAL && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val rawScheme = if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        val scheme = if (systemDark && isAmoled) {
            rawScheme.copy(
                background = Color.Black,
                surface = Color(0xFF080A09),
                surfaceContainer = Color(0xFF0E1110),
                surfaceContainerLow = Color(0xFF060807)
            )
        } else {
            rawScheme
        }
        val palette = ThemePalette(
            isDark = systemDark,
            bg = scheme.background,
            wallpaperPattern = scheme.surfaceContainerHighest.copy(alpha = 0.45f),
            bar = scheme.background,
            surface = scheme.surfaceContainerLow,
            surface2 = scheme.surfaceContainerHigh,
            bubble = scheme.surfaceContainerHigh,
            bubbleDeleted = scheme.errorContainer.copy(alpha = if (systemDark) 0.42f else 0.7f),
            pillActive = scheme.primaryContainer,
            dockBg = scheme.surfaceContainer,
            line = scheme.outlineVariant,
            lineSoft = scheme.outlineVariant.copy(alpha = 0.55f),
            text = scheme.onSurface,
            muted = scheme.onSurfaceVariant,
            dim = scheme.onSurfaceVariant.copy(alpha = 0.65f),
            accent = scheme.primary,
            onAccent = scheme.onPrimary,
            mint = scheme.tertiary,
            coral = scheme.error,
            amber = if (systemDark) Color(0xFFFFC145) else Color(0xFFC97B08),
            cyan = scheme.secondary,
            violet = scheme.tertiary
        )
        return ResolvedTheme(
            palette = palette,
            scheme = scheme,
            themeId = "material_dynamic",
            isDark = systemDark,
            hasArt = false,
            displayName = "Material You"
        )
    }

    val effectiveDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM, ThemeMode.MATERIAL -> systemDark
    }
    val spec = ThemeCatalog.resolveFor(
        id = if (effectiveDark) darkThemeId else lightThemeId,
        dark = effectiveDark
    )
    val basePalette = spec.toThemePalette()
    val baseScheme = spec.toColorScheme()
    val applyAmoled = effectiveDark && isAmoled && !spec.hasArt
    val palette = if (applyAmoled) {
        basePalette.copy(
            bg = Color.Black,
            bar = Color.Black,
            dockBg = Color.Black,
            surface = lerp(Color.Black, basePalette.surface, 0.72f),
            surface2 = lerp(Color.Black, basePalette.surface2, 0.78f)
        )
    } else {
        basePalette
    }
    val scheme = if (applyAmoled) {
        baseScheme.copy(
            background = Color.Black,
            surface = Color(0xFF080A09),
            surfaceContainer = palette.surface,
            surfaceContainerLow = Color(0xFF050706)
        )
    } else {
        baseScheme
    }
    return ResolvedTheme(
        palette = palette,
        scheme = scheme,
        themeId = spec.id,
        isDark = spec.dark,
        hasArt = spec.hasArt,
        displayName = spec.name
    )
}

@Composable
fun AppThemeHost(
    themeMode: ThemeMode,
    lightThemeId: String = ThemeCatalog.LIGHT_DEFAULT,
    darkThemeId: String = ThemeCatalog.DARK_DEFAULT,
    isAmoled: Boolean = false,
    content: @Composable () -> Unit
) {
    val resolved = resolveAppTheme(
        themeMode = themeMode,
        lightThemeId = lightThemeId,
        darkThemeId = darkThemeId,
        isAmoled = isAmoled
    )
    CompositionLocalProvider(
        LocalThemePalette provides resolved.palette,
        LocalThemeMeta provides resolved
    ) {
        MaterialTheme(
            colorScheme = resolved.scheme,
            content = content
        )
    }
}
