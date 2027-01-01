package com.example.utils

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.util.Patterns
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun formatDateTime(millis: Long): String {
    if (millis <= 0L) return "—"
    return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(millis))
}

fun formatDateOnly(millis: Long): String {
    if (millis <= 0L) return "—"
    return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(millis))
}

fun isValidPhone(phone: String): Boolean {
    val digits = phone.filter { it.isDigit() }
    return digits.length in 10..15
}

fun isValidEmailOrBlank(email: String): Boolean =
    email.isBlank() || Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()

fun openDialer(context: Context, phone: String): Boolean {
    val sanitized = phone.filter { it.isDigit() || it == '+' }
    if (sanitized.isBlank()) return false
    return runCatching {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

fun openSms(context: Context, phone: String, message: String = ""): Boolean {
    val sanitized = phone.filter { it.isDigit() || it == '+' }
    if (sanitized.isBlank()) return false
    return runCatching {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$sanitized")).apply {
            if (message.isNotBlank()) putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

fun maskPhone(phone: String): String {
    val clean = phone.trim()
    if (clean.length < 6) return "••••••"
    return "${clean.take(3)}••••${clean.takeLast(3)}"
}

/**
 * Short branded display ID derived deterministically from the real Firebase UID.
 * Format: RB-XXXXXX (e.g., RB-RLPIKL). The underlying Firebase UID remains
 * untouched for authentication and Firestore security rules.
 */
fun formatBrandUserId(uid: String): String {
    val clean = uid.filter { it.isLetterOrDigit() }.uppercase(Locale.US)
    if (clean.isEmpty()) return "RB-000000"
    return "RB-${clean.take(6).padEnd(6, '0')}"
}

/**
 * Normalizes a Bangladesh mobile number (e.g., 017XXXXXXXX or +88017XXXXXXXX)
 * into strict E.164 format (+8801XXXXXXXXX) required by Firebase Phone Auth.
 * Returns null if the number does not look valid.
 */
fun normalizePhoneToE164(raw: String): String? {
    val trimmed = raw.trim().replace(" ", "").replace("-", "")
    if (trimmed.startsWith("+")) {
        val digits = trimmed.drop(1).filter { it.isDigit() }
        return if (digits.length in 10..15) "+$digits" else null
    }
    val digits = trimmed.filter { it.isDigit() }
    return when {
        digits.length == 11 && digits.startsWith("01") -> "+88$digits"
        digits.length == 13 && digits.startsWith("8801") -> "+$digits"
        digits.length == 10 && digits.startsWith("1") -> "+880$digits"
        digits.length in 10..15 -> "+$digits"
        else -> null
    }
}

fun openUrl(context: Context, url: String): Boolean {
    val trimmed = url.trim()
    if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) return false
    return runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

/**
 * Returns the uppercase colon-separated SHA-1 fingerprint of the currently installed APK
 * signing certificate (public metadata). Useful for diagnosing Firebase OAuth / Google Sign-In
 * fingerprint mismatches on physical devices.
 */
@Suppress("DEPRECATION")
fun getAppSigningSha1(context: Context): String? {
    return runCatching {
        val pm = context.packageManager
        val certBytes = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(
                context.packageName,
                android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
            )
            val signingInfo = info.signingInfo ?: return null
            val sigs = if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            }
            sigs.firstOrNull()?.toByteArray()
        } else {
            val info = pm.getPackageInfo(
                context.packageName,
                android.content.pm.PackageManager.GET_SIGNATURES
            )
            info.signatures?.firstOrNull()?.toByteArray()
        } ?: return null

        val digest = java.security.MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString(":") { "%02X".format(it) }
    }.getOrNull()
}

