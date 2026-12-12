package com.pixora.app.core.backup

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.room.withTransaction
import com.pixora.app.BuildConfig
import com.pixora.app.core.storage.ImageStorageManager
import com.pixora.app.core.storage.PixoraPreferences
import com.pixora.app.data.local.PixoraDatabase
import com.pixora.app.data.local.entity.CategoryEntity
import com.pixora.app.data.local.entity.ProductEntity
import com.pixora.app.data.local.entity.ShareHistoryEntity
import com.pixora.app.domain.model.BusinessProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Arrays
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.AEADBadTagException

data class BackupProgress(
    val fraction: Float,
    val stepText: String,
)

data class BackupSummaryStats(
    val productCount: Int,
    val categoryCount: Int,
    val photoCount: Int,
    val fileSizeBytes: Long,
)

data class SelectedBackupFileInfo(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
)

enum class BackupError {
    INVALID_FILE_EXTENSION,
    INVALID_MAGIC_HEADER,
    WRONG_PASSWORD_OR_CORRUPTED,
    INVALID_MANIFEST,
    STORAGE_IO_ERROR,
}

sealed interface BackupInspectionResult {
    data class Valid(val fileInfo: SelectedBackupFileInfo) : BackupInspectionResult
    data class Invalid(val error: BackupError) : BackupInspectionResult
}

sealed interface BackupOperationResult {
    data class Success(val stats: BackupSummaryStats) : BackupOperationResult
    data class Failure(val error: BackupError) : BackupOperationResult
}

/**
 * 100% offline encrypted `.pxb` backup and atomic restore orchestrator.
 *
 * Archive contents inside the encrypted payload ZIP:
 *  - `manifest.json` — categories, products, share history, and business profile metadata
 *  - `images/<file>` — full-resolution product images
 *  - `profile/<file>` — optional local profile photo and business logo
 */
