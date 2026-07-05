package com.rootexplorer

import android.app.Application
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rootexplorer.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 主 ViewModel - 管理文件浏览和应用状态
 */
class FileManagerViewModel(application: Application) : AndroidViewModel(application) {

    private val _currentPath = MutableStateFlow(Environment.getExternalStorageDirectory().absolutePath)
    val currentPath: StateFlow<String> = _currentPath.asStateFlow()

    private val _files = MutableStateFlow<List<FileEntry>>(emptyList())
    val files: StateFlow<List<FileEntry>> = _files.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _selectedFiles = MutableStateFlow<Set<String>>(emptySet())
    val selectedFiles: StateFlow<Set<String>> = _selectedFiles.asStateFlow()

    private val _pathHistory = mutableListOf<String>()
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _rootMode = MutableStateFlow(RootManager.Mode.CHECKING)
    val rootMode: StateFlow<RootManager.Mode> = _rootMode.asStateFlow()

    init {
        // 监听 root 状态
        viewModelScope.launch {
            RootManager.mode.collect { mode ->
                _rootMode.value = mode
            }
        }

        // 初始化 root 检测
        viewModelScope.launch {
            RootManager.checkRoot()
            refreshFiles()
        }
    }

    /**
     * 获取 root 模式
     */
    fun isRooted(): Boolean = RootManager.isRooted()

    /**
     * 刷新当前目录
     */
    fun refreshFiles() {
        viewModelScope.launch {
            loadDirectory(_currentPath.value)
        }
    }

    /**
     * 加载指定目录
     */
    private suspend fun loadDirectory(path: String) {
        _isLoading.value = true
        _errorMessage.value = null

        try {
            val entries = withContext(Dispatchers.IO) {
                if (RootManager.isRooted()) {
                    RootManager.listDirRoot(path)
                } else {
                    RootManager.listDirRestricted(path)
                }
            }
            _files.value = entries
            _currentPath.value = path
        } catch (e: Exception) {
            _errorMessage.value = "无法访问目录: ${e.message}"
        } finally {
            _isLoading.value = false
        }
    }

    /**
     * 进入目录
     */
    fun enterDirectory(path: String) {
        _pathHistory.add(_currentPath.value)
        viewModelScope.launch {
            loadDirectory(path)
        }
        _selectedFiles.value = emptySet()
    }

    /**
     * 返回上级目录
     */
    fun goBack(): Boolean {
        if (_pathHistory.isEmpty()) {
            val parent = File(_currentPath.value).parent
            if (parent != null) {
                enterDirectory(parent)
                return true
            }
            return false
        }
        val previousPath = _pathHistory.removeAt(_pathHistory.lastIndex)
        enterDirectory(previousPath)
        return true
    }

    /**
     * 跳转到指定路径
     */
    fun navigateTo(path: String) {
        _pathHistory.clear()
        enterDirectory(path)
    }

    /**
     * 跳转到根目录
     */
    fun navigateToRoot() {
        if (RootManager.isRooted()) {
            navigateTo("/")
        } else {
            navigateTo(Environment.getExternalStorageDirectory().absolutePath)
        }
    }

    /**
     * 跳转到常用目录
     */
    fun navigateToDownloads() {
        val path = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).absolutePath
        navigateTo(path)
    }

    fun navigateToDocuments() {
        val path = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS).absolutePath
        navigateTo(path)
    }

    fun navigateToPictures() {
        val path = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).absolutePath
        navigateTo(path)
    }

    /**
     * 切换选中状态
     */
    fun toggleSelection(path: String) {
        val current = _selectedFiles.value.toMutableSet()
        if (current.contains(path)) {
            current.remove(path)
        } else {
            current.add(path)
        }
        _selectedFiles.value = current
    }

    fun clearSelection() {
        _selectedFiles.value = emptySet()
    }

    /**
     * 删除文件
     */
    fun deleteFile(path: String) {
        viewModelScope.launch {
            if (RootManager.isRooted()) {
                val success = RootManager.deleteFileRoot(path)
                if (success) {
                    refreshFiles()
                } else {
                    _errorMessage.value = "删除失败"
                }
            } else {
                val file = File(path)
                if (file.delete()) {
                    refreshFiles()
                } else {
                    _errorMessage.value = "删除失败（需要 Root 权限？）"
                }
            }
        }
    }

    /**
     * 批量删除
     */
    fun deleteSelected() {
        _selectedFiles.value.forEach { path ->
            deleteFile(path)
        }
        clearSelection()
    }

    /**
     * 创建目录
     */
    fun createDirectory(name: String) {
        viewModelScope.launch {
            val path = "${_currentPath.value}/$name"
            if (RootManager.isRooted()) {
                RootManager.createDirRoot(path)
            } else {
                File(path).mkdirs()
            }
            refreshFiles()
        }
    }

    /**
     * 重命名文件
     */
    fun renameFile(oldPath: String, newName: String) {
        viewModelScope.launch {
            val parent = File(oldPath).parent ?: return@launch
            val newPath = "$parent/$newName"
            if (RootManager.isRooted()) {
                RootManager.moveFileRoot(oldPath, newPath)
            } else {
                File(oldPath).renameTo(File(newPath))
            }
            refreshFiles()
        }
    }

    /**
     * 复制文件
     */
    fun copyFile(src: String, dst: String) {
        viewModelScope.launch {
            if (RootManager.isRooted()) {
                RootManager.copyFileRoot(src, dst)
            } else {
                File(src).copyTo(File(dst), overwrite = true)
            }
            refreshFiles()
        }
    }

    /**
     * 移动文件
     */
    fun moveFile(src: String, dst: String) {
        viewModelScope.launch {
            if (RootManager.isRooted()) {
                RootManager.moveFileRoot(src, dst)
            } else {
                File(src).renameTo(File(dst))
            }
            refreshFiles()
        }
    }

    /**
     * 读取文本文件
     */
    suspend fun readTextFile(path: String): String {
        return withContext(Dispatchers.IO) {
            if (RootManager.isRooted()) {
                RootManager.readFileRoot(path)
            } else {
                try {
                    File(path).readText()
                } catch (e: Exception) {
                    "无法读取文件: ${e.message}"
                }
            }
        }
    }

    /**
     * 保存文本文件
     */
    fun saveTextFile(path: String, content: String) {
        viewModelScope.launch {
            if (RootManager.isRooted()) {
                RootManager.writeFileRoot(path, content)
            } else {
                withContext(Dispatchers.IO) {
                    File(path).writeText(content)
                }
            }
        }
    }

    /**
     * 搜索文件
     */
    fun searchFiles(query: String) {
        if (query.isBlank()) {
            refreshFiles()
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val results = withContext(Dispatchers.IO) {
                    searchRecursive(File(_currentPath.value), query.lowercase(), 2)
                }
                _files.value = results
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun searchRecursive(dir: File, query: String, maxDepth: Int): List<FileEntry> {
        if (maxDepth <= 0) return emptyList()
        val results = mutableListOf<FileEntry>()
        val children = dir.listFiles() ?: return emptyList()

        for (file in children) {
            if (file.name.lowercase().contains(query)) {
                results.add(
                    FileEntry(
                        name = file.name,
                        path = file.absolutePath,
                        isDirectory = file.isDirectory,
                        size = if (file.isFile) file.length() else 0L,
                        lastModified = file.lastModified()
                    )
                )
            }
            if (file.isDirectory && results.size < 200) {
                results.addAll(searchRecursive(file, query, maxDepth - 1))
            }
        }
        return results
    }

    fun clearError() {
        _errorMessage.value = null
    }
}