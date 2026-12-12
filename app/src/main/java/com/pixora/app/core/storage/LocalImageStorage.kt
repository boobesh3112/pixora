package com.pixora.app.core.storage

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * Copies picked images into app-managed offline internal storage so URIs remain valid permanently
 * without broad storage permissions.
 */
class LocalImageStorage(private val context: Context) {

    private val profileDir: File
        get() = File(context.filesDir, "profile").apply { if (!exists()) mkdirs() }

    private val catalogueDir: File
        get() = File(context.filesDir, "catalogue").apply { if (!exists()) mkdirs() }

    suspend fun saveProfileAsset(uri: Uri, prefix: String, previousPath: String?): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: error("Unable to open selected image")
                val targetFile = File(profileDir, "${prefix}_${System.currentTimeMillis()}.jpg")
                inputStream.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        input.copyTo(output)
                    }
                }
                if (!previousPath.isNullOrBlank() && previousPath != targetFile.absolutePath) {
                    runCatching { File(previousPath).takeIf { it.exists() }?.delete() }
                }
                targetFile.absolutePath
            }
        }

    suspend fun computeOfflineStorageLabel(): String = withContext(Dispatchers.IO) {
        val totalBytes = directorySize(profileDir) + directorySize(catalogueDir) +
            directorySize(File(context.cacheDir, "shares"))
        formatBytes(totalBytes)
    }

    private fun directorySize(dir: File): Long {
        if (!dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.listFiles()?.sumOf { directorySize(it) } ?: 0L
    }

    private fun formatBytes(bytes: Long): String {
        val kb = 1024.0
        val mb = kb * 1024.0
        return when {
            bytes < 1024L -> "$bytes B used offline"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.0f KB used offline", bytes / kb)
            else -> String.format(Locale.US, "%.1f MB used offline", bytes / mb)
        }
    }
}
