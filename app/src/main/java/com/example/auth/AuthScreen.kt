package com.example.auth

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.BangladeshLocations
import com.example.data.UserEntity
import com.example.domain.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.findActivity
import com.example.utils.formatBrandUserId
import com.example.utils.getAppSigningSha1
import com.example.utils.isValidEmailOrBlank
import com.example.utils.isValidPhone
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run { onUnauthenticated(); return }
    val clientId = runCatching {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        if (resId != 0) context.getString(resId) else ""
    }.getOrDefault("").ifBlank {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else onUnauthenticated()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = runCatching {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        if (resId != 0) context.getString(resId) else ""
    }.getOrDefault("").ifBlank {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found. Ensure app/google-services.json is included in the build.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type")
            }
        } catch (e: GetCredentialCancellationException) {
            val rawMsg = e.message.orEmpty()
            val isConfigError = rawMsg.contains("28444") ||
                rawMsg.contains("developer console", ignoreCase = true) ||
                rawMsg.contains("reauth", ignoreCase = true) ||
                rawMsg.contains("misconfig", ignoreCase = true) ||
                rawMsg.contains("client id", ignoreCase = true) ||
                rawMsg.contains("10:") ||
                rawMsg.contains("16:")
            if (isConfigError) {
                Log.e("Auth", "Google Sign-In config/SHA-1 error disguised as cancel: $rawMsg", e)
                onAuthError("Google লগইন কনফিগারেশন/SHA-1 মিলছে না: $rawMsg")
            } else {
                Log.w("Auth", "Google Sign-In flow cancelled or dismissed: $rawMsg", e)
                onAuthCancelled()
            }
        } catch (e: NoCredentialException) {
            Log.e("Auth", "No Google credential available", e)
            onAuthError(
                "কোনো Google অ্যাকাউন্ট পাওয়া যায়নি বা SHA-1 Firebase-এ যোগ করা হয়নি। (${e.message.orEmpty()})"
            )
        } catch (e: GetCredentialException) {
            Log.e("Auth", "Google Sign-In credential error: ${e.type} - ${e.message}", e)
            onAuthError("Google সাইন ইন ব্যর্থ (${e.javaClass.simpleName}): ${e.localizedMessage ?: e.message.orEmpty()}")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError("Google সাইন ইন ব্যর্থ: ${e.localizedMessage ?: e.javaClass.simpleName}")
        }
    }
}

fun performFirebaseSignOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

