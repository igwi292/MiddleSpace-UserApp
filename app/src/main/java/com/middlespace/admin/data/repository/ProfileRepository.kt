package com.middlespace.admin.data.repository

import com.middlespace.admin.data.model.UpdateOwnerProfileRequest
import com.middlespace.admin.data.model.UpdateProfileRequest
import com.middlespace.admin.data.model.UserProfile
import com.middlespace.admin.data.network.ProfileApi

class ProfileRepository(
    private val profileApi: ProfileApi,
) {
    suspend fun fetch(): Result<UserProfile> = runCatching {
        profileApi.fetchProfile()
    }

    suspend fun updateBasic(
        email: String?,
        phone: String?,
    ): Result<UserProfile> = runCatching {
        profileApi.updateProfile(UpdateProfileRequest(email = email, phone = phone))
    }

    suspend fun updateOwner(
        businessName: String?,
        businessRegistrationNumber: String?,
    ): Result<UserProfile> = runCatching {
        profileApi.updateOwnerProfile(
            UpdateOwnerProfileRequest(
                businessName = businessName,
                businessRegistrationNumber = businessRegistrationNumber,
            )
        )
    }
}
