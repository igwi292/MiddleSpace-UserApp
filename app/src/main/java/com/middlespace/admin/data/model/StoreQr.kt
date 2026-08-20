package com.middlespace.admin.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * GET /api/v1/owner/stores/{slug}/qr/ 응답.
 *
 * 상세 응답의 `qr_url` 과는 다른 소스다 — 이 엔드포인트가 시연 시 실제로
 * 관람객이 찍는 최신 QR을 돌려준다. `qr_image_url` 은 원격 이미지 URL이므로
 * Coil로 그대로 로드한다.
 */
@Serializable
data class StoreQr(
    val token: String,
    @SerialName("qr_image_url") val qrImageUrl: String,
    @SerialName("landing_url") val landingUrl: String,
    @SerialName("scan_count") val scanCount: Int = 0,
    @SerialName("last_scanned_at") val lastScannedAt: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
)
