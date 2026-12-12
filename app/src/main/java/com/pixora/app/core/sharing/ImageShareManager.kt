package com.pixora.app.core.sharing

import android.app.Activity
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipDescription
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.pixora.app.core.storage.ImageStorageManager
import com.pixora.app.data.local.entity.ProductEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Typed error causes for multi-image sharing preparation and launch,
 * mapped to user-friendly string resources in the UI without ever exposing file paths.
 */
enum class ShareErrorReason {
    EMPTY_SELECTION,
    MISSING_OR_UNREADABLE_FILES,
    URI_GENERATION_FAILED,
    NO_COMPATIBLE_APP,
}

sealed interface VerifiedImagesResult {
    data class Verified(
        val files: List<File>,
        val products: List<ProductEntity>,
    ) : VerifiedImagesResult

    data class Error(val reason: ShareErrorReason) : VerifiedImagesResult
}

sealed interface ShareDispatchResult {
    data class Ready(
        val chooserIntent: Intent,
        val imageCount: Int,
    ) : ShareDispatchResult

    data class Error(val reason: ShareErrorReason) : ShareDispatchResult
}

/**
 * Dedicated offline multi-image sharing service for PIXORA.
 *
 * Responsibilities:
 * - Verifies all selected full-resolution image files exist and are readable on [Dispatchers.IO].
 * - Converts internal files (`filesDir/pixora_images/`) into secure `content://` URIs via [FileProvider].
 * - Builds an [Intent.ACTION_SEND_MULTIPLE] intent with [ClipData] and temporary read URI permissions.
 * - Wraps the intent in Android's native Sharesheet (`Intent.createChooser`) with a chooser callback
 *   [PendingIntent] so the selected app label can be logged locally.
 * - Never hardcodes target app packages, never exposes raw `file://` URIs, and never clears the cart.
 */
class ImageShareManager(
    context: Context,
    private val imageStorageManager: ImageStorageManager,
) {
    private val appContext = context.applicationContext
    private val fileProviderAuthority: String = "${appContext.packageName}.fileprovider"

    /**
     * Verifies on [Dispatchers.IO] that at least one product is selected and that every
     * full-resolution image file exists inside app-managed `pixora_images/` storage and is readable.
     */
    suspend fun verifySelectedImages(
        products: List<ProductEntity>,
    ): VerifiedImagesResult = withContext(Dispatchers.IO) {
        if (products.isEmpty()) {
            return@withContext VerifiedImagesResult.Error(ShareErrorReason.EMPTY_SELECTION)
        }

        val imagesRootCanonical = runCatching {
            File(appContext.filesDir, ImageStorageManager.DIR_IMAGES).canonicalPath
        }.getOrNull() ?: return@withContext VerifiedImagesResult.Error(
            ShareErrorReason.MISSING_OR_UNREADABLE_FILES,
        )

        val verifiedFiles = ArrayList<File>(products.size)
        for (product in products) {
            if (product.imagePath.isBlank()) {
                return@withContext VerifiedImagesResult.Error(
                    ShareErrorReason.MISSING_OR_UNREADABLE_FILES,
                )
            }
            val resolvedFile = runCatching {
                imageStorageManager.resolveFile(product.imagePath)
            }.getOrNull() ?: return@withContext VerifiedImagesResult.Error(
                ShareErrorReason.MISSING_OR_UNREADABLE_FILES,
            )

            val fileCanonical = runCatching { resolvedFile.canonicalPath }.getOrNull()
            val insideImagesDir = fileCanonical != null &&
                fileCanonical.startsWith("$imagesRootCanonical${File.separator}")

            if (!insideImagesDir ||
                !resolvedFile.exists() ||
                !resolvedFile.isFile ||
                !resolvedFile.canRead() ||
                resolvedFile.length() <= 0L
            ) {
                return@withContext VerifiedImagesResult.Error(
                    ShareErrorReason.MISSING_OR_UNREADABLE_FILES,
                )
            }

            verifiedFiles.add(resolvedFile)
        }

        VerifiedImagesResult.Verified(
            files = verifiedFiles,
            products = products,
        )
    }

    /**
     * Converts verified full-resolution files into secure [FileProvider] `content://` URIs and
     * builds the native Android multi-image Sharesheet chooser [Intent].
     */
    suspend fun buildMultiImageChooserIntent(
        verifiedFiles: List<File>,
        historyId: Long,
        chooserTitle: String,
    ): ShareDispatchResult = withContext(Dispatchers.IO) {
        if (verifiedFiles.isEmpty()) {
            return@withContext ShareDispatchResult.Error(ShareErrorReason.EMPTY_SELECTION)
        }

        val contentUris = ArrayList<Uri>(verifiedFiles.size)
        for (file in verifiedFiles) {
            val contentUri = runCatching {
                FileProvider.getUriForFile(appContext, fileProviderAuthority, file)
            }.getOrNull() ?: return@withContext ShareDispatchResult.Error(
                ShareErrorReason.URI_GENERATION_FAILED,
            )

            if (contentUri.scheme != "content") {
                return@withContext ShareDispatchResult.Error(
                    ShareErrorReason.URI_GENERATION_FAILED,
                )
            }
            contentUris.add(contentUri)
        }

        val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = MIME_IMAGE_ALL
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, contentUris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = buildClipDataForUris(
                label = chooserTitle,
                uris = contentUris,
            )
        }

        val chosenTargetSender = createChosenTargetPendingIntent(historyId)
        val chooserIntent = if (chosenTargetSender != null) {
            Intent.createChooser(shareIntent, chooserTitle, chosenTargetSender.intentSender)
        } else {
            Intent.createChooser(shareIntent, chooserTitle)
        }.apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        ShareDispatchResult.Ready(
            chooserIntent = chooserIntent,
            imageCount = contentUris.size,
        )
    }

    /**
     * Safely launches the native Android Sharesheet chooser and catches [ActivityNotFoundException]
     * or permission errors without crashing.
     */
    fun launchChooser(
        context: Context,
        chooserIntent: Intent,
    ): ShareErrorReason? {
        return try {
            val intentToLaunch = Intent(chooserIntent).apply {
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(intentToLaunch)
            null
        } catch (_: ActivityNotFoundException) {
            ShareErrorReason.NO_COMPATIBLE_APP
        } catch (_: SecurityException) {
            ShareErrorReason.URI_GENERATION_FAILED
        }
    }

    private fun buildClipDataForUris(
        label: String,
        uris: List<Uri>,
    ): ClipData {
        val description = ClipDescription(label, arrayOf(MIME_IMAGE_ALL))
        val clipData = ClipData(description, ClipData.Item(uris.first()))
        for (index in 1 until uris.size) {
            clipData.addItem(ClipData.Item(uris[index]))
        }
        return clipData
    }

    private fun createChosenTargetPendingIntent(historyId: Long): PendingIntent? {
        if (historyId <= 0L) return null
        val callbackIntent = Intent(appContext, ShareTargetChosenReceiver::class.java).apply {
            putExtra(ShareTargetChosenReceiver.EXTRA_HISTORY_ID, historyId)
        }
        val requestCode = (historyId and 0x7FFFFFFFL).toInt()
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Explicit mutable PendingIntent required so Android Sharesheet can fill EXTRA_CHOSEN_COMPONENT
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return runCatching {
            PendingIntent.getBroadcast(appContext, requestCode, callbackIntent, flags)
        }.getOrNull()
    }

    companion object {
        private const val MIME_IMAGE_ALL = "image/*"
    }
}
