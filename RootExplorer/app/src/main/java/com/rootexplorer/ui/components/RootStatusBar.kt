package com.rootexplorer.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rootexplorer.util.RootManager

/**
 * Root 状态指示条
 * 显示当前 root 权限状态
 */
@Composable
fun RootStatusBar(modifier: Modifier = Modifier) {
    val mode by RootManager.mode.collectAsState()

    val infiniteTransition = rememberInfiniteTransition(label = "root_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val (bgColor, textColor, icon, text) = when (mode) {
        RootManager.Mode.ROOT -> {
            val color = Color(0xFF1B5E20)
            Triple(
                color.copy(alpha = 0.12f),
                color,
                Icons.Default.VerifiedUser,
                "Root 权限已获取"
            )
        }
        RootManager.Mode.RESTRICTED -> {
            val color = Color(0xFFE65100)
            Triple(
                color.copy(alpha = 0.08f),
                color,
                Icons.Default.Shield,
                "受限模式（只读）"
            )
        }
        RootManager.Mode.CHECKING -> {
            val color = Color(0xFF1565C0)
            Triple(
                color.copy(alpha = pulseAlpha * 0.15f),
                color,
                Icons.Default.Autorenew,
                "检测 Root 权限中…"
            )
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = bgColor,
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (mode == RootManager.Mode.CHECKING) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = textColor
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = text,
                color = textColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.weight(1f))

            if (mode == RootManager.Mode.ROOT) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF4CAF50),
                    modifier = Modifier.size(8.dp)
                ) {}
            }
        }
    }
}