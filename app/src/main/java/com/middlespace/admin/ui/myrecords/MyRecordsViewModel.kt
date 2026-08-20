package com.middlespace.admin.ui.myrecords

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.middlespace.admin.data.model.StoreRecord
import com.middlespace.admin.data.network.ApiClient
import com.middlespace.admin.data.repository.RecordsRepository
import com.middlespace.admin.data.repository.StoreRepository
import com.middlespace.admin.ui.common.buildErrorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.OffsetDateTime

enum class MyRecordsPhase { Loading, NoStore, Loaded, Error }

data class MyRecordsUiState(
    val phase: MyRecordsPhase = MyRecordsPhase.Loading,
    /** Full unfiltered list as returned by the server. */
    val allRecords: List<StoreRecord> = emptyList(),
    /** Records after applying the client-side date filter — this is what the
     *  grid renders. Kept in state (rather than derived at read time) so the
     *  compose layer doesn't recompute on every recomposition. */
    val visibleRecords: List<StoreRecord> = emptyList(),
    val fromDate: LocalDate? = null,
    val toDate: LocalDate? = null,
    /** Non-null while the detail modal is open. */
    val selectedRecord: StoreRecord? = null,
    val errorMessage: String? = null,
)

class MyRecordsViewModel(
    private val storeRepository: StoreRepository,
    private val recordsRepository: RecordsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MyRecordsUiState())
    val uiState: StateFlow<MyRecordsUiState> = _uiState.asStateFlow()

    init { load() }

    /**
     * Two-step load per spec §8.9: fetchMyStore() gates the records fetch —
     * if the owner has no store yet the screen must show a friendly notice
     * instead of an empty grid. Records are only requested once we know a
     * store exists.
     */
    fun load() {
        _uiState.update { it.copy(phase = MyRecordsPhase.Loading, errorMessage = null) }
        viewModelScope.launch {
            storeRepository.fetchMyStore()
                .onSuccess { store ->
                    if (store == null) {
                        _uiState.update {
                            it.copy(
                                phase = MyRecordsPhase.NoStore,
                                allRecords = emptyList(),
                                visibleRecords = emptyList(),
                            )
                        }
                    } else {
                        loadRecords()
                    }
                }
                .onFailure { t ->
                    _uiState.update {
                        it.copy(
                            phase = MyRecordsPhase.Error,
                            errorMessage = buildErrorMessage(
                                "매장 정보를 불러오지 못했습니다.",
                                t,
                            ),
                        )
                    }
                }
        }
    }

    private suspend fun loadRecords() {
        recordsRepository.fetchAll()
            .onSuccess { records ->
                _uiState.update { state ->
                    state.copy(
                        phase = MyRecordsPhase.Loaded,
                        allRecords = records,
                        visibleRecords = applyDateFilter(records, state.fromDate, state.toDate),
                    )
                }
            }
            .onFailure { t ->
                _uiState.update {
                    it.copy(
                        phase = MyRecordsPhase.Error,
                        errorMessage = buildErrorMessage(
                            "기록을 불러오지 못했습니다.",
                            t,
                        ),
                    )
                }
            }
    }

    // ---- Date filter (client-side) ----

    fun setFromDate(date: LocalDate?) {
        _uiState.update { state ->
            state.copy(
                fromDate = date,
                visibleRecords = applyDateFilter(state.allRecords, date, state.toDate),
            )
        }
    }

    fun setToDate(date: LocalDate?) {
        _uiState.update { state ->
            state.copy(
                toDate = date,
                visibleRecords = applyDateFilter(state.allRecords, state.fromDate, date),
            )
        }
    }

    fun resetDateFilter() {
        _uiState.update { state ->
            state.copy(
                fromDate = null,
                toDate = null,
                visibleRecords = state.allRecords,
            )
        }
    }

    // ---- Modal ----

    fun openRecord(record: StoreRecord) {
        _uiState.update { it.copy(selectedRecord = record) }
    }

    fun closeRecord() {
        _uiState.update { it.copy(selectedRecord = null) }
    }

    // ---- helpers ----

    private fun applyDateFilter(
        records: List<StoreRecord>,
        from: LocalDate?,
        to: LocalDate?,
    ): List<StoreRecord> {
        if (from == null && to == null) return records
        return records.filter { record ->
            // Records with unparseable timestamps still show up — safer than
            // silently dropping them when the server hands back an oddly
            // formatted date.
            val recordDate = parseIsoDate(record.createdAt) ?: return@filter true
            val fromOk = from?.let { !recordDate.isBefore(it) } ?: true
            val toOk = to?.let { !recordDate.isAfter(it) } ?: true
            fromOk && toOk
        }
    }

    private fun parseIsoDate(iso: String?): LocalDate? {
        if (iso.isNullOrBlank()) return null
        return runCatching { OffsetDateTime.parse(iso).toLocalDate() }.getOrNull()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                MyRecordsViewModel(
                    storeRepository = StoreRepository(ApiClient.storesApi),
                    recordsRepository = RecordsRepository(ApiClient.recordsApi),
                )
            }
        }
    }
}
