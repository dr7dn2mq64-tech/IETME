package com.rootexplorer.util

import com.topjohnwu.superuser.ipc.RootService
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Root 后台服务
 * 在 root 进程中执行长时间运行的操作
 */
class RootExplorerService : RootService() {
    override fun onCreate() {
        super.onCreate()
    }

    override fun onBind(intent: android.content.Intent?): android.os.IBinder? {
        return null
    }
}

/**
 * Root 服务辅助类
 */
object RootServiceHelper {

    /**
     * 通过 root 读取文件
     */
    suspend fun readFile(path: String): String = withContext(Dispatchers.IO) {
        try {
            Shell.getShell().newJob()
                .add("cat '$path' 2>/dev/null")
                .exec()
                .out
                .joinToString("\n")
        } catch (e: Exception) {
            ""
        }
    }

    /**
     * 通过 root 写入文件
     */
    suspend fun writeFile(path: String, content: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val escaped = content.replace("'", "'\\''")
            val result = Shell.getShell().newJob()
                .add("echo '$escaped' > '$path'")
                .exec()
            result.isSuccess
        } catch (e: Exception) {
            false
        }
    }

    /**
     * 通过 root 获取文件属性
     */
    suspend fun getFileInfo(path: String): Map<String, String> = withContext(Dispatchers.IO) {
        try {
            val output = Shell.getShell().newJob()
                .add("stat '$path' 2>/dev/null")
                .exec()
                .out
                .joinToString("\n")

            parseStatOutput(output)
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun parseStatOutput(output: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        for (line in output.lines()) {
            when {
                line.contains("Size:") -> {
                    result["size"] = line.substringAfter("Size:").trim().split(" ").first()
                }
                line.contains("Access:") -> {
                    result["permissions"] = line.substringAfter("Access: (").substringBefore(")")
                }
                line.contains("Modify:") -> {
                    result["modified"] = line.substringAfter("Modify:").trim()
                }
            }
        }
        return result
    }
}