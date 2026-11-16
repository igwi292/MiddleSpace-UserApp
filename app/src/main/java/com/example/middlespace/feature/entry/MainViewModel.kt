package com.example.middlespace.feature.entry

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.middlespace.core.model.Memory
import com.example.middlespace.core.model.MemoryAnchor
import com.example.middlespace.core.model.Place
import com.example.middlespace.core.model.PlaceVibe
import com.example.middlespace.core.model.StoreAnchor
import com.example.middlespace.core.network.ApiClient
import com.example.middlespace.core.network.ServerConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MainUiState(
    val slug: String? = null,
    val place: Place? = null,
    val memories: List<Memory> = emptyList(),
    val storeAnchors: List<StoreAnchor> = emptyList(),
    val vibe: PlaceVibe = PlaceVibe(),
    val loading: Boolean = false,
    val submitting: Boolean = false,
    val error: String? = null,
    val submissionNotice: String? = null,
)

private data class StoreContent(
    val place: Place,
    val memories: List<Memory>,
    val storeAnchors: List<StoreAnchor>,
    val vibe: PlaceVibe,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    // 앱 안에서 바꾼 서버 주소를 매번 반영한다.
    private val api: ApiClient
        get() = ApiClient(ServerConfig.baseUrl(getApplication<Application>()))
    private val mutableState = MutableStateFlow(MainUiState())
    val state: StateFlow<MainUiState> = mutableState.asStateFlow()

    fun openStore(slug: String) {
        val normalized = slug.trim()
        if (normalized.isBlank()) {
            mutableState.update { it.copy(error = "매장 코드를 입력해 주세요.") }
            return
        }
        if (normalized == ServerConfig.RESET_KEYWORD) {
            ServerConfig.reset(getApplication<Application>())
            mutableState.value = MainUiState(
                error = "서버 주소를 기본값으로 되돌렸어요: ${ServerConfig.baseUrl(getApplication<Application>())}",
            )
            return
        }
        val serverUrl = ServerConfig.parseServerInput(normalized)
        if (serverUrl != null) {
            ServerConfig.save(getApplication<Application>(), serverUrl)
            mutableState.value = MainUiState(
                error = "서버 주소를 바꿨어요: $serverUrl\n이제 카페 코드를 입력하세요.",
            )
            return
        }
        mutableState.value = MainUiState(slug = normalized, loading = true)
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { loadStoreContent(normalized) }
            }.onSuccess { content ->
                mutableState.update {
                    it.copy(
                        place = content.place,
                        memories = content.memories,
                        storeAnchors = content.storeAnchors,
                        vibe = content.vibe,
                        loading = false,
                    )
                }
            }.onFailure { error ->
                mutableState.update {
                    it.copy(loading = false, error = error.message ?: "매장 정보를 불러오지 못했습니다.")
                }
            }
        }
    }

    fun openQr(rawValue: String) {
        mutableState.value = MainUiState(loading = true)
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val slug = api.resolveQrSlug(rawValue)
                    slug to loadStoreContent(slug)
                }
            }.onSuccess { (slug, content) ->
                mutableState.value = MainUiState(
                    slug = slug,
                    place = content.place,
                    memories = content.memories,
                    storeAnchors = content.storeAnchors,
                    vibe = content.vibe,
                )
            }.onFailure { error ->
                mutableState.value = MainUiState(
                    error = error.message ?: "QR 코드를 확인하지 못했습니다.",
                )
            }
        }
    }

    fun closeStore() {
        mutableState.value = MainUiState()
    }

    fun createMemory(
        nickname: String,
        content: String,
        anchor: MemoryAnchor,
        onComplete: (Boolean) -> Unit,
    ) {
        val slug = state.value.slug ?: return
        mutableState.update { it.copy(submitting = true, error = null) }
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { api.createMemory(slug, nickname, content, anchor) }
            }.onSuccess { memory ->
                mutableState.update { current ->
                    if (memory.status.equals("approved", ignoreCase = true)) {
                        current.copy(
                            memories = listOf(memory) + current.memories,
                            submitting = false,
                            submissionNotice = "게시글이 공간에 공개되었습니다.",
                        )
                    } else {
                        current.copy(
                            submitting = false,
                            submissionNotice = "게시글이 저장되었습니다. 관리자 승인 후 공개됩니다.",
                        )
                    }
                }
                onComplete(true)
            }.onFailure { error ->
                mutableState.update {
                    it.copy(submitting = false, error = error.message ?: "메모 저장에 실패했습니다.")
                }
                onComplete(false)
            }
        }
    }

    fun reportMemory(memoryId: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { api.reportMemory(memoryId, "모바일 앱 신고") } }
                .onSuccess { onComplete(true) }
                .onFailure { error ->
                    mutableState.update { it.copy(error = error.message ?: "신고에 실패했습니다.") }
                    onComplete(false)
                }
        }
    }

    fun dismissError() {
        mutableState.update { it.copy(error = null) }
    }

    fun dismissSubmissionNotice() {
        mutableState.update { it.copy(submissionNotice = null) }
    }

    private fun loadStoreContent(slug: String): StoreContent {
        val place = api.fetchPlace(slug)
        val memories = api.fetchAnchorMemories(slug)
        val anchors = runCatching { api.fetchStoreAnchors(slug) }.getOrDefault(emptyList())
        val vibe = runCatching { api.fetchVibe(slug) }.getOrDefault(PlaceVibe())
        return StoreContent(place, memories, anchors, vibe)
    }
}
