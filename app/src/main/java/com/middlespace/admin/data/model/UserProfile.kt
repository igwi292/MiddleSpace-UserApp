package com.middlespace.admin.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OwnerProfile(
    @SerialName("business_name") val businessName: String,
    @SerialName("business_registration_number") val businessRegistrationNumber: String,
)

@Serializable
data class UserProfile(
    val uuid: String,
    val email: String,
    val nickname: String,
    val phone: String,
    @SerialName("user_type") val userType: String,
    @SerialName("owner_profile") val ownerProfile: OwnerProfile? = null,
)

@Serializable
data class UpdateProfileRequest(
    val email: String? = null,
    val phone: String? = null,
)

@Serializable
data class UpdateOwnerProfileRequest(
    @SerialName("business_name") val businessName: String? = null,
    @SerialName("business_registration_number") val businessRegistrationNumber: String? = null,
)
