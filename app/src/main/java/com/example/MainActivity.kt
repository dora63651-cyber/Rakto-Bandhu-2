package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.CompleteProfileScreen
import com.example.auth.performFirebaseSignOut
import com.example.di.AppContainer
import com.example.domain.LocalAppLanguage
import com.example.domain.MainViewModel
import com.example.navigation.RaktBondhuMainShell
import com.example.ui.components.RaktBondhuLogo
import com.example.ui.theme.RaktBondhuTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val firebaseInitialized = runCatching {
            FirebaseApp.getApps(applicationContext).isNotEmpty() ||
                FirebaseApp.initializeApp(applicationContext) != null
        }.getOrDefault(false)

        if (!firebaseInitialized) {
            setContent {
                RaktBondhuTheme(darkTheme = false, isBangla = true) {
                    FirebaseConfigMissingScreen()
                }
            }
            return
        }

        val container = AppContainer(applicationContext)

        setContent {
            val language by container.preferences.languageFlow.collectAsStateWithLifecycle(
                initialValue = com.example.domain.AppLanguage.BANGLA
            )
            val darkMode by container.preferences.darkModeFlow.collectAsStateWithLifecycle(
                initialValue = false
            )
            var firebaseUser by remember { mutableStateOf(Firebase.auth.currentUser) }

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    firebaseUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            CompositionLocalProvider(LocalAppLanguage provides language) {
                RaktBondhuTheme(darkTheme = darkMode, isBangla = language.isBangla) {
                    val activeAuthUser = firebaseUser
                    if (activeAuthUser == null) {
                        val scope = rememberCoroutineScope()
                        AuthScreen(
                            onToggleLanguage = {
                                scope.launchLanguageToggle(container, language)
                            },
                            onAuthSuccess = {
                                firebaseUser = Firebase.auth.currentUser
                            }
                        )
                    } else {
                        val uid = activeAuthUser.uid
                        key(uid) {
                            val context = LocalContext.current
                            val scope = rememberCoroutineScope()
                            val credentialManager = remember { CredentialManager.create(context) }
                            val viewModel: MainViewModel = viewModel(
                                key = uid,
                                factory = viewModelFactory {
                                    initializer { MainViewModel(container.repository, uid) }
                                }
                            )
                            val profileLoaded by viewModel.profileLoaded.collectAsStateWithLifecycle()
                            val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
                            val appMessage by viewModel.message.collectAsStateWithLifecycle()
                            val snackbarHostState = remember { SnackbarHostState() }

                            LaunchedEffect(appMessage) {
                                appMessage?.let { msg ->
                                    snackbarHostState.showSnackbar(
                                        message = msg.text,
                                        duration = SnackbarDuration.Short
                                    )
                                    viewModel.clearMessage()
                                }
                            }

                            val onSignOut = {
                                performFirebaseSignOut(credentialManager, scope) {
                                    firebaseUser = null
                                }
                            }

                            when {
                                !profileLoaded -> {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                }
                                currentUser == null -> {
                                    CompleteProfileScreen(
                                        uid = uid,
                                        initialName = activeAuthUser.displayName.orEmpty(),
                                        initialEmail = activeAuthUser.email.orEmpty(),
                                        initialPhone = activeAuthUser.phoneNumber.orEmpty(),
                                        onToggleLanguage = viewModel::toggleLanguage,
                                        onSaveProfile = { profile -> viewModel.saveUserProfile(profile) },
                                        onSignOut = onSignOut
                                    )
                                }
                                else -> {
                                    RaktBondhuMainShell(
                                        viewModel = viewModel,
                                        currentUser = currentUser!!,
                                        snackbarHostState = snackbarHostState,
                                        onSignOut = onSignOut
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun kotlinx.coroutines.CoroutineScope.launchLanguageToggle(
    container: AppContainer,
    current: com.example.domain.AppLanguage
) {
    val next = if (current == com.example.domain.AppLanguage.BANGLA) {
        com.example.domain.AppLanguage.ENGLISH
    } else {
        com.example.domain.AppLanguage.BANGLA
    }
    launch(kotlinx.coroutines.Dispatchers.IO) {
        container.preferences.setLanguage(next)
    }
}

@Composable
private fun FirebaseConfigMissingScreen() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                RaktBondhuLogo(size = 72.dp)
                Icon(
                    imageVector = Icons.Outlined.CloudOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "Firebase কনফিগারেশন পাওয়া যায়নি",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "এই APK-টি app/google-services.json ছাড়াই বিল্ড করা হয়েছে। GitHub রিপোজিটরির app/ ফোল্ডারে google-services.json ফাইলটি যোগ করে (অথবা GOOGLE_SERVICES_JSON_BASE64 Secret সেট করে) নতুন করে APK বিল্ড করুন।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Missing app/google-services.json in APK build.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

