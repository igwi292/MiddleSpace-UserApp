package com.middlespace.admin.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 점주가 매장 AR 공간에 배치하는 콘텐츠 앵커.
 *
 * 좌표계는 [StoreRecord]의 anchor_x/y/z와 동일 — 매장 MindAR 마커 origin
 * 기준 상대 미터. `id`는 백엔드에서 `uuid` 필드를 리매핑한 값이다.
 */
@Serializable
data class Anchor(
    val id: String,
    @SerialName("anchor_type") val anchorType: String,
    val title: String,
    val body: String = "",
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("anchor_x") val anchorX: Float,
    @SerialName("anchor_y") val anchorY: Float,
    @SerialName("anchor_z") val anchorZ: Float,
    @SerialName("rotation_y") val rotationY: Float = 0f,
    val scale: Float = 1f,
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
)

/** 앵커 리스트 응답은 `{"items": [...]}` — 페이지네이션 없음. */
@Serializable
data class AnchorListResponse(
    val items: List<Anchor>,
)

/**
 * 앵커 생성/수정 요청 바디.
 *
 * PATCH에서 부분 업데이트가 가능하도록 모든 필드가 nullable이다. 서버는
 * null 필드를 무시한다 (Django REST Framework partial update).
 */
@Serializable
data class AnchorRequest(
    @SerialName("anchor_type") val anchorType: String? = null,
    val title: String? = null,
    val body: String? = null,
    @SerialName("anchor_x") val anchorX: Float? = null,
    @SerialName("anchor_y") val anchorY: Float? = null,
    @SerialName("anchor_z") val anchorZ: Float? = null,
    @SerialName("rotation_y") val rotationY: Float? = null,
    val scale: Float? = null,
    @SerialName("sort_order") val sortOrder: Int? = null,
    @SerialName("is_active") val isActive: Boolean? = null,
)
