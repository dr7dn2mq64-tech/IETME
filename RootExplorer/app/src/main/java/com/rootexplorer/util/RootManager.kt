package com.rootexplorer.util

import android.content.Context
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Root 权限管理器
 * 检测 root 状态，管理 root 和受限两种模式
 */
object RootManager {

    enum class Mode {
        /** Root 模式 - 完全读写权限，可访问系统目录 */
        ROOT,
        /** 受限模式 - 只读，仅限外部存储 */
        RESTRICTED,
        /** 检测中 */
        CHECKING
    }

    private val _mode = MutableStateFlow(Mode.CHECKING)
    val mode: StateFlow<Mode> = _mode.asStateFlow()

    private val _rootAvailable = MutableStateFlow(false)
    val rootAvailable: StateFlow<Boolean> = _rootAvailable.asStateFlow()

    private var rootShell: Shell? = null

    /**
     * 检测 root 权限
     */
    suspend fun checkRoot(): Mode = withContext(Dispatchers.IO) {
        _mode.value = Mode.CHECKING

        try {
            val shell = Shell.getShell()
            rootShell = shell

            if (shell.isRoot) {
                _rootAvailable.value = true
                _mode.value = Mode.ROOT
            } else {
                _rootAvailable.value = false
                _mode.value = Mode.RESTRICTED
            }
        } catch (e: Exception) {
            _rootAvailable.value = false
            _mode.value = Mode.RESTRICTED
        }

        _mode.value
    }

    /**
     * 获取 root shell
     */
    fun getRootShell(): Shell? = rootShell

    /**
     * 是否具有 root 权限
     */
    fun isRooted(): Boolean = _mode.value == Mode.ROOT

    /**
     * 执行 root 命令
     */
    suspend fun execRoot(command: String): Shell.Result? {
        if (!isRooted()) return null
        return withContext(Dispatchers.IO) {
            rootShell?.newJob()?.add(command)?.exec()
        }
    }

    /**
     * 执行 root 命令，返回输出
     */
    suspend fun execRootOut(command: String): String {
        if (!isRooted()) return ""
        return withContext(Dispatchers.IO) {
            val result = rootShell?.newJob()?.add(command)?.exec()
            result?.out?.joinToString("\n") ?: ""
        }
    }

    /**
     * 列出目录（root 模式）
     */
    suspend fun listDirRoot(path: String): List<FileEntry> {
        if (!isRooted()) return emptyList()
        val output = execRootOut("ls -la '$path' 2>/dev/null")
        return parseLsOutput(output, path)
    }

    /**
     * 列出目录（受限模式）
     */
    fun listDirRestricted(path: String): List<FileEntry> {
        val dir = File(path)
        if (!dir.exists() || !dir.isDirectory) return emptyList()

        return dir.listFiles()?.map { file ->
            FileEntry(
                name = file.name,
                path = file.absolutePath,
                isDirectory = file.isDirectory,
                size = if (file.isFile) file.length() else 0L,
                lastModified = file.lastModified(),
                permissions = if (file.canRead()) "r" else "-" +
                        if (file.canWrite()) "w" else "-" +
                        if (file.canExecute()) "x" else "-"
            )
        }?.sortedWith(compareBy<FileEntry> { !it.isDirectory }.thenBy { it.name.lowercase() })
            ?: emptyList()
    }

    /**
     * 删除文件（root 模式）
     */
    suspend fun deleteFileRoot(path: String): Boolean {
        if (!isRooted()) return false
        val result = execRoot("rm -rf '$path'")
        return result?.isSuccess == true
    }

    /**
     * 创建目录（root 模式）
     */
    suspend fun createDirRoot(path: String): Boolean {
        if (!isRooted()) return false
        val result = execRoot("mkdir -p '$path'")
        return result?.isSuccess == true
    }

    /**
     * 复制文件（root 模式）
     */
    suspend fun copyFileRoot(src: String, dst: String): Boolean {
        if (!isRooted()) return false
        val result = execRoot("cp -r '$src' '$dst'")
        return result?.isSuccess == true
    }

