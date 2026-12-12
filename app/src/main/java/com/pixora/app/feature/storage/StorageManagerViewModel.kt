package com.pixora.app.feature.storage

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pixora.app.core.design.PixoraStorageChartPalette
import com.pixora.app.core.design.StorageChartAppData
import com.pixora.app.core.design.StorageChartUncategorized
import com.pixora.app.core.storage.ImageStorageManager
import com.pixora.app.data.local.dao.CategoryDao
import com.pixora.app.data.local.dao.ProductDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class StorageSliceUi(
    val id: String,
    val label: String,
    val bytes: Long,
    val formattedSize: String,
    val percentage: Float,
    val productCount: Int,
    val color: Color,
    val isAppData: Boolean = false,
)

@Immutable
data class StorageManagerUiState(
    val isLoading: Boolean = true,
    val totalBytes: Long = 0L,
    val totalFormattedSize: String = "0 MB",
    val totalProductCount: Int = 0,
    val slices: List<StorageSliceUi> = emptyList(),
    val selectedSliceId: String? = null,
) {
    val selectedSlice: StorageSliceUi?
        get() = slices.firstOrNull { it.id == selectedSliceId }
}

class StorageManagerViewModel(
    private val productDao: ProductDao,
    private val categoryDao: CategoryDao,
    private val imageStorageManager: ImageStorageManager,
    private val noCategoryLabel: String,
    private val appDataLabel: String,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StorageManagerUiState())
    val uiState: StateFlow<StorageManagerUiState> = _uiState.asStateFlow()

    init {
        refreshStorageBreakdown()
    }

    fun selectSlice(sliceId: String?) {
        _uiState.update { current ->
            val nextId = if (current.selectedSliceId == sliceId) null else sliceId
            current.copy(selectedSliceId = nextId)
        }
    }

    fun refreshStorageBreakdown() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val breakdown = withContext(Dispatchers.IO) {
                val categories = categoryDao.getAllCategories()
                val products = productDao.getAllProducts()
                val categoryMap = categories.associateBy { it.id }

                val bytesByBucket = LinkedHashMap<Long?, Long>()
                val countByBucket = LinkedHashMap<Long?, Int>()
                val countedPaths = HashSet<String>()

                for (product in products) {
                    val bucketKey = if (product.categoryId != null && categoryMap.containsKey(product.categoryId)) {
                        product.categoryId
                    } else {
                        null
                    }

                    var productBytes = 0L
                    listOf(product.imagePath, product.thumbnailPath).forEach { relativePath ->
                        if (relativePath.isNotBlank()) {
                            runCatching {
                                val file = imageStorageManager.resolveFile(relativePath)
                                val canonical = file.canonicalPath
                                if (file.exists() && file.isFile && countedPaths.add(canonical)) {
                                    productBytes += file.length()
                                }
                            }
                        }
                    }

                    bytesByBucket[bucketKey] = (bytesByBucket[bucketKey] ?: 0L) + productBytes
                    countByBucket[bucketKey] = (countByBucket[bucketKey] ?: 0) + 1
                }

                val profileAndAppBytes = imageStorageManager.calculateProfileAndAppDataBytes()

                data class RawBucket(
                    val id: String,
                    val label: String,
                    val bytes: Long,
                    val productCount: Int,
                    val isUncategorized: Boolean,
                    val isAppData: Boolean,
                )

                val rawBuckets = mutableListOf<RawBucket>()

                // Named categories with at least 1 product or bytes > 0
                bytesByBucket.entries
                    .filter { it.key != null }
                    .sortedByDescending { it.value }
                    .forEach { (catId, bytes) ->
                        val cat = categoryMap[catId] ?: return@forEach
                        rawBuckets.add(
                            RawBucket(
                                id = "cat_$catId",
                                label = cat.name,
                                bytes = bytes,
                                productCount = countByBucket[catId] ?: 0,
                                isUncategorized = false,
                                isAppData = false,
                            ),
                        )
                    }

                // Uncategorized ("No Category")
                val uncategorizedBytes = bytesByBucket[null] ?: 0L
                val uncategorizedCount = countByBucket[null] ?: 0
                if (uncategorizedCount > 0 || uncategorizedBytes > 0L) {
                    rawBuckets.add(
                        RawBucket(
                            id = "uncategorized",
                            label = noCategoryLabel,
                            bytes = uncategorizedBytes,
                            productCount = uncategorizedCount,
                            isUncategorized = true,
                            isAppData = false,
                        ),
                    )
                }

                // Profile & App Data
                if (profileAndAppBytes > 0L) {
                    rawBuckets.add(
                        RawBucket(
                            id = "app_data",
                            label = appDataLabel,
                            bytes = profileAndAppBytes,
                            productCount = 0,
                            isUncategorized = false,
                            isAppData = true,
                        ),
                    )
                }

                val sortedBuckets = rawBuckets.sortedByDescending { it.bytes }
                val totalBytes = sortedBuckets.sumOf { it.bytes }

                var paletteIndex = 0
                val slices = sortedBuckets.map { bucket ->
                    val sliceColor = when {
                        bucket.isAppData -> StorageChartAppData
                        bucket.isUncategorized -> StorageChartUncategorized
                        else -> {
                            val c = PixoraStorageChartPalette[paletteIndex % PixoraStorageChartPalette.size]
                            paletteIndex++
                            c
                        }
                    }
                    val pct = if (totalBytes > 0L) {
                        (bucket.bytes.toFloat() / totalBytes.toFloat()) * 100f
                    } else {
                        0f
                    }
                    StorageSliceUi(
                        id = bucket.id,
                        label = bucket.label,
                        bytes = bucket.bytes,
                        formattedSize = ImageStorageManager.formatStorageBytes(bucket.bytes),
                        percentage = pct,
                        productCount = bucket.productCount,
                        color = sliceColor,
                        isAppData = bucket.isAppData,
                    )
                }

                StorageManagerUiState(
                    isLoading = false,
                    totalBytes = totalBytes,
                    totalFormattedSize = ImageStorageManager.formatStorageBytes(totalBytes),
                    totalProductCount = products.size,
                    slices = slices,
                    selectedSliceId = null,
                )
            }

            _uiState.value = breakdown
        }
    }

    companion object {
        fun factory(
            productDao: ProductDao,
            categoryDao: CategoryDao,
            imageStorageManager: ImageStorageManager,
            noCategoryLabel: String,
            appDataLabel: String,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return StorageManagerViewModel(
                    productDao = productDao,
                    categoryDao = categoryDao,
                    imageStorageManager = imageStorageManager,
                    noCategoryLabel = noCategoryLabel,
                    appDataLabel = appDataLabel,
                ) as T
            }
        }
    }
}
