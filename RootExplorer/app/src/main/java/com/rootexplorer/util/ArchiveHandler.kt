package com.rootexplorer.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.ArchiveEntry
import org.apache.commons.compress.archivers.ArchiveInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import java.io.*
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * 压缩包处理器
 * 支持 ZIP、TAR、GZ、BZ2、XZ 等格式
 */
object ArchiveHandler {

    data class ArchiveEntryInfo(
        val name: String,
        val isDirectory: Boolean,
        val size: Long,
        val compressedSize: Long = 0
    )

    /**
     * 列出压缩包内容
     */
    suspend fun listEntries(archivePath: String): List<ArchiveEntryInfo> = withContext(Dispatchers.IO) {
        val entries = mutableListOf<ArchiveEntryInfo>()
        try {
            val ext = archivePath.substringAfterLast('.').lowercase()
            when (ext) {
                "zip", "jar", "apk" -> {
                    ZipFile(archivePath).use { zip ->
                        val zipEntries = zip.entries()
                        while (zipEntries.hasMoreElements()) {
                            val entry = zipEntries.nextElement()
                            entries.add(
                                ArchiveEntryInfo(
                                    name = entry.name,
                                    isDirectory = entry.isDirectory,
                                    size = entry.size,
                                    compressedSize = entry.compressedSize
                                )
                            )
                        }
                    }
                }
                "tar" -> {
                    FileInputStream(archivePath).use { fis ->
                        TarArchiveInputStream(fis).use { tais ->
                            var entry: ArchiveEntry? = tais.nextEntry
                            while (entry != null) {
                                entries.add(
                                    ArchiveEntryInfo(
                                        name = entry.name,
                                        isDirectory = entry.isDirectory,
                                        size = entry.size
                                    )
                                )
                                entry = tais.nextEntry
                            }
                        }
                    }
                }
                "gz", "tgz" -> {
                    FileInputStream(archivePath).use { fis ->
                        GzipCompressorInputStream(fis).use { gzis ->
                            if (archivePath.substringBeforeLast('.').endsWith(".tar")) {
                                TarArchiveInputStream(gzis).use { tais ->
                                    var entry: ArchiveEntry? = tais.nextEntry
                                    while (entry != null) {
                                        entries.add(
                                            ArchiveEntryInfo(
                                                name = entry.name,
                                                isDirectory = entry.isDirectory,
                                                size = entry.size
                                            )
                                        )
                                        entry = tais.nextEntry
                                    }
                                }
                            }
                        }
                    }
                }
                "bz2" -> {
                    FileInputStream(archivePath).use { fis ->
                        BZip2CompressorInputStream(fis).use { bzis ->
                            if (archivePath.substringBeforeLast('.').endsWith(".tar")) {
                                TarArchiveInputStream(bzis).use { tais ->
                                    var entry: ArchiveEntry? = tais.nextEntry
                                    while (entry != null) {
                                        entries.add(
                                            ArchiveEntryInfo(
                                                name = entry.name,
                                                isDirectory = entry.isDirectory,
                                                size = entry.size
                                            )
                                        )
                                        entry = tais.nextEntry
                                    }
                                }
                            }
                        }
                    }
                }
                "xz" -> {
                    FileInputStream(archivePath).use { fis ->
                        XZCompressorInputStream(fis).use { xzis ->
                            if (archivePath.substringBeforeLast('.').endsWith(".tar")) {
                                TarArchiveInputStream(xzis).use { tais ->
                                    var entry: ArchiveEntry? = tais.nextEntry
                                    while (entry != null) {
                                        entries.add(
                                            ArchiveEntryInfo(
                                                name = entry.name,
                                                isDirectory = entry.isDirectory,
                                                size = entry.size
                                            )
                                        )
                                        entry = tais.nextEntry
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            // 解析失败
        }
        entries
    }

    /**
     * 解压压缩包
     */
    suspend fun extract(archivePath: String, outputDir: String): Boolean = withContext(Dispatchers.IO) {
        try {
            if (RootManager.isRooted()) {
                val ext = archivePath.substringAfterLast('.').lowercase()
                val cmd = when (ext) {
                    "zip", "jar", "apk" -> "unzip -o '$archivePath' -d '$outputDir'"
                    "tar" -> "tar -xf '$archivePath' -C '$outputDir'"
                    "gz", "tgz" -> "tar -xzf '$archivePath' -C '$outputDir'"
                    "bz2" -> "tar -xjf '$archivePath' -C '$outputDir'"
                    "xz" -> "tar -xJf '$archivePath' -C '$outputDir'"
                    else -> return@withContext false
                }
                RootManager.execRoot("mkdir -p '$outputDir' && $cmd 2>/dev/null")?.isSuccess == true
            } else {
                extractZip(archivePath, outputDir)
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun extractZip(zipPath: String, outputDir: String): Boolean {
        try {
            val outputFile = File(outputDir)
            if (!outputFile.exists()) outputFile.mkdirs()

            ZipFile(zipPath).use { zip ->
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    val entryFile = File(outputDir, entry.name)

                    if (entry.isDirectory) {
                        entryFile.mkdirs()
                    } else {
                        entryFile.parentFile?.mkdirs()
                        zip.getInputStream(entry).use { input ->
                            FileOutputStream(entryFile).use { output ->
                                input.copyTo(output)
                            }
                        }
                    }
                }
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * 创建 ZIP 压缩包
     */
    suspend fun createZip(sourceDir: String, outputPath: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val source = File(sourceDir)
            if (!source.exists()) return@withContext false

            ZipOutputStream(BufferedOutputStream(FileOutputStream(outputPath))).use { zos ->
                zipDir(zos, source, "")
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun zipDir(zos: ZipOutputStream, dir: File, parentPath: String) {
        val files = dir.listFiles() ?: return
        for (file in files) {
            val entryPath = if (parentPath.isEmpty()) file.name else "$parentPath/${file.name}"
            if (file.isDirectory) {
                zos.putNextEntry(ZipEntry(entryPath + "/"))
                zos.closeEntry()
                zipDir(zos, file, entryPath)
            } else {
                zos.putNextEntry(ZipEntry(entryPath))
                FileInputStream(file).use { input ->
                    input.copyTo(zos)
                }
                zos.closeEntry()
            }
        }
    }
}