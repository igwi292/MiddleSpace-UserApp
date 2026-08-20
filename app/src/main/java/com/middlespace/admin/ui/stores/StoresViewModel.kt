package com.middlespace.admin.ui.stores

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.middlespace.admin.data.model.CreateStoreRequest
import com.middlespace.admin.data.model.Store
import com.middlespace.admin.data.model.StoreQr
import com.middlespace.admin.data.model.UpdateStoreRequest
import com.middlespace.admin.data.network.ApiClient
import com.middlespace.admin.data.repository.StoreRepository
import com.middlespace.admin.ui.common.buildErrorMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StoresPhase { Loading, Empty, Loaded, Error }

enum class ToggleKind { Active, RequireApproval }

data class EditDraft(
    val name: String,
    val location: String,
    val description: String,
)

data class StoresUiState(
    val phase: StoresPhase = StoresPhase.Loading,
    val store: Store? = null,
    /** Non-null exactly when the user is in inline-edit mode. */
    val draft: EditDraft? = null,
    val savingEdit: Boolean = false,
    /** Which switch is mid-PATCH, if any — used to disable while in flight. */
    val toggleInFlight: ToggleKind? = null,
    /** True while the create-store request is in flight. */
    val creating: Boolean = false,
    val errorMessage: String? = null,
    /** 시연용 QR 카드 상태. 매장 로드 성공 시 자동으로 채워진다. */
    val qr: QrState = QrState.Idle,
)

sealed interface QrState {
    data object Idle : QrState
    data object Loading : QrState
    data class Loaded(val qr: StoreQr) : QrState
    data class Error(val message: String) : QrState
}

sealed interface StoresEvent {
    data class ShowSnackbar(val message: String) : StoresEvent
}

