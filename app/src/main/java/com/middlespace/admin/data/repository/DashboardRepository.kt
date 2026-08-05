package com.middlespace.admin.data.repository

import com.middlespace.admin.data.model.DashboardStats
import com.middlespace.admin.data.network.DashboardApi

class DashboardRepository(
    private val dashboardApi: DashboardApi,
) {
    suspend fun fetchStats(): Result<DashboardStats> = runCatching {
        dashboardApi.fetchStats()
    }
}
