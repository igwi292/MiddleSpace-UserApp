package com.middlespace.admin.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class RecordStatus {
    @SerialName("pending") PENDING,
    @SerialName("approved") APPROVED,
    @SerialName("rejected") REJECTED,
    @SerialName("hidden") HIDDEN,
    @SerialName("deleted") DELETED,
}

@Serializable
data class StoreRecord(
    val uuid: String,
    val store: Int,
    @SerialName("store_uuid") val storeUuid: String,
    @SerialName("store_name") val storeName: String,
    val content: String,
    @SerialName("visitor_name") val visitorName: String? = null,
    val status: RecordStatus,
    @SerialName("report_count") val reportCount: Int? = null,
    @SerialName("is_deleted") val isDeleted: Boolean,
    @SerialName("created_at") val createdAt: String,
)
