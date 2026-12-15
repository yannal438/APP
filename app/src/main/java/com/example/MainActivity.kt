package com.example

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.authStateFlow
import com.example.reminders.ReminderScheduler
import com.example.reminders.ReminderWorker
import com.example.ui.ScoFamilleApp
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.ScoFamilleTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private val targetTabState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderScheduler.ensureNotificationChannel(this)
        targetTabState.value = intent?.getStringExtra(ReminderWorker.EXTRA_TARGET_TAB)

        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val darkThemeState = mutableStateOf(
            if (prefs.contains(KEY_DARK_THEME)) prefs.getBoolean(KEY_DARK_THEME, systemDark) else systemDark
        )

        setContent {
            val isDark = darkThemeState.value
            ScoFamilleTheme(darkTheme = isDark) {
                AppNavigation(
                    isDarkTheme = isDark,
                    onToggleTheme = {
                        val next = !darkThemeState.value
                        darkThemeState.value = next
                        prefs.edit().putBoolean(KEY_DARK_THEME, next).apply()
                    },
                    initialTabName = targetTabState.value,
                    onConsumeInitialTab = { targetTabState.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val tabExtra = intent.getStringExtra(ReminderWorker.EXTRA_TARGET_TAB)
        if (!tabExtra.isNullOrBlank()) {
            targetTabState.value = tabExtra
        }
    }

    private companion object {
        const val PREFS_NAME = "scofamille_ui_prefs"
        const val KEY_DARK_THEME = "dark_theme_enabled"
    }
}

@Composable
fun AppNavigation(
    auth: FirebaseAuth = Firebase.auth,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    initialTabName: String? = null,
    onConsumeInitialTab: () -> Unit = {}
) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: "Famille"
        key(uid) {
            ScoFamilleApp(
                currentUserId = uid,
                currentUserName = displayName,
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                initialTabName = initialTabName,
                onConsumeInitialTab = onConsumeInitialTab
            )
        }
    }
}
