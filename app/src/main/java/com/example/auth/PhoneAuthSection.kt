package com.example.auth

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.LocalAppLanguage
import com.example.domain.tr
import com.example.utils.findActivity
import com.example.utils.normalizePhoneToE164
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

/**
 * Firebase Phone Number OTP sign-in section.
 * Requires Phone Sign-In provider to be enabled in Firebase Console:
 * Authentication -> Sign-in method -> Phone -> Enable.
 */
@Composable
fun PhoneAuthSection(
    isBusy: Boolean,
    onBusyChange: (Boolean) -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String?) -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var phoneInput by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendSeconds by remember { mutableIntStateOf(0) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(resendSeconds) {
        if (resendSeconds > 0) {
            delay(1000L)
            resendSeconds -= 1
        }
    }

    fun signInWithPhoneCredential(credential: PhoneAuthCredential) {
        onBusyChange(true)
        onAuthError(null)
        scope.launch {
            try {
                Firebase.auth.signInWithCredential(credential).await()
                onBusyChange(false)
                onAuthSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("PhoneAuth", "Credential sign-in failed", e)
                onBusyChange(false)
                onAuthError(
                    tr(
                        lang,
                        "OTP কোডটি সঠিক নয় অথবা মেয়াদ শেষ হয়েছে। আবার চেষ্টা করুন।",
                        e.localizedMessage ?: "Invalid or expired OTP code."
                    )
                )
            }
        }
    }

    fun startPhoneVerification(isResend: Boolean) {
        val activity = context.findActivity()
        if (activity == null) {
            onAuthError(tr(lang, "যাচাইকরণ শুরু করা যায়নি।", "Activity context unavailable."))
            return
        }
        val e164 = normalizePhoneToE164(phoneInput)
        if (e164 == null) {
            onAuthError(
                tr(
                    lang,
                    "সঠিক মোবাইল নম্বর দিন (যেমন: 017XXXXXXXX)",
                    "Enter a valid mobile number (e.g., 017XXXXXXXX)"
                )
            )
            return
        }

        onAuthError(null)
        infoMessage = null
        onBusyChange(true)

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                Log.i("PhoneAuth", "Phone verification auto-completed")
                signInWithPhoneCredential(credential)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                val errorCode = (e as? FirebaseAuthException)?.errorCode.orEmpty()
                val msg = e.localizedMessage.orEmpty()
                Log.e("PhoneAuth", "Phone verification failed [$errorCode]: $msg", e)
                onBusyChange(false)
                val friendlyError = when {
                    errorCode == "ERROR_BILLING_NOT_ENABLED" ||
                        msg.contains("BILLING", ignoreCase = true) -> {
                        tr(
                            lang,
                            "Firebase Spark (ফ্রি) প্ল্যানে রিয়েল SMS OTP পাঠানো যায় না। Blaze প্ল্যান চালু করুন অথবা পরীক্ষার জন্য Firebase Console > Authentication > Phone > 'Phone numbers for testing' ব্যবহার করুন।",
                            "Real SMS OTP requires Firebase Blaze plan. For free testing, add a test number under Authentication > Sign-in method > Phone > Phone numbers for testing."
                        )
                    }
                    errorCode == "ERROR_OPERATION_NOT_ALLOWED" ||
                        msg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ||
                        msg.contains("operation is not allowed", ignoreCase = true) -> {
                        tr(
                            lang,
                            "Firebase এই নম্বর/অপশনে OTP ব্লক করেছে ($errorCode)। চেক করুন:\n১) Authentication > Settings > SMS region policy-তে Bangladesh (+880) Allow করুন।\n২) ফ্রি Spark প্ল্যানে আসল SMS যায় না — পরীক্ষার জন্য 'Phone numbers for testing'-এ নম্বর যোগ করুন অথবা Blaze প্ল্যান চালু করুন।",
                            "Firebase blocked OTP ($errorCode). Check: (1) Allow Bangladesh (+880) in Authentication > Settings > SMS region policy. (2) Real SMS requires Blaze plan — or use 'Phone numbers for testing' on Spark."
                        )
                    }
                    errorCode == "ERROR_APP_NOT_AUTHORIZED" ||
                        errorCode == "ERROR_CAPTCHA_CHECK_FAILED" ||
                        msg.contains("not authorized", ignoreCase = true) -> {
                        tr(
                            lang,
                            "এই APK-এর SHA-1/SHA-256 Firebase Console-এ যোগ করা হয়নি ($errorCode)। Project settings > Your apps > com.mhstudio.raktobandhu-তে SHA-1 ও SHA-256 যোগ করুন।",
                            "APK fingerprint (SHA-1/SHA-256) is not registered in Firebase Console ($errorCode)."
                        )
                    }
                    errorCode == "ERROR_TOO_MANY_REQUESTS" ||
                        errorCode == "ERROR_QUOTA_EXCEEDED" -> {
                        tr(
                            lang,
                            "অনেকবার OTP চাওয়া হয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন।",
                            "Too many OTP requests. Please try again later."
                        )
                    }
                    else -> {
                        tr(
                            lang,
                            "OTP পাঠানো যায়নি${if (errorCode.isNotBlank()) " ($errorCode)" else ""}: $msg",
                            "Could not send OTP${if (errorCode.isNotBlank()) " ($errorCode)" else ""}: $msg"
                        )
                    }
                }
                onAuthError(friendlyError)
            }

            override fun onCodeSent(
                id: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                verificationId = id
                resendToken = token
                resendSeconds = 60
                onBusyChange(false)
                infoMessage = tr(
                    lang,
                    "$e164 নম্বরে ৬ সংখ্যার OTP পাঠানো হয়েছে।",
                    "A 6-digit OTP was sent to $e164."
                )
            }
        }

        val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(e164)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)

        if (isResend && resendToken != null) {
            builder.setForceResendingToken(resendToken!!)
        }

        runCatching { PhoneAuthProvider.verifyPhoneNumber(builder.build()) }
            .onFailure { err ->
                onBusyChange(false)
                onAuthError(
                    tr(
                        lang,
                        "OTP পাঠাতে সমস্যা হয়েছে: ${err.localizedMessage}",
                        "Failed to start phone verification: ${err.localizedMessage}"
                    )
                )
            }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = phoneInput,
            onValueChange = {
                phoneInput = it
                onAuthError(null)
            },
            label = { Text(tr(lang, "মোবাইল নম্বর (যেমন 017XXXXXXXX)", "Mobile number (e.g. 017XXXXXXXX)")) },
            leadingIcon = { Icon(Icons.Outlined.PhoneAndroid, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            enabled = !isBusy && verificationId == null,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("phone_auth_number_input")
        )

        if (verificationId == null) {
            OutlinedButton(
                onClick = { startPhoneVerification(isResend = false) },
                enabled = !isBusy && phoneInput.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("send_otp_button")
            ) {
                Icon(Icons.Outlined.Sms, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    tr(lang, "OTP পাঠান", "Send OTP"),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        } else {
            OutlinedTextField(
                value = otpInput,
                onValueChange = {
                    otpInput = it.filter { c -> c.isDigit() }.take(6)
                    onAuthError(null)
                },
                label = { Text(tr(lang, "৬ সংখ্যার OTP কোড", "6-digit OTP code")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("phone_auth_otp_input")
            )

            if (infoMessage != null) {
                Text(
                    text = infoMessage!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Button(
                onClick = {
                    val id = verificationId
                    if (id != null && otpInput.length == 6) {
                        val cred = PhoneAuthProvider.getCredential(id, otpInput)
                        signInWithPhoneCredential(cred)
                    } else {
                        onAuthError(tr(lang, "৬ সংখ্যার OTP লিখুন", "Enter the 6-digit OTP"))
                    }
                },
                enabled = !isBusy && otpInput.length == 6,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("verify_otp_button")
            ) {
                Text(
                    tr(lang, "যাচাই ও সাইন ইন করুন", "Verify & Sign In"),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = {
                        verificationId = null
                        otpInput = ""
                        infoMessage = null
                    },
                    enabled = !isBusy
                ) {
                    Text(tr(lang, "নম্বর বদলান", "Change number"))
                }
                TextButton(
                    onClick = { startPhoneVerification(isResend = true) },
                    enabled = !isBusy && resendSeconds == 0
                ) {
                    Text(
                        if (resendSeconds > 0) {
                            tr(lang, "আবার পাঠান (${resendSeconds}s)", "Resend (${resendSeconds}s)")
                        } else {
                            tr(lang, "পুনরায় OTP পাঠান", "Resend OTP")
                        }
                    )
                }
            }
        }
    }
}
