package com.middlespace.admin.data.network

import com.middlespace.admin.data.model.ChangePasswordRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.POST

/**
 * Account maintenance endpoints (spec §4.4). Both require an auth token —
 * bound via [ApiClient.accountApi] on the authenticated Retrofit instance.
 */
interface AccountApi {

    @POST("v1/owner/auth/password/change/")
    suspend fun changePassword(@Body body: ChangePasswordRequest)

    /** Irreversible. On success the server also invalidates the refresh
     *  cookie, so the client should follow up with a local session wipe
     *  (see ApiClient.onLogout) — no separate /logout/ call is needed. */
    @DELETE("v1/owner/account/")
    suspend fun deleteAccount()
}
