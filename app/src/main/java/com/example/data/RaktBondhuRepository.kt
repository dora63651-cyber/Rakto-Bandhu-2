package com.example.data

import com.example.domain.SecurityConfig
import com.example.domain.UserRole
import com.example.utils.formatDateOnly
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class RaktBondhuRepository(
    private val db: FirebaseFirestore,
    val prefs: PreferencesRepository
) {
    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Query.observeMapped(
        path: String,
        mapper: (DocumentSnapshot) -> T
    ): Flow<List<T>> = snapshots()
        .map { snap -> snap.documents.map(mapper) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
            throw error
        }

    // Current user doc (always allowed for owner)
    fun observeUser(uid: String): Flow<UserEntity?> {
        if (uid.isBlank()) return flowOf(null)
        val path = "users/$uid"
        return db.collection("users").document(uid).snapshots()
            .map { snap -> if (snap.exists()) snap.toUserEntity() else null }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                throw error
            }
    }

    // Admin-only full user list (non-admins receive empty flow to match allow list: if isAdmin())
    fun observeUsers(isAdmin: Boolean): Flow<List<UserEntity>> =
        if (!isAdmin) flowOf(emptyList())
        else db.collection("users").observeMapped("users") { it.toUserEntity() }

    fun observeDonors(): Flow<List<BloodDonorEntity>> =
        db.collection("blood_donors").observeMapped("blood_donors") { it.toDonorEntity() }

    fun observeRequests(): Flow<List<BloodRequestEntity>> =
        db.collection("blood_requests")
            .observeMapped("blood_requests") { it.toBloodRequestEntity() }
            .map { list ->
                list.sortedWith(
                    compareBy<BloodRequestEntity> {
                        when (it.emergencyPriority) {
                            "CRITICAL" -> 0
                            "HIGH" -> 1
                            else -> 2
                        }
                    }.thenByDescending { it.createdAt }
                )
            }

    fun observeRequest(id: String): Flow<BloodRequestEntity?> {
        if (id.isBlank()) return flowOf(null)
        val path = "blood_requests/$id"
        return db.collection("blood_requests").document(id).snapshots()
            .map { snap -> if (snap.exists()) snap.toBloodRequestEntity() else null }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                throw error
            }
    }

    fun observeResponsesForRequest(requestId: String): Flow<List<DonorResponseEntity>> {
        if (requestId.isBlank()) return flowOf(emptyList())
        return db.collection("blood_requests").document(requestId)
            .collection("responses")
            .observeMapped("blood_requests/$requestId/responses") { it.toDonorResponseEntity() }
    }

    fun observeDonationHistory(uid: String, isAdmin: Boolean): Flow<List<DonationHistoryEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val query = if (isAdmin) db.collection("donation_history")
        else db.collection("donation_history").whereEqualTo("donorUserId", uid)
        return query.observeMapped("donation_history") { it.toDonationHistoryEntity() }
            .map { it.sortedByDescending { h -> h.createdAt } }
    }

    fun observeVolunteers(uid: String, isAdmin: Boolean): Flow<List<VolunteerEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val query = if (isAdmin) db.collection("volunteers")
        else db.collection("volunteers").whereEqualTo("userId", uid)
        return query.observeMapped("volunteers") { it.toVolunteerEntity() }
            .map { it.sortedByDescending { v -> v.createdAt } }
    }

    fun observeActivities(): Flow<List<ActivityEntity>> =
        db.collection("activities")
            .observeMapped("activities") { it.toActivityEntity() }
            .map { it.sortedByDescending { a -> a.createdAt } }

    fun observeActivityRegistrations(uid: String): Flow<List<ActivityRegistrationEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        return db.collection("activity_registrations")
            .whereEqualTo("userId", uid)
            .observeMapped("activity_registrations") { it.toActivityRegEntity() }
    }

    fun observeEvents(): Flow<List<EventEntity>> =
        db.collection("events")
            .observeMapped("events") { it.toEventEntity() }
            .map { it.sortedByDescending { e -> e.createdAt } }

    fun observeEventRegistrations(uid: String): Flow<List<EventRegistrationEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        return db.collection("event_registrations")
            .whereEqualTo("userId", uid)
            .observeMapped("event_registrations") { it.toEventRegEntity() }
    }

    fun observeNotices(): Flow<List<NoticeEntity>> =
        db.collection("notices")
            .observeMapped("notices") { it.toNoticeEntity() }
            .map { it.sortedWith(compareByDescending<NoticeEntity> { n -> n.isImportant }.thenByDescending { n -> n.createdAt }) }

    fun observeContributions(uid: String, isAdmin: Boolean): Flow<List<ContributionEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        return if (isAdmin) {
            db.collection("contributions")
                .observeMapped("contributions") { it.toContributionEntity() }
                .map { it.sortedByDescending { c -> c.createdAt } }
        } else {
            val verifiedFlow = db.collection("contributions")
                .whereEqualTo("verificationStatus", "VERIFIED")
                .observeMapped("contributions") { it.toContributionEntity() }
            val mineFlow = db.collection("contributions")
                .whereEqualTo("contributorUserId", uid)
                .observeMapped("contributions") { it.toContributionEntity() }
            combine(verifiedFlow, mineFlow) { verified, mine ->
                (verified + mine).distinctBy { it.id }.sortedByDescending { it.createdAt }
            }
        }
    }

    fun observeNotifications(uid: String, isAdmin: Boolean): Flow<List<NotificationEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val query = if (isAdmin) db.collection("notifications")
        else db.collection("notifications").whereIn("recipientUid", listOf("", uid))
        return query.observeMapped("notifications") { it.toNotificationEntity() }
            .map { it.sortedByDescending { n -> n.createdAt } }
    }

    fun observeMessages(requestId: String): Flow<List<MessageEntity>> {
        if (requestId.isBlank()) return flowOf(emptyList())
        return db.collection("messages")
            .whereEqualTo("requestId", requestId)
            .observeMapped("messages") { it.toMessageEntity() }
            .map { it.sortedBy { m -> m.createdAt } }
    }

    fun observeAdminLogs(isAdmin: Boolean): Flow<List<AdminLogEntity>> =
        if (!isAdmin) flowOf(emptyList())
        else db.collection("admin_logs")
            .observeMapped("admin_logs") { it.toAdminLogEntity() }
            .map { it.sortedByDescending { l -> l.createdAt } }

    fun observeAppSettings(): Flow<List<AppSettingEntity>> =
        db.collection("app_settings").observeMapped("app_settings") { it.toAppSettingEntity() }

    // --- MUTATIONS (all wrapped with CancellationException re-throw + structured error logging) ---

    suspend fun saveUserProfile(user: UserEntity): Result<UserEntity> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val activeUid = requireUserId()
            val docRef = db.collection("users").document(activeUid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val role = if (SecurityConfig.isSuperAdmin(activeUid)) UserRole.SUPER_ADMIN.name else UserRole.USER.name
                val payload = mapOf(
                    "fullName" to user.fullName.trim(),
                    "photoUri" to user.photoUri,
                    "phone" to user.phone.trim(),
                    "email" to user.email.trim(),
                    "bloodGroup" to user.bloodGroup,
                    "district" to user.district,
                    "upazila" to user.upazila,
                    "address" to user.address.trim(),
                    "dateOfBirth" to user.dateOfBirth.trim(),
                    "availability" to user.availability,
                    "role" to role,
                    "isSuspended" to false,
                    "shareContactConsent" to user.shareContactConsent,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(user.copy(uid = activeUid, role = role))
            } else {
                val updates = mapOf(
                    "fullName" to user.fullName.trim(),
                    "photoUri" to user.photoUri,
                    "phone" to user.phone.trim(),
                    "email" to user.email.trim(),
                    "bloodGroup" to user.bloodGroup,
                    "district" to user.district,
                    "upazila" to user.upazila,
                    "address" to user.address.trim(),
                    "dateOfBirth" to user.dateOfBirth.trim(),
                    "availability" to user.availability,
                    "shareContactConsent" to user.shareContactConsent,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
                Result.success(user.copy(uid = activeUid, role = snap.getString("role") ?: "USER"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun registerOrUpdateDonor(donor: BloodDonorEntity): Result<Unit> {
        val path = "blood_donors/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            // Use uid as deterministic document ID so each user owns one clean donor record
            val docRef = db.collection("blood_donors").document(uid)
            val snap = docRef.get().await()
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "name" to donor.name.trim(),
                "bloodGroup" to donor.bloodGroup,
                "phone" to if (donor.contactConsent) donor.phone.trim() else "",
                "district" to donor.district,
                "upazila" to donor.upazila,
                "address" to donor.address.trim(),
                "lastDonationDate" to if (donor.shareLastDonation) donor.lastDonationDate.trim() else "",
                "shareLastDonation" to donor.shareLastDonation,
                "contactConsent" to donor.contactConsent,
                "availability" to donor.availability,
                "isApproved" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDonor(actor: UserEntity, donorId: String): Result<Unit> {
        val path = "blood_donors/$donorId"
        return try {
            requireUserId()
            db.collection("blood_donors").document(donorId).delete().await()
            logAction(actor, "DELETE_DONOR", "blood_donors", donorId, "Removed donor record")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBloodRequest(actor: UserEntity, requestId: String): Result<Unit> {
        val path = "blood_requests/$requestId"
        return try {
            requireUserId()
            db.collection("blood_requests").document(requestId).delete().await()
            if (SecurityConfig.isAdminOrAbove(UserRole.fromNameSafe(actor.role), actor.uid)) {
                logAction(actor, "DELETE_BLOOD_REQUEST", "blood_requests", requestId, "Removed blood request")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createBloodRequest(request: BloodRequestEntity): Result<Unit> {
        val docRef = db.collection("blood_requests").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "requesterId" to uid,
                "requesterName" to request.requesterName.trim(),
                "patientName" to request.patientName.trim(),
                "bloodGroup" to request.bloodGroup,
                "hospitalName" to request.hospitalName.trim(),
                "hospitalAddress" to request.hospitalAddress.trim(),
                "district" to request.district,
                "upazila" to request.upazila,
                "unitsNeeded" to request.unitsNeeded,
                "unitsFulfilled" to 0,
                "requiredDateTime" to request.requiredDateTime.trim(),
                "contactNumber" to request.contactNumber.trim(),
                "emergencyPriority" to request.emergencyPriority,
                "details" to request.details.trim(),
                "status" to "SEARCHING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateRequestStatus(actor: UserEntity, requestId: String, status: String): Result<Unit> {
        val path = "blood_requests/$requestId"
        return try {
            requireUserId()
            db.collection("blood_requests").document(requestId).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            if (SecurityConfig.isAdminOrAbove(UserRole.fromNameSafe(actor.role), actor.uid)) {
                logAction(actor, "UPDATE_REQUEST_STATUS", "blood_requests", requestId, "Status -> $status")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondToRequest(response: DonorResponseEntity): Result<Unit> {
        val reqRef = db.collection("blood_requests").document(response.requestId)
        return try {
            val uid = requireUserId()
            val respRef = reqRef.collection("responses").document(uid)
            val today = formatDateOnly(System.currentTimeMillis())

            val respPayload = mapOf(
                "requestId" to response.requestId,
                "donorUserId" to uid,
                "donorName" to response.donorName,
                "donorBloodGroup" to response.donorBloodGroup,
                "donorPhone" to if (response.contactShared) response.donorPhone else "",
                "contactShared" to response.contactShared,
                "responseStatus" to response.responseStatus,
                "note" to response.note,
                "respondedAt" to FieldValue.serverTimestamp()
            )
            respRef.set(respPayload).await()

            val allResps = reqRef.collection("responses").get().await().documents
            val confirmed = allResps.count {
                val st = it.getString("responseStatus")
                st == "DONATION_CONFIRMED" || st == "VERIFIED"
            }
            val accepted = allResps.count { it.getString("responseStatus") == "ACCEPTED" }

            var reqBloodGroup = response.donorBloodGroup
            var reqHospital = ""

            db.runTransaction { tx ->
                val snap = tx.get(reqRef)
                if (!snap.exists()) return@runTransaction
                val needed = (snap.get("unitsNeeded") as? Number)?.toInt() ?: 1
                val currentStatus = snap.getString("status") ?: "PENDING"
                reqBloodGroup = snap.getString("bloodGroup") ?: response.donorBloodGroup
                reqHospital = snap.getString("hospitalName").orEmpty()

                val newStatus = when {
                    currentStatus == "CANCELLED" -> "CANCELLED"
                    confirmed >= needed -> "COMPLETED"
                    accepted > 0 || confirmed > 0 -> "DONOR_FOUND"
                    else -> "SEARCHING"
                }
                tx.update(
                    reqRef,
                    mapOf(
                        "unitsFulfilled" to confirmed,
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            if (response.responseStatus == "DONATION_CONFIRMED") {
                db.collection("donation_history").document("${response.requestId}_$uid").set(
                    mapOf(
                        "donorUserId" to uid,
                        "donorName" to response.donorName,
                        "requestId" to response.requestId,
                        "bloodGroup" to reqBloodGroup,
                        "hospitalOrLocation" to reqHospital,
                        "donationDate" to today,
                        "isVerified" to false,
                        "verifiedByUid" to "",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, reqRef.path)
            Result.failure(e)
        }
    }

    suspend fun verifyDonation(actor: UserEntity, historyId: String, verified: Boolean): Result<Unit> {
        val path = "donation_history/$historyId"
        return try {
            val uid = requireUserId()
            db.collection("donation_history").document(historyId).update(
                mapOf("isVerified" to verified, "verifiedByUid" to uid)
            ).await()
            logAction(actor, if (verified) "VERIFY_DONATION" else "UNVERIFY_DONATION", "donation_history", historyId, "verified=$verified")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(message: MessageEntity): Result<Unit> {
        val docRef = db.collection("messages").document()
        return try {
            val uid = requireUserId()
            docRef.set(
                mapOf(
                    "requestId" to message.requestId,
                    "senderUid" to uid,
                    "senderName" to message.senderName,
                    "text" to message.text.trim(),
                    "isAnnouncement" to message.isAnnouncement,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun registerVolunteer(volunteer: VolunteerEntity): Result<Unit> {
        val path = "volunteers/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("volunteers").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "fullName" to volunteer.fullName,
                        "phone" to volunteer.phone,
                        "district" to volunteer.district,
                        "upazila" to volunteer.upazila,
                        "skills" to volunteer.skills.trim(),
                        "interests" to volunteer.interests.trim(),
                        "availability" to volunteer.availability,
                        "status" to "PENDING",
                        "assignedActivities" to "",
                        "participationCount" to 0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "fullName" to volunteer.fullName,
                        "phone" to volunteer.phone,
                        "district" to volunteer.district,
                        "upazila" to volunteer.upazila,
                        "skills" to volunteer.skills.trim(),
                        "interests" to volunteer.interests.trim(),
                        "availability" to volunteer.availability,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVolunteerStatus(actor: UserEntity, volunteerId: String, status: String): Result<Unit> {
        val path = "volunteers/$volunteerId"
        return try {
            requireUserId()
            db.collection("volunteers").document(volunteerId).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            logAction(actor, "VOLUNTEER_STATUS", "volunteers", volunteerId, "Status -> $status")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun assignVolunteerActivity(actor: UserEntity, volunteerId: String, assignment: String): Result<Unit> {
        val path = "volunteers/$volunteerId"
        return try {
            requireUserId()
            db.collection("volunteers").document(volunteerId).update(
                mapOf("assignedActivities" to assignment, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            logAction(actor, "ASSIGN_VOLUNTEER", "volunteers", volunteerId, assignment)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveActivity(actor: UserEntity, activity: ActivityEntity): Result<Unit> {
        val docRef = db.collection("activities").document(activity.id.ifBlank { newId() })
        return try {
            val uid = requireUserId()
            docRef.set(
                mapOf(
                    "title" to activity.title.trim(),
                    "category" to activity.category,
                    "description" to activity.description.trim(),
                    "imageUri" to activity.imageUri,
                    "location" to activity.location.trim(),
                    "dateTime" to activity.dateTime.trim(),
                    "organizer" to activity.organizer.trim(),
                    "status" to activity.status,
                    "participantCount" to activity.participantCount,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAction(actor, "SAVE_ACTIVITY", "activities", docRef.id, activity.title)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteActivity(actor: UserEntity, activityId: String): Result<Unit> {
        val path = "activities/$activityId"
        return try {
            requireUserId()
            db.collection("activities").document(activityId).delete().await()
            logAction(actor, "DELETE_ACTIVITY", "activities", activityId, "Deleted activity")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun registerForActivity(activityId: String, user: UserEntity): Result<Boolean> {
        val regId = "${activityId}_${user.uid}"
        val regRef = db.collection("activity_registrations").document(regId)
        return try {
            val uid = requireUserId()
            val added = db.runTransaction { tx ->
                if (tx.get(regRef).exists()) false
                else {
                    tx.set(
                        regRef,
                        mapOf(
                            "activityId" to activityId,
                            "userId" to uid,
                            "userName" to user.fullName,
                            "registeredAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        db.collection("activities").document(activityId),
                        "participantCount", FieldValue.increment(1)
                    )
                    true
                }
            }.await()
            Result.success(added)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, regRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveEvent(actor: UserEntity, event: EventEntity): Result<Unit> {
        val docRef = db.collection("events").document(event.id.ifBlank { newId() })
        return try {
            val uid = requireUserId()
            docRef.set(
                mapOf(
                    "title" to event.title.trim(),
                    "description" to event.description.trim(),
                    "location" to event.location.trim(),
                    "dateTime" to event.dateTime.trim(),
                    "organizer" to event.organizer.trim(),
                    "status" to event.status,
                    "participantCount" to event.participantCount,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAction(actor, "SAVE_EVENT", "events", docRef.id, event.title)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteEvent(actor: UserEntity, eventId: String): Result<Unit> {
        val path = "events/$eventId"
        return try {
            requireUserId()
            db.collection("events").document(eventId).delete().await()
            logAction(actor, "DELETE_EVENT", "events", eventId, "Deleted event")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun registerForEvent(eventId: String, user: UserEntity): Result<Boolean> {
        val regId = "${eventId}_${user.uid}"
        val regRef = db.collection("event_registrations").document(regId)
        return try {
            val uid = requireUserId()
            val added = db.runTransaction { tx ->
                if (tx.get(regRef).exists()) false
                else {
                    tx.set(
                        regRef,
                        mapOf(
                            "eventId" to eventId,
                            "userId" to uid,
                            "userName" to user.fullName,
                            "registeredAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        db.collection("events").document(eventId),
                        "participantCount", FieldValue.increment(1)
                    )
                    true
                }
            }.await()
            Result.success(added)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, regRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveNotice(actor: UserEntity, notice: NoticeEntity): Result<Unit> {
        val docRef = db.collection("notices").document(notice.id.ifBlank { newId() })
        return try {
            val uid = requireUserId()
            docRef.set(
                mapOf(
                    "title" to notice.title.trim(),
                    "body" to notice.body.trim(),
                    "category" to notice.category,
                    "isImportant" to notice.isImportant,
                    "authorUid" to uid,
                    "authorName" to notice.authorName,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAction(actor, "PUBLISH_NOTICE", "notices", docRef.id, notice.title)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotice(actor: UserEntity, noticeId: String): Result<Unit> {
        val path = "notices/$noticeId"
        return try {
            requireUserId()
            db.collection("notices").document(noticeId).delete().await()
            logAction(actor, "DELETE_NOTICE", "notices", noticeId, "Deleted notice")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitContribution(contribution: ContributionEntity): Result<Unit> {
        val docRef = db.collection("contributions").document()
        return try {
            val uid = requireUserId()
            docRef.set(
                mapOf(
                    "contributorUserId" to uid,
                    "contributorName" to contribution.contributorName,
                    "hideNamePublicly" to contribution.hideNamePublicly,
                    "amountBdt" to contribution.amountBdt,
                    "purpose" to contribution.purpose.trim(),
                    "paymentReference" to contribution.paymentReference.trim(),
                    "verificationStatus" to "PENDING",
                    "verifiedByUid" to "",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateContributionStatus(actor: UserEntity, contributionId: String, status: String): Result<Unit> {
        val path = "contributions/$contributionId"
        return try {
            val uid = requireUserId()
            db.collection("contributions").document(contributionId).update(
                mapOf("verificationStatus" to status, "verifiedByUid" to uid)
            ).await()
            logAction(actor, "CONTRIBUTION_STATUS", "contributions", contributionId, "Status -> $status")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendAnnouncement(actor: UserEntity, title: String, message: String, emergency: Boolean): Result<Unit> {
        val docRef = db.collection("notifications").document()
        return try {
            requireUserId()
            docRef.set(
                mapOf(
                    "recipientUid" to "",
                    "title" to title.trim(),
                    "message" to message.trim(),
                    "type" to if (emergency) "EMERGENCY" else "NOTICE",
                    "relatedId" to "",
                    "isRead" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAction(actor, "ANNOUNCEMENT", "notifications", docRef.id, title)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(id: String): Result<Unit> = try {
        requireUserId()
        db.collection("notifications").document(id).update("isRead", true).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "notifications/$id")
        Result.failure(e)
    }

    suspend fun markAllNotificationsRead(ids: List<String>): Result<Unit> = try {
        requireUserId()
        if (ids.isEmpty()) return Result.success(Unit)
        val batch = db.batch()
        ids.forEach { id -> batch.update(db.collection("notifications").document(id), "isRead", true) }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "notifications")
        Result.failure(e)
    }

    suspend fun setUserRoleBySuperAdmin(actor: UserEntity, targetUid: String, newRole: UserRole): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            require(SecurityConfig.isSuperAdmin(actor.uid)) { "Super Admin UID required" }
            require(!SecurityConfig.isSuperAdmin(targetUid)) { "Cannot modify permanent Super Admin role" }
            db.collection("users").document(targetUid).update(
                mapOf("role" to newRole.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            logAction(actor, "CHANGE_ROLE", "users", targetUid, "Role -> ${newRole.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserSuspended(actor: UserEntity, targetUid: String, suspended: Boolean): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            require(!SecurityConfig.isSuperAdmin(targetUid)) { "Cannot suspend Super Admin" }
            db.collection("users").document(targetUid).update(
                mapOf("isSuspended" to suspended, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            logAction(actor, if (suspended) "SUSPEND_USER" else "RESTORE_USER", "users", targetUid, "suspended=$suspended")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAppSetting(actor: UserEntity, key: String, value: String): Result<Unit> {
        val path = "app_settings/$key"
        return try {
            val uid = requireUserId()
            val isAdminAllowed = key in SecurityConfig.ADMIN_EDITABLE_SETTING_KEYS &&
                SecurityConfig.isAdminOrAbove(UserRole.fromNameSafe(actor.role), uid)
            require(SecurityConfig.isSuperAdmin(uid) || isAdminAllowed) { "Admin permission required" }
            db.collection("app_settings").document(key).set(
                mapOf("value" to value.trim(), "updatedByUid" to uid, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            logAction(actor, "UPDATE_SETTING", "app_settings", key, value.trim())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDonationPaymentSettings(
        actor: UserEntity,
        bkashNumber: String,
        bkashType: String,
        nagadNumber: String,
        nagadType: String,
        rocketNumber: String,
        note: String
    ): Result<Unit> {
        val path = "app_settings/donation"
        return try {
            val uid = requireUserId()
            require(SecurityConfig.isAdminOrAbove(UserRole.fromNameSafe(actor.role), uid)) {
                "Admin permission required"
            }
            val updates = mapOf(
                SecurityConfig.KEY_DONATION_BKASH_NUMBER to bkashNumber.trim(),
                SecurityConfig.KEY_DONATION_BKASH_TYPE to bkashType.trim(),
                SecurityConfig.KEY_DONATION_NAGAD_NUMBER to nagadNumber.trim(),
                SecurityConfig.KEY_DONATION_NAGAD_TYPE to nagadType.trim(),
                SecurityConfig.KEY_DONATION_ROCKET_NUMBER to rocketNumber.trim(),
                SecurityConfig.KEY_DONATION_NOTE to note.trim()
            )
            val batch = db.batch()
            updates.forEach { (k, v) ->
                batch.set(
                    db.collection("app_settings").document(k),
                    mapOf(
                        "value" to v,
                        "updatedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            logAction(
                actor,
                "UPDATE_DONATION_NUMBERS",
                "app_settings",
                "donation",
                "bKash=$bkashNumber, Nagad=$nagadNumber"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun logAction(
        actor: UserEntity,
        action: String,
        targetType: String,
        targetId: String,
        details: String
    ) {
        val docRef = db.collection("admin_logs").document()
        runCatching {
            docRef.set(
                mapOf(
                    "actorUid" to actor.uid,
                    "actorName" to actor.fullName,
                    "action" to action,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "details" to details,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }
}
