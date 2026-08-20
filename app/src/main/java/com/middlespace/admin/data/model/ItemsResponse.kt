package com.middlespace.admin.data.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonObject

/**
 * 리스트 응답의 형태를 흡수하는 공용 래퍼.
 *
 * 백엔드가 엔드포인트마다 다르게 돌려주는 세 형태를 하나로 정규화한다:
 *   - `{"items": [...]}`       — 소유자 대시보드 계열(reports, memories, anchors)
 *   - `{"count":.., "results": [...]}` — DRF 페이지네이션이 켜진 엔드포인트
 *   - `[...]`                   — 페이지네이션도 items도 없이 그냥 배열 (owner/stores)
 *
 * 이 세 형태 중 어느 것이 와도 [items]에 채워 넣으므로, 서버가 옵션을
 * 켰다 껐다 해도 클라이언트가 바로 깨지지 않는다. Retrofit 시그니처의
 * 안정성을 위해 최상위에서 사용된다.
 */
@Serializable(with = ItemsResponseSerializer::class)
class ItemsResponse<T>(val items: List<T>)

/**
 * `@Serializable(with = ...)`가 붙은 제네릭 클래스는 컴파일러 플러그인이
 * `serializer(KSerializer<T>) : KSerializer<ItemsResponse<T>>` 팩토리를 자동
 * 생성해 준다 — 이 클래스가 원소 serializer를 받는 생성자를 노출하기만 하면
 * Retrofit 컨버터가 반환 타입에서 T의 serializer를 알아내 여기에 위임한다.
 */
class ItemsResponseSerializer<T>(
    private val elementSerializer: KSerializer<T>,
) : KSerializer<ItemsResponse<T>> {

    private val listSerializer = ListSerializer(elementSerializer)

    override val descriptor: SerialDescriptor =
        buildClassSerialDescriptor("ItemsResponse")

    override fun deserialize(decoder: Decoder): ItemsResponse<T> {
        val jsonDecoder = decoder as? JsonDecoder
            ?: error("ItemsResponse는 JSON에서만 디코딩할 수 있습니다.")
        val element = jsonDecoder.decodeJsonElement()
        val list = when {
            element is JsonArray -> jsonDecoder.json.decodeFromJsonElement(listSerializer, element)

            element is JsonObject && element["items"] is JsonArray ->
                jsonDecoder.json.decodeFromJsonElement(listSerializer, element["items"]!!)

            element is JsonObject && element["results"] is JsonArray ->
                jsonDecoder.json.decodeFromJsonElement(listSerializer, element["results"]!!)

            else -> error(
                "예상하지 못한 목록 응답 형태입니다. " +
                    "items · results · 배열 중 하나여야 합니다: $element"
            )
        }
        return ItemsResponse(list)
    }

    override fun serialize(encoder: Encoder, value: ItemsResponse<T>) {
        error("ItemsResponse는 요청 바디로 쓰이지 않는다.")
    }
}
