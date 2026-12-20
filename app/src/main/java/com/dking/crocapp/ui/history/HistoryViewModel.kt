package com.dking.crocapp.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dking.crocapp.CrocApp
import com.dking.crocapp.data.db.TransferHistory
import com.dking.crocapp.data.db.TransferType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

data class HistoryBatch(
    val id: Long,
    val primary: TransferHistory,
    val items: List<TransferHistory>,
    val totalSize: Long
) {
    val isMultiFile: Boolean get() = items.size > 1
    val isFavorite: Boolean get() = items.any { it.isFavorite }
}

data class HistoryUiState(
    val batches: List<HistoryBatch> = emptyList(),
    val filter: HistoryFilter = HistoryFilter.ALL,
    val searchQuery: String = ""
)

enum class HistoryFilter {
    ALL, SENT, RECEIVED, STORED, FAVORITES
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = (application as CrocApp).database.transferHistoryDao()

    private val filterFlow = MutableStateFlow(HistoryFilter.ALL)
    private val searchQueryFlow = MutableStateFlow("")

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                filterFlow,
                searchQueryFlow.debounce(150).distinctUntilChanged()
            ) { filter, query -> filter to query }
                .flatMapLatest { (filter, query) ->
                    when {
                        query.isNotBlank() -> dao.searchTransfers(query)
                        filter == HistoryFilter.FAVORITES -> dao.getFavorites()
                        filter == HistoryFilter.SENT -> dao.getTransfersByType(TransferType.SEND)
                        filter == HistoryFilter.RECEIVED -> dao.getTransfersByType(TransferType.RECEIVE)
                        filter == HistoryFilter.STORED -> dao.getStoredTransfers()
                        else -> dao.getAllTransfers()
                    }
                }
                .map { transfers -> groupTransfers(transfers) }
                .flowOn(Dispatchers.Default)
                .collect { batches ->
                    _uiState.update { it.copy(batches = batches) }
                }
        }
    }

    fun setFilter(filter: HistoryFilter) {
        filterFlow.value = filter
        _uiState.update { it.copy(filter = filter) }
    }

    fun setSearchQuery(query: String) {
        searchQueryFlow.value = query
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleFavorite(batch: HistoryBatch) {
        val targetFavorite = !batch.isFavorite
        viewModelScope.launch {
            batch.items.forEach { entry ->
                dao.toggleFavorite(entry.id, targetFavorite)
            }
        }
    }

    fun deleteBatch(batch: HistoryBatch) {
        viewModelScope.launch {
            batch.items.forEach { entry ->
                dao.delete(entry)
            }
        }
    }

    fun revokeStoredTransfer(transfer: TransferHistory, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        val storeId = transfer.storeId ?: return
        viewModelScope.launch {
            val app = getApplication<CrocApp>()
            val crocProcess = com.dking.crocapp.croc.CrocProcess(
                app,
                com.dking.crocapp.croc.CrocBinaryManager(app),
                com.dking.crocapp.data.preferences.UserPreferencesRepository(app)
            )
            val result = crocProcess.revokeStore(storeId)
            result.onSuccess { msg ->
                dao.markAsRevoked(transfer.id)
                onResult(true, msg)
            }.onFailure { err ->
                onResult(false, err.message ?: "Revoke failed")
            }
        }
    }

    companion object {
        private const val BATCH_WINDOW_MS = 5_000L

        /**
         * Groups consecutive per-file [TransferHistory] rows from a single multi-file transfer
         * into one [HistoryBatch], preserving backward compatibility with existing DB rows.
         */
        internal fun groupTransfers(transfers: List<TransferHistory>): List<HistoryBatch> {
            if (transfers.isEmpty()) return emptyList()
            val groups = mutableListOf<MutableList<TransferHistory>>()
            for (entry in transfers) {
                val currentGroup = groups.lastOrNull()
                val prev = currentGroup?.lastOrNull()
                val sameBatch = prev != null &&
                    !prev.isStored &&
                    !entry.isStored &&
                    prev.type == entry.type &&
                    prev.status == entry.status &&
                    prev.code.isNotBlank() &&
                    prev.code == entry.code &&
                    abs(prev.timestamp - entry.timestamp) <= BATCH_WINDOW_MS
                if (sameBatch) {
                    currentGroup!!.add(entry)
                } else {
                    groups.add(mutableListOf(entry))
                }
            }
            return groups.map { items ->
                val primary = items.first()
                // Older Receive records saved total transfer bytes on every row rather than per-file size.
                val totalSize = if (items.size > 1 && primary.type == TransferType.RECEIVE &&
                    items.all { it.fileSize == primary.fileSize }
                ) {
                    primary.fileSize
                } else {
                    items.sumOf { it.fileSize }
                }
                HistoryBatch(
                    id = primary.id,
                    primary = primary,
                    items = items,
                    totalSize = totalSize
                )
            }
        }
    }
}
