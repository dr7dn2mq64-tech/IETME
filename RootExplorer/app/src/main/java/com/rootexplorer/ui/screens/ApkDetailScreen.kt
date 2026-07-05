package com.rootexplorer.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rootexplorer.util.ApkHandler
import kotlinx.coroutines.launch

/**
 * APK 详情界面
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ApkDetailScreen(
    apkPath: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var apkDetail by remember { mutableStateOf<ApkHandler.ApkDetail?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var showContents by remember { mutableStateOf(false) }
    var apkContents by remember { mutableStateOf<List<String>>(emptyList()) }
    var showDecompileDialog by remember { mutableStateOf(false) }
    var isDecompiling by remember { mutableStateOf(false) }
    var decompileResult by remember { mutableStateOf<String?>(null) }

    // 加载 APK 信息
    LaunchedEffect(apkPath) {
        isLoading = true
        try {
            apkDetail = ApkHandler.parseApk(context, apkPath)
            apkContents = ApkHandler.listApkContents(apkPath).take(200)
        } catch (e: Exception) {
            error = e.message
        }
        isLoading = false
    }

    // 反编译对话框
    if (showDecompileDialog) {
        AlertDialog(
            onDismissRequest = { showDecompileDialog = false },
            title = { Text("反编译 APK") },
            text = {
                Column {
                    Text("反编译 APK 将提取所有资源文件和解压 classes.dex。")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "注意：反编译需要 root 权限来提取资源。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDecompileDialog = false
                        isDecompiling = true
                        scope.launch {
                            val outputDir = "${apkPath}_decompiled"
                            val success = ApkHandler.decompileApk(apkPath, outputDir)
                            decompileResult = if (success) outputDir else null
                            isDecompiling = false
                        }
                    }
                ) {
                    Text("开始反编译")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDecompileDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    // 正在反编译
    if (isDecompiling) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("反编译中…") },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Text("正在提取 APK 内容，请稍候…")
                }
            },
            confirmButton = {}
        )
    }

    // 反编译结果
    decompileResult?.let { result ->
        AlertDialog(
            onDismissRequest = { decompileResult = null },
            title = { Text("反编译完成") },
            text = {
                if (result.isNotEmpty()) {
                    Text("APK 已成功反编译到:\n$result")
                } else {
                    Text("反编译失败，请检查 root 权限。")
                }
            },
            confirmButton = {
                TextButton(onClick = { decompileResult = null }) {
                    Text("确定")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(apkDetail?.appName ?: "APK 详情") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (error != null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("解析失败: $error", color = MaterialTheme.colorScheme.error)
            }
        } else {
            val detail = apkDetail!!

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 基本信息卡片
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                "基本信息",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            InfoRow("应用名称", detail.appName)
                            if (detail.packageName.isNotEmpty()) {
                                InfoRow("包名", detail.packageName)
                            }
                            if (detail.versionName.isNotEmpty()) {
                                InfoRow("版本", detail.versionName)
                            }
                            if (detail.versionCode > 0) {
                                InfoRow("版本号", detail.versionCode.toString())
                            }
                            InfoRow("文件大小", formatFileSize(detail.fileSize))
                        }
                    }
                }

                // SDK 信息
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                "SDK 信息",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            if (detail.targetSdkVersion > 0) {
                                InfoRow("目标 SDK", detail.targetSdkVersion.toString())
                            }
                            if (detail.minSdkVersion > 0) {
                                InfoRow("最低 SDK", detail.minSdkVersion.toString())
                            }
                            InfoRow("系统应用", if (detail.isSystemApp) "是" else "否")
                        }
                    }
                }

                // 权限列表
                if (detail.permissions.isNotEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "权限 (${detail.permissions.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))

                                detail.permissions.take(30).forEach { perm ->
                                    Text(
                                        text = perm.substringAfterLast('.'),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    )
                                }

                                if (detail.permissions.size > 30) {
                                    Text(
                                        "…还有 ${detail.permissions.size - 30} 个权限",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }
                    }
                }

                // 组件列表
                if (detail.activities.isNotEmpty() || detail.services.isNotEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    "组件",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                if (detail.activities.isNotEmpty()) {
                                    Text(
                                        "Activity (${detail.activities.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    detail.activities.take(10).forEach { act ->
                                        Text(
                                            text = act.substringAfterLast('.'),
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(start = 8.dp, vertical = 1.dp)
                                        )
                                    }
                                }

                                if (detail.services.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        "Service (${detail.services.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    detail.services.take(5).forEach { svc ->
                                        Text(
                                            text = svc.substringAfterLast('.'),
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(start = 8.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // APK 内容列表
                if (apkContents.isNotEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "APK 内容 (${apkContents.size} 个文件)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    TextButton(onClick = { showContents = !showContents }) {
                                        Text(if (showContents) "收起" else "展开")
                                    }
                                }

                                AnimatedVisibility(visible = showContents) {
                                    Column {
                                        apkContents.take(100).forEach { entry ->
                                            Text(
                                                text = entry,
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.padding(vertical = 1.dp),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 操作按钮
                item {
                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = { showDecompileDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF3DDC84)
                        )
                    ) {
                        Icon(Icons.Default.Code, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("反编译 APK", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun formatFileSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
    bytes < 1024 * 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024))
    else -> "%.2f GB".format(bytes / (1024.0 * 1024 * 1024))
}