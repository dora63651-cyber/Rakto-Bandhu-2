package com.example.data

import androidx.annotation.Keep
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

@Keep
data class UserEntity(
    val uid: String = "",
    val fullName: String = "",
    val photoUri: String = "",
    val phone: String = "",
    val email: String = "",
    val bloodGroup: String = "O+",
    val district: String = "",
    val upazila: String = "",
    val address: String = "",
    val dateOfBirth: String = "",
    val availability: String = "AVAILABLE",
    val role: String = "USER",
    val isSuspended: Boolean = false,
    val shareContactConsent: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Keep
data class BloodDonorEntity(
    val id: String = newId(),
    val userId: String = "",
    val name: String = "",
    val bloodGroup: String = "O+",
    val phone: String = "",
    val district: String = "",
    val upazila: String = "",
    val address: String = "",
    val lastDonationDate: String = "",
    val shareLastDonation: Boolean = true,
    val contactConsent: Boolean = false,
    val availability: String = "AVAILABLE",
    val isApproved: Boolean = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Keep
data class BloodRequestEntity(
    val id: String = newId(),
    val requesterId: String = "",
    val requesterName: String = "",
    val patientName: String = "",
    val bloodGroup: String = "O+",
    val hospitalName: String = "",
    val hospitalAddress: String = "",
    val district: String = "",
    val upazila: String = "",
    val unitsNeeded: Int = 1,
    val unitsFulfilled: Int = 0,
    val requiredDateTime: String = "",
    val contactNumber: String = "",
    val emergencyPriority: String = "NORMAL",
    val details: String = "",
    val status: String = "PENDING",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Keep
data class DonorResponseEntity(
    val id: String = newId(),
    val requestId: String = "",
    val donorUserId: String = "",
    val donorName: String = "",
    val donorBloodGroup: String = "O+",
    val donorPhone: String = "",
    val contactShared: Boolean = false,
    val responseStatus: String = "ACCEPTED",
    val note: String = "",
    val respondedAt: Long = 0L,
    val verifiedAt: Long = 0L
)

@Keep
data class DonationHistoryEntity(
    val id: String = newId(),
    val donorUserId: String = "",
    val donorName: String = "",
    val requestId: String = "",
    val bloodGroup: String = "O+",
    val hospitalOrLocation: String = "",
    val donationDate: String = "",
    val isVerified: Boolean = false,
    val verifiedByUid: String = "",
    val createdAt: Long = 0L
)

@Keep
data class VolunteerEntity(
    val id: String = newId(),
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val district: String = "",
    val upazila: String = "",
    val skills: String = "",
    val interests: String = "",
    val availability: String = "AVAILABLE",
    val status: String = "PENDING",
    val assignedActivities: String = "",
    val participationCount: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Keep
data class ActivityEntity(
    val id: String = newId(),
    val title: String = "",
    val category: String = "BLOOD_CAMPAIGN",
    val description: String = "",
    val imageUri: String = "",
    val location: String = "",
    val dateTime: String = "",
    val organizer: String = "",
    val status: String = "UPCOMING",
    val participantCount: Int = 0,
    val createdByUid: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Keep
data class ActivityRegistrationEntity(
    val id: String = newId(),
    val activityId: String = "",
    val userId: String = "",
    val userName: String = "",
    val registeredAt: Long = 0L
)

@Keep
data class EventEntity(
    val id: String = newId(),
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val dateTime: String = "",
    val organizer: String = "",
    val status: String = "UPCOMING",
    val participantCount: Int = 0,
    val createdByUid: String = "",
    val createdAt: Long = 0L
)

@Keep
data class EventRegistrationEntity(
    val id: String = newId(),
    val eventId: String = "",
    val userId: String = "",
    val userName: String = "",
    val registeredAt: Long = 0L
)

@Keep
data class NoticeEntity(
    val id: String = newId(),
    val title: String = "",
    val body: String = "",
    val category: String = "GENERAL",
    val isImportant: Boolean = false,
    val authorUid: String = "",
    val authorName: String = "",
    val createdAt: Long = 0L
)

@Keep
data class ContributionEntity(
    val id: String = newId(),
    val contributorUserId: String = "",
    val contributorName: String = "",
    val hideNamePublicly: Boolean = false,
    val amountBdt: Double = 0.0,
    val purpose: String = "",
    val paymentReference: String = "",
    val verificationStatus: String = "PENDING",
    val verifiedByUid: String = "",
    val createdAt: Long = 0L
)

@Keep
data class NotificationEntity(
    val id: String = newId(),
    val recipientUid: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "NOTICE",
    val relatedId: String = "",
    val isRead: Boolean = false,
    val createdAt: Long = 0L
)

@Keep
data class MessageEntity(
    val id: String = newId(),
    val requestId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val isAnnouncement: Boolean = false,
    val createdAt: Long = 0L
)

@Keep
data class AdminLogEntity(
    val id: String = newId(),
    val actorUid: String = "",
    val actorName: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    val createdAt: Long = 0L
)

@Keep
data class AppSettingEntity(
    val key: String = "",
    val value: String = "",
    val updatedByUid: String = "",
    val updatedAt: Long = 0L
)
