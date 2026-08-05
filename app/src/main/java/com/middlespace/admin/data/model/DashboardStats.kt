package com.middlespace.admin.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DashboardStats(
    @SerialName("total_stores") val totalStores: Int = 0,
    @SerialName("active_stores") val activeStores: Int = 0,
    @SerialName("total_records") val totalRecords: Int = 0,
    @SerialName("pending_records") val pendingRecords: Int = 0,
    @SerialName("monthly_new_stores") val monthlyNewStores: Int = 0,
    @SerialName("monthly_new_records") val monthlyNewRecords: Int = 0,
)
