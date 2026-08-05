package com.middlespace.admin.data.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Attaches "Authorization: Bearer <token>" to every outbound request that
 * doesn't already carry the header. Requests can opt out with the
 * [NO_AUTH_HEADER] tag header (stripped before sending) — useful for
 * unauthenticated calls like /login/ that shouldn't leak a stale token.
 */
class AuthInterceptor(
    private val tokenProvider: () -> String?,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()

        if (original.header(NO_AUTH_HEADER) != null) {
            val stripped = original.newBuilder().removeHeader(NO_AUTH_HEADER).build()
            return chain.proceed(stripped)
        }

        if (original.header("Authorization") != null) {
            return chain.proceed(original)
        }

        val token = tokenProvider()
        val request = if (token.isNullOrEmpty()) {
            original
        } else {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        return chain.proceed(request)
    }

    companion object {
        const val NO_AUTH_HEADER = "X-No-Auth"
    }
}
