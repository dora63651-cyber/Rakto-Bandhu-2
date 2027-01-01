package com.example.domain

/**
 * Central security constants for Rakto Bandhu.
 *
 * CRITICAL: SUPER_ADMIN_UID must never be changed or replaced.
 * Backend enforcement lives in /firestore.rules when Firebase is enabled.
 */
object SecurityConfig {
    const val SUPER_ADMIN_UID = "Bg1roNmoIRYTHGpHBdPHCpWu8Ao1"

    // App setting keys that Admins (as well as Super Admin) may manage
    const val KEY_DONATION_BKASH_NUMBER = "donation_bkash_number"
    const val KEY_DONATION_BKASH_TYPE = "donation_bkash_type"
    const val KEY_DONATION_NAGAD_NUMBER = "donation_nagad_number"
    const val KEY_DONATION_NAGAD_TYPE = "donation_nagad_type"
    const val KEY_DONATION_ROCKET_NUMBER = "donation_rocket_number"
    const val KEY_DONATION_NOTE = "donation_note"

    // App update keys (managed by Super Admin)
    const val KEY_LATEST_VERSION_CODE = "latest_version_code"
    const val KEY_UPDATE_URL = "update_url"
    const val KEY_UPDATE_MESSAGE = "update_message"

    val ADMIN_EDITABLE_SETTING_KEYS = setOf(
        KEY_DONATION_BKASH_NUMBER,
        KEY_DONATION_BKASH_TYPE,
        KEY_DONATION_NAGAD_NUMBER,
        KEY_DONATION_NAGAD_TYPE,
        KEY_DONATION_ROCKET_NUMBER,
        KEY_DONATION_NOTE
    )

    fun isSuperAdmin(uid: String?): Boolean = uid == SUPER_ADMIN_UID

    fun isAdminOrAbove(role: UserRole, uid: String?): Boolean =
        isSuperAdmin(uid) || role == UserRole.ADMIN || role == UserRole.SUPER_ADMIN
}
