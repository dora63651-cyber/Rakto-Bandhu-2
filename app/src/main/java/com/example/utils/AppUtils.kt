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
