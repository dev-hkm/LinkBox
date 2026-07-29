package com.hkm.linkbox.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.hkm.linkbox.ui.foundation.LinkBoxMotion
import com.hkm.linkbox.ui.foundation.LocalLinkBoxMotion

// ═══════════════════════════════════════════════════════
//  LinkBox Premium Color System — Dark-first
// ═══════════════════════════════════════════════════════

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Color(0xFF002F5C),
    primaryContainer = Color(0xFF004680),
    onPrimaryContainer = Color(0xFFD3E3FF),
    secondary = Color(0xFFB8C4DA),
    onSecondary = Color(0xFF223140),
    secondaryContainer = Color(0xFF384858),
    onSecondaryContainer = Color(0xFFD6E3F8),
    tertiary = Color(0xFFD0BCE4),
    onTertiary = Color(0xFF382848),
    tertiaryContainer = Color(0xFF503F5D),
    onTertiaryContainer = Color(0xFFF1DAFF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF101214),
    onBackground = Color(0xFFE3E3E7),
    surface = Color(0xFF16191C),
    onSurface = Color(0xFFE3E3E7),
    surfaceVariant = Color(0xFF40474F),
    onSurfaceVariant = Color(0xFFC0C7CF),
    surfaceContainer = Color(0xFF1E2124),
    surfaceContainerHigh = Color(0xFF262A2E),
    surfaceContainerHighest = Color(0xFF2E3337),
    outline = Color(0xFF8B929A),
    outlineVariant = Color(0xFF40474F),
    inverseSurface = Color(0xFFE3E3E7),
    inverseOnSurface = Color(0xFF101214),
    inversePrimary = Color(0xFF0061A4),
    surfaceTint = Color(0xFF8AB4F8),
    scrim = Color(0xFF000000)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0061A4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E3FF),
    onPrimaryContainer = Color(0xFF001D36),
    secondary = Color(0xFF535F70),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6E3F8),
    onSecondaryContainer = Color(0xFF101C2B),
    tertiary = Color(0xFF6B5778),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF1DAFF),
    onTertiaryContainer = Color(0xFF251431),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFDFCFF),
    onBackground = Color(0xFF1A1C1E),
    surface = Color(0xFFFDFCFF),
    onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFDFE2EB),
    onSurfaceVariant = Color(0xFF43474E),
    surfaceContainer = Color(0xFFF1F3F8),
    surfaceContainerHigh = Color(0xFFEBEEF3),
    surfaceContainerHighest = Color(0xFFE5E9EE),
    outline = Color(0xFF73777F),
    outlineVariant = Color(0xFFC3C6CF),
    inverseSurface = Color(0xFF2F3033),
    inverseOnSurface = Color(0xFFF1F0F4),
    inversePrimary = Color(0xFF8AB4F8),
    surfaceTint = Color(0xFF0061A4),
    scrim = Color(0xFF000000)
)

@Composable
fun LinkBoxTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            window?.let {
                WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(it, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalLinkBoxMotion provides LinkBoxMotion(reducedMotion)) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = LinkBoxShapes,
            content = content,
        )
    }
}
