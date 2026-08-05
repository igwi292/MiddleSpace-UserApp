package com.middlespace.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.middlespace.admin.ui.navigation.AppNavigation

/**
 * Single-activity entry point. All navigation lives inside [AppNavigation],
 * which dispatches to the guest or authenticated graph based on
 * [com.middlespace.admin.ui.session.SessionViewModel].
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = AppColorScheme) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    AppNavigation()
                }
            }
        }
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
