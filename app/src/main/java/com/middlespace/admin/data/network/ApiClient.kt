package com.middlespace.admin.data.network

import android.content.Context
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.middlespace.admin.BuildConfig
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

/**
 * Central factory for the app's HTTP layer.
 *
 * Two Retrofit instances share a single OkHttpClient's connection pool and
 * cookie jar but differ in their interceptor stack:
 *
 *   - [authRetrofit]  – no auth header, no 401 handling. Used by [AuthApi]
 *                       for /refresh/, /login/, /register/, etc. Prevents
 *                       recursion when /refresh/ itself returns 401.
 *   - [retrofit]      – full stack: Bearer header + TokenAuthenticator that
 *                       transparently refreshes and retries.
 *
 * Both share [PersistentCookieJar], so the HttpOnly refresh cookie set by
 * /login/ is available to /refresh/ on the auth client.
 *
 * [sessionEvents] emits [SessionEvent.LoggedOut] when refresh permanently
 * fails so the UI can navigate to the login screen.
 */
object ApiClient {

    sealed interface SessionEvent {
        data object LoggedOut : SessionEvent
    }

    private val _sessionEvents = MutableSharedFlow<SessionEvent>(extraBufferCapacity = 1)
    val sessionEvents: SharedFlow<SessionEvent> = _sessionEvents.asSharedFlow()

    val json: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    private lateinit var appContext: Context
    lateinit var cookieJar: PersistentCookieJar
        private set
    lateinit var authApi: AuthApi
        private set
    lateinit var retrofit: Retrofit
        private set
    lateinit var authRetrofit: Retrofit
        private set
    // Exposed so AuthRepository.restoreSession() shares the same mutex as
    // TokenAuthenticator — single-flight only works if every /refresh/ caller
    // goes through this one instance.
    lateinit var tokenRefresher: TokenRefresher
        private set
    private lateinit var tokenAuthenticator: TokenAuthenticator

    fun init(context: Context) {
        if (::retrofit.isInitialized) return
        appContext = context.applicationContext
        cookieJar = PersistentCookieJar(appContext)

        val jsonConverter = json.asConverterFactory("application/json".toMediaType())

        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        // Applied to both clients: ngrok's free-plan browser-warning page
        // would otherwise return HTML with a 200 and break Retrofit parsing.
        val ngrokSkip = NgrokSkipWarningInterceptor()

        // ---- auth client (no interceptors that touch auth) ----
        val authClient = OkHttpClient.Builder()
            .cookieJar(cookieJar)
            .addInterceptor(ngrokSkip)
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

        authRetrofit = Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(authClient)
            .addConverterFactory(jsonConverter)
            .build()

        authApi = authRetrofit.create(AuthApi::class.java)

        // ---- authenticated client ----
        tokenRefresher = TokenRefresher(authApi)
        tokenAuthenticator = TokenAuthenticator(
            refresher = tokenRefresher,
            onRefreshFailed = {
                cookieJar.clear()
                TokenStore.clear()
                _sessionEvents.tryEmit(SessionEvent.LoggedOut)
            },
        )

        val mainClient = OkHttpClient.Builder()
            .cookieJar(cookieJar)
            .addInterceptor(ngrokSkip)
            .addInterceptor(AuthInterceptor(TokenStore::get))
            .addInterceptor(logging)
            .authenticator(tokenAuthenticator)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

        retrofit = Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(mainClient)
            .addConverterFactory(jsonConverter)
            .build()
    }

    /** Call after a successful login so subsequent 401s can trigger refresh again. */
    fun onLoginSuccess(accessToken: String) {
        TokenStore.set(accessToken)
        tokenAuthenticator.resetFailureLatch()
    }

    /** Call on manual logout: wipe local session and let UI observe [sessionEvents]. */
    fun onLogout() {
        TokenStore.clear()
        cookieJar.clear()
        _sessionEvents.tryEmit(SessionEvent.LoggedOut)
    }

    inline fun <reified T> create(): T = retrofit.create(T::class.java)

    // Convenience: lazily-created API singletons bound to the authenticated
    // Retrofit instance. Add more as new endpoints are wired up.
    val storesApi: StoresApi by lazy { create() }
    val dashboardApi: DashboardApi by lazy { create() }
    val recordsApi: RecordsApi by lazy { create() }
    val reportsApi: ReportsApi by lazy { create() }
    val profileApi: ProfileApi by lazy { create() }
    val accountApi: AccountApi by lazy { create() }
    val anchorsApi: AnchorsApi by lazy { create() }
}
