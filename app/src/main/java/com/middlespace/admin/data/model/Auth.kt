package com.middlespace.admin.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
)

@Serializable
data class TokenResponse(
    val access: String,
)

@Serializable
data class SignupRequest(
    val email: String,
    val nickname: String,
    val phone: String? = null,
    val password: String,
    @SerialName("agreed_to_terms") val agreedToTerms: Boolean,
    @SerialName("agreed_to_privacy") val agreedToPrivacy: Boolean,
)

@Serializable
data class EmailRequest(val email: String)

@Serializable
data class VerifyEmailRequest(val token: String)

@Serializable
data class ConfirmPasswordResetRequest(
    val token: String,
    @SerialName("new_password") val newPassword: String,
)

@Serializable
data class ChangePasswordRequest(
    @SerialName("current_password") val currentPassword: String,
    @SerialName("new_password") val newPassword: String,
)
