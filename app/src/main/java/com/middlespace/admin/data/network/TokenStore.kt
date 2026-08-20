package com.middlespace.admin.data.network

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicReference

/**
 * In-memory access token holder.
 *
 * Access tokens are intentionally NOT persisted to disk (mirrors tokenStore.ts).
 * On process restart, the app must obtain a new access token via the refresh
 * cookie (see [PersistentCookieJar]).
 *
 * Reads on the OkHttp dispatcher thread must be lock-free — [AtomicReference]
 * makes get()/set() safe from any thread. [tokenFlow] is exposed for UI/state
 * observation.
 */
object TokenStore {
    private val ref = AtomicReference<String?>(null)
    private val _tokenFlow = MutableStateFlow<String?>(null)
    val tokenFlow: StateFlow<String?> = _tokenFlow.asStateFlow()

    fun get(): String? = ref.get()

    fun set(token: String?) {
        android.util.Log.d("TokenStore", "set token=${token?.take(12)}")
        ref.set(token)
        _tokenFlow.value = token
    }

    fun clear() = set(null)
}
