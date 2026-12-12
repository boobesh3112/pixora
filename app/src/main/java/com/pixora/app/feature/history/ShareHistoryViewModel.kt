package com.pixora.app.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pixora.app.data.local.entity.ShareHistoryEntity
import com.pixora.app.data.repository.ShareHistoryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ShareHistoryItemUi(
    val id: Long,
    val formattedDateTime: String,
    val customerName: String?,
    val customerPhone: String?,
    val destinationLabel: String?,
    val sharedProductNames: List<String>,
    val status: String,
)

data class ShareHistoryUiState(
    val isLoading: Boolean = true,
    val entries: List<ShareHistoryItemUi> = emptyList(),
)

class ShareHistoryViewModel(
    private val shareHistoryRepository: ShareHistoryRepository,
) : ViewModel() {

    val uiState: StateFlow<ShareHistoryUiState> = shareHistoryRepository.history
        .map { entities ->
            ShareHistoryUiState(
                isLoading = false,
                entries = entities.map(::toUiItem),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ShareHistoryUiState(),
        )

    fun clearHistory(onCleared: () -> Unit) {
        viewModelScope.launch {
            shareHistoryRepository.clearHistory()
            onCleared()
        }
    }

    private fun toUiItem(entity: ShareHistoryEntity): ShareHistoryItemUi {
        val customDestination = entity.destinationLabel
            ?.trim()
            ?.takeIf {
                it.isNotEmpty() && !it.equals(ShareHistoryRepository.DEFAULT_DESTINATION, ignoreCase = true)
            }

        return ShareHistoryItemUi(
            id = entity.id,
            formattedDateTime = formatTimestamp(entity.createdAt),
            customerName = entity.customerName?.trim()?.takeIf { it.isNotEmpty() },
            customerPhone = entity.customerPhone?.trim()?.takeIf { it.isNotEmpty() },
            destinationLabel = customDestination,
            sharedProductNames = entity.sharedProductNames,
            status = entity.status.ifBlank { ShareHistoryEntity.STATUS_SHARE_INITIATED },
        )
    }

    private fun formatTimestamp(epochMillis: Long): String {
        val formatter = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())
        return formatter.format(Date(epochMillis))
    }

    companion object {
        fun factory(
            shareHistoryRepository: ShareHistoryRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ShareHistoryViewModel(
                    shareHistoryRepository = shareHistoryRepository,
                ) as T
            }
        }
    }
}
