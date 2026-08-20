package com.middlespace.admin.ui.records

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.middlespace.admin.data.model.StoreRecord
import com.middlespace.admin.data.network.ApiClient
import com.middlespace.admin.data.repository.RecordFilter
import com.middlespace.admin.data.repository.RecordsRepository
import com.middlespace.admin.ui.common.buildErrorMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RecordsPhase { Loading, Loaded, Error }

data class RecordsUiState(
    val filter: RecordFilter = RecordFilter.Reported,
    val phase: RecordsPhase = RecordsPhase.Loading,
    val records: List<StoreRecord> = emptyList(),
    /** UUID of the record whose action is currently in flight, if any.
     *  Used to disable the row's action buttons and show a spinner. */
    val actionInFlight: String? = null,
    val errorMessage: String? = null,
)

sealed interface RecordsEvent {
    data class ShowSnackbar(val message: String) : RecordsEvent
}

class RecordsViewModel(
    private val recordsRepository: RecordsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecordsUiState())
    val uiState: StateFlow<RecordsUiState> = _uiState.asStateFlow()

    private val _events = Channel<RecordsEvent>(Channel.BUFFERED)
    val events: Flow<RecordsEvent> = _events.receiveAsFlow()

    // Same "queueMicrotask analog" reasoning as DashboardViewModel: fetching
    // in init keeps the initial load tied to the ViewModel lifecycle rather
    // than recomposition.
    init { load() }

    fun selectFilter(filter: RecordFilter) {
        if (filter == _uiState.value.filter) return
        _uiState.update { it.copy(filter = filter) }
        load()
    }

    fun load() {
        val filter = _uiState.value.filter
        _uiState.update { it.copy(phase = RecordsPhase.Loading, errorMessage = null) }
        viewModelScope.launch {
            recordsRepository.fetchRecords(filter)
                .onSuccess { records ->
                    _uiState.update {
                        it.copy(phase = RecordsPhase.Loaded, records = records)
                    }
                }
                .onFailure { t ->
                    _uiState.update {
                        it.copy(
                            phase = RecordsPhase.Error,
                            errorMessage = buildErrorMessage(
                                "기록을 불러오지 못했습니다.",
                                t,
                            ),
                        )
                    }
                }
        }
    }

    fun approve(uuid: String) = performAction(uuid, "승인") { recordsRepository.approve(uuid) }
    fun hide(uuid: String)    = performAction(uuid, "숨김") { recordsRepository.hide(uuid) }
    fun reject(uuid: String)  = performAction(uuid, "거절") { recordsRepository.reject(uuid) }
    fun delete(uuid: String)  = performAction(uuid, "삭제") { recordsRepository.delete(uuid) }

    private fun performAction(
        uuid: String,
        actionLabel: String,
        block: suspend () -> Result<Unit>,
    ) {
        if (_uiState.value.actionInFlight != null) return
        _uiState.update { it.copy(actionInFlight = uuid) }
        viewModelScope.launch {
            block()
                .onSuccess {
                    _uiState.update { it.copy(actionInFlight = null) }
                    // spec §8.10: 액션 실행 후 loadRecords() 재호출
                    load()
                }
                .onFailure {
                    _uiState.update { it.copy(actionInFlight = null) }
                    _events.send(RecordsEvent.ShowSnackbar("$actionLabel 처리에 실패했습니다."))
                }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                RecordsViewModel(RecordsRepository(ApiClient.recordsApi))
            }
        }
    }
}
