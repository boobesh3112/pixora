package com.pixora.app.domain.model

/**
 * Relative paths (within `context.filesDir`) for an imported full-res product image and its thumbnail.
 */
data class StoredImagePair(
    val imagePath: String,
    val thumbnailPath: String,
)

/**
 * Typed result wrapper for app-managed offline image storage operations.
 * Prevents raw exceptions or stack traces from leaking into UI state.
 */
sealed interface StorageResult<out T> {
    data class Success<T>(val data: T) : StorageResult<T>

    sealed class Error(val userMessage: String) : StorageResult<Nothing> {
        data class InvalidSource(
            val message: String = "Selected photo could not be found. Please pick another image.",
        ) : Error(message)

        data class PermissionDenied(
            val message: String = "Permission to read the selected photo was denied. Please pick it again.",
        ) : Error(message)

        data class DecodeFailure(
            val message: String = "Unsupported or corrupted image file. Please try a different photo.",
        ) : Error(message)

        data class OutOfMemory(
            val message: String = "Image is too large to process right now. Please try a smaller photo.",
        ) : Error(message)

        data class IoFailure(
            val message: String = "Could not save photo to offline storage. Check available device space.",
        ) : Error(message)
    }
}
