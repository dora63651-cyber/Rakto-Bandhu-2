package com.example.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

private fun DocumentSnapshot.tsMillis(field: String): Long =
    getTimestamp(field, ESTIMATE)?.toDate()?.time ?: 0L

private fun DocumentSnapshot.intVal(field: String, default: Int = 0): Int =
    (get(field) as? Number)?.toInt() ?: default

private fun DocumentSnapshot.doubleVal(field: String, default: Double = 0.0): Double =
    (get(field) as? Number)?.toDouble() ?: default

private fun DocumentSnapshot.boolVal(field: String, default: Boolean = false): Boolean =
    getBoolean(field) ?: default

private fun DocumentSnapshot.strVal(field: String, default: String = ""): String =
    getString(field) ?: default

fun DocumentSnapshot.toUserEntity(): UserEntity = UserEntity(
    uid = id,
    fullName = strVal("fullName"),
    photoUri = strVal("photoUri"),
    phone = strVal("phone"),
    email = strVal("email"),
    bloodGroup = strVal("bloodGroup", "O+"),
    district = strVal("district"),
    upazila = strVal("upazila"),
    address = strVal("address"),
    dateOfBirth = strVal("dateOfBirth"),
    availability = strVal("availability", "AVAILABLE"),
    role = strVal("role", "USER"),
    isSuspended = boolVal("isSuspended"),
    shareContactConsent = boolVal("shareContactConsent"),
    createdAt = tsMillis("createdAt"),
    updatedAt = tsMillis("updatedAt")
)

fun DocumentSnapshot.toDonorEntity(): BloodDonorEntity = BloodDonorEntity(
    id = id,
    userId = strVal("userId"),
    name = strVal("name"),
    bloodGroup = strVal("bloodGroup", "O+"),
    phone = strVal("phone"),
    district = strVal("district"),
    upazila = strVal("upazila"),
    address = strVal("address"),
    lastDonationDate = strVal("lastDonationDate"),
    shareLastDonation = boolVal("shareLastDonation", true),
    contactConsent = boolVal("contactConsent"),
    availability = strVal("availability", "AVAILABLE"),
    isApproved = boolVal("isApproved", true),
    createdAt = tsMillis("createdAt"),
    updatedAt = tsMillis("updatedAt")
)

fun DocumentSnapshot.toBloodRequestEntity(): BloodRequestEntity = BloodRequestEntity(
    id = id,
    requesterId = strVal("requesterId"),
    requesterName = strVal("requesterName"),
    patientName = strVal("patientName"),
    bloodGroup = strVal("bloodGroup", "O+"),
    hospitalName = strVal("hospitalName"),
    hospitalAddress = strVal("hospitalAddress"),
    district = strVal("district"),
    upazila = strVal("upazila"),
    unitsNeeded = intVal("unitsNeeded", 1),
    unitsFulfilled = intVal("unitsFulfilled", 0),
    requiredDateTime = strVal("requiredDateTime"),
    contactNumber = strVal("contactNumber"),
    emergencyPriority = strVal("emergencyPriority", "NORMAL"),
    details = strVal("details"),
    status = strVal("status", "PENDING"),
    createdAt = tsMillis("createdAt"),
    updatedAt = tsMillis("updatedAt")
)

fun DocumentSnapshot.toDonorResponseEntity(): DonorResponseEntity = DonorResponseEntity(
    id = id,
    requestId = strVal("requestId"),
    donorUserId = strVal("donorUserId"),
    donorName = strVal("donorName"),
    donorBloodGroup = strVal("donorBloodGroup", "O+"),
    donorPhone = strVal("donorPhone"),
    contactShared = boolVal("contactShared"),
    responseStatus = strVal("responseStatus", "ACCEPTED"),
    note = strVal("note"),
    respondedAt = tsMillis("respondedAt"),
    verifiedAt = tsMillis("verifiedAt")
)

fun DocumentSnapshot.toDonationHistoryEntity(): DonationHistoryEntity = DonationHistoryEntity(
    id = id,
    donorUserId = strVal("donorUserId"),
    donorName = strVal("donorName"),
    requestId = strVal("requestId"),
    bloodGroup = strVal("bloodGroup", "O+"),
    hospitalOrLocation = strVal("hospitalOrLocation"),
    donationDate = strVal("donationDate"),
    isVerified = boolVal("isVerified"),
    verifiedByUid = strVal("verifiedByUid"),
    createdAt = tsMillis("createdAt")
)

