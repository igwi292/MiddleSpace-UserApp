package com.middlespace.admin.data.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

/**
 * 방명록(memories) 상태.
 *
 * 서버 API별로 케이싱이 다르다:
 *   - /owner/memories/     응답의 `status`         → 대문자 ("APPROVED")
 *   - /owner/reports/      응답의 `record_status`  → 소문자 ("approved")
 *   - /owner/memories/?status=  쿼리 파라미터       → 소문자로 전송 (RecordFilter)
 *
 * 그래서 [SerialName]은 소문자(직렬화 시 기본값 · 쿼리 파라미터에 쓰임)로 두고
 * [JsonNames]로 대문자 alt name을 등록해 둔다. 화면에서 상태 비교는 enum 값
 * 자체로 하기 때문에 케이싱 차이는 자연스럽게 흡수된다.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
enum class RecordStatus {
    @SerialName("pending")  @JsonNames("PENDING")  PENDING,
    @SerialName("approved") @JsonNames("APPROVED") APPROVED,
    @SerialName("rejected") @JsonNames("REJECTED") REJECTED,
    @SerialName("hidden")   @JsonNames("HIDDEN")   HIDDEN,
    @SerialName("deleted")  @JsonNames("DELETED")  DELETED,
}

/**
 * AI 감성 분석 결과. 서버는 소문자로 준다.
 * 값이 없거나 파싱 실패 케이스를 위해 nullable로만 참조된다.
 */
@Serializable
enum class AiSentiment {
    @SerialName("positive") POSITIVE,
    @SerialName("neutral")  NEUTRAL,
    @SerialName("negative") NEGATIVE,
}

/**
 * 매장 그리드 셀 좌표. 내부 값은 방명록이 등록된 방식(anchor 우선 등)에 따라
 * null일 수 있다.
 */
@Serializable
data class GridCell(
    @SerialName("grid_x") val gridX: Int? = null,
    @SerialName("grid_y") val gridY: Int? = null,
)

/**
 * GPS 위치 좌표. 실내 방명록은 lat/lng가 모두 null인 경우가 정상이다.
 */
@Serializable
data class Point(
    val lat: Double? = null,
    val lng: Double? = null,
)

/**
 * 방명록이 배치된 AR 앵커 상대 좌표(미터).
 * [Anchor](AR 콘텐츠 앵커)와 이름이 겹치지 않도록 [MemoryAnchor]로 분리.
 */
@Serializable
data class MemoryAnchor(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
)

/**
 * GET /api/v1/owner/memories/ 응답 항목.
 *
 * 백엔드는 UUID 문자열을 `id` 필드로 준다 — 앱 내부에서는 `uuid`로 참조하되
 * 매핑은 [SerialName]에 맡긴다. `author_nickname`이 빈 문자열로 오는 경우가
 * 있어 화면에서는 "익명" 등으로 대체해 표시한다.
 *
 * AI 필드(ai_keywords/ai_sentiment/ai_summary/ai_analyzed_at)는 분석 이전 방명록
 * 이거나 서버가 아직 채우지 않은 경우 부재할 수 있어 모두 nullable이다.
 */
@Serializable
data class StoreRecord(
    @SerialName("id") val uuid: String,
    val content: String = "",
    @SerialName("author_nickname") val authorNickname: String? = null,
    val status: RecordStatus,
    @SerialName("sticker_type") val stickerType: String? = null,
    val images: List<String> = emptyList(),
    @SerialName("grid_cell") val gridCell: GridCell? = null,
    val point: Point? = null,
    val anchor: MemoryAnchor? = null,
    @SerialName("ai_keywords") val aiKeywords: List<String>? = null,
    @SerialName("ai_sentiment") val aiSentiment: AiSentiment? = null,
    @SerialName("ai_summary") val aiSummary: String? = null,
    @SerialName("ai_analyzed_at") val aiAnalyzedAt: String? = null,
    @SerialName("report_count") val reportCount: Int = 0,
    @SerialName("is_deleted") val isDeleted: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String? = null,
)
