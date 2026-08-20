package com.middlespace.admin.ui.navigation

import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.middlespace.admin.ui.anchors.AnchorPlacementScreen
import com.middlespace.admin.ui.auth.EmailVerifySentScreen
import com.middlespace.admin.ui.auth.ForgotPasswordScreen
import com.middlespace.admin.ui.auth.LoginScreen
import com.middlespace.admin.ui.auth.ResetPasswordScreen
import com.middlespace.admin.ui.auth.SignupScreen
import com.middlespace.admin.ui.auth.VerifyEmailScreen
import com.middlespace.admin.ui.common.SessionLoadingScreen
import com.middlespace.admin.ui.dashboard.DashboardScreen
import com.middlespace.admin.ui.myrecords.MyRecordsScreen
import com.middlespace.admin.ui.profile.ProfileScreen
import com.middlespace.admin.ui.records.RecordsScreen
import com.middlespace.admin.ui.reports.ReportsScreen
import com.middlespace.admin.ui.session.SessionState
import com.middlespace.admin.ui.session.SessionViewModel
import com.middlespace.admin.ui.settings.SettingsScreen
import com.middlespace.admin.ui.stores.StoresScreen

/**
 * Top-level routing (spec §6). Instead of translating <RequireAuth> and
 * <RequireGuest> literally, we split the graph in two:
 *
 *   Loading         → [SessionLoadingScreen]
 *   Unauthenticated → [GuestNavHost]         (login / signup / password-reset / …)
 *   Authenticated   → [AuthenticatedNavHost] (dashboard / stores / …)
 *
 * When [SessionState] flips, the whole NavHost is swapped out, which makes
 * it impossible for a stale back-stack entry from the previous auth state to
 * be resumed.
 */
@Composable
fun AppNavigation(
    sessionViewModel: SessionViewModel = viewModel(factory = SessionViewModel.Factory),
    // Fresh Intent delivered via Activity.onNewIntent while the app is
    // already running (singleTop launch mode). Cold-start intents are picked
    // up automatically by NavHost from the current Activity intent; this
    // parameter only exists so warm-start deep links reach the graph.
    // If the deep link arrives while the session is still Loading, the
    // pending Intent is held at the caller (MainActivity) until the guest
    // graph mounts and can consume it.
    pendingIntent: Intent? = null,
    onIntentConsumed: () -> Unit = {},
) {
    val state by sessionViewModel.state.collectAsState()
    when (state) {
        SessionState.Loading -> SessionLoadingScreen()
        SessionState.Unauthenticated -> GuestNavHost(
            pendingIntent = pendingIntent,
            onIntentConsumed = onIntentConsumed,
        )
        SessionState.Authenticated -> AuthenticatedNavHost(
            onLogout = sessionViewModel::logout,
        )
    }
}

// ---------------------------------------------------------------------------
// Guest graph
// ---------------------------------------------------------------------------

