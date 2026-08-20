package com.middlespace.admin.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.middlespace.admin.data.model.Report
import com.middlespace.admin.data.model.ReportAction
import com.middlespace.admin.data.model.ReportStatus
import com.middlespace.admin.data.network.ApiClient
import com.middlespace.admin.data.repository.RecordsRepository
import com.middlespace.admin.data.repository.ReportFilter
import com.middlespace.admin.data.repository.ReportsRepository
import com.middlespace.admin.ui.common.buildErrorMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ReportsPhase { Loading, Loaded, Error }

data class ReportsUiState(
    val filter: ReportFilter = ReportFilter.All,
    val phase: ReportsPhase = ReportsPhase.Loading,
    val reports: List<Report> = emptyList(),
    /** ID of the report currently being processed (2-step or single-step
     *  action). While non-null, ALL action buttons across the list are
     *  disabled — prevents fan-out chaos of concurrent PATCHes. */
    val processingId: Int? = null,
    val errorMessage: String? = null,
)

sealed interface ReportsEvent {
    data class ShowSnackbar(val message: String) : ReportsEvent
}

class ReportsViewModel(
    private val reportsRepository: ReportsRepository,
    private val recordsRepository: RecordsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportsUiState())
    val uiState: StateFlow<ReportsUiState> = _uiState.asStateFlow()

    private val _events = Channel<ReportsEvent>(Channel.BUFFERED)
    val events: Flow<ReportsEvent> = _events.receiveAsFlow()

    // spec §8.11 "requestIdRef로 요청 순서 관리 (경합 방지)".
    //
    // Every load() bumps [latestLoadId]. When a completed request's local
    // token doesn't match, we drop its result on the floor. Combined with
    // Job.cancel() on the previous load, this is belt-and-suspenders: even
    // if cancellation is missed in a narrow window (network already returned,
    // callback about to run), the token check keeps us from applying a stale
    // response after the user has picked a different filter.
    private var latestLoadId: Long = 0L
    private var loadJob: Job? = null

    init { load() }

    fun selectFilter(filter: ReportFilter) {
        if (filter == _uiState.value.filter) return
        _uiState.update { it.copy(filter = filter) }
        load()
    }

    fun load() {
        val myId = ++latestLoadId
        val filter = _uiState.value.filter
        loadJob?.cancel()

        _uiState.update { it.copy(phase = ReportsPhase.Loading, errorMessage = null) }

        loadJob = viewModelScope.launch {
            val result = reportsRepository.fetchReports(filter)
            if (myId != latestLoadId) return@launch  // stale — a newer load has started

            result
                .onSuccess { reports ->
                    _uiState.update {
                        it.copy(phase = ReportsPhase.Loaded, reports = reports)
                    }
                }
                .onFailure { t ->
                    _uiState.update {
                        it.copy(
                            phase = ReportsPhase.Error,
                            errorMessage = buildErrorMessage(
                                "신고 목록을 불러오지 못했습니다.",
                                t,
                            ),
                        )
                    }
                }
        }
    }

    // ---- Actions ----

    /**
     * Two-step: hide the reported memory, then flip the report to
     * `resolved / hide`. If step 1 succeeds but step 2 fails we surface a
     * distinct message per spec §8.11 — the caller has already been
     * partially applied and the operator needs to know.
     * Regardless of outcome we always reload afterwards.
     */
    fun hideReportedMemory(report: Report) = performProcessing(report.id) {
        val step1 = recordsRepository.hide(report.recordUuid)
        if (step1.isFailure) {
            _events.send(ReportsEvent.ShowSnackbar("메모 숨김 처리에 실패했습니다."))
            return@performProcessing
        }
        val step2 = reportsRepository.updateReport(
            id = report.id,
            status = ReportStatus.RESOLVED,
            action = ReportAction.HIDE,
        )
        if (step2.isFailure) {
            _events.send(
                ReportsEvent.ShowSnackbar(
                    "메모는 숨김되었지만 신고 상태 업데이트에 실패했습니다."
                )
            )
        }
    }

    /** Same 2-step shape as [hideReportedMemory] but for delete. Confirmation
     *  is the caller's responsibility (dialog lives in the composable). */
    fun deleteReportedMemory(report: Report) = performProcessing(report.id) {
        val step1 = recordsRepository.delete(report.recordUuid)
        if (step1.isFailure) {
            _events.send(ReportsEvent.ShowSnackbar("메모 삭제에 실패했습니다."))
            return@performProcessing
        }
        val step2 = reportsRepository.updateReport(
            id = report.id,
            status = ReportStatus.RESOLVED,
            action = ReportAction.DELETE,
        )
        if (step2.isFailure) {
            _events.send(
                ReportsEvent.ShowSnackbar(
                    "메모는 삭제되었지만 신고 상태 업데이트에 실패했습니다."
                )
            )
        }
    }

    /** Single-step: mark the report itself as dismissed, leave the memory. */
    fun dismissReport(report: Report) = performProcessing(report.id) {
        val result = reportsRepository.updateReport(
            id = report.id,
            status = ReportStatus.DISMISSED,
        )
        if (result.isFailure) {
            _events.send(ReportsEvent.ShowSnackbar("신고 반려에 실패했습니다."))
        }
    }

    /**
     * Single-step: 신고 자체만 처리완료로 표시. 메모는 손대지 않는다 — 실제
     * 삭제/숨김이 필요 없다고 판단한 케이스(중복 신고, 낮은 심각도 등)에 씀.
     * 별도 action 값 없이 status만 보낸다.
     */
    fun resolveReport(report: Report) = performProcessing(report.id) {
        val result = reportsRepository.updateReport(
            id = report.id,
            status = ReportStatus.RESOLVED,
        )
        if (result.isFailure) {
            _events.send(ReportsEvent.ShowSnackbar("처리완료 표시에 실패했습니다."))
        }
    }

    /**
     * Common shell around every action:
     *   - guard against concurrent processing (single global slot)
     *   - flip [processingId] on/off around the block
     *   - unconditionally reload afterwards (spec §8.11: "각 액션 후 무조건
     *     loadReports()")
     * The block returns nothing but is expected to emit snackbar events for
     * any failure it wants surfaced.
     */
    private fun performProcessing(id: Int, block: suspend () -> Unit): Job? {
        if (_uiState.value.processingId != null) return null
        _uiState.update { it.copy(processingId = id) }
        return viewModelScope.launch {
            try {
                block()
            } finally {
                _uiState.update { it.copy(processingId = null) }
                load()  // unconditional refresh
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ReportsViewModel(
                    reportsRepository = ReportsRepository(ApiClient.reportsApi),
                    recordsRepository = RecordsRepository(ApiClient.recordsApi),
                )
            }
        }
    }
}
