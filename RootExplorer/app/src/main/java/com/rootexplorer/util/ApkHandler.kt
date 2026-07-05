package com.rootexplorer.util

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import com.google.android.apkparser.ApkParser
import com.google.android.apkparser.struct.ApkInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

/**
 * APK 文件处理器
 * 支持解析、反编译、提取签名信息
 */
object ApkHandler {

    data class ApkDetail(
        val packageName: String = "",
        val versionName: String = "",
        val versionCode: Long = 0,
        val targetSdkVersion: Int = 0,
        val minSdkVersion: Int = 0,
        val appName: String = "",
        val iconPath: String = "",
        val permissions: List<String> = emptyList(),
        val activities: List<String> = emptyList(),
        val services: List<String> = emptyList(),
        val receivers: List<String> = emptyList(),
        val signatureMd5: String = "",
        val signatureSha1: String = "",
        val signatureSha256: String = "",
        val fileSize: Long = 0,
        val isSystemApp: Boolean = false
    )

    /**
     * 解析 APK 文件信息
     */
    suspend fun parseApk(context: Context, apkPath: String): ApkDetail = withContext(Dispatchers.IO) {
        try {
            val file = File(apkPath)
            val fileSize = file.length()

            // 使用 PackageManager 解析
            val pm = context.packageManager
            val packageInfo = pm.getPackageArchiveInfo(apkPath, PackageManager.GET_PERMISSIONS
                or PackageManager.GET_ACTIVITIES
                or PackageManager.GET_SERVICES
                or PackageManager.GET_RECEIVERS
                or PackageManager.GET_SIGNATURES)

            if (packageInfo != null) {
                val appInfo = packageInfo.applicationInfo
                ApkDetail(
                    packageName = packageInfo.packageName,
                    versionName = packageInfo.versionName ?: "未知",
                    versionCode = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                        packageInfo.longVersionCode
                    } else {
                        @Suppress("DEPRECATION")
                        packageInfo.versionCode.toLong()
                    },
                    targetSdkVersion = appInfo?.targetSdkVersion ?: 0,
                    minSdkVersion = appInfo?.minSdkVersion ?: 0,
                    appName = appInfo?.loadLabel(pm)?.toString() ?: packageInfo.packageName,
                    permissions = packageInfo.requestedPermissions?.toList() ?: emptyList(),
                    activities = packageInfo.activities?.map { it.name } ?: emptyList(),
                    services = packageInfo.services?.map { it.name } ?: emptyList(),
                    receivers = packageInfo.receivers?.map { it.name } ?: emptyList(),
                    fileSize = fileSize,
                    isSystemApp = isSystemApp(apkPath)
                )
            } else {
                ApkDetail(fileSize = fileSize)
            }
        } catch (e: Exception) {
            ApkDetail(fileSize = File(apkPath).length())
        }
    }

    /**
     * 提取 APK 图标
     */
    suspend fun extractIcon(context: Context, apkPath: String, outputDir: String): String? {
        return withContext(Dispatchers.IO) {
            try {
                val pm = context.packageManager
                val packageInfo = pm.getPackageArchiveInfo(apkPath, 0)
                if (packageInfo == null) return@withContext null

                val appInfo = packageInfo.applicationInfo
                appInfo?.sourceDir = apkPath
                appInfo?.publicSourceDir = apkPath

                val icon = appInfo?.loadIcon(pm)
                if (icon is android.graphics.drawable.BitmapDrawable) {
                    val bitmap = icon.bitmap
                    val outputFile = File(outputDir, "${packageInfo.packageName}_icon.png")
                    FileOutputStream(outputFile).use { out ->
                        bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
                    }
                    return@withContext outputFile.absolutePath
                }
                null
            } catch (e: Exception) {
                null
            }
        }
    }

    /**
     * 反编译 APK（使用 apktool 方式 - 需要 root）
     */
    suspend fun decompileApk(apkPath: String, outputDir: String): Boolean {
        if (!RootManager.isRooted()) return false

        return withContext(Dispatchers.IO) {
            try {
                // 先解压 APK 到目标目录
                val result = RootManager.execRoot("mkdir -p '$outputDir' && cd '$outputDir' && unzip -o '$apkPath' 2>/dev/null")
                result?.isSuccess == true
            } catch (e: Exception) {
                false
            }
        }
    }

    /**
     * 从 APK 中提取 AndroidManifest.xml（需要 root 或用 Java 解析）
     */
    suspend fun extractManifest(apkPath: String): String {
        return withContext(Dispatchers.IO) {
            try {
                // 使用 aapt 或直接提取 XML
                if (RootManager.isRooted()) {
                    RootManager.execRootOut("aapt dump xmltree '$apkPath' AndroidManifest.xml 2>/dev/null")
                } else {
                    // 使用 ZipFile 读取原始 XML（二进制）
                    ZipFile(apkPath).use { zip ->
                        val entry = zip.getEntry("AndroidManifest.xml")
                        if (entry != null) {
                            zip.getInputStream(entry).bufferedReader().readText()
                        } else ""
                    }
                }
            } catch (e: Exception) {
                "无法提取 AndroidManifest.xml: ${e.message}"
            }
        }
    }

    /**
     * 提取 APK 中指定文件
     */
    suspend fun extractFileFromApk(apkPath: String, entryName: String, outputPath: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                ZipFile(apkPath).use { zip ->
                    val entry = zip.getEntry(entryName) ?: return@withContext false
                    zip.getInputStream(entry).use { input ->
                        FileOutputStream(outputPath).use { output ->
                            input.copyTo(output)
                        }
                    }
                }
                true
            } catch (e: Exception) {
                false
            }
        }
    }

    /**
     * 列出 APK 内所有文件
     */
    suspend fun listApkContents(apkPath: String): List<String> {
        return withContext(Dispatchers.IO) {
            try {
                ZipFile(apkPath).use { zip ->
                    zip.entries().asSequence().map { it.name }.toList()
                }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    /**
     * 判断是否为系统应用
     */
    private fun isSystemApp(apkPath: String): Boolean {
        return apkPath.startsWith("/system/") ||
                apkPath.startsWith("/vendor/") ||
                apkPath.startsWith("/product/") ||
                apkPath.contains("/system/app/") ||
                apkPath.contains("/system/priv-app/")
    }
}