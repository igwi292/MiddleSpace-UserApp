package com.middlespace.admin.data.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder

/**
 * GET /api/v1/owner/stores/ 가 돌려주는 경량 스키마.
 *
 * 상세(GET /stores/{slug}/)와 필드 셋이 다르다: 목록에는 `qr_url`, `business_number`,
 * `location`, `description` 등이 없고 식별자도 `uuid` 대신 `place_id`가 온다.
 * 상세용 [StoreDto]와 굳이 하나로 합치지 않고 분리해서, 목록에서 필요한 최소한만
 * 안전하게 파싱한다.
 */
@Serializable
data class StoreSummary(
    @SerialName("place_id") val placeId: String? = null,
    val slug: String,
    val name: String,
    @SerialName("is_active") val isActive: Boolean = false,
    val theme: String? = null,
    @SerialName("require_approval") val requireApproval: Boolean? = null,
    @SerialName("pending_count") val pendingCount: Int? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

/**
 * 배열이 올 수도, `{count, next, previous, results}` 페이지네이션 객체가 올 수도
 * 있는 목록 응답을 감싸는 래퍼. Retrofit 시그니처를 안정화하고, 서버가 페이지네이션
 * 활성/비활성을 오갈 때 클라이언트가 깨지지 않도록 하기 위한 방어층.
 */
@Serializable(with = StoreListResponseSerializer::class)
data class StoreListResponse(val results: List<StoreSummary>)

object StoreListResponseSerializer : KSerializer<StoreListResponse> {
    private val listSerializer = ListSerializer(StoreSummary.serializer())
    private val paginatedSerializer = PaginatedResponse.serializer(StoreSummary.serializer())

    override val descriptor: SerialDescriptor =
        buildClassSerialDescriptor("StoreListResponse")

    override fun deserialize(decoder: Decoder): StoreListResponse {
        val jsonDecoder = decoder as? JsonDecoder
            ?: error("StoreListResponse는 JSON에서만 디코딩할 수 있습니다.")
        val element = jsonDecoder.decodeJsonElement()
        val results = if (element is JsonArray) {
            jsonDecoder.json.decodeFromJsonElement(listSerializer, element)
        } else {
            jsonDecoder.json.decodeFromJsonElement(paginatedSerializer, element).results
        }
        return StoreListResponse(results)
    }

    override fun serialize(encoder: Encoder, value: StoreListResponse) {
        error("StoreListResponse는 요청 바디로 쓰이지 않는다.")
    }
}
