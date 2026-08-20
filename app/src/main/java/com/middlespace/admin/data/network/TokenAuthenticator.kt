package com.middlespace.admin.data.network

import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.io.IOException

/**
 * Handles 401 responses by delegating to [TokenRefresher] and retrying the
 * failed request with the new access token.
 *
 *  - **Single-flight refresh.** The mutex + coalescing check lives in
 *    [TokenRefresher] and is shared with [com.middlespace.admin.data.repository.AuthRepository.restoreSession].
 *    Concurrent 401s (and a simultaneous session-restore call) all funnel
 *    through the same primitive so /refresh/ fires once. Without this, the
 *    backend's rotate-and-blacklist policy would 401 the losing caller and
 *    kick the user to /login.
 *
 *  - **Loop guard.** OkHttp calls [authenticate] again if the retried request
 *    still returns 401. We walk the [Response.priorResponse] chain and bail
 *    once the count exceeds 2 — this lets one refresh retry, and one
 *    coalesced retry on top of that, then stops.
 *
 *  - **Non-recursive refresh.** [TokenRefresher] uses [AuthApi], which is
 *    bound to a Retrofit instance that does NOT install this Authenticator
 *    (see [ApiClient]) — otherwise /refresh/'s own 401 would recurse.
 *
 *  - **onRefreshFailed.** Invoked once when the refresher returns null or the
 *    loop guard trips, so the app layer can wipe local session state and
 *    route to /login. Never invoked from inside the refresh critical section.
 */
class TokenAuthenticator(
    private val refresher: TokenRefresher,
    private val onRefreshFailed: () -> Unit,
) : Authenticator {

    @Throws(IOException::class)
    override fun authenticate(route: Route?, response: Response): Request? {
        if (priorResponseCount(response) > 2) {
            notifyFailedOnce()
            return null
        }

        val failedToken = response.request
            .header("Authorization")
            ?.removePrefix("Bearer ")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

        // runBlocking is safe here: authenticate() runs on OkHttp's dispatcher
        // thread (not the main thread), and TokenRefresher's inner /refresh/
        // call uses a *separate* OkHttpClient (authClient), so there's no
        // dispatcher self-deadlock.
        val newToken = runBlocking { refresher.refresh(failedToken) }
        if (newToken.isNullOrEmpty()) {
            notifyFailedOnce()
            return null
        }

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
    private val failureLock = Any()
    private fun notifyFailedOnce() {
        if (failureReported) return
        synchronized(failureLock) {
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