class LocalBackupManager(
    context: Context,
    private val database: PixoraDatabase,
    private val preferences: PixoraPreferences,
    private val imageStorageManager: ImageStorageManager,
) {
    private val appContext = context.applicationContext

    fun buildDefaultBackupFileName(): String {
        val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return "PIXORA_Backup_$dateStamp$PXB_EXTENSION"
    }

    /**
     * Immediately inspects a SAF-selected document on [Dispatchers.IO], rejecting non-`.pxb`
     * files or files lacking the `"PXB1"` magic header before prompting for decryption.
     */
    suspend fun inspectSelectedBackupFile(uri: Uri): BackupInspectionResult =
        withContext(Dispatchers.IO) {
            try {
                var displayName = ""
                var sizeBytes = -1L

                appContext.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                            displayName = cursor.getString(nameIdx).orEmpty()
                        }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            sizeBytes = cursor.getLong(sizeIdx)
                        }
                    }
                }

                if (displayName.isBlank()) {
                    displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "backup$PXB_EXTENSION"
                }

                if (!displayName.lowercase(Locale.US).endsWith(PXB_EXTENSION)) {
                    return@withContext BackupInspectionResult.Invalid(BackupError.INVALID_FILE_EXTENSION)
                }

                val hasMagic = appContext.contentResolver.openInputStream(uri)?.use { input ->
                    BackupCryptoManager.hasValidMagicHeader(input)
                } ?: false

                if (!hasMagic) {
                    return@withContext BackupInspectionResult.Invalid(BackupError.INVALID_MAGIC_HEADER)
                }

                val resolvedSize = if (sizeBytes > 0L) {
                    sizeBytes
                } else {
                    runCatching {
                        appContext.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
                    }.getOrNull()?.takeIf { it > 0L } ?: 0L
                }

                BackupInspectionResult.Valid(
                    SelectedBackupFileInfo(
                        uri = uri,
                        displayName = displayName,
                        sizeBytes = resolvedSize,
                    ),
                )
            } catch (_: Exception) {
                BackupInspectionResult.Invalid(BackupError.STORAGE_IO_ERROR)
            }
        }

    /**
     * Packages Room data, local business profile, and full-resolution images into an inner ZIP,
     * encrypts it with AES-256-GCM (`PXB1`), and writes it to the SAF [destinationUri].
     *
     * Always wipes [password] and cleans up temporary working files in `finally`.
     */
    suspend fun exportEncryptedBackup(
        destinationUri: Uri,
        password: CharArray,
        onProgress: (BackupProgress) -> Unit,
    ): BackupOperationResult = withContext(Dispatchers.IO) {
        val workDir = File(appContext.cacheDir, "$BACKUP_WORK_DIR/${UUID.randomUUID()}")
        try {
            workDir.mkdirs()
            onProgress(BackupProgress(0.08f, "Preparing catalogue data…"))

            val categories = database.categoryDao().getAllCategories()
            val products = database.productDao().getAllProducts()
            val history = database.shareHistoryDao().getAllHistory()
            val prefsState = preferences.stateFlow.first()
            val profile = prefsState.businessProfile

            val plainZipFile = File(workDir, "payload.zip")
            val encryptedPxbFile = File(workDir, "encrypted$PXB_EXTENSION")

            var packagedPhotoCount = 0
            val imageEntryByProductId = HashMap<Long, String>(products.size)

            ZipOutputStream(BufferedOutputStream(FileOutputStream(plainZipFile))).use { zipOut ->
                // 1. Package full-resolution product images
                val totalPhotos = products.size
                products.forEachIndexed { index, product ->
                    val imageFile = runCatching {
                        imageStorageManager.resolveFile(product.imagePath)
                    }.getOrNull()

                    if (imageFile != null && imageFile.exists() && imageFile.isFile) {
                        val safeName = "${product.id}_${imageFile.name}"
                        val zipEntryPath = "$ZIP_DIR_IMAGES/$safeName"
                        writeFileToZip(zipOut, zipEntryPath, imageFile)
                        imageEntryByProductId[product.id] = zipEntryPath
                        packagedPhotoCount++
                    }

                    val photoFraction = if (totalPhotos > 0) {
                        0.12f + (0.48f * (index + 1).toFloat() / totalPhotos.toFloat())
                    } else {
                        0.50f
                    }
                    onProgress(
                        BackupProgress(
                            fraction = photoFraction,
                            stepText = "Packaging product photos (${index + 1} of $totalPhotos)…",
                        ),
                    )
                }

                // 2. Package optional local profile photo and business logo
                val profilePhotoEntry = writeOptionalProfileAsset(
                    zipOut = zipOut,
                    storedPath = profile.profilePhotoPath,
                    entryPrefix = "profile_photo",
                )
                val businessLogoEntry = writeOptionalProfileAsset(
                    zipOut = zipOut,
                    storedPath = profile.businessLogoPath,
                    entryPrefix = "business_logo",
                )

                // 3. Write manifest.json
                onProgress(BackupProgress(0.65f, "Writing catalogue manifest…"))
                val manifestJson = buildManifestJson(
                    categories = categories,
                    products = products,
                    imageEntryByProductId = imageEntryByProductId,
                    history = history,
                    profile = profile,
                    profilePhotoEntry = profilePhotoEntry,
                    businessLogoEntry = businessLogoEntry,
                )
                zipOut.putNextEntry(ZipEntry(MANIFEST_FILE_NAME))
                zipOut.write(manifestJson.toByteArray(Charsets.UTF_8))
                zipOut.closeEntry()
            }

            // 4. Encrypt inner ZIP into custom PXB1 file (AES-256-GCM + PBKDF2 100k)
            onProgress(BackupProgress(0.76f, "Encrypting backup with AES-256…"))
            BufferedInputStream(FileInputStream(plainZipFile)).use { plainIn ->
                BufferedOutputStream(FileOutputStream(encryptedPxbFile)).use { encOut ->
                    BackupCryptoManager.encryptStream(
                        plainInput = plainIn,
                        encryptedOutput = encOut,
                        password = password,
                    )
                }
            }

            val finalFileSize = encryptedPxbFile.length()

            // 5. Write encrypted .pxb file to SAF destination
            onProgress(BackupProgress(0.90f, "Saving encrypted .pxb file…"))
            val outputStream = appContext.contentResolver.openOutputStream(destinationUri, "wt")
                ?: return@withContext BackupOperationResult.Failure(BackupError.STORAGE_IO_ERROR)

            outputStream.use { destOut ->
                BufferedInputStream(FileInputStream(encryptedPxbFile)).use { pxbIn ->
                    pxbIn.copyTo(destOut)
                    destOut.flush()
                }
            }

            preferences.recordLastBackupMetadata(
                timestampMillis = System.currentTimeMillis(),
                sizeBytes = finalFileSize,
            )

            onProgress(BackupProgress(1.0f, "Encrypted backup saved!"))
            BackupOperationResult.Success(
                BackupSummaryStats(
                    productCount = products.size,
                    categoryCount = categories.size,
                    photoCount = packagedPhotoCount,
                    fileSizeBytes = finalFileSize,
                ),
            )
        } catch (_: Exception) {
            BackupOperationResult.Failure(BackupError.STORAGE_IO_ERROR)
        } finally {
            Arrays.fill(password, '\u0000')
            workDir.deleteRecursively()
        }
    }

    /**
     * Atomically decrypts a `.pxb` backup, verifies `manifest.json`, extracts photos into staging,
     * regenerates grid thumbnails, and replaces local files + Room tables inside a single
     * rollback-safe transaction.
     *
     * Existing catalogue data is NEVER touched if the password is wrong or the file is corrupted.
     */
    suspend fun restoreEncryptedBackup(
        sourceUri: Uri,
        password: CharArray,
        onProgress: (BackupProgress) -> Unit,
    ): BackupOperationResult = withContext(Dispatchers.IO) {
        val workDir = File(appContext.cacheDir, "$RESTORE_WORK_DIR/${UUID.randomUUID()}")
        try {
            workDir.mkdirs()
            val decryptedZipFile = File(workDir, "decrypted.zip")
            val extractedDir = File(workDir, "extracted").apply { mkdirs() }
            val stagedImagesDir = File(workDir, "staged_images").apply { mkdirs() }
            val stagedThumbsDir = File(workDir, "staged_thumbs").apply { mkdirs() }
            val stagedProfileDir = File(workDir, "staged_profile").apply { mkdirs() }

            // 1. Authenticated AES-256-GCM decryption
            onProgress(BackupProgress(0.12f, "Decrypting backup…"))
            val sourceInput = appContext.contentResolver.openInputStream(sourceUri)
                ?: return@withContext BackupOperationResult.Failure(BackupError.STORAGE_IO_ERROR)

            sourceInput.use { encIn ->
                BufferedOutputStream(FileOutputStream(decryptedZipFile)).use { plainOut ->
                    BackupCryptoManager.decryptStream(
                        encryptedInput = BufferedInputStream(encIn),
                        plainOutput = plainOut,
                        password = password,
                    )
                }
            }

            // 2. Safely extract inner ZIP with Zip-Slip path validation
            onProgress(BackupProgress(0.28f, "Verifying archive contents…"))
            extractZipSafely(decryptedZipFile, extractedDir)

            // 3. Parse and validate manifest.json
            val manifestFile = File(extractedDir, MANIFEST_FILE_NAME)
            if (!manifestFile.exists() || !manifestFile.isFile) {
                return@withContext BackupOperationResult.Failure(BackupError.INVALID_MANIFEST)
            }

            val parsedManifest = parseManifest(manifestFile.readText(Charsets.UTF_8))
                ?: return@withContext BackupOperationResult.Failure(BackupError.INVALID_MANIFEST)

            // 4. Stage product photos and regenerate grid thumbnails
            val validCategoryIds = parsedManifest.categories.map { it.id }.toSet()
            val restoredProducts = ArrayList<ProductEntity>(parsedManifest.products.size)
            val totalPhotos = parsedManifest.products.size
            var restoredPhotoCount = 0

            parsedManifest.products.forEachIndexed { index, spec ->
                val uuid = UUID.randomUUID().toString()
                val sourcePhotoFile = spec.imageEntry
                    ?.takeIf { it.isNotBlank() }
                    ?.let { resolveSafeChild(extractedDir, it) }
                    ?.takeIf { it.exists() && it.isFile && it.length() > 0L }

                val extension = sourcePhotoFile?.extension
                    ?.lowercase(Locale.US)
                    ?.takeIf { it in ALLOWED_IMAGE_EXTENSIONS }
                    ?: "jpg"

                val destImageName = "$uuid.$extension"
                val destThumbName = "$uuid.webp"
                val stagedImageFile = File(stagedImagesDir, destImageName)
                val stagedThumbFile = File(stagedThumbsDir, destThumbName)

                if (sourcePhotoFile != null) {
                    sourcePhotoFile.copyTo(stagedImageFile, overwrite = true)
                    imageStorageManager.createThumbnailForFile(
                        sourceFile = stagedImageFile,
                        destThumbFile = stagedThumbFile,
                    )
                    restoredPhotoCount++
                }

                val safeCategoryId = spec.categoryId?.takeIf { it in validCategoryIds }
                restoredProducts.add(
                    ProductEntity(
                        id = spec.id,
                        name = spec.name,
                        colorName = spec.colorName,
                        categoryId = safeCategoryId,
                        imagePath = "${ImageStorageManager.DIR_IMAGES}/$destImageName",
                        thumbnailPath = "${ImageStorageManager.DIR_THUMBS}/$destThumbName",
                        createdAt = spec.createdAt,
                        updatedAt = spec.updatedAt,
                        isFavorite = spec.isFavorite,
                    ),
                )

                val fraction = if (totalPhotos > 0) {
                    0.32f + (0.50f * (index + 1).toFloat() / totalPhotos.toFloat())
                } else {
                    0.80f
                }
                onProgress(
                    BackupProgress(
                        fraction = fraction,
                        stepText = "Decrypting & restoring photos (${index + 1} of $totalPhotos)…",
                    ),
                )
            }

            // 5. Stage optional business profile assets
            val liveProfileDir = File(appContext.filesDir, ImageStorageManager.DIR_PROFILE)
            val stagedProfilePhotoPath = stageOptionalProfileAsset(
                extractedDir = extractedDir,
                entryPath = parsedManifest.profilePhotoEntry,
                stagedProfileDir = stagedProfileDir,
                liveProfileDir = liveProfileDir,
            )
            val stagedBusinessLogoPath = stageOptionalProfileAsset(
                extractedDir = extractedDir,
                entryPath = parsedManifest.businessLogoEntry,
                stagedProfileDir = stagedProfileDir,
                liveProfileDir = liveProfileDir,
            )

            // 6. Atomic commit: rollback-safe directory swap + Room transaction
            onProgress(BackupProgress(0.88f, "Updating offline catalogue…"))
            val liveImagesDir = File(appContext.filesDir, ImageStorageManager.DIR_IMAGES)
            val liveThumbsDir = File(appContext.filesDir, ImageStorageManager.DIR_THUMBS)

            val backupImagesDir = File(workDir, "rollback_images")
            val backupThumbsDir = File(workDir, "rollback_thumbs")
            val backupProfileDir = File(workDir, "rollback_profile")

            val shouldSwapProfile = parsedManifest.businessProfile != null
            var swappedFiles = false

            try {
                swapDirectoryWithRollback(liveImagesDir, stagedImagesDir, backupImagesDir)
                swapDirectoryWithRollback(liveThumbsDir, stagedThumbsDir, backupThumbsDir)
                if (shouldSwapProfile) {
                    swapDirectoryWithRollback(liveProfileDir, stagedProfileDir, backupProfileDir)
                }
                swappedFiles = true

                database.withTransaction {
                    database.cartDao().clearCart()
                    database.shareHistoryDao().clearAllHistory()
                    database.productDao().deleteAllProducts()
                    database.categoryDao().deleteAllCategories()

                    if (parsedManifest.categories.isNotEmpty()) {
                        database.categoryDao().insertCategories(parsedManifest.categories)
                    }
                    if (restoredProducts.isNotEmpty()) {
                        database.productDao().insertProducts(restoredProducts)
                    }
                    if (parsedManifest.shareHistory.isNotEmpty()) {
                        database.shareHistoryDao().insertAllHistory(parsedManifest.shareHistory)
                    }
                }

                parsedManifest.businessProfile?.let { restoredProfile ->
                    preferences.saveBusinessProfile(
                        BusinessProfile(
                            ownerName = restoredProfile.ownerName,
                            businessName = restoredProfile.businessName,
                            profilePhotoPath = stagedProfilePhotoPath,
                            businessLogoPath = stagedBusinessLogoPath,
                        ),
                    )
                }
            } catch (commitError: Exception) {
                if (swappedFiles) {
                    rollbackDirectory(liveImagesDir, backupImagesDir)
                    rollbackDirectory(liveThumbsDir, backupThumbsDir)
                    if (shouldSwapProfile) {
                        rollbackDirectory(liveProfileDir, backupProfileDir)
                    }
                }
                throw commitError
            }

            onProgress(BackupProgress(1.0f, "Catalogue restored!"))
            BackupOperationResult.Success(
                BackupSummaryStats(
                    productCount = restoredProducts.size,
                    categoryCount = parsedManifest.categories.size,
                    photoCount = restoredPhotoCount,
                    fileSizeBytes = decryptedZipFile.length(),
                ),
            )
        } catch (_: AEADBadTagException) {
            BackupOperationResult.Failure(BackupError.WRONG_PASSWORD_OR_CORRUPTED)
        } catch (_: InvalidBackupFormatException) {
            BackupOperationResult.Failure(BackupError.INVALID_MAGIC_HEADER)
        } catch (_: Exception) {
            BackupOperationResult.Failure(BackupError.STORAGE_IO_ERROR)
        } finally {
            Arrays.fill(password, '\u0000')
            workDir.deleteRecursively()
        }
    }

    private fun writeFileToZip(zipOut: ZipOutputStream, entryName: String, sourceFile: File) {
        zipOut.putNextEntry(ZipEntry(entryName))
        BufferedInputStream(FileInputStream(sourceFile)).use { input ->
            input.copyTo(zipOut)
        }
        zipOut.closeEntry()
    }

    private fun writeOptionalProfileAsset(
        zipOut: ZipOutputStream,
        storedPath: String?,
        entryPrefix: String,
    ): String? {
        if (storedPath.isNullOrBlank()) return null
        val file = runCatching { imageStorageManager.resolveFile(storedPath) }.getOrNull()
            ?.takeIf { it.exists() && it.isFile && it.length() > 0L }
            ?: return null
        val ext = file.extension.lowercase(Locale.US).takeIf { it in ALLOWED_IMAGE_EXTENSIONS } ?: "jpg"
        val entryPath = "$ZIP_DIR_PROFILE/${entryPrefix}.$ext"
        writeFileToZip(zipOut, entryPath, file)
        return entryPath
    }

    private fun stageOptionalProfileAsset(
        extractedDir: File,
        entryPath: String?,
        stagedProfileDir: File,
        liveProfileDir: File,
    ): String? {
        if (entryPath.isNullOrBlank()) return null
        val source = resolveSafeChild(extractedDir, entryPath)
            ?.takeIf { it.exists() && it.isFile && it.length() > 0L }
            ?: return null
        val destFileName = source.name
        val stagedFile = File(stagedProfileDir, destFileName)
        source.copyTo(stagedFile, overwrite = true)
        return File(liveProfileDir, destFileName).absolutePath
    }

    private fun extractZipSafely(zipFile: File, targetDir: File) {
        val canonicalTarget = targetDir.canonicalPath
        ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zipIn ->
            while (true) {
                val entry = zipIn.nextEntry ?: break
                val outFile = File(targetDir, entry.name)
                val canonicalOut = outFile.canonicalPath
                if (!canonicalOut.startsWith("$canonicalTarget${File.separator}")) {
                    throw SecurityException("Unsafe archive entry path")
                }

                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.let { parent -> if (!parent.exists()) parent.mkdirs() }
                    BufferedOutputStream(FileOutputStream(outFile)).use { output ->
                        zipIn.copyTo(output)
                    }
                }
                zipIn.closeEntry()
            }
        }
    }

    private fun resolveSafeChild(rootDir: File, relativeEntry: String): File? {
        return runCatching {
            val clean = relativeEntry.trimStart('/')
            val candidate = File(rootDir, clean)
            val rootCanonical = rootDir.canonicalPath
            val candidateCanonical = candidate.canonicalPath
            if (candidateCanonical.startsWith("$rootCanonical${File.separator}")) {
                candidate
            } else {
                null
            }
        }.getOrNull()
    }

    private fun swapDirectoryWithRollback(liveDir: File, stagedDir: File, rollbackDir: File) {
        if (liveDir.exists()) {
            if (!liveDir.renameTo(rollbackDir)) {
                liveDir.copyRecursively(rollbackDir, overwrite = true)
                liveDir.deleteRecursively()
            }
        }
        if (!stagedDir.renameTo(liveDir)) {
            liveDir.mkdirs()
            stagedDir.copyRecursively(liveDir, overwrite = true)
            stagedDir.deleteRecursively()
        }
    }

    private fun rollbackDirectory(liveDir: File, rollbackDir: File) {
        runCatching {
            if (liveDir.exists()) liveDir.deleteRecursively()
            if (rollbackDir.exists()) {
                if (!rollbackDir.renameTo(liveDir)) {
                    liveDir.mkdirs()
                    rollbackDir.copyRecursively(liveDir, overwrite = true)
                }
            }
        }
    }

    private fun buildManifestJson(
        categories: List<CategoryEntity>,
        products: List<ProductEntity>,
        imageEntryByProductId: Map<Long, String>,
        history: List<ShareHistoryEntity>,
        profile: BusinessProfile,
        profilePhotoEntry: String?,
        businessLogoEntry: String?,
    ): String {
        val root = JSONObject().apply {
            put("formatVersion", MANIFEST_FORMAT_VERSION)
            put("appVersion", BuildConfig.VERSION_NAME)
            put("exportedAt", System.currentTimeMillis())

            put(
                "businessProfile",
                JSONObject().apply {
                    put("ownerName", profile.ownerName)
                    put("businessName", profile.businessName)
                    put("profilePhotoEntry", profilePhotoEntry ?: JSONObject.NULL)
                    put("businessLogoEntry", businessLogoEntry ?: JSONObject.NULL)
                },
            )

            put(
                "categories",
                JSONArray().apply {
                    categories.forEach { cat ->
                        put(
                            JSONObject().apply {
                                put("id", cat.id)
                                put("name", cat.name)
                                put("createdAt", cat.createdAt)
                                put("updatedAt", cat.updatedAt)
                            },
                        )
                    }
                },
            )

            put(
                "products",
                JSONArray().apply {
                    products.forEach { product ->
                        put(
                            JSONObject().apply {
                                put("id", product.id)
                                put("name", product.name)
                                put("colorName", product.colorName)
                                put("categoryId", product.categoryId ?: JSONObject.NULL)
                                put("imageEntry", imageEntryByProductId[product.id] ?: JSONObject.NULL)
                                put("createdAt", product.createdAt)
                                put("updatedAt", product.updatedAt)
                                put("isFavorite", product.isFavorite)
                            },
                        )
                    }
                },
            )

            put(
                "shareHistory",
                JSONArray().apply {
                    history.forEach { entry ->
                        put(
                            JSONObject().apply {
                                put("id", entry.id)
                                put("createdAt", entry.createdAt)
                                put("customerName", entry.customerName ?: JSONObject.NULL)
                                put("customerPhone", entry.customerPhone ?: JSONObject.NULL)
                                put("destinationLabel", entry.destinationLabel ?: JSONObject.NULL)
                                put("sharedProductNames", JSONArray(entry.sharedProductNames))
                                put("sharedProductIds", JSONArray(entry.sharedProductIds))
                                put("itemCount", entry.itemCount)
                                put("status", entry.status)
                            },
                        )
                    }
                },
            )
        }
        return root.toString(2)
    }

    private fun parseManifest(rawJson: String): ParsedManifest? = runCatching {
        val root = JSONObject(rawJson)
        val version = root.optInt("formatVersion", -1)
        if (version != MANIFEST_FORMAT_VERSION) return null

        val profileObj = root.optJSONObject("businessProfile")
        val businessProfile = profileObj?.let {
            BusinessProfile(
                ownerName = it.optString("ownerName", ""),
                businessName = it.optString("businessName", ""),
            )
        }
        val profilePhotoEntry = profileObj?.optStringOrNull("profilePhotoEntry")
        val businessLogoEntry = profileObj?.optStringOrNull("businessLogoEntry")

        val categoriesJson = root.optJSONArray("categories") ?: JSONArray()
        val categories = ArrayList<CategoryEntity>(categoriesJson.length())
        for (i in 0 until categoriesJson.length()) {
            val obj = categoriesJson.getJSONObject(i)
            val name = obj.optString("name", "").trim()
            if (name.isEmpty()) continue
            categories.add(
                CategoryEntity(
                    id = obj.getLong("id"),
                    name = name,
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                ),
            )
        }

        val productsJson = root.optJSONArray("products") ?: JSONArray()
        val products = ArrayList<RestoredProductSpec>(productsJson.length())
        for (i in 0 until productsJson.length()) {
            val obj = productsJson.getJSONObject(i)
            val name = obj.optString("name", "").trim()
            val colorName = obj.optString("colorName", "").trim()
            if (name.isEmpty() || colorName.isEmpty()) continue
            products.add(
                RestoredProductSpec(
                    id = obj.getLong("id"),
                    name = name,
                    colorName = colorName,
                    categoryId = if (obj.isNull("categoryId")) null else obj.optLong("categoryId"),
                    imageEntry = obj.optStringOrNull("imageEntry"),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                    isFavorite = obj.optBoolean("isFavorite", false),
                ),
            )
        }

        val historyJson = root.optJSONArray("shareHistory") ?: JSONArray()
        val shareHistory = ArrayList<ShareHistoryEntity>(historyJson.length())
        for (i in 0 until historyJson.length()) {
            val obj = historyJson.getJSONObject(i)
            val namesArr = obj.optJSONArray("sharedProductNames") ?: JSONArray()
            val names = buildList {
                for (j in 0 until namesArr.length()) {
                    add(namesArr.optString(j))
                }
            }
            val idsArr = obj.optJSONArray("sharedProductIds") ?: JSONArray()
            val ids = buildList {
                for (j in 0 until idsArr.length()) {
                    add(idsArr.optLong(j))
                }
            }
            shareHistory.add(
                ShareHistoryEntity(
                    id = obj.getLong("id"),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    customerName = obj.optStringOrNull("customerName"),
                    customerPhone = obj.optStringOrNull("customerPhone"),
                    destinationLabel = obj.optStringOrNull("destinationLabel"),
                    sharedProductNames = names,
                    sharedProductIds = ids,
                    itemCount = obj.optInt("itemCount", names.size),
                    status = obj.optString("status", ShareHistoryEntity.STATUS_SHARE_INITIATED),
                ),
            )
        }

        ParsedManifest(
            categories = categories,
            products = products,
            shareHistory = shareHistory,
            businessProfile = businessProfile,
            profilePhotoEntry = profilePhotoEntry,
            businessLogoEntry = businessLogoEntry,
        )
    }.getOrNull()

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key, "").trim().takeIf { it.isNotEmpty() }
    }

    private data class RestoredProductSpec(
        val id: Long,
        val name: String,
        val colorName: String,
        val categoryId: Long?,
        val imageEntry: String?,
        val createdAt: Long,
        val updatedAt: Long,
        val isFavorite: Boolean,
    )

    private data class ParsedManifest(
        val categories: List<CategoryEntity>,
        val products: List<RestoredProductSpec>,
        val shareHistory: List<ShareHistoryEntity>,
        val businessProfile: BusinessProfile?,
        val profilePhotoEntry: String?,
        val businessLogoEntry: String?,
    )

    companion object {
        const val PXB_EXTENSION = ".pxb"
        private const val MANIFEST_FILE_NAME = "manifest.json"
        private const val MANIFEST_FORMAT_VERSION = 1
        private const val ZIP_DIR_IMAGES = "images"
        private const val ZIP_DIR_PROFILE = "profile"
        private const val BACKUP_WORK_DIR = "pixora_backup_work"
        private const val RESTORE_WORK_DIR = "pixora_restore_work"
        private val ALLOWED_IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "gif")
    }
}
