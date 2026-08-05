package com.middlespace.admin.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Store(
    val uuid: String,
    val name: String,
    val slug: String,
    @SerialName("business_number") val businessNumber: String,
    val description: String,
    val location: String,
    @SerialName("is_active") val isActive: Boolean,
    @SerialName("require_approval") val requireApproval: Boolean? = null,
    @SerialName("public_url") val publicUrl: String? = null,
    @SerialName("qr_redirect_url") val qrRedirectUrl: String? = null,
    @SerialName("qr_url") val qrUrl: String,
    @SerialName("qr_scan_count") val qrScanCount: Int? = null,
    @SerialName("qr_last_scanned_at") val qrLastScannedAt: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
)

@Serializable
data class CreateStoreRequest(
    val name: String,
    val location: String,
    val description: String,
    @SerialName("business_number") val businessNumber: String,
)

@Serializable
data class UpdateStoreRequest(
    val name: String? = null,
    val location: String? = null,
    val description: String? = null,
    @SerialName("is_active") val isActive: Boolean? = null,
    @SerialName("require_approval") val requireApproval: Boolean? = null,
)
