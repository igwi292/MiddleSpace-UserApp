package com.example.middlespace.core.network

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.middlespace.BuildConfig
import com.example.middlespace.core.model.MarkerDefinition
import com.example.middlespace.core.model.Memory
import com.example.middlespace.core.model.MemoryAnchor
import com.example.middlespace.core.model.Place
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest

class ApiException(message: String) : Exception(message)

class ApiClient(private val baseUrl: String = BuildConfig.API_BASE_URL.trimEnd('/')) {
    fun resolveQrSlug(rawValue: String): String {
        extractStoreSlug(rawValue)?.let { return it }

        val scannedUri = runCatching { URI(rawValue.trim()) }.getOrNull()
            ?: throw ApiException("올바른 Middle Space QR 코드가 아닙니다.")
        if (scannedUri.scheme !in setOf("http", "https") ||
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
        val json = request("GET", "/v1/public/places/${Uri.encode(slug)}")
        val markerJson = json.optJSONObject("marker")
        val marker = markerJson?.let {
            val id = it.optString("id")
            if (id.isBlank()) null else MarkerDefinition(
                id = id,
                version = it.optInt("version", 1),
                imageUrl = remapLoopbackUrl(it.getString("image_url")),
                imageSha256 = it.optString("image_sha256"),
                physicalWidthMeters = it.optDouble(
                    "physical_width_m",
                    it.optDouble("real_size_m", 0.1),
                ).toFloat(),
                coordinateFrame = it.optString("coordinate_frame", "legacy_webxr_v1"),
            )
        }
        return Place(
            id = json.getString("place_id"),
            slug = json.getString("slug"),
            name = json.getString("name"),
            status = json.getString("status"),
            representativeImageUrl = remapLoopbackUrl(json.optString("representative_image_url")),
            publicMemoryCount = json.optInt("public_memory_count"),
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
                if (anchor.optString("coordinate_frame", "legacy_webxr_v1") != "marker_local_v2") continue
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
                        coordinateFrame = anchor.optString("coordinate_frame", "legacy_webxr_v1"),
                        markerId = anchor.optString("marker_id").ifBlank { null },
                    ),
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
            .put("coordinate_frame", anchor.coordinateFrame)
            .put("marker_id", anchor.markerId)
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
                coordinateFrame = responseAnchor.getString("coordinate_frame"),
                markerId = responseAnchor.optString("marker_id").ifBlank { null },
            ),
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
            if (marker.imageSha256.isNotBlank()) {
                val actual = MessageDigest.getInstance("SHA-256")
                    .digest(bytes)
                    .joinToString("") { "%02x".format(it) }
                if (!actual.equals(marker.imageSha256, ignoreCase = true)) {
                    throw ApiException("마커 이미지 무결성 검증에 실패했습니다.")
                }
            }
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw ApiException("마커 이미지를 해석할 수 없습니다.")
        } finally {
            connection.disconnect()
        }
    }

    fun downloadImage(rawUrl: String): Bitmap {
        val connection = URL(remapLoopbackUrl(rawUrl)).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 20_000
        try {
            if (connection.responseCode !in 200..299) {
                throw ApiException("이미지 다운로드 실패 (${connection.responseCode})")
            }
            return connection.inputStream.use(BitmapFactory::decodeStream)
                ?: throw ApiException("이미지 형식을 확인할 수 없습니다.")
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
        val path = runCatching { URI(value.trim()).path }.getOrNull() ?: return null
        val segments = path.split('/').filter(String::isNotBlank)
        val index = segments.indexOf("s")
        if (index < 0) return null
        return segments.getOrNull(index + 1)?.takeIf(String::isNotBlank)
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
        val LOOPBACK_QR_HOSTS = setOf("localhost", "127.0.0.1", "10.0.2.2")
    }
}
