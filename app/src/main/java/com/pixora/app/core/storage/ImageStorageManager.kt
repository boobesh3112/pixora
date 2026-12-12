package com.pixora.app.core.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.webkit.MimeTypeMap
import com.pixora.app.domain.model.StorageResult
import com.pixora.app.domain.model.StoredImagePair
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Thread-safe, app-managed offline file storage service for PIXORA product photos, thumbnails,
 * and local profile assets. Runs all file and bitmap I/O on [Dispatchers.IO].
 */
class ImageStorageManager(private val context: Context) {

    private val appContext = context.applicationContext

    private val imagesDir: File
        get() = File(appContext.filesDir, DIR_IMAGES).apply { if (!exists()) mkdirs() }

    private val thumbsDir: File
        get() = File(appContext.filesDir, DIR_THUMBS).apply { if (!exists()) mkdirs() }

    private val profileDir: File
        get() = File(appContext.filesDir, DIR_PROFILE).apply { if (!exists()) mkdirs() }

    private val shareCacheDir: File
        get() = File(appContext.cacheDir, DIR_SHARE_CACHE)

    /**
     * Copies a selected Photo Picker / SAF [sourceUri] into persistent internal storage
     * (`filesDir/pixora_images/`) preserving original quality and format, and generates an
     * aspect-ratio-preserved downsampled thumbnail (`filesDir/pixora_thumbs/`, max 512px).
     *
     * Cleans up any partially written files immediately if any step fails.
     */
    suspend fun importProductImage(sourceUri: Uri): StorageResult<StoredImagePair> =
        withContext(Dispatchers.IO) {
            var copiedImageFile: File? = null
            var generatedThumbFile: File? = null
            try {
                val extension = resolveImageExtension(sourceUri)
                val uuid = UUID.randomUUID().toString()
                val imageFileName = "$uuid.$extension"
                val thumbFileName = "$uuid.webp"

                val targetImageFile = File(imagesDir, imageFileName)
                copiedImageFile = targetImageFile

                val inputStream = appContext.contentResolver.openInputStream(sourceUri)
                    ?: return@withContext StorageResult.Error.InvalidSource()

                inputStream.use { input ->
                    FileOutputStream(targetImageFile).use { output ->
                        val copiedBytes = input.copyTo(output)
                        if (copiedBytes <= 0L) {
                            safeDeleteFile(targetImageFile)
                            return@withContext StorageResult.Error.InvalidSource()
                        }
                        output.fd.sync()
                    }
                }

                val targetThumbFile = File(thumbsDir, thumbFileName)
                generatedThumbFile = targetThumbFile
                val thumbCreated = generateThumbnail(
                    sourceFile = targetImageFile,
                    destThumbFile = targetThumbFile,
                    maxDimensionPx = MAX_THUMBNAIL_PX,
                )

                if (!thumbCreated) {
                    safeDeleteFile(targetImageFile)
                    safeDeleteFile(targetThumbFile)
                    return@withContext StorageResult.Error.DecodeFailure()
                }

                StorageResult.Success(
                    StoredImagePair(
                        imagePath = "$DIR_IMAGES/$imageFileName",
                        thumbnailPath = "$DIR_THUMBS/$thumbFileName",
                    ),
                )
            } catch (_: SecurityException) {
                safeDeleteFile(copiedImageFile)
                safeDeleteFile(generatedThumbFile)
                StorageResult.Error.PermissionDenied()
            } catch (_: OutOfMemoryError) {
                safeDeleteFile(copiedImageFile)
                safeDeleteFile(generatedThumbFile)
                StorageResult.Error.OutOfMemory()
            } catch (_: IOException) {
                safeDeleteFile(copiedImageFile)
                safeDeleteFile(generatedThumbFile)
                StorageResult.Error.IoFailure()
            } catch (_: Exception) {
                safeDeleteFile(copiedImageFile)
                safeDeleteFile(generatedThumbFile)
                StorageResult.Error.IoFailure()
            }
        }

    /**
     * Safely deletes both full-resolution image and thumbnail files for a product.
     * Used during product deletion, image replacement, and atomic DB rollback.
     */
    suspend fun deleteProductFiles(
        imagePath: String?,
        thumbnailPath: String?,
    ) = withContext(Dispatchers.IO) {
        deleteRelativeFileInternal(imagePath)
        deleteRelativeFileInternal(thumbnailPath)
    }

    /**
     * Safely deletes a single file referenced by a relative path inside `filesDir` (or legacy absolute path).
     */
    suspend fun deleteFile(storedPath: String?) = withContext(Dispatchers.IO) {
        deleteRelativeFileInternal(storedPath)
    }

    /**
     * Resolves a stored relative path (e.g., `pixora_images/<uuid>.jpg`) to an actual [File]
     * inside `context.filesDir`. Prevents directory traversal outside app storage.
     */
    fun resolveFile(storedPath: String): File {
        val candidate = File(storedPath)
        if (candidate.isAbsolute) {
            return candidate
        }
        val cleanRelative = storedPath.trimStart('/')
        val resolved = File(appContext.filesDir, cleanRelative)
        val rootCanonical = appContext.filesDir.canonicalPath
        val resolvedCanonical = resolved.canonicalPath
        require(
            resolvedCanonical == rootCanonical ||
                resolvedCanonical.startsWith("$rootCanonical${File.separator}"),
        ) { "Invalid storage path" }
        return resolved
    }

    /**
     * Calculates total bytes used offline across product images, thumbnails, profile/logo images,
     * and temporary share cache files.
     */
    suspend fun calculateTotalStorageBytes(): Long = withContext(Dispatchers.IO) {
        directorySizeBytes(imagesDir) +
            directorySizeBytes(thumbsDir) +
            directorySizeBytes(profileDir) +
            directorySizeBytes(shareCacheDir)
    }

