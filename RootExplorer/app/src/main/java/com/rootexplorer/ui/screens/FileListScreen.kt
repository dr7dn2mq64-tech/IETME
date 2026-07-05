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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rootexplorer.FileManagerViewModel
import com.rootexplorer.ui.components.*
import com.rootexplorer.util.FileEntry
import com.rootexplorer.util.RootManager

/**
 * 文件列表主界面
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FileListScreen(
    viewModel: FileManagerViewModel,
    onFileClick: (FileEntry) -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val files by viewModel.files.collectAsState()
    val currentPath by viewModel.currentPath.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val selectedFiles by viewModel.selectedFiles.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val rootMode by viewModel.rootMode.collectAsState()

    val isRooted = viewModel.isRooted()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf<String?>(null) }
    var showCreateDirDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    // 删除确认对话框
    if (showDeleteDialog && selectedFiles.isNotEmpty()) {
        PermissionDialog(
            title = "确认删除",
            message = "确定要删除选中的 ${selectedFiles.size} 个文件吗？此操作不可撤销。",
            onConfirm = {
                viewModel.deleteSelected()
                showDeleteDialog = false
            },
            onDismiss = { showDeleteDialog = false },
            confirmText = "删除",
            isDestructive = true
        )
    }

    // 重命名对话框
    showRenameDialog?.let { filePath ->
        val fileName = filePath.substringAfterLast('/')
        RenameDialog(
            currentName = fileName,
            onRename = { newName ->
                viewModel.renameFile(filePath, newName)
                showRenameDialog = null
            },
            onDismiss = { showRenameDialog = null }
        )
    }

    // 创建目录对话框
    if (showCreateDirDialog) {
        CreateDirDialog(
            onDismiss = { showCreateDirDialog = false },
            onCreate = { name ->
                viewModel.createDirectory(name)
                showCreateDirDialog = false
            }
        )
    }

    // 错误提示
    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            kotlinx.coroutines.delay(3000)
            viewModel.clearError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "文件管理器",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (selectedFiles.isNotEmpty()) {
                            Text(
                                text = "已选 ${selectedFiles.size} 项",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                actions = {
                    if (selectedFiles.isNotEmpty()) {
                        // 批量操作栏
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "删除",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        IconButton(onClick = {
                            // 复制选中文件
                            selectedFiles.forEach { path ->
                                val name = path.substringAfterLast('/')
                                val dst = "${currentPath}/$name"
                                viewModel.copyFile(path, dst)
                            }
                            viewModel.clearSelection()
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "复制")
                        }
                        IconButton(onClick = { viewModel.clearSelection() }) {
                            Icon(Icons.Default.Close, contentDescription = "取消选择")
                        }
                    } else {
                        IconButton(onClick = { showSearch = !showSearch }) {
                            Icon(
                                if (showSearch) Icons.Default.SearchOff else Icons.Default.Search,
                                contentDescription = "搜索"
                            )
                        }
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "菜单")
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (selectedFiles.isEmpty()) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    NavigationBarItem(
                        selected = false,
                        onClick = { viewModel.navigateToRoot() },
                        icon = {
                            Icon(
                                if (isRooted) Icons.Filled.Storage else Icons.Filled.FolderOpen,
                                contentDescription = null
                            )
                        },
                        label = { Text(if (isRooted) "根目录" else "存储") }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { viewModel.navigateToDownloads() },
                        icon = { Icon(Icons.Default.Download, contentDescription = null) },
                        label = { Text("下载") }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { viewModel.navigateToDocuments() },
                        icon = { Icon(Icons.Default.Description, contentDescription = null) },
                        label = { Text("文档") }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { viewModel.navigateToPictures() },
                        icon = { Icon(Icons.Default.Image, contentDescription = null) },
                        label = { Text("图片") }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { showCreateDirDialog = true },
                        icon = { Icon(Icons.Default.CreateNewFolder, contentDescription = null) },
                        label = { Text("新建") }
                    )
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Root 状态栏
            if (isRooted) {
                RootStatusBar(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            // 搜索栏
            AnimatedVisibility(
                visible = showSearch,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        viewModel.searchFiles(it)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    placeholder = { Text("搜索文件…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = {
                                searchQuery = ""
                                viewModel.refreshFiles()
                            }) {
                                Icon(Icons.Default.Clear, contentDescription = "清除")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            }

            // 路径面包屑
            PathBreadcrumb(
                path = currentPath,
                onNavigate = { viewModel.navigateTo(it) },
                canGoBack = true,
                onGoBack = { viewModel.goBack() }
            )

            // 错误提示
            AnimatedVisibility(
                visible = errorMessage != null,
                enter = slideInVertically() + fadeIn(),
                exit = slideOutVertically() + fadeOut()
            ) {
                errorMessage?.let { msg ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.Error,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = msg,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            // 加载指示器
            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // 文件列表
            if (files.isEmpty() && !isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOff,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        )
                        Text(
                            text = "此目录为空",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(
                        items = files,
                        key = { it.path }
                    ) { file ->
                        FileItem(
                            file = file,
                            isSelected = selectedFiles.contains(file.path),
                            isRooted = isRooted,
                            onClick = {
                                if (selectedFiles.isNotEmpty()) {
                                    viewModel.toggleSelection(file.path)
                                } else {
                                    onFileClick(file)
                                }
                            },
                            onLongClick = {
                                viewModel.toggleSelection(file.path)
                            }
                        )
                    }
                }
            }
        }
    }

    // 下拉菜单
    DropdownMenu(
        expanded = showMenu,
        onDismissRequest = { showMenu = false }
    ) {
        DropdownMenuItem(
            text = { Text("刷新") },
            onClick = {
                viewModel.refreshFiles()
                showMenu = false
            },
            leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) }
        )
        DropdownMenuItem(
            text = { Text("新建目录") },
            onClick = {
                showCreateDirDialog = true
                showMenu = false
            },
            leadingIcon = { Icon(Icons.Default.CreateNewFolder, contentDescription = null) }
        )
        DropdownMenuItem(
            text = { Text("设置") },
            onClick = {
                onNavigateToSettings()
                showMenu = false
            },
            leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) }
        )
        if (isRooted) {
            DropdownMenuItem(
                text = { Text("跳转到 /") },
                onClick = {
                    viewModel.navigateTo("/")
                    showMenu = false
                },
                leadingIcon = { Icon(Icons.Default.Storage, contentDescription = null) }
            )
        }
    }
}