class StoresViewModel(
    private val storeRepository: StoreRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StoresUiState())
    val uiState: StateFlow<StoresUiState> = _uiState.asStateFlow()

    private val _events = Channel<StoresEvent>(Channel.BUFFERED)
    val events: Flow<StoresEvent> = _events.receiveAsFlow()

    init { load() }

    fun load() {
        _uiState.update {
            it.copy(phase = StoresPhase.Loading, errorMessage = null, qr = QrState.Idle)
        }
        viewModelScope.launch {
            storeRepository.fetchMyStore()
                .onSuccess { store ->
                    _uiState.update {
                        it.copy(
                            phase = if (store == null) StoresPhase.Empty else StoresPhase.Loaded,
                            store = store,
                            draft = null,
                        )
                    }
                    // 매장이 있으면 QR을 이어서 자동 로드 — 시연 진입점이라
                    // 사용자가 별도 액션 없이 바로 볼 수 있어야 한다.
                    store?.slug?.takeIf { it.isNotBlank() }?.let { loadQr(it) }
                }
                .onFailure { t ->
                    _uiState.update {
                        it.copy(
                            phase = StoresPhase.Error,
                            errorMessage = buildErrorMessage(
                                "매장 정보를 불러오지 못했습니다.",
                                t,
                            ),
                        )
                    }
                }
        }
    }

    /**
     * QR만 재요청. 상세 카드의 [다시 시도] 버튼에서 사용. slug가 없으면(=매장이
     * 없거나 아직 로드 전) 무시한다.
     */
    fun retryQr() {
        val slug = _uiState.value.store?.slug ?: return
        if (slug.isBlank()) return
        loadQr(slug)
    }

    private fun loadQr(slug: String) {
        _uiState.update { it.copy(qr = QrState.Loading) }
        viewModelScope.launch {
            storeRepository.fetchQr(slug)
                .onSuccess { qr -> _uiState.update { it.copy(qr = QrState.Loaded(qr)) } }
                .onFailure { t ->
                    _uiState.update {
                        it.copy(
                            qr = QrState.Error(
                                buildErrorMessage("QR 코드를 불러오지 못했습니다.", t)
                            )
                        )
                    }
                }
        }
    }

    // ---- inline edit ----

    fun startEdit() {
        val store = _uiState.value.store ?: return
        _uiState.update {
            it.copy(draft = EditDraft(store.name, store.location, store.description))
        }
    }

    fun cancelEdit() {
        _uiState.update { it.copy(draft = null) }
    }

    fun onDraftNameChange(v: String) = updateDraft { copy(name = v) }
    fun onDraftLocationChange(v: String) = updateDraft { copy(location = v) }
    fun onDraftDescriptionChange(v: String) = updateDraft { copy(description = v) }

    private inline fun updateDraft(mutate: EditDraft.() -> EditDraft) {
        _uiState.update { state ->
            state.draft?.let { state.copy(draft = it.mutate()) } ?: state
        }
    }

    fun saveEdit() {
        val state = _uiState.value
        val store = state.store ?: return
        val draft = state.draft ?: return

        _uiState.update { it.copy(savingEdit = true) }
        viewModelScope.launch {
            storeRepository.update(
                slug = store.slug,
                request = UpdateStoreRequest(
                    name = draft.name.trim().takeIf { it != store.name },
                    location = draft.location.trim().takeIf { it != store.location },
                    description = draft.description.trim().takeIf { it != store.description },
                ),
            )
                .onSuccess { updated ->
                    _uiState.update {
                        it.copy(store = updated, draft = null, savingEdit = false)
                    }
                    _events.send(StoresEvent.ShowSnackbar("매장 정보가 저장되었습니다."))
                }
                .onFailure {
                    _uiState.update { it.copy(savingEdit = false) }
                    _events.send(StoresEvent.ShowSnackbar("저장에 실패했습니다."))
                }
        }
    }

    // ---- toggle switches (optimistic, revert on failure) ----

    fun toggleActive(newValue: Boolean) = patchToggle(
        kind = ToggleKind.Active,
        applyLocal = { it.copy(isActive = newValue) },
        request = UpdateStoreRequest(isActive = newValue),
        failureMsg = "매장 공개 설정 변경에 실패했습니다.",
    )

    fun toggleRequireApproval(newValue: Boolean) = patchToggle(
        kind = ToggleKind.RequireApproval,
        applyLocal = { it.copy(requireApproval = newValue) },
        request = UpdateStoreRequest(requireApproval = newValue),
        failureMsg = "승인 설정 변경에 실패했습니다.",
    )

    private fun patchToggle(
        kind: ToggleKind,
        applyLocal: (Store) -> Store,
        request: UpdateStoreRequest,
        failureMsg: String,
    ) {
        val current = _uiState.value.store ?: return
        if (_uiState.value.toggleInFlight != null) return  // prevent double-taps

        val optimistic = applyLocal(current)
        _uiState.update { it.copy(store = optimistic, toggleInFlight = kind) }

        viewModelScope.launch {
            storeRepository.update(current.slug, request)
                .onSuccess { updated ->
                    _uiState.update { it.copy(store = updated, toggleInFlight = null) }
                }
                .onFailure {
                    // Revert to the pre-optimistic value.
                    _uiState.update { it.copy(store = current, toggleInFlight = null) }
                    _events.send(StoresEvent.ShowSnackbar(failureMsg))
                }
        }
    }

    // ---- create ----

    /**
     * Creates a new store. On success, closes any open dialog (caller
     * responsibility) and reloads the store detail via [load] so the screen
     * flips from Empty → Loaded with fully-normalized data.
     * [onSuccess] fires only after the reload is queued; the modal typically
     * uses it as a signal to dismiss itself.
     */
    fun create(request: CreateStoreRequest, onSuccess: () -> Unit = {}) {
        if (_uiState.value.creating) return
        _uiState.update { it.copy(creating = true) }
        viewModelScope.launch {
            storeRepository.create(request)
                .onSuccess {
                    _uiState.update { it.copy(creating = false) }
                    _events.send(StoresEvent.ShowSnackbar("매장이 등록되었습니다."))
                    load()
                    onSuccess()
                }
                .onFailure {
                    _uiState.update { it.copy(creating = false) }
                    _events.send(StoresEvent.ShowSnackbar("매장 등록에 실패했습니다."))
                }
        }
    }

    fun notifyCopied(succeeded: Boolean) {
        viewModelScope.launch {
            _events.send(
                StoresEvent.ShowSnackbar(
                    if (succeeded) "링크가 복사되었습니다." else "복사에 실패했습니다."
                )
            )
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                StoresViewModel(StoreRepository(ApiClient.storesApi))
            }
        }
    }
}

