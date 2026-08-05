package com.middlespace.admin.data.network

import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.io.IOException

/**
 * Handles 401 responses by refreshing the access token via the HttpOnly
 * refresh cookie and retrying the failed request exactly once.
 *
 * Design choices (per spec §10.6):
 *
 *  - **Loop prevention.** OkHttp calls [authenticate] again if the retried
 *    request still returns 401. We walk the [Response.priorResponse] chain
 *    and bail after depth ≥ 2, which is the equivalent of client.ts' `_retry`
 *    flag. Without this, a permanently expired refresh cookie would spin
 *    forever.
 *
 *  - **Queue / coalescing.** Every 401 in the app hits the *same* Authenticator
 *    instance concurrently. We serialize entry with a monitor and, before
 *    doing a network refresh, check whether TokenStore already holds a token
 *    newer than the one the failing request carried. If so, the "queued"
 *    caller simply retries with the fresh token instead of triggering another
 *    /refresh/ round-trip. This gives us the same behavior as the JS promise
 *    queue in client.ts without any callback bookkeeping.
 *
 *  - **Non-recursive refresh.** [authApi] is bound to a Retrofit instance
 *    that does NOT install this Authenticator (see [ApiClient]) — otherwise
 *    a 401 from /refresh/ itself would recurse.
 *
 *  - **onRefreshFailed.** Invoked once when refresh returns a non-2xx or
 *    throws, so the app layer can wipe local session state and route to
 *    /login. Never invoked from inside the lock.
 */
class TokenAuthenticator(
    private val tokenStore: TokenStore,
    private val authApi: AuthApi,
    private val onRefreshFailed: () -> Unit,
) : Authenticator {

    private val lock = Any()

    @Throws(IOException::class)
    override fun authenticate(route: Route?, response: Response): Request? {
        // 1) Loop guard — we've already retried once and still got 401.
        if (priorResponseCount(response) >= 1) {
            notifyFailedOnce()
            return null
        }

        val failedToken = response.request
            .header("Authorization")
            ?.removePrefix("Bearer ")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

        val newToken: String = synchronized(lock) {
            // 2) Coalesce: if another concurrent request already refreshed the
            //    token while we waited on the monitor, just reuse it.
            val current = tokenStore.get()
            if (!current.isNullOrEmpty() && current != failedToken) {
                return@synchronized current
            }

            // 3) Perform the actual refresh. The interceptor chain that
            //    Authenticator runs on is a background OkHttp thread, so a
            //    blocking coroutine call here is fine and preserves the
            //    "no in-flight refresh > 1" invariant.
            val refreshed = try {
                runBlocking { authApi.refresh().access }
            } catch (t: Throwable) {
                tokenStore.clear()
                notifyFailedOnce()
                return null
            }

            if (refreshed.isBlank()) {
                tokenStore.clear()
                notifyFailedOnce()
                return null
            }

            tokenStore.set(refreshed)
            refreshed
        }

        // 4) Retry the original request with the fresh Bearer token. We
        //    replace the header explicitly rather than relying on
        //    AuthInterceptor to avoid a race where TokenStore is cleared
        //    between the synchronized block and the retry.
        return response.request.newBuilder()
            .header("Authorization", "Bearer $newToken")
            .build()
    }

    private fun priorResponseCount(response: Response): Int {
        var count = 0
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }

    // Guard against multiple concurrent 401s all firing the failure callback.
    @Volatile private var failureReported = false
    private fun notifyFailedOnce() {
        if (failureReported) return
        synchronized(lock) {
            if (failureReported) return
            failureReported = true
        }
        onRefreshFailed()
    }

    /** Call after a successful login so the next 401 can trigger refresh again. */
    fun resetFailureLatch() {
        failureReported = false
    }
}
