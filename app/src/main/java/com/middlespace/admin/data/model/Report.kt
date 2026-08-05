package com.middlespace.admin.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ReportStatus {
    @SerialName("pending") PENDING,
    @SerialName("resolved") RESOLVED,
    @SerialName("dismissed") DISMISSED,
}

@Serializable
enum class ReportAction {
    @SerialName("hide") HIDE,
    @SerialName("delete") DELETE,
    @SerialName("none") NONE,
}

@Serializable
data class Report(
    val id: Int,
    val status: ReportStatus,
    val action: ReportAction? = null,
    val reason: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("record_uuid") val recordUuid: String,
    @SerialName("record_content") val recordContent: String,
    @SerialName("record_status") val recordStatus: RecordStatus,
    @SerialName("record_store_name") val recordStoreName: String,
)

@Serializable
data class UpdateReportRequest(
    val status: ReportStatus,
    val action: ReportAction? = null,
)
