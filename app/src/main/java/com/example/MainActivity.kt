package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AvatarUploadHelper
import com.example.data.PreferencesManager
import com.example.data.WaslRepository
import com.example.data.WaslSettings
import com.example.data.signOutUser
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MainAppScreen
import com.example.ui.theme.WaslTheme
import com.example.viewmodel.WaslViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // كود مؤقت لعرض سبب الانهيار
        val crashPrefs = getSharedPreferences("crash", MODE_PRIVATE)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            crashPrefs.edit().putString("log", e.stackTraceToString()).commit()
            previous?.uncaughtException(t, e)
        }
        val log = crashPrefs.getString("log", null)
        if (log != null) {
            crashPrefs.edit().remove("log").apply()
            setContentView(android.widget.ScrollView(this).apply {
                addView(android.widget.TextView(context).apply {
                    text = log
                    setTextIsSelectable(true)
                    setPadding(32, 100, 32, 32)
                })
            })
            return
        }

        enableEdgeToEdge()
        setContent {
            WaslRootApp()
        }
    }
}

@Composable
private fun WaslRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val preferencesManager = remember(context) { PreferencesManager(context.applicationContext) }
    val settings by preferencesManager.settingsFlow.collectAsStateWithLifecycle(initialValue = WaslSettings())

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Arabic-first RTL layout direction with dynamic Royal Indigo/Violet/Sapphire/Coral theming
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        WaslTheme(
            palette = settings.palette,
            darkTheme = settings.darkTheme
        ) {
            val user = currentUser
            if (user == null) {
                AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
            } else {
                val uid = user.uid
                key(uid) {
                    val waslViewModel: WaslViewModel = viewModel(
                        key = uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY]) {
                                    "APPLICATION_KEY missing from CreationExtras"
                                }
                                val databaseId = app.getString(R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(databaseId)
                                val repo = WaslRepository(db)
                                val prefs = PreferencesManager(app.applicationContext)
                                val avatarHelper = AvatarUploadHelper(app.applicationContext)
                                WaslViewModel(
                                    repository = repo,
                                    preferencesManager = prefs,
                                    avatarUploadHelper = avatarHelper,
                                    currentUserId = uid,
                                    currentFirebaseUser = user
                                )
                            }
                        }
                    )
                    MainAppScreen(
                        viewModel = waslViewModel,
                        onSignOut = {
                            signOutUser(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = { currentUser = null }
                            )
                        }
                    )
                }
            }
        }
    }
}
