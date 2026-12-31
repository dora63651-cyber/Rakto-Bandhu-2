package com.example.domain

/**
 * Central security constants for RaktBondhu.
 *
 * CRITICAL: SUPER_ADMIN_UID must never be changed or replaced.
 * Backend enforcement lives in /firestore.rules when Firebase is enabled.
 */
object SecurityConfig {
    const val SUPER_ADMIN_UID = "Bg1roNmoIRYTHGpHBdPHCpWu8Ao1"

    fun isSuperAdmin(uid: String?): Boolean = uid == SUPER_ADMIN_UID

    fun isAdminOrAbove(role: UserRole, uid: String?): Boolean =
        isSuperAdmin(uid) || role == UserRole.ADMIN || role == UserRole.SUPER_ADMIN
}
