package com.middlespace.admin.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.middlespace.admin.data.model.DashboardStats
import com.middlespace.admin.data.network.ApiClient
import com.middlespace.admin.data.repository.DashboardRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DashboardPhase { Loading, Loaded, Error }

data class DashboardUiState(
    val phase: DashboardPhase = DashboardPhase.Loading,
    val stats: DashboardStats? = null,
    val errorMessage: String? = null,
)

class DashboardViewModel(
    private val dashboardRepository: DashboardRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    // Fetching from init is the Kotlin equivalent of the JS spec's
    // `queueMicrotask(load)` guard (§8.7): the ViewModel is instantiated
    // exactly once per screen lifecycle, so re-composition of the DashboardScreen
    // — which would fire a `LaunchedEffect(Unit)` per mount and could
    // double-invoke under Compose's own strict-mode-like tooling — will not
    // re-trigger the fetch. Callers can still refresh via [load].
    init { load() }

    fun load() {
        _uiState.update { it.copy(phase = DashboardPhase.Loading, errorMessage = null) }
        viewModelScope.launch {
            dashboardRepository.fetchStats()
                .onSuccess { stats ->
                    _uiState.update {
                        it.copy(phase = DashboardPhase.Loaded, stats = stats)
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            phase = DashboardPhase.Error,
                            errorMessage = "통계를 불러오지 못했습니다.",
                        )
                    }
                }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                DashboardViewModel(DashboardRepository(ApiClient.dashboardApi))
            }
        }
    }
}
