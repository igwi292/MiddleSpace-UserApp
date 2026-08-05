package com.middlespace.admin.ui.navigation

/**
 * Central list of navigation destinations. Kept as string constants (not a
 * sealed class) so Compose Navigation URIs, deep links, and log lines all
 * share one source of truth.
 */
object AppRoutes {
    // ---- Guest graph ----
    const val LOGIN = "login"
    const val SIGNUP = "signup"
    const val FORGOT_PASSWORD = "forgot-password"
    const val RESET_PASSWORD = "reset-password"        // ?token=
    const val EMAIL_VERIFY_SENT = "email-verify-sent"  // ?email=
    const val VERIFY_EMAIL = "verify-email"            // ?token=

    // ---- Authenticated graph ----
    const val DASHBOARD = "dashboard"
    const val STORES = "stores"
    const val RECORDS = "records"
    const val MY_RECORDS = "my-records"
    const val REPORTS = "reports"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"

    // ---- Query-arg names ----
    const val ARG_TOKEN = "token"
    const val ARG_EMAIL = "email"
}