    /**
     * Calculates bytes used by local profile/business logo files and temporary share cache.
     */
    suspend fun calculateProfileAndAppDataBytes(): Long = withContext(Dispatchers.IO) {
        directorySizeBytes(profileDir) + directorySizeBytes(shareCacheDir)
    }

    /**
     * Formats total offline storage usage cleanly for the Settings screen (e.g., "0 MB", "14.2 MB").
     */
    suspend fun getFormattedStorageUsage(): String {
        val totalBytes = calculateTotalStorageBytes()
        return formatStorageBytes(totalBytes)
    }

    /**
     * Regenerates an EXIF-aware downsampled thumbnail at [destThumbFile] from an existing
     * full-resolution [sourceFile]. Used during atomic `.pxb` backup restore.
     */
    suspend fun createThumbnailForFile(
        sourceFile: File,
        destThumbFile: File,
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            destThumbFile.parentFile?.let { parent -> if (!parent.exists()) parent.mkdirs() }
            generateThumbnail(
                sourceFile = sourceFile,
                destThumbFile = destThumbFile,
                maxDimensionPx = MAX_THUMBNAIL_PX,
            )
        }.getOrDefault(false)
    }

    private fun generateThumbnail(
        sourceFile: File,
        destThumbFile: File,
        maxDimensionPx: Int,
    ): Boolean {
        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(sourceFile.absolutePath, boundsOptions)

        val srcWidth = boundsOptions.outWidth
        val srcHeight = boundsOptions.outHeight
        if (srcWidth <= 0 || srcHeight <= 0) {
            return false
        }

        val sampleSize = calculateInSampleSize(
            srcWidth = srcWidth,
            srcHeight = srcHeight,
            maxDimensionPx = maxDimensionPx,
        )

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        val decodedBitmap = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOptions)
            ?: return false

        var orientedBitmap: Bitmap = decodedBitmap
        var scaledBitmap: Bitmap = decodedBitmap
        try {
            orientedBitmap = applyExifOrientation(sourceFile, decodedBitmap)
            scaledBitmap = scaleDownPreservingAspectRatio(orientedBitmap, maxDimensionPx)

            val compressFormat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }

            FileOutputStream(destThumbFile).use { output ->
                val ok = scaledBitmap.compress(compressFormat, THUMBNAIL_QUALITY, output)
                if (!ok) {
                    return false
                }
                output.fd.sync()
            }
            return destThumbFile.exists() && destThumbFile.length() > 0L
        } finally {
            if (scaledBitmap !== orientedBitmap && !scaledBitmap.isRecycled) {
                scaledBitmap.recycle()
            }
            if (orientedBitmap !== decodedBitmap && !orientedBitmap.isRecycled) {
                orientedBitmap.recycle()
            }
            if (!decodedBitmap.isRecycled) {
                decodedBitmap.recycle()
            }
        }
    }

    private fun applyExifOrientation(sourceFile: File, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            ExifInterface(sourceFile.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return bitmap
        }

        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDownPreservingAspectRatio(bitmap: Bitmap, maxDimensionPx: Int): Bitmap {
        val longestSide = max(bitmap.width, bitmap.height)
        if (longestSide <= maxDimensionPx) return bitmap

        val ratio = maxDimensionPx.toFloat() / longestSide.toFloat()
        val targetWidth = max(1, (bitmap.width * ratio).roundToInt())
        val targetHeight = max(1, (bitmap.height * ratio).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }

    private fun calculateInSampleSize(
        srcWidth: Int,
        srcHeight: Int,
        maxDimensionPx: Int,
    ): Int {
        var inSampleSize = 1
        var halfWidth = srcWidth / 2
        var halfHeight = srcHeight / 2
        while (halfWidth / inSampleSize >= maxDimensionPx || halfHeight / inSampleSize >= maxDimensionPx) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun resolveImageExtension(uri: Uri): String {
        val mimeType = runCatching { appContext.contentResolver.getType(uri) }.getOrNull()
        val mapped = mimeType?.let {
            MimeTypeMap.getSingleton().getExtensionFromMimeType(it)
        }?.lowercase(Locale.US)

        return when (mapped) {
            "jpg", "jpeg", "png", "webp", "heic", "heif", "gif" -> mapped
            else -> "jpg"
        }
    }

    private fun deleteRelativeFileInternal(storedPath: String?) {
        if (storedPath.isNullOrBlank()) return
        runCatching {
            val file = resolveFile(storedPath)
            safeDeleteFile(file)
        }
    }

    private fun safeDeleteFile(file: File?) {
        if (file == null) return
        runCatching {
            if (file.exists()) {
                file.delete()
            }
        }
    }

    private fun directorySizeBytes(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { child -> directorySizeBytes(child) } ?: 0L
    }

    companion object {
        const val DIR_IMAGES = "pixora_images"
        const val DIR_THUMBS = "pixora_thumbs"
        const val DIR_PROFILE = "profile"
        const val DIR_SHARE_CACHE = "shares"

        private const val MAX_THUMBNAIL_PX = 512
        private const val THUMBNAIL_QUALITY = 82

        fun formatStorageBytes(bytes: Long): String {
            if (bytes <= 0L) return "0 MB"
            val kb = 1024.0
            val mb = kb * 1024.0
            val gb = mb * 1024.0
            return when {
                bytes < 1024L * 1024L -> {
                    val kbValue = max(1, (bytes / kb).roundToInt())
                    "$kbValue KB"
                }
                bytes < 1024L * 1024L * 1024L -> {
                    String.format(Locale.US, "%.1f MB", bytes / mb)
                }
                else -> {
                    String.format(Locale.US, "%.2f GB", bytes / gb)
                }
            }
        }
    }
}
