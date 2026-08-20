package com.middlespace.admin.data.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds `ngrok-skip-browser-warning: true` to every outbound request.
 *
 * ngrok's free plan otherwise intercepts non-browser-looking traffic with an
 * HTML warning page — that page is returned with a 200 status and an
 * `text/html` body, which breaks Retrofit's JSON parsing (surfaces as a
 * SerializationException, not a network error, so it's easy to misdiagnose).
 * Sending this header opts out of the warning.
 *
 * The header is harmless for non-ngrok backends (unknown headers are ignored
 * upstream), so we install it unconditionally rather than gating on the base
 * URL.
 */
class NgrokSkipWarningInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .header(HEADER_NAME, HEADER_VALUE)
            .build()
        return chain.proceed(request)
    }

    companion object {
        const val HEADER_NAME = "ngrok-skip-browser-warning"
        const val HEADER_VALUE = "true"
    }
}
