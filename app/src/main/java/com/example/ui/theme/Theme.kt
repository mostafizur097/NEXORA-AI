package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val NexoraDarkColors = darkColorScheme(
    primary = NeonPurple,
    onPrimary = Color.White,
    primaryContainer = ElectricBlueSoft,
    onPrimaryContainer = TextIce,
    secondary = NeonCyan,
    onSecondary = VoidNavy,
    secondaryContainer = CyanSoft,
    onSecondaryContainer = NeonCyan,
    tertiary = ElectricBlue,
    onTertiary = Color.White,
    background = VoidNavy,
    onBackground = TextIce,
    surface = DeepNavy,
    onSurface = TextIce,
    surfaceVariant = GlassNavy,
    onSurfaceVariant = TextSlate,
    surfaceContainerLowest = VoidNavy,
    surfaceContainerLow = DeepNavy,
    surfaceContainer = GlassNavy,
    surfaceContainerHigh = ElevatedNavy,
    outline = HairlineNavy,
    outlineVariant = HairlineNavy.copy(alpha = 0.6f),
    error = SignalCoral,
    onError = Color.White,
    errorContainer = Color(0xFF3A1624),
    onErrorContainer = Color(0xFFFFC1CE)
)

private val NexoraLightColors = lightColorScheme(
    primary = LightPurple,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE9DDFF),
    onPrimaryContainer = LightText,
    secondary = LightCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFF4FB),
    onSecondaryContainer = Color(0xFF003844),
    tertiary = LightBlue,
    onTertiary = Color.White,
    background = LightCanvas,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightCard,
    onSurfaceVariant = LightTextMuted,
    surfaceContainerLowest = LightCanvas,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightCard,
    surfaceContainerHigh = Color(0xFFE2E8FF),
    outline = LightBorder,
    outlineVariant = LightBorder.copy(alpha = 0.65f),
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFFE5E8),
    onErrorContainer = Color(0xFF69000E)
)

val NexoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

data class NexoraSemanticColors(
    val success: Color,
    val warning: Color,
    val danger: Color,
    val cyan: Color,
    val electricBlue: Color,
    val neonPurple: Color,
    val glassFill: Color,
    val glassBorder: Color,
    val isDark: Boolean
)

val LocalNexoraColors = staticCompositionLocalOf {
    NexoraSemanticColors(
        success = SignalMint,
        warning = SignalAmber,
        danger = SignalCoral,
        cyan = NeonCyan,
        electricBlue = ElectricBlue,
        neonPurple = NeonPurple,
        glassFill = GlassNavy.copy(alpha = 0.80f),
        glassBorder = HairlineNavy,
        isDark = true
    )
}

@Composable
fun NexoraTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) NexoraDarkColors else NexoraLightColors
    val semantic = if (darkTheme) {
        NexoraSemanticColors(
            success = SignalMint,
            warning = SignalAmber,
            danger = SignalCoral,
            cyan = NeonCyan,
            electricBlue = ElectricBlue,
            neonPurple = NeonPurple,
            glassFill = GlassNavy.copy(alpha = 0.82f),
            glassBorder = HairlineNavy.copy(alpha = 0.85f),
            isDark = true
        )
    } else {
        NexoraSemanticColors(
            success = Color(0xFF008A45),
            warning = Color(0xFFC97800),
            danger = Color(0xFFD32F2F),
            cyan = LightCyan,
            electricBlue = LightBlue,
            neonPurple = LightPurple,
            glassFill = LightSurface.copy(alpha = 0.94f),
            glassBorder = LightBorder,
            isDark = false
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            runCatching {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalNexoraColors provides semantic) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NexoraTypography,
            shapes = NexoraShapes,
            content = content
        )
    }
}