@Composable
private fun GuestNavHost(
    pendingIntent: Intent? = null,
    onIntentConsumed: () -> Unit = {},
) {
    val navController = rememberNavController()
    // Warm-start deep links: NavHost only inspects the initial Activity
    // intent, so onNewIntent updates have to be piped through
    // handleDeepLink() manually. Cold start already works via NavHost's
    // built-in intent handling and is untouched by this effect.
    LaunchedEffect(pendingIntent) {
        if (pendingIntent != null) {
            navController.handleDeepLink(pendingIntent)
            onIntentConsumed()
        }
    }
    NavHost(navController = navController, startDestination = AppRoutes.LOGIN) {

        composable(AppRoutes.LOGIN) {
            LoginScreen(
                // On login success SessionViewModel observes TokenStore and
                // swaps the whole graph — no manual navigate() needed.
                onLoginSuccess = { /* handled at AppNavigation level */ },
                onForgotPassword = { navController.navigate(AppRoutes.FORGOT_PASSWORD) },
                onSignup = { navController.navigate(AppRoutes.SIGNUP) },
            )
        }

        composable(AppRoutes.SIGNUP) {
            SignupScreen(
                onSignupSuccess = { email ->
                    // Route to /email-verify-sent with the email in the query
                    // and clear signup from the back stack so pressing back
                    // returns to /login, not to a submitted form.
                    navController.navigate(AppRoutes.emailVerifySent(email)) {
                        popUpTo(AppRoutes.SIGNUP) { inclusive = true }
                    }
                },
                onNavigateToLogin = { navController.popToLogin() },
            )
        }

        composable(AppRoutes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                onNavigateToLogin = { navController.popToLogin() },
            )
        }

        composable(
            route = "${AppRoutes.RESET_PASSWORD}?${AppRoutes.ARG_TOKEN}={${AppRoutes.ARG_TOKEN}}",
            arguments = listOf(
                navArgument(AppRoutes.ARG_TOKEN) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) {
            ResetPasswordScreen(
                onResetSuccess = { navController.popToLogin() },
                onNavigateToLogin = { navController.popToLogin() },
            )
        }

        composable(
            route = "${AppRoutes.EMAIL_VERIFY_SENT}?${AppRoutes.ARG_EMAIL}={${AppRoutes.ARG_EMAIL}}",
            arguments = listOf(
                navArgument(AppRoutes.ARG_EMAIL) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) {
            EmailVerifySentScreen(
                onNavigateToLogin = { navController.popToLogin() },
            )
        }

        composable(
            route = "${AppRoutes.VERIFY_EMAIL}?${AppRoutes.ARG_TOKEN}={${AppRoutes.ARG_TOKEN}}",
            arguments = listOf(
                navArgument(AppRoutes.ARG_TOKEN) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
            deepLinks = listOf(
                navDeepLink {
                    uriPattern =
                        "${AppRoutes.DEEP_LINK_SCHEME}://${AppRoutes.VERIFY_EMAIL}" +
                            "?${AppRoutes.ARG_TOKEN}={${AppRoutes.ARG_TOKEN}}"
                },
            ),
        ) {
            VerifyEmailScreen(
                onNavigateToLogin = { navController.popToLogin() },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Authenticated graph
// ---------------------------------------------------------------------------

@Composable
private fun AuthenticatedNavHost(
    onLogout: () -> Unit,
) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = AppRoutes.DASHBOARD) {
        composable(AppRoutes.DASHBOARD) {
            DashboardScreen(
                onLogout = onLogout,
                onNavigateToStores = { navController.navigate(AppRoutes.STORES) },
                onNavigateToRecords = { navController.navigate(AppRoutes.RECORDS) },
                onNavigateToMyRecords = { navController.navigate(AppRoutes.MY_RECORDS) },
                onNavigateToReports = { navController.navigate(AppRoutes.REPORTS) },
                onNavigateToProfile = { navController.navigate(AppRoutes.PROFILE) },
                onNavigateToSettings = { navController.navigate(AppRoutes.SETTINGS) },
            )
        }
        composable(AppRoutes.STORES) {
            StoresScreen(
                onManageAnchors = { slug, name ->
                    navController.navigate(AppRoutes.storeAnchors(slug, name))
                },
            )
        }
        composable(
            route = "${AppRoutes.STORE_ANCHORS}/{${AppRoutes.ARG_SLUG}}" +
                "?${AppRoutes.ARG_STORE_NAME}={${AppRoutes.ARG_STORE_NAME}}",
            arguments = listOf(
                navArgument(AppRoutes.ARG_SLUG) { type = NavType.StringType },
                navArgument(AppRoutes.ARG_STORE_NAME) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { entry ->
            AnchorPlacementScreen(
                storeName = entry.arguments?.getString(AppRoutes.ARG_STORE_NAME),
                onBack = { navController.popBackStack() },
            )
        }
        composable(AppRoutes.RECORDS) { RecordsScreen() }
        composable(AppRoutes.MY_RECORDS) { MyRecordsScreen() }
        composable(AppRoutes.REPORTS) { ReportsScreen() }
        composable(AppRoutes.PROFILE) { ProfileScreen() }
        composable(AppRoutes.SETTINGS) {
            SettingsScreen(
                // 설정에서 "프로필 편집"과 "비밀번호 변경"은 모두 프로필 화면으로 진입.
                onNavigateToProfile = {
                    navController.navigate(AppRoutes.PROFILE) { launchSingleTop = true }
                },
                onLogout = onLogout,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Nav helpers
// ---------------------------------------------------------------------------

/**
 * Navigate to /login clearing any intermediate guest screens from the back
 * stack. Used by every "돌아가기" / success button in the guest flow so the
 * back stack doesn't accumulate stale forms.
 */
private fun NavHostController.popToLogin() {
    navigate(AppRoutes.LOGIN) {
        popUpTo(AppRoutes.LOGIN) { inclusive = false }
        launchSingleTop = true
    }
}

// Route builders for parameterized destinations. Kept next to the graph so
// escaping rules stay in one place.
private fun AppRoutes.emailVerifySent(email: String): String =
    "${AppRoutes.EMAIL_VERIFY_SENT}?${AppRoutes.ARG_EMAIL}=${Uri.encode(email)}"

private fun AppRoutes.storeAnchors(slug: String, storeName: String?): String {
    val base = "${AppRoutes.STORE_ANCHORS}/${Uri.encode(slug)}"
    return if (storeName.isNullOrBlank()) base
    else "$base?${AppRoutes.ARG_STORE_NAME}=${Uri.encode(storeName)}"
}
