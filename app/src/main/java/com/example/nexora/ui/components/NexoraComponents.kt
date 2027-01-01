package com.example.nexora.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.nexora.ui.PendingApproval
import com.example.ui.theme.LocalNexoraColors

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val sem = LocalNexoraColors.current
    val shape = RoundedCornerShape(22.dp)
    val border = BorderStroke(
        width = 1.dp,
        color = borderColor ?: sem.glassBorder
    )
    val surfaceColor = if (sem.isDark) {
        sem.glassFill.copy(alpha = 0.86f)
    } else {
        sem.glassFill
    }

    val contentColor = MaterialTheme.colorScheme.onSurface
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = surfaceColor,
            contentColor = contentColor,
            border = border,
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(16.dp), content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = surfaceColor,
            contentColor = contentColor,
            border = border,
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(16.dp), content = content)
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    val sem = LocalNexoraColors.current
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = dotColor.copy(alpha = if (sem.isDark) 0.14f else 0.10f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = if (sem.isDark) 0.38f else 0.32f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(dotColor, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (sem.isDark) dotColor.copy(alpha = 0.98f) else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun NexoraSubScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) trailing()
    }
}

@Composable
fun NexoraAmbientBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit
) {
    val sem = LocalNexoraColors.current
    val baseBrush = if (sem.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF150D26),
                Color(0xFF0D0917),
                Color(0xFF080610)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFF3ECFF),
                Color(0xFFF8F5FF),
                Color(0xFFFCFaff)
            )
        )
    }
    val topVioletGlow = if (sem.isDark) {
        Brush.radialGradient(
            colors = listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                Color(0xFF4C1D95).copy(alpha = 0.14f),
                Color.Transparent
            ),
            radius = 960f
        )
    } else {
        Brush.radialGradient(
            colors = listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.11f),
                Color.Transparent
            ),
            radius = 850f
        )
    }
    val bottomAquaGlow = if (sem.isDark) {
        Brush.radialGradient(
            colors = listOf(
                sem.cyan.copy(alpha = 0.08f),
                Color.Transparent
            ),
            radius = 780f
        )
    } else {
        Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                Color.Transparent
            )
        )
    }
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Box(
            modifier = modifier
                .background(baseBrush)
                .background(topVioletGlow)
                .background(bottomAquaGlow),
            content = content
        )
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            modifier = Modifier.size(40.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ApprovalDialog(
    approval: PendingApproval,
    onApprove: () -> Unit,
    onCancel: () -> Unit
) {
    val sem = LocalNexoraColors.current
    val isTermux = approval.actionType == "TERMUX"
    AlertDialog(
        onDismissRequest = onCancel,
        title = {
            Text(
                text = approval.title,
                style = MaterialTheme.typography.titleLarge,
                color = if (isTermux) sem.danger else MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = approval.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onApprove,
                modifier = Modifier.testTag("approval_confirm_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isTermux) sem.danger else MaterialTheme.colorScheme.primary
                )
            ) {
                Text(if (isTermux) "Copy & Open Termux" else "Approve")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.testTag("approval_cancel_button")
            ) {
                Text("Cancel")
            }
        }
    )
}
