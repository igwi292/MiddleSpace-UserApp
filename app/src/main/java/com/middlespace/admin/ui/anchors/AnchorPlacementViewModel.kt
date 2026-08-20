package com.middlespace.admin.ui.anchors

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.middlespace.admin.data.model.Anchor
import com.middlespace.admin.data.model.AnchorRequest
import com.middlespace.admin.data.network.ApiClient
import com.middlespace.admin.data.repository.AnchorRepository
import com.middlespace.admin.ui.navigation.AppRoutes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 배치 영역이 실제로 나타내는 매장 크기(가로/세로 미터).
 * 화면 ↔ 미터 변환의 유일한 상수.
 */
const val ROOM_SIZE_M: Float = 10f

/** 앵커 타입 상수. 서버 choices와 일치. */
object AnchorType {
    const val MENU = "menu"
    const val COUPON = "coupon"
    const val NOTICE = "notice"
    const val NPC = "npc"
    const val CUSTOM = "custom"
}

/**
 * 타입별 기본 높이(y, m). UI에는 노출하지 않고 자동 부여한다 — 벽면(메뉴판/공지)이나
 * 눈높이(쿠폰), 바닥(NPC) 같은 상식적 배치를 흉내낸다.
 */
private fun defaultY(type: String): Float = when (type) {
    AnchorType.MENU -> 1.2f
    AnchorType.COUPON -> 1.5f
    AnchorType.NOTICE -> 2.0f
    AnchorType.NPC -> 0.0f
    else -> 1.0f
}

data class AnchorPlacementUiState(
    val slug: String,
    val anchors: List<Anchor> = emptyList(),
    val selectedType: String = AnchorType.MENU,
    val isLoading: Boolean = false,
    val editing: Anchor? = null,
    /** 새로 배치할 (x, z) 좌표 — 미터. 배치 시트가 열려 있을 때만 non-null. */
    val pendingPosition: Pair<Float, Float>? = null,
    val error: String? = null,
) {
    /** 편집 시트가 열려 있는지 (신규 배치 or 기존 편집). */
    val isSheetOpen: Boolean get() = editing != null || pendingPosition != null
}

class AnchorPlacementViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: AnchorRepository,
) : ViewModel() {

    private val slug: String = savedStateHandle.get<String>(AppRoutes.ARG_SLUG).orEmpty()

    private val _uiState = MutableStateFlow(AnchorPlacementUiState(slug = slug))
    val uiState: StateFlow<AnchorPlacementUiState> = _uiState.asStateFlow()

    init { load() }

    fun load() {
        if (slug.isBlank()) {
            _uiState.update { it.copy(error = "잘못된 매장입니다.") }
            return
        }
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            repository.list(slug)
                .onSuccess { list ->
                    _uiState.update { it.copy(anchors = list, isLoading = false) }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(isLoading = false, error = "앵커를 불러오지 못했습니다.")
                    }
                }
        }
    }

    fun selectType(type: String) {
        _uiState.update { it.copy(selectedType = type) }
    }

    /**
     * 배치 영역 빈 곳을 탭하면 호출. 실제 저장은 시트에서 [save]까지 완료된 뒤.
     * 편집 중이던 항목이 있으면 그대로 두지 않고 대체 — 두 시트가 겹치는 일이 없도록.
     */
    fun placeAt(x: Float, z: Float) {
        _uiState.update {
            it.copy(pendingPosition = x to z, editing = null)
        }
    }

    fun startEdit(anchor: Anchor) {
        _uiState.update { it.copy(editing = anchor, pendingPosition = null) }
    }

    fun dismissSheet() {
        _uiState.update { it.copy(editing = null, pendingPosition = null) }
    }

    /**
     * 시트의 [저장] 버튼. editing != null 이면 PATCH, pendingPosition != null 이면 POST.
     * 성공하면 시트를 닫고 목록을 재조회한다 — 낙관적 업데이트 없이 단순하게.
     */
    fun save(title: String, body: String) {
        val state = _uiState.value
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) {
            _uiState.update { it.copy(error = "제목을 입력해주세요.") }
            return
        }
        val trimmedBody = body.trim()

        viewModelScope.launch {
            val result = when {
                state.editing != null -> repository.update(
                    id = state.editing.id,
                    body = AnchorRequest(title = trimmedTitle, body = trimmedBody),
                )
                state.pendingPosition != null -> {
                    val (x, z) = state.pendingPosition
                    repository.create(
                        slug = slug,
                        body = AnchorRequest(
                            anchorType = state.selectedType,
                            title = trimmedTitle,
                            body = trimmedBody,
                            anchorX = x,
                            anchorY = defaultY(state.selectedType),
                            anchorZ = z,
                            rotationY = 0f,
                            scale = 1f,
                        ),
                    )
                }
                else -> return@launch
            }
            result
                .onSuccess {
                    _uiState.update { it.copy(editing = null, pendingPosition = null) }
                    load()
                }
                .onFailure {
                    _uiState.update { it.copy(error = "저장에 실패했습니다.") }
                }
        }
    }

    /**
     * 드래그 종료 시 호출. 시트를 열지 않고 좌표만 즉시 PATCH한다.
     * y/rotation/scale은 건드리지 않는다.
     */
    fun move(id: String, x: Float, z: Float) {
        viewModelScope.launch {
            repository.update(
                id = id,
                body = AnchorRequest(anchorX = x, anchorZ = z),
            )
                .onSuccess { load() }
                .onFailure {
                    _uiState.update { it.copy(error = "위치 저장에 실패했습니다.") }
                    load() // 서버 상태로 되돌리기 위해 재조회
                }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            repository.delete(id)
                .onSuccess {
                    _uiState.update { it.copy(editing = null, pendingPosition = null) }
                    load()
                }
                .onFailure {
                    _uiState.update { it.copy(error = "삭제에 실패했습니다.") }
                }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                AnchorPlacementViewModel(
                    savedStateHandle = createSavedStateHandle(),
                    repository = AnchorRepository(ApiClient.anchorsApi),
                )
            }
        }
    }
}
