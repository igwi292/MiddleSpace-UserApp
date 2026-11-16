package com.example.middlespace.core.network

import android.content.Context
import com.example.middlespace.BuildConfig
import java.net.URI

/**
 * 앱 안에서 바꿀 수 있는 서버 주소.
 * 카페 코드 입력창에 `http://192.168.0.5:8000` 이나 `192.168.0.5:8000` 을 넣으면 저장되고,
 * `기본서버` 를 넣으면 빌드할 때 넣은 주소(BuildConfig.API_BASE_URL)로 돌아간다.
 */
object ServerConfig {
    const val RESET_KEYWORD = "기본서버"

    private const val PREFS = "middlespace_server"
    private const val KEY_BASE_URL = "api_base_url"
    private const val DEFAULT_PORT = 8000
    private val IPV4_HOST = Regex("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d{1,5})?(/.*)?$")

    fun baseUrl(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_BASE_URL, null)
            ?.takeIf { it.isNotBlank() }
            ?: BuildConfig.API_BASE_URL.trimEnd('/')

    fun save(context: Context, baseUrl: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BASE_URL, baseUrl)
            .apply()
    }

    fun reset(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_BASE_URL)
            .apply()
    }

    /** 입력이 서버 주소처럼 보이면 `http://호스트:포트/api` 형태로 정리해 돌려주고, 아니면 null. */
    fun parseServerInput(input: String): String? {
        val value = input.trim().trimEnd('/')
        val hasScheme = value.startsWith("http://", ignoreCase = true) ||
            value.startsWith("https://", ignoreCase = true)
        if (!hasScheme && !IPV4_HOST.matches(value)) return null

        val uri = runCatching { URI(if (hasScheme) value else "http://$value") }.getOrNull()
            ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.takeIf { it.isNotBlank() } ?: return null
        val port = when {
            uri.port != -1 -> uri.port
            !hasScheme -> DEFAULT_PORT
            else -> -1
        }
        val path = uri.path.orEmpty().trimEnd('/').ifBlank { "/api" }
        val portPart = if (port == -1) "" else ":$port"
        return "$scheme://$host$portPart$path"
    }
}
