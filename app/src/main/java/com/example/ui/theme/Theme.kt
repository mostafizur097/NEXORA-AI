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
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = ElectricBlueSoft,
    onPrimaryContainer = TextIce,
    secondary = NeonCyan,
    onSecondary = VoidNavy,
    secondaryContainer = CyanSoft,
    onSecondaryContainer = NeonCyan,
    tertiary = SignalMint,
    onTertiary = VoidNavy,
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
    outlineVariant = HairlineNavy.copy(alpha = 0.55f),
    error = SignalCoral,
    onError = Color.White,
    errorContainer = Color(0xFF3E161B),
    onErrorContainer = Color(0xFFFFB3B8)
)

private val NexoraLightColors = lightColorScheme(
    primary = LightBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E6FD),
    onPrimaryContainer = LightText,
    secondary = LightCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFF2F5),
    onSecondaryContainer = Color(0xFF003B42),
    tertiary = Color(0xFF008A45),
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
    surfaceContainerHigh = Color(0xFFE0ECFB),
    outline = LightBorder,
    outlineVariant = LightBorder.copy(alpha = 0.6f),
    error = Color(0xFFC62828),
    onError = Color.White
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
        glassFill = GlassNavy.copy(alpha = 0.78f),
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
            glassFill = GlassNavy.copy(alpha = 0.80f),
            glassBorder = HairlineNavy.copy(alpha = 0.85f),
            isDark = true
        )
    } else {
        NexoraSemanticColors(
            success = Color(0xFF00A152),
            warning = Color(0xFFD98200),
            danger = Color(0xFFD32F2F),
            cyan = LightCyan,
            glassFill = LightSurface.copy(alpha = 0.92f),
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
