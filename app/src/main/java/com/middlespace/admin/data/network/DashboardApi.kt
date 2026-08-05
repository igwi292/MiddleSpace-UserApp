package com.middlespace.admin.data.network

import com.middlespace.admin.data.model.DashboardStats
import retrofit2.http.GET

interface DashboardApi {
    @GET("v1/owner/accounts/dashboard/stats/")
    suspend fun fetchStats(): DashboardStats
}
