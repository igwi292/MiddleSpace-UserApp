package com.middlespace.admin

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.middlespace.admin.ui.navigation.AppNavigation
import com.middlespace.admin.ui.theme.MiddleSpaceOwnerTheme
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
            MiddleSpaceOwnerTheme {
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