@Composable
fun AuthScreen(
    onToggleLanguage: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var showGoogleDiag by remember { mutableStateOf(false) }
    val appSha1 = remember(context) { getAppSigningSha1(context) }
    val activeProjectId = remember {
        runCatching { com.google.firebase.FirebaseApp.getInstance().options.projectId.orEmpty() }
            .getOrDefault("")
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(CrimsonLogo, CrimsonDeep)))
                .padding(horizontal = 24.dp, vertical = 36.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LanguageToggleChip(onToggle = onToggleLanguage)
                }
                RaktBondhuLogo(size = 86.dp)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = tr(lang, "রক্তবন্ধু", "Rakto Bandhu"),
                    style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 0.sp),
                    color = PureWhite,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tr(lang, "এক ফোঁটা রক্ত, একটি জীবন", "Every drop saves a life"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = PureWhite.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .align(Alignment.CenterHorizontally)
                .padding(20.dp)
        ) {
            RaktBondhuCard {
                Text(
                    text = tr(lang, "নিরাপদ প্রবেশ করুন", "Sign in to continue"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = tr(
                        lang,
                        "রক্তদাতা খোঁজা, জরুরি অনুরোধ প্রকাশ ও স্বেচ্ছাসেবক কার্যক্রমে যুক্ত হতে আপনার Google অ্যাকাউন্ট অথবা মোবাইল নম্বর দিয়ে সাইন ইন করুন।",
                        "Sign in with your Google account or mobile number to connect with donors and post blood requests."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(18.dp))

                FeatureBullet(Icons.Outlined.Bloodtype, tr(lang, "রিয়েল-টাইম রক্তদাতা খোঁজা ও অনুরোধ", "Real-time donor search & requests"))
                FeatureBullet(Icons.Outlined.Groups, tr(lang, "মানবিক কার্যক্রম ও স্বেচ্ছাসেবক নেটওয়ার্ক", "Humanitarian activities & volunteers"))
                FeatureBullet(Icons.Outlined.VerifiedUser, tr(lang, "নিরাপদ তথ্য ও সম্মতি-ভিত্তিক যোগাযোগ", "Consent-gated donor privacy & security"))

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        authError = null
                        showGoogleDiag = false
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                showGoogleDiag = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                authError = msg
                                showGoogleDiag = true
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Outlined.Login, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            tr(lang, "Google দিয়ে সাইন ইন করুন", "Sign in with Google"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f))
                    Text(
                        text = tr(lang, "অথবা ফোন নম্বর দিয়ে", "or with phone number"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(14.dp))

                PhoneAuthSection(
                    isBusy = isLoading,
                    onBusyChange = { isLoading = it },
                    onAuthSuccess = onAuthSuccess,
                    onAuthError = { authError = it }
                )

                if (authError != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = authError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (showGoogleDiag && (!appSha1.isNullOrBlank() || activeProjectId.isNotBlank())) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = tr(
                                    lang,
                                    "Firebase মিলিয়ে দেখুন (লগইন না হলে):",
                                    "Check Firebase config (if sign-in fails):"
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            if (activeProjectId.isNotBlank()) {
                                Text(
                                    text = "Project ID: $activeProjectId",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            if (!appSha1.isNullOrBlank()) {
                                Text(
                                    text = "App SHA-1: $appSha1",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                TextButton(
                                    onClick = {
                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cb.setPrimaryClip(ClipData.newPlainText("App SHA-1", appSha1))
                                        Toast.makeText(
                                            context,
                                            tr(lang, "SHA-1 কপি হয়েছে", "SHA-1 copied"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    modifier = Modifier.testTag("copy_app_sha1_button")
                                ) {
                                    Icon(
                                        Icons.Outlined.ContentCopy,
                                        contentDescription = tr(lang, "SHA-1 কপি করুন", "Copy SHA-1"),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(tr(lang, "SHA-1 কপি করুন", "Copy SHA-1"))
                                }
                            }
                        }
                    }
                }
            }

        }
    }
}

@Composable
private fun FeatureBullet(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun CompleteProfileScreen(
    uid: String,
    initialName: String,
    initialEmail: String,
    initialPhone: String = "",
    onToggleLanguage: () -> Unit,
    onSaveProfile: (UserEntity) -> Unit,
    onSignOut: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var fullName by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhone) }
    var email by remember { mutableStateOf(initialEmail) }
    var bloodGroup by remember { mutableStateOf(BloodGroup.O_POS.code) }
    var district by remember { mutableStateOf(BangladeshLocations.districts.first()) }
    var upazila by remember { mutableStateOf(BangladeshLocations.upazilasFor(district).firstOrNull().orEmpty()) }
    var address by remember { mutableStateOf("") }
    var dateOfBirth by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RaktBondhuLogo(size = 42.dp)
                Text(tr(lang, "প্রোফাইল সম্পন্ন করুন", "Complete Profile"), style = MaterialTheme.typography.headlineSmall)
            }
            LanguageToggleChip(onToggle = onToggleLanguage)
        }

        RaktBondhuCard {
            Text(
                tr(
                    lang,
                    "আপনার অ্যাকাউন্ট সফলভাবে যুক্ত হয়েছে। রক্তদান সেবা শুরু করতে নিচের তথ্যগুলো দিন।",
                    "Your account is connected. Complete your profile to get started."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "${tr(lang, "রক্তবন্ধু আইডি", "Rakto Bandhu ID")}: ${formatBrandUserId(uid)}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(value = fullName, onValueChange = { fullName = it; errorMsg = null }, label = { Text(tr(lang, "পূর্ণ নাম *", "Full name *")) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(value = phone, onValueChange = { phone = it; errorMsg = null }, label = { Text(tr(lang, "মোবাইল নম্বর *", "Phone number *")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(value = email, onValueChange = { email = it; errorMsg = null }, label = { Text(tr(lang, "ইমেইল (ঐচ্ছিক)", "Email (optional)")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(10.dp))
            DropdownPickerField(label = tr(lang, "রক্তের গ্রুপ *", "Blood group *"), selectedValue = bloodGroup, options = BloodGroup.entries.map { it.code }, onOptionSelected = { bloodGroup = it })
            Spacer(modifier = Modifier.height(10.dp))
            DropdownPickerField(label = tr(lang, "জেলা *", "District *"), selectedValue = district, options = BangladeshLocations.districts, onOptionSelected = { district = it; upazila = BangladeshLocations.upazilasFor(it).firstOrNull().orEmpty() })
            Spacer(modifier = Modifier.height(10.dp))
            DropdownPickerField(label = tr(lang, "উপজেলা *", "Upazila *"), selectedValue = upazila, options = BangladeshLocations.upazilasFor(district), onOptionSelected = { upazila = it })
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(tr(lang, "ঠিকানা বা এলাকা", "Address / Area")) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(value = dateOfBirth, onValueChange = { dateOfBirth = it }, label = { Text(tr(lang, "জন্ম তারিখ (ঐচ্ছিক)", "Date of birth (optional)")) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())

            if (errorMsg != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    when {
                        fullName.trim().length < 2 -> errorMsg = tr(lang, "সঠিক নাম লিখুন", "Enter your full name")
                        !isValidPhone(phone) -> errorMsg = tr(lang, "সঠিক মোবাইল নম্বর দিন", "Enter a valid phone number")
                        !isValidEmailOrBlank(email) -> errorMsg = tr(lang, "সঠিক ইমেইল দিন", "Enter a valid email")
                        else -> onSaveProfile(
                            UserEntity(
                                uid = uid,
                                fullName = fullName.trim(),
                                phone = phone.trim(),
                                email = email.trim(),
                                bloodGroup = bloodGroup,
                                district = district,
                                upazila = upazila,
                                address = address.trim(),
                                dateOfBirth = dateOfBirth.trim()
                            )
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("complete_profile_submit")
            ) {
                Text(tr(lang, "প্রোফাইল সংরক্ষণ করুন", "Save Profile"), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                Text(tr(lang, "অন্য অ্যাকাউন্ট ব্যবহার করুন", "Switch Google Account"))
            }
        }
    }
}
