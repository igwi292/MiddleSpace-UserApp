package com.middlespace.admin.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * All-nullable network shape for /v1/owner/stores/... endpoints.
 *
 * The list API and the detail API return different subsets of these fields
 * (spec §10.1: list is lightweight — no `qr_url`, no `business_number`,
 * sometimes only `place_id` instead of `uuid`). Making every field nullable
 * lets a single Retrofit deserializer accept either shape; [toStore] then
 * applies the same normalization as the JS `normalizeStore` helper before
 * anything downstream sees the value.
 */
@Serializable
data class StoreDto(
    val uuid: String? = null,
    @SerialName("place_id") val placeId: String? = null,
    val name: String? = null,
    val slug: String? = null,
    @SerialName("business_number") val businessNumber: String? = null,
    val description: String? = null,
    val location: String? = null,
    @SerialName("is_active") val isActive: Boolean? = null,
    @SerialName("require_approval") val requireApproval: Boolean? = null,
    @SerialName("public_url") val publicUrl: String? = null,
    @SerialName("qr_redirect_url") val qrRedirectUrl: String? = null,
    @SerialName("qr_url") val qrUrl: String? = null,
    @SerialName("qr_scan_count") val qrScanCount: Int? = null,
    @SerialName("qr_last_scanned_at") val qrLastScannedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

/**
 * Normalize a network DTO into the domain [Store]. Missing values fall back
 * to empty strings / false rather than throwing — the spec permits partial
 * data from the list API and we want the "매장 있음" branch to render even
 * before the detail call resolves the missing fields.
 *
 * `uuid ?? place_id` mirrors the JS normalizer (§10.1). If both are absent
 * the caller is looking at "no store" and should not be calling this.
 */
fun StoreDto.toStore(): Store = Store(
    uuid = uuid ?: placeId ?: "",
    name = name.orEmpty(),
    slug = slug.orEmpty(),
    businessNumber = businessNumber.orEmpty(),
    description = description.orEmpty(),
    location = location.orEmpty(),
    isActive = isActive ?: false,
    requireApproval = requireApproval,
    publicUrl = publicUrl,
    qrRedirectUrl = qrRedirectUrl,
    qrUrl = qrUrl.orEmpty(),
    qrScanCount = qrScanCount,
    qrLastScannedAt = qrLastScannedAt,
    createdAt = createdAt.orEmpty(),
    updatedAt = updatedAt.orEmpty(),
)