    /**
     * 移动文件（root 模式）
     */
    suspend fun moveFileRoot(src: String, dst: String): Boolean {
        if (!isRooted()) return false
        val result = execRoot("mv '$src' '$dst'")
        return result?.isSuccess == true
    }

    /**
     * 修改权限（root 模式）
     */
    suspend fun chmodRoot(path: String, permissions: String): Boolean {
        if (!isRooted()) return false
        val result = execRoot("chmod $permissions '$path'")
        return result?.isSuccess == true
    }

    /**
     * 读取文件内容（root 模式）
     */
    suspend fun readFileRoot(path: String): String {
        if (!isRooted()) return ""
        return execRootOut("cat '$path' 2>/dev/null")
    }

    /**
     * 写入文件内容（root 模式）
     */
    suspend fun writeFileRoot(path: String, content: String): Boolean {
        if (!isRooted()) return false
        val escaped = content.replace("'", "'\\''")
        val result = execRoot("echo '$escaped' > '$path'")
        return result?.isSuccess == true
    }

    /**
     * 获取文件大小（root 模式）
     */
    suspend fun getFileSizeRoot(path: String): Long {
        if (!isRooted()) return 0L
        val output = execRootOut("stat -c%s '$path' 2>/dev/null")
        return output.trim().toLongOrNull() ?: 0L
    }

    private fun parseLsOutput(output: String, parentPath: String): List<FileEntry> {
        val entries = mutableListOf<FileEntry>()
        val lines = output.lines().filter { it.isNotBlank() }

        for (line in lines) {
            // 跳过 "total" 行
            if (line.startsWith("total")) continue

            val parts = line.trim().split("\\s+".toRegex())
            if (parts.size < 6) continue

            try {
                val permissions = parts[0]
                val isDirectory = permissions.startsWith("d")
                val isSymlink = permissions.startsWith("l")
                val name = parts.drop(8).joinToString(" ")

                // 跳过 . 和 ..
                if (name == "." || name == "..") continue

                val size = parts[4].toLongOrNull() ?: 0L
                val fullPath = if (parentPath.endsWith("/")) "$parentPath$name" else "$parentPath/$name"

                entries.add(
                    FileEntry(
                        name = name,
                        path = fullPath,
                        isDirectory = isDirectory,
                        isSymlink = isSymlink,
                        size = size,
                        permissions = permissions,
                        lastModified = 0L
                    )
                )
            } catch (_: Exception) {
                // 跳过无法解析的行
            }
        }

        return entries.sortedWith(compareBy<FileEntry> { !it.isDirectory }.thenBy { it.name.lowercase() })
    }
}

/**
 * 文件条目数据类
 */
data class FileEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val isSymlink: Boolean = false,
    val size: Long = 0L,
    val lastModified: Long = 0L,
    val permissions: String = ""
) {
    val extension: String
        get() = if (isDirectory) "" else name.substringAfterLast('.', "").lowercase()

    val isApk: Boolean
        get() = extension == "apk"

    val isArchive: Boolean
        get() = extension in listOf("zip", "tar", "gz", "bz2", "xz", "7z", "rar", "jar")

    val isImage: Boolean
        get() = extension in listOf("png", "jpg", "jpeg", "gif", "bmp", "webp", "svg")

    val isText: Boolean
        get() = extension in listOf("txt", "xml", "json", "yml", "yaml", "properties", "cfg",
            "conf", "ini", "log", "md", "kt", "java", "c", "cpp", "h", "py", "sh", "css", "html", "js", "gradle")

    val formattedSize: String
        get() = when {
            size < 1024 -> "$size B"
            size < 1024 * 1024 -> "%.1f KB".format(size / 1024.0)
            size < 1024 * 1024 * 1024 -> "%.1f MB".format(size / (1024.0 * 1024))
            else -> "%.2f GB".format(size / (1024.0 * 1024 * 1024))
        }
}