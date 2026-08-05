package com.middlespace.admin.data.repository

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import retrofit2.HttpException

/**
 * Parses Django REST Framework-style validation error bodies into a
 * `field → message` map for direct binding to form UI (spec §8.2:
 * "서버 에러 처리: 필드별 첫 번째 에러를 fieldErrors에 매핑").
 *
 * Handles two common shapes:
 *
 *   { "email": ["이미 사용중입니다."], "password": ["약합니다."] }
 *   { "email": "이미 사용중입니다.", ... }
 *
 * Non-object bodies (e.g. plain "detail" strings, HTML 500 pages) and
 * parse errors both fall through to an empty map — callers should show a
 * generic top-level message when the map is empty.
 */
object AuthFieldErrorParser {

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    fun parse(throwable: Throwable): Map<String, String> {
        val http = throwable as? HttpException ?: return emptyMap()
        val body = http.response()?.errorBody()?.string()?.takeIf { it.isNotBlank() }
            ?: return emptyMap()

        return runCatching {
            val element = json.parseToJsonElement(body)
            if (element !is JsonObject) return@runCatching emptyMap()

            buildMap {
                element.forEach { (key, value) ->
                    val message = when (value) {
                        is JsonArray -> (value.firstOrNull() as? JsonPrimitive)?.contentOrNull
                        is JsonPrimitive -> value.contentOrNull
                        else -> null
                    }
                    if (!message.isNullOrBlank()) put(key, message)
                }
            }
        }.getOrDefault(emptyMap())
    }
}
