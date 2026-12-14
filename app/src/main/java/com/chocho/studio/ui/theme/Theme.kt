package com.chocho.studio.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import com.chocho.studio.model.AccentPalette

@Composable
fun ChoChoStudioTheme(
    isDark: Boolean,
    accent: AccentPalette = AccentPalette.SKY,
    content: @Composable () -> Unit
) {
    val animSpec = tween<Color>(durationMillis = 420, easing = FastOutSlowInEasing)

    val primary by animateColorAsState(
        targetValue = Color(if (isDark) accent.darkPrimary else accent.lightPrimary),
        animationSpec = animSpec,
        label = "themePrimary"
    )
    val onPrimary by animateColorAsState(
        targetValue = if (isDark) Color(0xFF082F49) else Color.White,
        animationSpec = animSpec,
        label = "themeOnPrimary"
    )
    val secondary by animateColorAsState(
        targetValue = if (isDark) Color(0xFF34D399) else Color(0xFF10B981),
        animationSpec = animSpec,
        label = "themeSecondary"
    )
    val background by animateColorAsState(
        targetValue = if (isDark) Color(0xFF0B1120) else Color(0xFFF2F7FA),
        animationSpec = animSpec,
        label = "themeBg"
    )
    val onBackground by animateColorAsState(
        targetValue = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A),
        animationSpec = animSpec,
        label = "themeOnBg"
    )
    val surface by animateColorAsState(
        targetValue = if (isDark) Color(0x991E293B) else Color(0xCCFFFFFF),
        animationSpec = animSpec,
        label = "themeSurface"
    )
    val surfaceVariant by animateColorAsState(
        targetValue = if (isDark) Color(0x66334155) else Color(0x99E2E8F0),
        animationSpec = animSpec,
        label = "themeSurfaceVar"
    )
    val onSurfaceVariant by animateColorAsState(
        targetValue = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
        animationSpec = animSpec,
        label = "themeOnSurfaceVar"
    )

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            secondary = secondary,
            onSecondary = Color(0xFF064E3B),
            tertiary = Color(0xFFA78BFA),
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onBackground,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            secondary = secondary,
            onSecondary = Color.White,
            tertiary = Color(0xFF8B5CF6),
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onBackground,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
