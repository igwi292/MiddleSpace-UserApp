package com.example.middlespace.core.network

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.middlespace.BuildConfig
import com.example.middlespace.core.model.MarkerDefinition
import com.example.middlespace.core.model.Memory
import com.example.middlespace.core.model.MemoryAnchor
import com.example.middlespace.core.model.Place
import com.example.middlespace.core.model.PlaceVibe
import com.example.middlespace.core.model.StoreAnchor
import com.example.middlespace.core.model.VibeKeyword
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

class ApiException(message: String) : Exception(message)

class ApiClient(private val baseUrl: String = BuildConfig.API_BASE_URL.trimEnd('/')) {
    fun resolveQrSlug(rawValue: String): String {
        extractStoreSlug(rawValue)?.let { return it }

        val scannedUri = runCatching { URI(rawValue.trim()) }.getOrNull()
            ?: throw ApiException("올바른 Middle Space QR 코드가 아닙니다.")
        if (scannedUri.scheme !in setOf("http", "https") ||
            !isApprovedHost(scannedUri.host) ||
            !DYNAMIC_QR_PATH.matches(scannedUri.path.orEmpty())) {
            throw ApiException("Middle Space 매장 QR 코드만 스캔할 수 있습니다.")
        }

        val requestUri = remapLoopbackQrUri(scannedUri)
        val connection = requestUri.toURL().openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        connection.setRequestProperty("User-Agent", "MiddleSpaceNative/${BuildConfig.VERSION_NAME}")
        try {
            val code = connection.responseCode
            if (code !in 300..399) {
                throw ApiException("QR 정보를 확인하지 못했습니다. ($code)")
            }
            val location = connection.getHeaderField("Location")
                ?: throw ApiException("QR에 매장 링크가 없습니다.")
            val resolved = requestUri.resolve(location).toString()
            return extractStoreSlug(resolved)
                ?: throw ApiException("QR의 매장 링크 형식이 올바르지 않습니다.")
        } finally {
            connection.disconnect()
        }
    }

    fun fetchPlace(slug: String): Place {
        requireValidSlug(slug)
        val json = request("GET", "/v1/public/places/${Uri.encode(slug)}")
        val responseSlug = json.getString("slug")
        val markerJson = json.optJSONObject("marker")
        val marker = markerJson?.let {
            val imageUrl = it.optString("image_url")
            if (imageUrl.isBlank()) null else MarkerDefinition(
                trackingKey = "store:$responseSlug",
                imageUrl = remapLoopbackUrl(imageUrl),
                targetsUrl = remapLoopbackUrl(it.optString("targets_url")),
                physicalWidthMeters = it.optDouble("real_size_m", 0.1)
                    .toFloat()
                    .takeIf { width -> width > 0f }
                    ?: 0.1f,
            )
        }
        return Place(
            id = json.getString("place_id"),
            slug = responseSlug,
            name = json.getString("name"),
            status = json.getString("status"),
            marker = marker,
        )
    }

