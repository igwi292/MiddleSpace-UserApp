package com.example.middlespace.feature.entry

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.middlespace.core.model.Memory
import com.example.middlespace.core.model.MemoryAnchor
import com.example.middlespace.core.model.Place
import com.example.middlespace.core.network.ApiClient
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
    val loading: Boolean = false,
    val submitting: Boolean = false,
    val error: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val api = ApiClient()
    private val localMemoryStore = LocalMemoryStore(application)
    private val mutableState = MutableStateFlow(MainUiState())
    val state: StateFlow<MainUiState> = mutableState.asStateFlow()
    private val mutableMyMemories = MutableStateFlow(localMemoryStore.load())
    val myMemories: StateFlow<List<MyMemory>> = mutableMyMemories.asStateFlow()

    fun openStore(slug: String) {
        val normalized = slug.trim()
        if (normalized.isBlank()) {
            mutableState.update { it.copy(error = "매장 코드를 입력해 주세요.") }
            return
        }
        mutableState.value = MainUiState(slug = normalized, loading = true)
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    api.fetchPlace(normalized) to api.fetchAnchorMemories(normalized)
                }
            }.onSuccess { (place, memories) ->
                mutableState.update { it.copy(place = place, memories = memories, loading = false) }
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
                    Triple(slug, api.fetchPlace(slug), api.fetchAnchorMemories(slug))
                }
            }.onSuccess { (slug, place, memories) ->
                mutableState.value = MainUiState(
                    slug = slug,
                    place = place,
                    memories = memories,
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
                            place = current.place?.copy(
                                publicMemoryCount = current.place.publicMemoryCount + 1,
                            ),
                            submitting = false,
                        )
                    } else {
                        current.copy(submitting = false)
                    }
                }
                val place = state.value.place
                val savedMemory = MyMemory(
                    id = memory.id,
                    placeSlug = place?.slug ?: slug,
                    placeName = place?.name ?: slug,
                    authorNickname = memory.authorNickname,
                    content = memory.content,
                    status = memory.status.uppercase(),
                    createdAtMillis = System.currentTimeMillis(),
                )
                mutableMyMemories.update { current ->
                    (listOf(savedMemory) + current.filterNot { it.id == savedMemory.id }).also(
                        localMemoryStore::save,
                    )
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
}
