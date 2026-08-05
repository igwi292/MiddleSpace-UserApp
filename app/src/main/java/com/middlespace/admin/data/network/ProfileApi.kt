package com.middlespace.admin.data.network

import com.middlespace.admin.data.model.UpdateOwnerProfileRequest
import com.middlespace.admin.data.model.UpdateProfileRequest
import com.middlespace.admin.data.model.UserProfile
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH

/**
 * Profile endpoints (spec §4.5). All require the authenticated Retrofit
 * instance — bound via [ApiClient.profileApi].
 */
interface ProfileApi {

    @GET("v1/owner/accounts/me/")
    suspend fun fetchProfile(): UserProfile

    /** Only [UpdateProfileRequest.email] and [UpdateProfileRequest.phone] are
     *  editable via this endpoint (spec §4.5). Nickname changes go elsewhere. */
    @PATCH("v1/owner/accounts/me/")
    suspend fun updateProfile(@Body body: UpdateProfileRequest): UserProfile

    @PATCH("v1/owner/accounts/me/profile/")
    suspend fun updateOwnerProfile(@Body body: UpdateOwnerProfileRequest): UserProfile
}
