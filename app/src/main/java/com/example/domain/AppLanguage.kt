package com.example.domain

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val label: String) {
    BANGLA("bn", "বাংলা"),
    ENGLISH("en", "English");

    val isBangla: Boolean get() = this == BANGLA
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.BANGLA }

/**
 * Lightweight bilingual helper: always defaults to Bangla (bn) with instant English switch.
 */
fun tr(lang: AppLanguage, bn: String, en: String): String =
    if (lang == AppLanguage.BANGLA) bn else en