fun DocumentSnapshot.toVolunteerEntity(): VolunteerEntity = VolunteerEntity(
    id = id,
    userId = strVal("userId"),
    fullName = strVal("fullName"),
    phone = strVal("phone"),
    district = strVal("district"),
    upazila = strVal("upazila"),
    skills = strVal("skills"),
    interests = strVal("interests"),
    availability = strVal("availability", "AVAILABLE"),
    status = strVal("status", "PENDING"),
    assignedActivities = strVal("assignedActivities"),
    participationCount = intVal("participationCount"),
    createdAt = tsMillis("createdAt"),
    updatedAt = tsMillis("updatedAt")
)

fun DocumentSnapshot.toActivityEntity(): ActivityEntity = ActivityEntity(
    id = id,
    title = strVal("title"),
    category = strVal("category", "BLOOD_CAMPAIGN"),
    description = strVal("description"),
    imageUri = strVal("imageUri"),
    location = strVal("location"),
    dateTime = strVal("dateTime"),
    organizer = strVal("organizer"),
    status = strVal("status", "UPCOMING"),
    participantCount = intVal("participantCount"),
    createdByUid = strVal("createdByUid"),
    createdAt = tsMillis("createdAt"),
    updatedAt = tsMillis("updatedAt")
)

fun DocumentSnapshot.toActivityRegEntity(): ActivityRegistrationEntity = ActivityRegistrationEntity(
    id = id,
    activityId = strVal("activityId"),
    userId = strVal("userId"),
    userName = strVal("userName"),
    registeredAt = tsMillis("registeredAt")
)

fun DocumentSnapshot.toEventEntity(): EventEntity = EventEntity(
    id = id,
    title = strVal("title"),
    description = strVal("description"),
    location = strVal("location"),
    dateTime = strVal("dateTime"),
    organizer = strVal("organizer"),
    status = strVal("status", "UPCOMING"),
    participantCount = intVal("participantCount"),
    createdByUid = strVal("createdByUid"),
    createdAt = tsMillis("createdAt")
)

fun DocumentSnapshot.toEventRegEntity(): EventRegistrationEntity = EventRegistrationEntity(
    id = id,
    eventId = strVal("eventId"),
    userId = strVal("userId"),
    userName = strVal("userName"),
    registeredAt = tsMillis("registeredAt")
)

fun DocumentSnapshot.toNoticeEntity(): NoticeEntity = NoticeEntity(
    id = id,
    title = strVal("title"),
    body = strVal("body"),
    category = strVal("category", "GENERAL"),
    isImportant = boolVal("isImportant"),
    authorUid = strVal("authorUid"),
    authorName = strVal("authorName"),
    createdAt = tsMillis("createdAt")
)

fun DocumentSnapshot.toContributionEntity(): ContributionEntity = ContributionEntity(
    id = id,
    contributorUserId = strVal("contributorUserId"),
    contributorName = strVal("contributorName"),
    hideNamePublicly = boolVal("hideNamePublicly"),
    amountBdt = doubleVal("amountBdt"),
    purpose = strVal("purpose"),
    paymentReference = strVal("paymentReference"),
    verificationStatus = strVal("verificationStatus", "PENDING"),
    verifiedByUid = strVal("verifiedByUid"),
    createdAt = tsMillis("createdAt")
)

fun DocumentSnapshot.toNotificationEntity(): NotificationEntity = NotificationEntity(
    id = id,
    recipientUid = strVal("recipientUid"),
    title = strVal("title"),
    message = strVal("message"),
    type = strVal("type", "NOTICE"),
    relatedId = strVal("relatedId"),
    isRead = boolVal("isRead"),
    createdAt = tsMillis("createdAt")
)

fun DocumentSnapshot.toMessageEntity(): MessageEntity = MessageEntity(
    id = id,
    requestId = strVal("requestId"),
    senderUid = strVal("senderUid"),
    senderName = strVal("senderName"),
    text = strVal("text"),
    isAnnouncement = boolVal("isAnnouncement"),
    createdAt = tsMillis("createdAt")
)

fun DocumentSnapshot.toAdminLogEntity(): AdminLogEntity = AdminLogEntity(
    id = id,
    actorUid = strVal("actorUid"),
    actorName = strVal("actorName"),
    action = strVal("action"),
    targetType = strVal("targetType"),
    targetId = strVal("targetId"),
    details = strVal("details"),
    createdAt = tsMillis("createdAt")
)

fun DocumentSnapshot.toAppSettingEntity(): AppSettingEntity = AppSettingEntity(
    key = id,
    value = strVal("value"),
    updatedByUid = strVal("updatedByUid"),
    updatedAt = tsMillis("updatedAt")
)
