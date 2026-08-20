package com.middlespace.admin

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import com.middlespace.admin.ui.navigation.AppNavigation
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Single-activity entry point. All navigation lives inside [AppNavigation],
 * which dispatches to the guest or authenticated graph based on
 * [com.middlespace.admin.ui.session.SessionViewModel].
 */
class MainActivity : ComponentActivity() {

    // Warm-start deep links (launchMode=singleTop) arrive via onNewIntent
    // rather than a fresh onCreate. Expose them as state so AppNavigation
    // can forward the Intent to NavController.handleDeepLink().
    private val pendingIntent = MutableStateFlow<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val intent by pendingIntent.collectAsState()
            MaterialTheme(colorScheme = AppColorScheme) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    AppNavigation(
                        pendingIntent = intent,
                        onIntentConsumed = { pendingIntent.value = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Keep getIntent() in sync so any later NavHost recomposition sees
        // the newest deep link instead of the stale launcher intent.
        setIntent(intent)
        pendingIntent.value = intent
    }
}

// Minimal Material3 palette. Individual screens still hard-code the exact
// indigo/red/gray tokens from the spec — this theme just keeps ripple
// colors, dialog accents, etc. consistent.
private val AppColorScheme = lightColorScheme(
    primary = Color(0xFF4F46E5),        // indigo-600
    onPrimary = Color.White,
    background = Color(0xFFF9FAFB),     // gray-50
    onBackground = Color(0xFF111827),   // gray-900
    surface = Color.White,
    onSurface = Color(0xFF111827),
    error = Color(0xFFEF4444),          // red-500
    onError = Color.White,
)
