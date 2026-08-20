package com.middlespace.admin.data.repository

import com.middlespace.admin.data.model.ConfirmPasswordResetRequest
import com.middlespace.admin.data.model.EmailRequest
import com.middlespace.admin.data.model.LoginRequest
import com.middlespace.admin.data.model.SignupRequest
import com.middlespace.admin.data.model.VerifyEmailRequest
import com.middlespace.admin.data.network.ApiClient
import com.middlespace.admin.data.network.AuthApi
import retrofit2.HttpException
import java.io.IOException

/**
 * Thin wrapper around [AuthApi]. Returns [Result] so the ViewModel layer never
 * has to touch Retrofit / IO exceptions directly.
 *
 * Side effects (token store / cookie writes) live here rather than in the
 * ViewModel so that any caller — future SignupViewModel, session restore
 * logic, etc. — gets the same behavior.
 */
class AuthRepository(
    private val authApi: AuthApi,
) {

    /** Logs in and installs the access token in [ApiClient] on success. */
    suspend fun login(email: String, password: String): Result<Unit> = runCatching {
        val response = authApi.login(LoginRequest(email = email, password = password))
        ApiClient.onLoginSuccess(response.access)
    }

    /**
     * Attempts to restore a previous session using the persisted HttpOnly
     * refresh cookie. Returns success if a fresh access token was obtained.
     * A failure here is expected on first launch or after cookie expiry —
     * callers should treat it as "no session" rather than an error.
     *
     * Routes through [ApiClient.tokenRefresher] so this call shares its
     * mutex with [com.middlespace.admin.data.network.TokenAuthenticator]:
     * if a 401-triggered refresh is already in flight, we wait for it and
     * reuse its access token instead of firing a second /refresh/ (which the
     * backend would reject, since the first call already rotated the refresh
     * token).
     */
    suspend fun restoreSession(): Result<Unit> = runCatching {
        val access = ApiClient.tokenRefresher.refresh(staleToken = null)
            ?: throw IOException("session restore failed")
        // TokenStore is already updated inside the refresher; onLoginSuccess
        // additionally resets TokenAuthenticator's failure latch, which is
        // the invariant AuthRepository owes its callers.
        ApiClient.onLoginSuccess(access)
    }

    /** POST /logout/. Clears local session regardless of server outcome so a
     *  logout button never leaves the user "stuck logged in". */
    suspend fun logout(): Result<Unit> = runCatching {
        try {
            authApi.logout()
        } finally {
            ApiClient.onLogout()
        }
    }

    suspend fun logoutAll(): Result<Unit> = runCatching {
        try {
            authApi.logoutAll()
        } finally {
            ApiClient.onLogout()
        }
    }

    suspend fun signup(request: SignupRequest): Result<Unit> = runCatching {
        authApi.signup(request)
    }

    suspend fun requestPasswordReset(email: String): Result<Unit> = runCatching {
        authApi.requestPasswordReset(EmailRequest(email))
    }

    suspend fun confirmPasswordReset(token: String, newPassword: String): Result<Unit> =
        runCatching {
            authApi.confirmPasswordReset(ConfirmPasswordResetRequest(token, newPassword))
        }

    /**
     * 이메일 인증 성공 시 서버가 access 토큰(+ HttpOnly refresh 쿠키)을 함께 내려주므로
     * 여기서 ApiClient에 토큰을 설치한다. TokenStore가 갱신되면 SessionViewModel이
     * 이를 감지해 즉시 Authenticated 그래프로 전환한다 — 별도의 로그인 단계가 필요 없다.
     */
    suspend fun verifyEmail(token: String): Result<Unit> = runCatching {
        val response = authApi.verifyEmail(VerifyEmailRequest(token))
        ApiClient.onLoginSuccess(response.access)
    }

    suspend fun resendVerificationEmail(email: String): Result<Unit> = runCatching {
        authApi.resendVerificationEmail(EmailRequest(email))
    }
}

/**
 * Coarse classification for auth-flow errors. Views translate this to
 * user-facing copy; keeping the branching here avoids scattering
 * `is HttpException / code == 400` checks across screens.
 */
sealed interface AuthErrorKind {
    /** 400/401 from /login/ — credentials are wrong. */
    data object InvalidCredentials : AuthErrorKind
    /** Network / IO failure (no connection, timeout, DNS). */
    data object Network : AuthErrorKind
    /** 5xx or anything else unexpected. */
    data class Unknown(val message: String?) : AuthErrorKind
}

fun Throwable.toAuthErrorKind(): AuthErrorKind = when (this) {
    is HttpException -> when (code()) {
        400, 401, 403 -> AuthErrorKind.InvalidCredentials
        else -> AuthErrorKind.Unknown(message())
    }
    is IOException -> AuthErrorKind.Network
    else -> AuthErrorKind.Unknown(message)
}
