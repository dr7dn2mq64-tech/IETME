package com.rootexplorer.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rootexplorer.util.FileEntry

/**
 * 文件列表项
 * 带 Material 3 Expressive 动效
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileItem(
    file: FileEntry,
    isSelected: Boolean,
    isRooted: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedScale by animateFloatAsState(
        targetValue = if (isSelected) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "scale"
    )

    val animatedColor by animateColorAsState(
        targetValue = if (isSelected)
            MaterialTheme.colorScheme.primaryContainer
        else
            MaterialTheme.colorScheme.surface,
        animationSpec = tween(300, easing = EaseInOutCubic),
        label = "bgColor"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .scale(animatedScale)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 12.dp, vertical = 2.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = animatedColor),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isSelected) 2.dp else 0.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 文件图标
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(14.dp),
                color = getFileColor(file, isRooted).copy(alpha = 0.12f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = getFileIcon(file),
                        contentDescription = null,
                        tint = getFileColor(file, isRooted),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // 文件信息
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!file.isDirectory) {
                        Text(
                            text = file.formattedSize,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (file.permissions.isNotEmpty()) {
                        Text(
                            text = file.permissions.takeLast(9),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            // 选中指示器
            AnimatedVisibility(
                visible = isSelected,
                enter = scaleIn(animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
                exit = scaleOut()
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }

            // 更多操作指示
            if (!isSelected) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * 获取文件图标
 */
fun getFileIcon(file: FileEntry): ImageVector {
    if (file.isDirectory) return Icons.Filled.Folder
    if (file.isSymlink) return Icons.Outlined.Link

    return when (file.extension) {
        "apk" -> Icons.Filled.Android
        "zip", "tar", "gz", "bz2", "xz", "7z", "rar", "jar" -> Icons.Filled.Archive
        "png", "jpg", "jpeg", "gif", "bmp", "webp", "svg" -> Icons.Filled.Image
        "mp3", "wav", "ogg", "flac", "aac" -> Icons.Filled.MusicNote
        "mp4", "avi", "mkv", "mov", "webm" -> Icons.Filled.Movie
        "pdf" -> Icons.Filled.PictureAsPdf
        "txt", "xml", "json", "yml", "yaml", "log", "md" -> Icons.Filled.Description
        "kt", "java", "c", "cpp", "h", "py", "sh", "js", "html", "css" -> Icons.Filled.Code
        else -> Icons.Filled.InsertDriveFile
    }
}

/**
 * 获取文件颜色
 */
fun getFileColor(file: FileEntry, isRooted: Boolean): Color {
    if (file.isDirectory) return MaterialTheme.colorScheme.primary
    if (file.isSymlink) return Color(0xFF00897B)

    return when (file.extension) {
        "apk" -> Color(0xFF3DDC84)
        "zip", "tar", "gz", "bz2", "xz", "7z", "rar", "jar" -> Color(0xFF795548)
        "png", "jpg", "jpeg", "gif", "bmp", "webp", "svg" -> Color(0xFFE91E63)
        "mp3", "wav", "ogg", "flac", "aac" -> Color(0xFF9C27B0)
        "mp4", "avi", "mkv", "mov", "webm" -> Color(0xFFFF5722)
        "pdf" -> Color(0xFFF44336)
        "txt", "xml", "json", "log", "md" -> Color(0xFF607D8B)
        "kt", "java", "c", "cpp", "h", "py", "sh" -> Color(0xFF1565C0)
        "html", "css", "js" -> Color(0xFFE65100)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}