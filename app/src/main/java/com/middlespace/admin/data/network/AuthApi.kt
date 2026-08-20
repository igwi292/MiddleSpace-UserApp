package com.middlespace.admin.data.network

import com.middlespace.admin.data.model.ConfirmPasswordResetRequest
import com.middlespace.admin.data.model.EmailRequest
import com.middlespace.admin.data.model.LoginRequest
import com.middlespace.admin.data.model.SignupRequest
import com.middlespace.admin.data.model.TokenResponse
import com.middlespace.admin.data.model.VerifyEmailRequest
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Unauthenticated auth endpoints. Bound to the auth-less Retrofit instance
 * ([ApiClient.authRetrofit]) so a 401 here can never trigger [TokenAuthenticator]
 * — that would cause /refresh/ to recurse (spec §10.7).
 *
 * The refresh token travels as an HttpOnly cookie via [PersistentCookieJar];
 * request bodies never carry it (spec §10.5).
 */
interface AuthApi {

    @POST("v1/owner/auth/login/")
    suspend fun login(@Body body: LoginRequest): TokenResponse

    @POST("v1/owner/auth/refresh/")
    suspend fun refresh(): TokenResponse

    @POST("v1/owner/auth/logout/")
    suspend fun logout()

    @POST("v1/owner/auth/logout-all/")
    suspend fun logoutAll()

    @POST("v1/owner/auth/register/")
    suspend fun signup(@Body body: SignupRequest)

    @POST("v1/owner/auth/password/reset/request/")
    suspend fun requestPasswordReset(@Body body: EmailRequest)

    @POST("v1/owner/auth/password/reset/confirm/")
    suspend fun confirmPasswordReset(@Body body: ConfirmPasswordResetRequest)

    // 인증 성공 시 access 토큰을 반환하고 refresh 토큰은 HttpOnly 쿠키로 내려준다.
    // 클라이언트는 이 토큰을 TokenStore에 저장해 즉시 Authenticated 상태로 전환한다.
    @POST("v1/owner/auth/verify-email/confirm/")
    suspend fun verifyEmail(@Body body: VerifyEmailRequest): TokenResponse

    @POST("v1/owner/auth/verify-email/request/")
    suspend fun resendVerificationEmail(@Body body: EmailRequest)
}