    fun fetchAnchorMemories(slug: String): List<Memory> {
        val json = request("GET", "/v1/public/places/${Uri.encode(slug)}/memories?mode=anchor")
        val items = json.getJSONArray("items")
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.getJSONObject(index)
                val anchor = item.optJSONObject("anchor") ?: continue
                add(Memory(
                    id = item.getString("id"),
                    authorNickname = item.optString("author_nickname", "방문자"),
                    content = item.getString("content"),
                    status = item.optString("status", "approved"),
                    createdAt = item.optString("created_at"),
                    stickerType = item.optString("sticker_type", "NONE"),
                    anchor = MemoryAnchor(
                        x = anchor.getDouble("x").toFloat(),
                        y = anchor.getDouble("y").toFloat(),
                        z = anchor.getDouble("z").toFloat(),
                    ),
                    aiKeywords = item.optJSONArray("ai_keywords")?.let { keywords ->
                        buildList {
                            for (keywordIndex in 0 until keywords.length()) {
                                keywords.optString(keywordIndex).takeIf(String::isNotBlank)?.let(::add)
                            }
                        }
                    }.orEmpty(),
                    aiSentiment = item.optString("ai_sentiment").takeIf { it.isNotBlank() && it != "null" },
                ))
            }
        }
    }

    fun createMemory(
        slug: String,
        nickname: String,
        content: String,
        anchor: MemoryAnchor,
    ): Memory {
        val body = JSONObject()
            .put("author_nickname", nickname)
            .put("content", content)
            .put("sticker_type", "NONE")
            .put("anchor_x", anchor.x)
            .put("anchor_y", anchor.y)
            .put("anchor_z", anchor.z)
        val item = request("POST", "/v1/public/places/${Uri.encode(slug)}/memories", body)
        val responseAnchor = item.getJSONObject("anchor")
        return Memory(
            id = item.getString("id"),
            authorNickname = item.optString("author_nickname", nickname),
            content = item.getString("content"),
            status = item.optString("status", "pending"),
            createdAt = item.optString("created_at"),
            stickerType = item.optString("sticker_type", "NONE"),
            anchor = MemoryAnchor(
                x = responseAnchor.getDouble("x").toFloat(),
                y = responseAnchor.getDouble("y").toFloat(),
                z = responseAnchor.getDouble("z").toFloat(),
            ),
            aiKeywords = emptyList(),
            aiSentiment = null,
        )
    }

    fun fetchStoreAnchors(slug: String): List<StoreAnchor> {
        val json = request("GET", "/v1/public/places/${Uri.encode(slug)}/anchors/")
        val items = json.getJSONArray("items")
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.getJSONObject(index)
                add(
                    StoreAnchor(
                        id = item.getString("id"),
                        type = item.getString("anchor_type"),
                        title = item.getString("title"),
                        body = item.optString("body"),
                        imageUrl = item.optString("image_url")
                            .takeIf { it.isNotBlank() && it != "null" }
                            ?.let(::remapLoopbackUrl),
                        x = item.getDouble("anchor_x").toFloat(),
                        y = item.getDouble("anchor_y").toFloat(),
                        z = item.getDouble("anchor_z").toFloat(),
                        rotationY = item.optDouble("rotation_y", 0.0).toFloat(),
                        scale = item.optDouble("scale", 1.0).toFloat(),
                        sortOrder = item.optInt("sort_order", 0),
                    ),
                )
            }
        }.sortedBy(StoreAnchor::sortOrder)
    }

    fun fetchVibe(slug: String): PlaceVibe {
        val json = request("GET", "/v1/public/places/${Uri.encode(slug)}/vibe/")
        val keywordsJson = json.getJSONArray("keywords")
        val ratio = json.getJSONObject("sentiment_ratio")
        return PlaceVibe(
            keywords = buildList {
                for (index in 0 until keywordsJson.length()) {
                    val item = keywordsJson.getJSONObject(index)
                    add(VibeKeyword(item.getString("tag"), item.getInt("count")))
                }
            },
            positiveRatio = ratio.optDouble("positive", 0.0).toFloat(),
            neutralRatio = ratio.optDouble("neutral", 0.0).toFloat(),
            negativeRatio = ratio.optDouble("negative", 0.0).toFloat(),
        )
    }

    fun reportMemory(memoryId: String, reason: String) {
        request(
            "POST",
            "/v1/public/memories/${Uri.encode(memoryId)}/reports",
            JSONObject().put("reason", reason),
        )
    }

    fun downloadMarker(marker: MarkerDefinition): Bitmap {
        val connection = URL(marker.imageUrl).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 20_000
        try {
            if (connection.responseCode !in 200..299) {
                throw ApiException("마커 이미지 다운로드 실패 (${connection.responseCode})")
            }
            val bytes = connection.inputStream.use { input ->
                ByteArrayOutputStream().use { output ->
                    input.copyTo(output)
                    output.toByteArray()
                }
            }
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw ApiException("마커 이미지를 해석할 수 없습니다.")
        } finally {
            connection.disconnect()
        }
    }

    private fun request(method: String, path: String, body: JSONObject? = null): JSONObject {
        val connection = URL("$baseUrl$path").openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.connectTimeout = 10_000
        connection.readTimeout = 20_000
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", "MiddleSpaceNative/${BuildConfig.VERSION_NAME}")
        if (body != null) {
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val detail = runCatching { JSONObject(text).optString("detail") }.getOrNull()
                throw ApiException(detail?.takeIf { it.isNotBlank() } ?: "서버 요청 실패 ($code)")
            }
            return if (text.isBlank()) JSONObject() else JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }

    private fun extractStoreSlug(value: String): String? {
        val trimmed = value.trim()
        if (ASCII_SLUG.matches(trimmed)) return trimmed
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        if (uri.scheme !in setOf("http", "https") || !isApprovedHost(uri.host)) return null
        return STORE_LANDING_PATH.matchEntire(uri.path.orEmpty())?.groupValues?.get(1)
    }

    private fun requireValidSlug(slug: String) {
        if (!ASCII_SLUG.matches(slug)) {
            throw ApiException("매장 코드는 영문, 숫자, 하이픈, 밑줄만 사용할 수 있습니다.")
        }
    }

    private fun isApprovedHost(host: String?): Boolean {
        val normalized = host?.lowercase() ?: return false
        val apiHost = runCatching { URI(baseUrl).host?.lowercase() }.getOrNull()
        return normalized == apiHost || normalized in APPROVED_PUBLIC_HOSTS
    }

    private fun remapLoopbackQrUri(uri: URI): URI {
        if (uri.host?.lowercase() !in LOOPBACK_QR_HOSTS) return uri
        val apiUri = runCatching { URI(baseUrl) }.getOrNull() ?: return uri
        if (apiUri.host.isNullOrBlank()) return uri
        return URI(
            apiUri.scheme,
            null,
            apiUri.host,
            apiUri.port,
            uri.path,
            uri.query,
            null,
        )
    }

    private fun remapLoopbackUrl(rawUrl: String): String {
        if (rawUrl.isBlank()) return rawUrl
        val uri = runCatching { URI(rawUrl) }.getOrNull() ?: return rawUrl
        if (uri.host?.lowercase() !in LOOPBACK_QR_HOSTS) return rawUrl
        val apiUri = runCatching { URI(baseUrl) }.getOrNull() ?: return rawUrl
        return URI(apiUri.scheme, null, apiUri.host, apiUri.port, uri.path, uri.query, null).toString()
    }

    private companion object {
        val DYNAMIC_QR_PATH = Regex("^/q/[0-9a-fA-F-]{36}/?$")
        val STORE_LANDING_PATH = Regex("^/s/([A-Za-z0-9_-]{1,50})/?$")
        val ASCII_SLUG = Regex("^[A-Za-z0-9_-]{1,50}$")
        val LOOPBACK_QR_HOSTS = setOf("localhost", "127.0.0.1", "10.0.2.2")
        val APPROVED_PUBLIC_HOSTS = LOOPBACK_QR_HOSTS + "bokbuk.app"
    }
}
