package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppPreferencesStore
import com.example.ui.ClearAirMainShell
import com.example.ui.auth.AuthScreen
import com.example.ui.components.HealthConnectPrivacyDialog
import com.example.ui.theme.ClearAirTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private var launchHealthRationale by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        launchHealthRationale = isHealthRationaleIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            val prefsStore = remember { AppPreferencesStore(applicationContext) }
            val prefsState by prefsStore.state.collectAsStateWithLifecycle()
            ClearAirTheme(appTheme = prefsState.selectedTheme) {
                ClearAirRoot(prefsStore = prefsStore)
                if (launchHealthRationale) {
                    HealthConnectPrivacyDialog(
                        onDismiss = { launchHealthRationale = false }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (isHealthRationaleIntent(intent)) {
            launchHealthRationale = true
        }
    }

    private fun isHealthRationaleIntent(intent: Intent?): Boolean {
        val action = intent?.action ?: return false
        return action == "androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE" ||
            action == "android.intent.action.VIEW_PERMISSION_USAGE"
    }
}

@Composable
private fun ClearAirRoot(
    prefsStore: AppPreferencesStore
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        key(user.uid) {
            ClearAirMainShell(
                currentUserId = user.uid,
                prefsStore = prefsStore
            )
        }
    }
}
