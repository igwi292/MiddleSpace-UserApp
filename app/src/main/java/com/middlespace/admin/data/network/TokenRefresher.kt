package com.middlespace.admin.data.network

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Single-flight primitive for POST /auth/refresh/.
 *
 * Two callers race on cold start:
 *   1. [com.middlespace.admin.data.repository.AuthRepository.restoreSession]
 *      — SessionViewModel.init eagerly restores the session using the HttpOnly
 *      refresh cookie.
 *   2. [TokenAuthenticator] — any authenticated request that returns 401.
 *
 * Backend has ROTATE_REFRESH_TOKENS=True + BLACKLIST_AFTER_ROTATION=True: the
 * first successful /refresh/ invalidates the outgoing refresh token, so a
 * second concurrent /refresh/ would 401 and the app would log the user out.
 *
 * Coalescing rule: if [TokenStore] already holds a token newer than the
 * caller's [staleToken] (because someone else finished while we waited on the
 * mutex), return that token without hitting the network. Passing `null` for
 * [staleToken] means "I don't have a token yet" — on cold start that will
 * cause the network call unless another caller already populated the store.
 */
class TokenRefresher(
    private val authApi: AuthApi,
) {
    private val mutex = Mutex()

    /**
     * @return the current access token after (at most one shared) refresh, or
     *   null if the network call itself failed / returned a blank token.
     *   Callers decide how to react: [TokenAuthenticator] wipes the session,
     *   [restoreSession] surfaces "no session" to the UI.
     */
    suspend fun refresh(staleToken: String?): String? = mutex.withLock {
        val current = TokenStore.get()
        if (!current.isNullOrEmpty() && current != staleToken) {
            return@withLock current
        }
        val fresh = try {
            authApi.refresh().access
        } catch (_: Throwable) {
            return@withLock null
        }
        if (fresh.isBlank()) return@withLock null
        TokenStore.set(fresh)
        fresh
    }
}
