package com.example.nexora.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SignalMint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class OrbMode { IDLE, LISTENING, THINKING, SPEAKING, EMERGENCY }

@Composable
fun NexoraOrb(
    mode: OrbMode,
    modifier: Modifier = Modifier,
    size: Dp = 148.dp,
    rmsLevel: Float = 0f,
    onClick: (() -> Unit)? = null
) {
    val transition = rememberInfiniteTransition(label = "nexora_orb")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mode) {
                    OrbMode.THINKING -> 2400
                    OrbMode.LISTENING -> 4200
                    OrbMode.SPEAKING -> 3600
                    else -> 11000
                },
                easing = LinearEasing
            )
        ),
        label = "orb_spin"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mode) {
                    OrbMode.LISTENING, OrbMode.SPEAKING -> 680
                    OrbMode.THINKING -> 900
                    else -> 2200
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val (coreColor, accentColor) = when (mode) {
        OrbMode.IDLE -> ElectricBlue to NeonCyan
        OrbMode.LISTENING -> NeonCyan to SignalMint
        OrbMode.THINKING -> ElectricBlue to Color(0xFF82B1FF)
        OrbMode.SPEAKING -> SignalMint to NeonCyan
        OrbMode.EMERGENCY -> SignalCoral to Color(0xFFFF8A80)
    }

    val cdText = stringResource(R.string.orb_cd)
    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClick = onClick
        )
    } else Modifier

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = cdText }
            .then(clickableMod),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val baseR = minOf(w, h) * 0.31f
            val boost = (rmsLevel.coerceIn(0f, 1f) * 0.22f)
            val coreR = baseR * (pulse + boost * 0.5f)

            // Outer ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreColor.copy(alpha = 0.42f),
                        accentColor.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = minOf(w, h) * 0.52f * (pulse * 0.96f + boost * 0.2f)
                ),
                radius = minOf(w, h) * 0.52f,
                center = Offset(cx, cy)
            )

            // Rotating outer orbital ring segments
            rotate(degrees = spin, pivot = Offset(cx, cy)) {
                val arcR = baseR * 1.46f
                val topLeft = Offset(cx - arcR, cy - arcR)
                val arcSize = Size(arcR * 2f, arcR * 2f)
                drawArc(
                    color = accentColor.copy(alpha = 0.72f),
                    startAngle = 0f,
                    sweepAngle = 78f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = coreColor.copy(alpha = 0.55f),
                    startAngle = 140f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Counter-rotating neural dot ring
            rotate(degrees = -spin * 0.7f, pivot = Offset(cx, cy)) {
                val ringR = baseR * 1.24f
                for (i in 0 until 6) {
                    val angleRad = (i * 60.0) * PI / 180.0
                    val dx = cx + (cos(angleRad) * ringR).toFloat()
                    val dy = cy + (sin(angleRad) * ringR).toFloat()
                    drawCircle(
                        color = if (i % 2 == 0) accentColor else coreColor,
                        radius = (if (mode == OrbMode.LISTENING) 3.4f else 2.5f).dp.toPx(),
                        center = Offset(dx, dy)
                    )
                }
            }

            // Inner glowing core sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.92f),
                        accentColor.copy(alpha = 0.92f),
                        coreColor
                    ),
                    center = Offset(cx - coreR * 0.28f, cy - coreR * 0.28f),
                    radius = coreR * 1.45f
                ),
                radius = coreR,
                center = Offset(cx, cy)
            )

            // Crisp inner specular rim
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = coreR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }
    }
}
